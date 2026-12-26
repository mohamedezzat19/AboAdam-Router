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
private val Panel = Color(0xD91A2B48)
private val Accent = Color(0xFF36B8F5)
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
    var message by remember { mutableStateOf("اضغط فحص الشبكة لاكتشاف الراوتر والأجهزة الموجودة على الشبكة.") }
    var devices by remember { mutableStateOf<List<DiscoveredDevice>>(emptyList()) }
    var showAllDevices by remember { mutableStateOf(false) }
    var showMikrotik by remember { mutableStateOf(false) }
    var monitoring by remember { mutableStateOf(context.getSharedPreferences("device_monitor_settings", Context.MODE_PRIVATE).getBoolean("enabled", false)) }
    val scope = rememberCoroutineScope()

    fun startScan() {
        if (busy) return
        busy = true
        message = "جارٍ اكتشاف البوابة وفحص صفحة الإدارة..."
        scope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { discoverRouter(context) } }
            scan = result.getOrNull()
            if (result.isFailure) RouterDiagnostics.record(context, "فشل اكتشاف الراوتر", result.exceptionOrNull())
            if (scan != null) {
                val scanResult = scan!!
                val foundResult = runCatching {
                    withContext(Dispatchers.IO) {
                        discoverLocalDevices(context.applicationContext, scanResult.localIp, scanResult.gateway, scanResult.mask)
                    }
                }
                if (foundResult.isSuccess) {
                    val classified = KnownDeviceRegistry(context.applicationContext).classifyAndRemember(foundResult.getOrDefault(emptyList()))
                    devices = classified
                    showAllDevices = false
                    val newlySeen = classified.filter { it.isNew }
                    if (newlySeen.isNotEmpty()) postNewDeviceNotification(context, newlySeen)
                    message = "اكتمل الفحص: تم تأكيد ${classified.size} جهاز فقط. لم نعد نعرض عناوين IP غير المستجيبة كأجهزة."
                    RouterDiagnostics.record(context, "اكتمل فحص الشبكة: ${classified.size} جهاز مؤكد")
                } else {
                    devices = emptyList()
                    message = "تم اكتشاف البوابة، لكن فحص الأجهزة فشل: ${foundResult.exceptionOrNull()?.message ?: "خطأ غير معروف"}"
                    RouterDiagnostics.record(context, "فشل فحص الأجهزة", foundResult.exceptionOrNull())
                }
            } else {
                devices = emptyList()
                message = "لم يتم العثور على بوابة للشبكة الحالية. تأكد من الاتصال بالراوتر عبر Wi-Fi."
            }
            busy = false
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize()) {
            SkyBackdrop()
            Scaffold(containerColor = Color.Transparent) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Router, null, tint = Accent, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("AboAdam Router", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("اكتشاف الراوتر والتعرف على واجهة الإدارة", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.NetworkCheck, null, tint = Accent)
                                Spacer(Modifier.width(8.dp))
                                Text("فحص الشبكة", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                            Text(message, color = Muted)
                            Button(onClick = { startScan() }, enabled = !busy, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                else Text("اكتشاف الراوتر والأجهزة")
                            }
                        }
                    }
                }
                item {
                    Text("نتيجة التعرف", color = Color.White, fontWeight = FontWeight.Bold)
                    InfoCard("عنوان البوابة", scan?.gateway ?: "لم يتم الفحص")
                    InfoCard("عنوان الهاتف", scan?.localIp ?: "—")
                    InfoCard("قناع الشبكة", scan?.mask ?: "—")
                    InfoCard("الشركة المحتملة", scan?.vendor ?: "غير معروفة")
                    InfoCard("الموديل", scan?.modelHint ?: "لم يتم تحديده")
                    InfoCard("صفحة الإدارة", scan?.adminUrl ?: "لم يتم العثور عليها")
                    InfoCard("عنوان الصفحة", scan?.webTitle?.ifBlank { "بدون عنوان ظاهر" } ?: "—")
                    InfoCard("استجابة صفحة الإدارة", scan?.httpStatus?.let { "HTTP $it" } ?: "لم تستجب صفحة الويب")
                    InfoCard("المنافذ المستجيبة للبوابة", scan?.openPorts?.joinToString() ?: "—")
                    scan?.adminUrl?.let { url ->
                        OutlinedButton(onClick = { runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) } }, modifier = Modifier.fillMaxWidth()) {
                            Text("فتح صفحة إدارة الراوتر")
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("إدارة MikroTik المتقدمة", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text("اختياري — لا تحتاج بيانات الدخول لاكتشاف الشبكة والأجهزة الأساسية.", color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                                TextButton(onClick = { showMikrotik = !showMikrotik }) { Text(if (showMikrotik) "إخفاء" else "فتح") }
                            }
                            if (showMikrotik) MikrotikConnectPanel(scan?.gateway)
                        }
                    }
                    Text("الأجهزة المؤكدة على الشبكة (${devices.size})", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("نعرض الأجهزة التي استجابت فعليًا أو لها سجل ARP مكتمل بعنوان MAC صحيح. لا نملأ القائمة بعناوين متسلسلة.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    if (devices.isEmpty()) Text("لم يتم تأكيد أجهزة بعد. قد تمنع بعض الأجهزة فحص الشبكة؛ قائمة الراوتر الرسمية أدق عند توفرها.", color = Muted)
                    (if (showAllDevices) devices else devices.take(8)).forEach { device -> DeviceCard(device) }
                    if (devices.size > 8) {
                        TextButton(onClick = { showAllDevices = !showAllDevices }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (showAllDevices) "عرض أقل" else "عرض باقي الأجهزة (${devices.size - 8})")
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("مراقبة الأجهزة في الخلفية", color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("فحص دوري كل 15 دقيقة تقريبًا عند توفر Wi-Fi. قد يؤخر Android الفحص حسب حالة البطارية والنظام.", color = Muted, style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = monitoring, onCheckedChange = { enabled ->
                                monitoring = enabled
                                setDeviceMonitoring(context.applicationContext, enabled)
                            })
                        }
                    }
                }
                item {
                    Text("أدوات الإدارة", color = Color.White, fontWeight = FontWeight.Bold)
                    FeatureCard(Icons.Default.Devices, "الأجهزة المتصلة", "تفعيل القراءة والحظر يتطلب واجهة موثقة للراوتر وتسجيل دخول المالك.")
                    FeatureCard(Icons.Default.Security, "إعدادات Wi-Fi والأمان", "سنضيف تغيير الاسم وكلمة المرور لكل موديل بعد التحقق من آلية التحكم.")
                    FeatureCard(Icons.Default.Router, "إعدادات متقدمة", "LAN وWAN وDNS وDHCP وإعادة التشغيل حسب دعم الشركة والموديل.")
                    FeatureCard(Icons.Default.Security, "تنبيه الأجهزة الجديدة", "يظهر تنبيه عند اكتشاف جهاز جديد أثناء الفحص اليدوي. المراقبة المستمرة بالخلفية مرحلة لاحقة.")
                    FeatureCard(Icons.Default.NetworkCheck, "شبكة الضيوف المؤقتة", "اسم وكلمة مرور مستقلان وتشغيل وإيقاف تلقائي، عند دعم Guest Wi-Fi في الراوتر.")
                    Spacer(Modifier.height(12.dp))
                    Text("الفحص لا يجرب كلمات مرور ولا يتجاوز تسجيل الدخول. ظهور صفحة الإدارة أو منفذ مفتوح لا يعني أن التحكم متاح.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    RouterReportsCard(context)
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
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
