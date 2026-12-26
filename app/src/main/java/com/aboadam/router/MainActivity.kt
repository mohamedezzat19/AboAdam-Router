package com.aboadam.router


import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Home
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

private val Navy = Color(0xFF0B1220)
private val Panel = Color(0xE0182942)
private val Accent = Color(0xFF43C7F5)
private val Mint = Color(0xFF35D6B0)
private val Violet = Color(0xFF9B8CFF)
private val Amber = Color(0xFFFFBD59)
private val Rose = Color(0xFFFF7597)
private val Muted = Color(0xFF9BAEC4)

data class RouterScan(
    val gateway: String,
    val localIp: String,
    val mask: String,
    val openPorts: List<Int>,
    val vendor: String,
    val modelHint: String,
    val adminUrl: String,
    val webTitle: String,
    val httpStatus: Int?
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Navy, surface = Panel)) { RouterHome(this) } }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun RouterHome(context: Context) {
    var scan by remember { mutableStateOf<RouterScan?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("اتصل بشبكة Wi-Fi ثم ابدأ الفحص.") }
    var devices by remember { mutableStateOf<List<DiscoveredDevice>>(emptyList()) }
    var showDevices by remember { mutableStateOf(false) }
    var showMikrotik by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var monitoring by remember { mutableStateOf(context.getSharedPreferences("device_monitor_settings", Context.MODE_PRIVATE).getBoolean("enabled", false)) }
    val scope = rememberCoroutineScope()
    fun startScan() {
        if (busy) return
        busy = true
        message = "جارٍ فحص الشبكة..."
        scope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { discoverRouter(context) } }
            scan = result.getOrNull()
            if (scan != null) {
                val current = scan!!
                val found = runCatching { withContext(Dispatchers.IO) { discoverLocalDevices(context.applicationContext, current.localIp, current.gateway, current.mask) } }
                if (found.isSuccess) {
                    val items = KnownDeviceRegistry(context.applicationContext).classifyAndRemember(found.getOrDefault(emptyList()))
                    devices = items
                    val fresh = items.filter { it.isNew }
                    if (fresh.isNotEmpty()) postNewDeviceNotification(context, fresh)
                    message = "اكتمل الفحص. راجع تفاصيل النتائج قبل اعتبارها أجهزة فعلية."
                    RouterDiagnostics.record(context, "اكتمل فحص الشبكة: " + items.size + " عنوانًا مستجيبًا؛ ليس بالضرورة عدد الأجهزة الفعلية")
                } else {
                    devices = emptyList()
                    message = "تعذر إكمال فحص الأجهزة."
                    RouterDiagnostics.record(context, "فشل فحص الأجهزة", found.exceptionOrNull())
                }
            } else {
                devices = emptyList()
                message = "لم يتم العثور على بوابة الشبكة الحالية."
                RouterDiagnostics.record(context, "فشل اكتشاف الراوتر", result.exceptionOrNull())
            }
            busy = false
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(containerColor = Color(0xF20A1426), tonalElevation = 10.dp) {
                    val labels = listOf("الرئيسية", "الأجهزة", "الراوتر", "الإعدادات")
                    val icons = listOf(Icons.Default.Home, Icons.Default.Devices, Icons.Default.Router, Icons.Default.Settings)
                    labels.indices.forEach { i ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(icons[i], contentDescription = labels[i]) },
                            label = { Text(labels[i], maxLines = 1, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Color.White,
                                indicatorColor = Color(0xFF24527A),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { inset ->
            Box(Modifier.fillMaxSize().padding(inset)) {
                SkyBackdrop()
                if (showDevices) DevicesPopup(devices) { showDevices = false }
                when (tab) {
                    0 -> LazyColumn(
                        Modifier.fillMaxSize().padding(horizontal = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(top = 20.dp, bottom = 22.dp)
                    ) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(48.dp).background(Brush.linearGradient(listOf(Accent, Violet)), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Router, null, tint = Color.White, modifier = Modifier.size(29.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("AboAdam Router", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                    Text("تحكم ذكي في شبكتك", color = Muted)
                                }
                                IconButton(onClick = { tab = 3 }) { Icon(Icons.Default.Notifications, "التنبيهات", tint = Color.White) }
                            }
                        }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF173B5D)), shape = RoundedCornerShape(26.dp), elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)) {
                                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("حالة الشبكة", color = Color(0xFFB6D9F5))
                                    Text(if (scan == null) "بانتظار الفحص" else "تم اكتشاف الراوتر", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        SummaryTile("عناوين مستجيبة", devices.size.toString(), Modifier.weight(1f))
                                        SummaryTile("البوابة", scan?.gateway ?: "—", Modifier.weight(1f))
                                    }
                                    Text(message, color = Muted, style = MaterialTheme.typography.bodySmall)
                                    Button(onClick = { startScan() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                        else Icon(Icons.Default.NetworkCheck, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (busy) "جارٍ الفحص" else "فحص الشبكة الآن")
                                    }
                                }
                            }
                        }
                        item {
                            Text("الوصول السريع", color = Color.White, fontWeight = FontWeight.Bold)
                            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2),
                                modifier = Modifier.height(184.dp),
                                userScrollEnabled = false,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item { DashboardAction("الأجهزة", Icons.Default.Devices) { tab = 1 } }
                                item { DashboardAction("الراوتر", Icons.Default.Router) { tab = 2 } }
                                item { DashboardAction("الحماية", Icons.Default.Security) { tab = 3 } }
                                item { DashboardAction("التقارير", Icons.Default.Assessment) { tab = 3 } }
                            }
                        }
                        item {
                            Text("ملخص الراوتر", color = Color.White, fontWeight = FontWeight.Bold)
                            InfoCard("الشركة المحتملة", scan?.vendor ?: "غير معروفة")
                            InfoCard("الموديل", scan?.modelHint ?: "غير محدد بعد")
                        }
                    }
                    1 -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp)) {
                        item { Text("الأجهزة المتصلة", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(devices.size.toString(), color = Accent, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                                    Text("عناوين استجابت للفحص. لا نعتبرها كلها أجهزة مستقلة دون MAC صالح أو تأكيد من الراوتر.", color = Muted, style = MaterialTheme.typography.bodySmall)
                                    Button(onClick = { showDevices = true }, enabled = devices.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("فتح قائمة الأجهزة") }
                                    OutlinedButton(onClick = { startScan() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("إعادة الفحص") }
                                }
                            }
                        }
                        item {
                            Text("أحدث النتائج", color = Color.White, fontWeight = FontWeight.Bold)
                            devices.take(4).forEach { DeviceCard(it) }
                            if (devices.isEmpty()) Text("لا توجد نتائج بعد. ابدأ الفحص من الرئيسية.", color = Muted)
                        }
                    }
                    2 -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp)) {
                        item { Text("الراوتر والشبكة", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
                        item { InfoCard("عنوان البوابة", scan?.gateway ?: "—") }
                        item { InfoCard("عنوان الهاتف", scan?.localIp ?: "—") }
                        item { InfoCard("قناع الشبكة", scan?.mask ?: "—") }
                        item { InfoCard("الشركة", scan?.vendor ?: "غير معروفة") }
                        item { InfoCard("الموديل", scan?.modelHint ?: "غير محدد") }
                        item { InfoCard("صفحة الإدارة", scan?.adminUrl?.ifBlank { "غير متاحة" } ?: "—") }
                        item {
                            val adminUrl = scan?.adminUrl.orEmpty()
                            val security = when {
                                adminUrl.startsWith("https://", ignoreCase = true) -> "HTTPS مشفر"
                                adminUrl.startsWith("http://", ignoreCase = true) -> "HTTP غير مشفر — تجنب إدخال كلمة المرور عبر شبكة غير موثوقة"
                                else -> "لم يتم تحديد بروتوكول صفحة الإدارة"
                            }
                            InfoCard("أمان صفحة الإدارة", security)
                        }
                        item { InfoCard("منافذ الراوتر المستجيبة", scan?.openPorts?.takeIf { it.isNotEmpty() }?.joinToString(" • ") ?: "لم يتم رصد منافذ الإدارة المعتادة") }
                        item { InfoCard("استجابة الصفحة", scan?.httpStatus?.let { "HTTP " + it } ?: "—") }
                        item {
                            Text("ملاحظة: اسم الشركة تقديري حسب بصمة صفحة الإدارة، والموديل الدقيق لا يُعلن إلا بعد قراءته من واجهة موثوقة.", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                        item {
                            scan?.adminUrl?.takeIf { it.isNotBlank() }?.let { url ->
                                OutlinedButton(onClick = { runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) } }, modifier = Modifier.fillMaxWidth()) { Text("فتح صفحة إدارة الراوتر") }
                            }
                            OutlinedButton(onClick = { showMikrotik = !showMikrotik }, modifier = Modifier.fillMaxWidth()) { Text(if (showMikrotik) "إخفاء MikroTik" else "إدارة MikroTik (اختياري)") }
                            if (showMikrotik) MikrotikConnectPanel(scan?.gateway)
                        }
                    }
                    else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp)) {
                        item { Text("الإعدادات والتشخيص", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("مراقبة الأجهزة بالخلفية", color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text("فحص دوري عند توفر Wi-Fi.", color = Muted, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Switch(checked = monitoring, onCheckedChange = {
                                        monitoring = it
                                        setDeviceMonitoring(context.applicationContext, it)
                                    })
                                }
                            }
                        }
                        item { RouterReportsCard(context) }
                        item { UpdateManagerCard() }
                        item { FeatureCard(Icons.Default.Security, "الحماية", "وظائف الحظر والتحكم تعتمد على دعم الراوتر وصلاحيات المالك.") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.11f), Color.White.copy(alpha = 0.045f))), RoundedCornerShape(16.dp)).padding(12.dp)) {
        Text(label, color = Color(0xFFB6C8DC), style = MaterialTheme.typography.labelSmall)
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun DashboardAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val tint = when (label) {
        "الأجهزة" -> Mint
        "الراوتر" -> Accent
        "الحماية" -> Rose
        else -> Amber
    }
    val wash = tint.copy(alpha = 0.13f)
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = Color(0xE51A2B45)), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(46.dp).background(wash, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(25.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("فتح القسم", color = Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun DevicesPopup(devices: List<DiscoveredDevice>, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF13243B)), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("قائمة الأجهزة (" + devices.size + ")", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "إغلاق", tint = Color.White) }
                }
                if (devices.size > 4) {
                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2),
                        modifier = Modifier.heightIn(max = 520.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) { items(devices.size) { index -> DeviceCompactCard(devices[index]) } }
                } else {
                    Column(Modifier.heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        devices.forEach { DeviceCompactCard(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceCompactCard(device: DiscoveredDevice) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF203653)), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Default.Devices, null, tint = Accent)
            Text(device.hostname ?: "جهاز غير معروف", color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(device.ipAddress, color = Muted, style = MaterialTheme.typography.labelSmall)
            Text(device.macAddress ?: "MAC غير متاح", color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
@Composable
private fun DeviceCard(device: DiscoveredDevice) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(device.hostname ?: "جهاز غير معروف", color = Color.White, fontWeight = FontWeight.SemiBold)
                if (device.isNew) Text("جديد", color = Color(0xFFFFC857), fontWeight = FontWeight.Bold)
            }
            Text("IP: " + device.ipAddress, color = Muted)
            Text("MAC: " + (device.macAddress ?: "غير متاح"), color = Muted)
        }
    }
}

