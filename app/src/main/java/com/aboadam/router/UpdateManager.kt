package com.aboadam.router

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class RouterRelease(val versionName: String, val versionCode: Long, val apkUrl: String)

@Composable
fun UpdateManagerCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("جارٍ التحقق من وجود تحديثات...") }
    var latest by remember { mutableStateOf<RouterRelease?>(null) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var downloadId by remember { mutableLongStateOf(-1L) }
    val currentCode = remember {
        if (Build.VERSION.SDK_INT >= 28) context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
        else @Suppress("DEPRECATION") context.packageManager.getPackageInfo(context.packageName, 0).versionCode.toLong()
    }
    val currentName = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "—" }

    suspend fun checkLatest() {
        checking = true
        status = "جارٍ الاتصال بخادم التحديثات..."
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL("https://api.github.com/repos/mohamedezzat19/AboAdam-Router/releases/tags/latest").openConnection() as HttpURLConnection)
                connection.connectTimeout = 12000
                connection.readTimeout = 12000
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("User-Agent", "AboAdam-Router-Updater")
                try {
                    if (connection.responseCode !in 200..299) error("خادم التحديثات أعاد HTTP " + connection.responseCode)
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val assets = json.getJSONArray("assets")
                    var apk: String? = null
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        if (asset.optString("name").endsWith(".apk", true)) {
                            apk = asset.optString("browser_download_url")
                            break
                        }
                    }
                    val body = json.optString("body")
                    val code = Regex("(?i)version\\s*code\\s*:\\s*(\\d+)").find(body)?.groupValues?.get(1)?.toLongOrNull()
                        ?: error("بيانات الإصدار المنشورة لا تحتوي رقم versionCode.")
                    val tag = json.optString("name").ifBlank { json.optString("tag_name") }.removePrefix("AboAdam Router ").removePrefix("v")
                    RouterRelease(tag, code, apk ?: error("ملف APK غير موجود في الإصدار المنشور."))
                } finally { connection.disconnect() }
            }
        }
        result.onSuccess { release ->
            latest = release
            status = if (release.versionCode > currentCode) "يتوفر تحديث جديد: ${release.versionName}" else "أنت تستخدم أحدث إصدار متاح."
        }.onFailure { status = "تعذر التحقق: " + (it.message ?: "خطأ اتصال") }
        checking = false
    }

    LaunchedEffect(Unit) { checkLatest() }

    DisposableEffect(context, downloadId) {
        if (downloadId <= 0L) return@DisposableEffect onDispose { }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) != downloadId) return
                val manager = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val query = DownloadManager.Query().setFilterById(downloadId)
                manager.query(query).use { cursor ->
                    if (!cursor.moveToFirst()) { status = "لم يتم العثور على ملف التحديث."; downloading = false; return }
                    val resultIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    if (cursor.getInt(resultIndex) != DownloadManager.STATUS_SUCCESSFUL) {
                        status = "فشل تنزيل التحديث. حاول مرة أخرى."
                        downloading = false
                        return
                    }
                }
                val apkUri = manager.getUriForDownloadedFile(downloadId)
                if (apkUri == null) { status = "تم التنزيل لكن تعذر فتح ملف APK."; downloading = false; return }
                val install = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { ctx.startActivity(install) }
                    .onSuccess { status = "اكتمل التنزيل. وافق على التثبيت من شاشة Android." }
                    .onFailure { status = "تم التنزيل. افتح إشعار التنزيل لتثبيت التحديث." }
                downloading = false
            }
        }
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") context.registerReceiver(receiver, filter)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xD91A2B48)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("تحديث AboAdam Router", color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Text("الإصدار الحالي: $currentName ($currentCode)", color = Color(0xFFB7C8DC))
            Text(status, color = Color(0xFFB7C8DC))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(enabled = !checking && !downloading, onClick = { scope.launch { checkLatest() } }, modifier = Modifier.weight(1f)) {
                    if (checking) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Default.Refresh, null)
                    Spacer(Modifier.width(6.dp))
                    Text("فحص التحديث")
                }
                Button(enabled = latest != null && latest!!.versionCode > currentCode && !downloading, onClick = {
                    val release = latest ?: return@Button
                    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    val request = DownloadManager.Request(Uri.parse(release.apkUrl))
                        .setTitle("AboAdam Router ${release.versionName}")
                        .setDescription("تنزيل تحديث التطبيق")
                        .setMimeType("application/vnd.android.package-archive")
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "AboAdam-Router-${release.versionName}.apk")
                    downloadId = manager.enqueue(request)
                    downloading = true
                    status = "جارٍ تنزيل الإصدار ${release.versionName}..."
                }, modifier = Modifier.weight(1f)) {
                    if (downloading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Default.Download, null)
                    Spacer(Modifier.width(6.dp))
                    Text("تنزيل وتثبيت")
                }
            }
        }
    }
}
