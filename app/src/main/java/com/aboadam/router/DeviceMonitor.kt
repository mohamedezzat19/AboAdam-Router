package com.aboadam.router

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.InetAddresses
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.util.concurrent.TimeUnit

private const val DEVICE_MONITOR_WORK = "aboadam_router_device_monitor"

data class MonitorNetworkAddress(
    val gateway: String,
    val localIp: String,
    val netmask: String
)

class DeviceMonitorWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val address = currentWifiAddress(applicationContext) ?: return@withContext Result.success()
            val found = discoverLocalDevices(
                applicationContext,
                address.localIp,
                address.gateway,
                address.netmask
            )
            val classified = KnownDeviceRegistry(applicationContext).classifyAndRemember(found)
            val newDevices = classified.filter { it.isNew }
            if (newDevices.isNotEmpty()) notifyBackgroundNewDevices(applicationContext, newDevices)
            Result.success()
        } catch (error: Exception) {
            RouterDiagnostics.record(applicationContext, "فشل فحص الأجهزة في الخلفية", error)
            Result.retry()
        }
    }
}

fun setDeviceMonitoring(context: Context, enabled: Boolean) {
    val prefs = context.getSharedPreferences("device_monitor_settings", Context.MODE_PRIVATE)
    prefs.edit().putBoolean("enabled", enabled).apply()

    val workManager = WorkManager.getInstance(context)
    if (!enabled) {
        workManager.cancelUniqueWork(DEVICE_MONITOR_WORK)
        return
    }

    val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
    val request = PeriodicWorkRequestBuilder<DeviceMonitorWorker>(15, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .build()
    workManager.enqueueUniquePeriodicWork(
        DEVICE_MONITOR_WORK,
        ExistingPeriodicWorkPolicy.UPDATE,
        request
    )
}

private fun currentWifiAddress(context: Context): MonitorNetworkAddress? {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = manager.activeNetwork ?: return null
    val caps = manager.getNetworkCapabilities(network) ?: return null
    if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return null

    val props = manager.getLinkProperties(network) ?: return null
    val gateway = props.routes.firstOrNull {
        it.isDefaultRoute && it.gateway is Inet4Address
    }?.gateway?.hostAddress ?: return null
    val local = props.linkAddresses.firstOrNull { it.address is Inet4Address } ?: return null
    val prefix = local.prefixLength
    val maskLong = if (prefix == 0) 0L else (0xffffffffL shl (32 - prefix)) and 0xffffffffL
    val mask = (24 downTo 0 step 8).joinToString(".") {
        ((maskLong shr it) and 255).toString()
    }
    return MonitorNetworkAddress(gateway, local.address.hostAddress ?: return null, mask)
}

private fun notifyBackgroundNewDevices(context: Context, devices: List<DiscoveredDevice>) {
    if (Build.VERSION.SDK_INT >= 33 &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return

    val channelId = "new_network_devices"
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.createNotificationChannel(
        NotificationChannel(
            channelId,
            "أجهزة جديدة على الشبكة",
            NotificationManager.IMPORTANCE_DEFAULT
        )
    )
    val preview = devices.take(3).joinToString { it.hostname ?: it.ipAddress }
    val text = if (devices.size == 1) preview else "${devices.size} أجهزة جديدة: $preview"
    val notification = Notification.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
        .setContentTitle("AboAdam Router: جهاز جديد")
        .setContentText(text)
        .setAutoCancel(true)
        .build()
    manager.notify(1202, notification)
}