private fun postNewDeviceNotification(context: Context, devices: List<DiscoveredDevice>) {
    if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    val channelId = "new_network_devices"
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= 26) {
        manager.createNotificationChannel(NotificationChannel(channelId, "أجهزة جديدة على الشبكة", NotificationManager.IMPORTANCE_DEFAULT))
    }
    val preview = devices.take(3).joinToString { it.hostname ?: it.ipAddress }
    val notification = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, channelId) else Notification.Builder(context)
    notification.setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
        .setContentTitle("AboAdam Router: جهاز جديد")
        .setContentText(if (devices.size == 1) preview else devices.size.toString() + " أجهزة جديدة: " + preview)
        .setAutoCancel(true)
    manager.notify(1201, notification.build())
}

@Composable
private fun SkyBackdrop() {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF07152E), Color(0xFF102B50), Color(0xFF080F25)),
                startY = 0f,
                endY = size.height
            )
        )
        // A fixed, softly glowing star field keeps the background calm behind the controls.
        val stars = listOf(
            0.06f to 0.08f, 0.18f to 0.17f, 0.34f to 0.06f, 0.49f to 0.14f,
            0.66f to 0.07f, 0.82f to 0.19f, 0.94f to 0.09f, 0.11f to 0.34f,
            0.27f to 0.29f, 0.43f to 0.39f, 0.59f to 0.28f, 0.75f to 0.37f,
            0.91f to 0.31f, 0.04f to 0.57f, 0.21f to 0.51f, 0.39f to 0.62f,
            0.55f to 0.53f, 0.71f to 0.61f, 0.88f to 0.54f, 0.14f to 0.77f,
            0.31f to 0.84f, 0.48f to 0.74f, 0.65f to 0.86f, 0.84f to 0.78f,
            0.97f to 0.91f, 0.07f to 0.94f, 0.57f to 0.96f, 0.27f to 0.11f
        )
        stars.forEachIndexed { index, point ->
            val radius = if (index % 5 == 0) 2.1f else if (index % 3 == 0) 1.45f else 0.9f
            drawCircle(
                color = Color(0xFFEAF5FF).copy(alpha = if (index % 4 == 0) 0.95f else 0.62f),
                radius = radius,
                center = Offset(size.width * point.first, size.height * point.second)
            )
        }
        // Subtle distant sky glow near the horizon.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF2E79B5).copy(alpha = 0.20f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.88f),
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = Offset(size.width * 0.5f, size.height * 0.88f)
        )
    }
}

@Composable
private fun InfoCard(label: String, value: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Muted)
            Text(value, color = Color.White, fontWeight = FontWeight.Medium, modifier = Modifier.widthIn(max = 190.dp))
        }
    }
}

@Composable
private fun FeatureCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(12.dp))
            Column { Text(title, color = Color.White, fontWeight = FontWeight.SemiBold); Text(detail, color = Muted, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private data class NetworkAddress(val gateway: String, val localIp: String, val mask: String)

private fun discoverRouter(context: Context): RouterScan? {
    val address = activeNetworkAddress(context) ?: return null
    val ports = listOf(80, 443, 8080, 8443, 7547).filter { port ->
        try { Socket().use { it.connect(InetSocketAddress(address.gateway, port), 450); true } } catch (_: Exception) { false }
    }
    val web = probeAdminPage(address.gateway, ports)
    val fingerprintText = (web.title + " " + web.fingerprint).lowercase()
    val vendor = when {
        listOf("tp-link", "tplink", "tp link").any { it in fingerprintText } -> "TP-Link (محتمل)"
        listOf("huawei", "huawei home gateway").any { it in fingerprintText } -> "Huawei (محتمل)"
        listOf("zte", "zxhn").any { it in fingerprintText } -> "ZTE (محتمل)"
        listOf("d-link", "dlink").any { it in fingerprintText } -> "D-Link (محتمل)"
        listOf("tenda").any { it in fingerprintText } -> "Tenda (محتمل)"
        listOf("totolink").any { it in fingerprintText } -> "TOTOLINK (محتمل)"
        else -> "غير معروفة"
    }
    // Discover the active default gateway dynamically; do not assume a fixed router address.
    val adminUrl = web.url
    return RouterScan(address.gateway, address.localIp, address.mask, ports, vendor, "غير متاح من بصمة الصفحة وحدها", adminUrl, web.title, web.status)
}

private fun activeNetworkAddress(context: Context): NetworkAddress? {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val lp: LinkProperties? = cm.activeNetwork?.let { cm.getLinkProperties(it) }
    if (lp != null) {
        val gateway = lp.routes.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway?.hostAddress
        val local = lp.linkAddresses.firstOrNull { it.address is Inet4Address }
        if (!gateway.isNullOrBlank() && local != null) {
            val prefix = local.prefixLength
            val maskLong = if (prefix == 0) 0L else (0xffffffffL shl (32 - prefix)) and 0xffffffffL
            val mask = (24 downTo 0 step 8).joinToString(".") { ((maskLong shr it) and 255).toString() }
            return NetworkAddress(gateway, local.address.hostAddress ?: "—", mask)
        }
    }
    val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    @Suppress("DEPRECATION")
    val dhcp = wifi.dhcpInfo ?: return null
    fun ip(value: Int): String = listOf(0, 8, 16, 24).joinToString(".") { ((value shr it) and 0xff).toString() }
    val gateway = ip(dhcp.gateway)
    if (gateway == "0.0.0.0") return null
    return NetworkAddress(gateway, ip(dhcp.ipAddress), ip(dhcp.netmask))
}

private data class AdminPageProbe(val title: String, val fingerprint: String, val url: String, val status: Int?)

private fun probeAdminPage(gateway: String, ports: List<Int>): AdminPageProbe {
    val candidates = buildList {
        if (80 in ports) add("http://$gateway/")
        if (443 in ports) add("https://$gateway/")
        if (8080 in ports) add("http://$gateway:8080/")
        if (8443 in ports) add("https://$gateway:8443/")
    }
    for (candidate in candidates) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(candidate).openConnection() as HttpURLConnection).apply {
                connectTimeout = 1800
                readTimeout = 1800
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "AboAdamRouter/1.0")
                setRequestProperty("Accept", "text/html,*/*")
            }
            val code = connection.responseCode
            val body = (if (code in 200..399) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText().take(120_000) }.orEmpty()
            val title = Regex("(?is)<title[^>]*>(.*?)</title>").find(body)?.groupValues?.get(1)?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            val headers = connection.headerFields.entries.joinToString(" ") { "${it.key.orEmpty()} ${it.value.orEmpty()}" }
            return AdminPageProbe(title, "$headers $body", candidate, code)
        } catch (_: Exception) {
        } finally {
            connection?.disconnect()
        }
    }
    return AdminPageProbe("", "", "", null)
}


@Composable
fun MikrotikConnectPanel(discoveredGateway: String?) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var host by remember(discoveredGateway) { mutableStateOf(discoveredGateway.orEmpty()) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("هذا اتصال إداري اختياري بمايكروتيك فقط. إذا لم تكن تملك بيانات الإدارة، اتركه مغلقًا واستخدم اكتشاف الشبكة العادي.") }
    var snapshot by remember { mutableStateOf<RouterOsSnapshot?>(null) }
    val scope = rememberCoroutineScope()
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xD91A2B48)), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("MikroTik RouterOS", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("اتصال إداري اختياري — لا يلزم لتشغيل التطبيق", color = Color(0xFF54D6A3), style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(host, { host = it }, label = { Text("IP أو اسم الراوتر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(username, { username = it }, label = { Text("اسم المستخدم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text("كلمة المرور") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Text("لا تدخل بيانات لا تملكها. الاتصال الحالي بمايكروتيك يحتاج حسابًا إداريًا فعليًا، ومنفذ 8728 غير مشفر؛ لذلك لا تستخدمه عبر الإنترنت أو شبكة غير موثوقة.", color = Color(0xFFFFC857), style = MaterialTheme.typography.bodySmall)
            Button(enabled = !busy && host.isNotBlank() && username.isNotBlank() && password.isNotEmpty(), onClick = {
                busy = true
                status = "جارٍ الاتصال والتحقق من بيانات الدخول..."
                val secret = password.toCharArray()
                password = ""
                scope.launch {
                    val result = withContext(Dispatchers.IO) { runCatching { RouterOsApi(host.trim()).readSnapshot(username.trim(), secret) } }
                    result.onSuccess { snapshot = it; status = "تم الاتصال بنجاح. البيانات التالية مقروءة من الراوتر مباشرة."; RouterDiagnostics.record(context, "نجح الاتصال الإداري بمايكروتيك") }
                        .onFailure { snapshot = null; status = "فشل الاتصال: " + (it.message ?: "تحقق من IP والمنفذ والصلاحيات."); RouterDiagnostics.record(context, "فشل الاتصال بمايكروتيك", it) }
                    busy = false
                }
            }, modifier = Modifier.fillMaxWidth()) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("اتصال وقراءة بيانات الراوتر")
            }
            Text(status, color = Color(0xFF9BAEC4), style = MaterialTheme.typography.bodySmall)
            Text("ملاحظة: عند فتح D-Link DIR-853 V4B من زر صفحة الإدارة، استخدم صفحة الراوتر نفسها؛ هذا الموديل قد يعرض خانة كلمة مرور فقط ولا يحتاج اسم مستخدم في شاشة الدخول. التطبيق لا يطلب كلمة مرور D-Link داخل هذه الشاشة.", color = Color(0xFF9BAEC4), style = MaterialTheme.typography.bodySmall)
            snapshot?.let { d ->
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Text("هوية الراوتر", color = Color.White, fontWeight = FontWeight.Bold)
                RouterInfoLine("الاسم", d.identity["name"])
                RouterInfoLine("الموديل", d.resources["board-name"])
                RouterInfoLine("RouterOS", d.resources["version"])
                RouterInfoLine("المعمارية", d.resources["architecture-name"])
                RouterInfoLine("مدة التشغيل", d.resources["uptime"])
                RouterInfoLine("CPU", d.resources["cpu-load"]?.plus("%"))
                RouterInfoLine("الذاكرة الحرة", d.resources["free-memory"]?.let { v -> v.toLongOrNull()?.let { String.format("%.1f MB", it / 1048576.0) } ?: v })
                Text("عقود DHCP (" + d.leases.size + ")", color = Color.White, fontWeight = FontWeight.Bold)
                d.leases.forEach { RouterInfoLine(it["host-name"] ?: "جهاز بدون اسم", listOfNotNull(it["address"], it["mac-address"], it["status"]).joinToString(" • ")) }
                Text("جدول ARP (" + d.arp.size + ")", color = Color.White, fontWeight = FontWeight.Bold)
                d.arp.take(40).forEach { RouterInfoLine(it["address"] ?: "IP غير معروف", listOfNotNull(it["mac-address"], it["interface"]).joinToString(" • ")) }
                if (d.arp.size > 40) Text("تم عرض أول 40 سجلًا فقط.", color = Color(0xFF9BAEC4))
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Text("إجمالي حركة واجهات الراوتر", color = Color.White, fontWeight = FontWeight.Bold)
                Text("عدادات تراكمية للواجهات منذ تشغيل الراوتر أو آخر تصفير للعدادات؛ ليست استهلاكًا شهريًا ولا تفصيلًا لكل جهاز.", color = Color(0xFFFFC857), style = MaterialTheme.typography.bodySmall)
                if (d.interfaces.isEmpty()) Text("الراوتر لم يُرجع عدادات الواجهات أو أن صلاحية القراءة غير متاحة.", color = Color(0xFF9BAEC4))
                d.interfaces.forEach { row ->
                    val rx = row["rx-byte"]?.toLongOrNull()
                    val tx = row["tx-byte"]?.toLongOrNull()
                    RouterInfoLine(row["name"] ?: "واجهة", "↓ " + (rx?.let { formatTrafficBytes(it) } ?: "—") + "  ↑ " + (tx?.let { formatTrafficBytes(it) } ?: "—"))
                    Text("الحالة: " + (row["running"] ?: "غير معروفة") + " • النوع: " + (row["type"] ?: "—"), color = Color(0xFF9BAEC4), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun RouterInfoLine(label: String, value: String?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFF9BAEC4), modifier = Modifier.weight(1f))
        Text(value ?: "غير متاح", color = Color.White, modifier = Modifier.weight(1f))
    }
}

private fun formatTrafficBytes(value: Long): String {
    if (value < 0) return "—"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var amount = value.toDouble()
    var index = 0
    while (amount >= 1024.0 && index < units.lastIndex) { amount /= 1024.0; index++ }
    return String.format(java.util.Locale.US, "%.2f %s", amount, units[index])
}

 
@Composable
private fun RouterReportsCard(context: Context) {
    var report by remember { mutableStateOf(RouterDiagnostics.buildReport(context)) }
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("التقارير والتشخيص", color = Color.White, fontWeight = FontWeight.Bold)
            Text("يجمع آخر نتائج الفحص وأخطاء التطبيق مع إصدار التطبيق والجهاز. لا ينسخ كلمات المرور.", color = Muted, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { report = RouterDiagnostics.buildReport(context) }, modifier = Modifier.fillMaxWidth()) { Text("تحديث التقرير") }
            Button(onClick = { RouterDiagnostics.copyReport(context) }, modifier = Modifier.fillMaxWidth()) { Text("نسخ تقرير التشخيص بالكامل") }
        }
    }
}
