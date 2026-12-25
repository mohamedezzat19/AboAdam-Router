package com.aboadam.router

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

private val Navy = Color(0xFF0B1220)
private val Panel = Color(0xFF172338)
private val Accent = Color(0xFF36B8F5)
private val Muted = Color(0xFF9BAEC4)

data class RouterScan(val gateway: String, val localIp: String, val mask: String, val openPorts: List<Int>, val status: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Navy, surface = Panel)) { RouterHome(this) } }
    }
}

@Composable
private fun RouterHome(context: Context) {
    var scan by remember { mutableStateOf<RouterScan?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("اضغط فحص الشبكة لاكتشاف الراوتر المتصل بهاتفك.") }
    val scope = rememberCoroutineScope()

    fun startScan() {
        if (busy) return
        busy = true
        message = "جارٍ قراءة معلومات الشبكة وفحص بوابة الراوتر..."
        scope.launch {
            val result = withContext(Dispatchers.IO) { discoverRouter(context) }
            scan = result
            message = if (result == null) "تعذر تحديد الراوتر. تأكد من اتصال Wi-Fi." else "تم تحديد بوابة الشبكة. نتائج المنافذ لا تعني أن تسجيل الدخول أو التحكم متاح."
            busy = false
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
        Scaffold(containerColor = Navy) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Router, null, tint = Accent, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("AboAdam Router", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("إدارة الراوتر والشبكة المنزلية", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.NetworkCheck, null, tint = Accent)
                                Spacer(Modifier.width(8.dp))
                                Text("حالة الشبكة", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                            Text(message, color = Muted)
                            Button(onClick = { startScan() }, enabled = !busy, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                else Text("اكتشاف الراوتر")
                            }
                        }
                    }
                }
                item {
                    Text("معلومات الراوتر", color = Color.White, fontWeight = FontWeight.Bold)
                    InfoCard("عنوان البوابة", scan?.gateway ?: "لم يتم الفحص")
                    InfoCard("عنوان الهاتف", scan?.localIp ?: "—")
                    InfoCard("قناع الشبكة", scan?.mask ?: "—")
                    InfoCard("منافذ الإدارة المستجيبة", scan?.openPorts?.joinToString() ?: "—")
                }
                item {
                    Text("أدوات الإدارة", color = Color.White, fontWeight = FontWeight.Bold)
                    FeatureCard(Icons.Default.Devices, "الأجهزة المتصلة", "سيتم تفعيل القراءة والحظر حسب واجهة الراوتر وصلاحيات الحساب.")
                    FeatureCard(Icons.Default.Security, "إعدادات Wi-Fi والأمان", "تغيير الاسم وكلمة المرور بعد تحديد موديل الراوتر وطريقة المصادقة.")
                    FeatureCard(Icons.Default.Router, "إعدادات الراوتر المتقدمة", "LAN وWAN وDNS وDHCP وإعادة التشغيل حسب دعم الجهاز.")
                    Spacer(Modifier.height(18.dp))
                    Text("تنبيه: اكتشاف الراوتر لا يمنح صلاحية إدارته تلقائيًا. يلزم تسجيل دخول المالك، وقد تختلف الوظائف باختلاف الشركة والموديل.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun InfoCard(label: String, value: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Muted)
            Text(value, color = Color.White, fontWeight = FontWeight.Medium)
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

private fun discoverRouter(context: Context): RouterScan? {
    val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    @Suppress("DEPRECATION")
    val dhcp = wifi.dhcpInfo ?: return null
    fun ip(value: Int): String = listOf(0, 8, 16, 24).joinToString(".") { ((value shr it) and 0xff).toString() }
    val gateway = ip(dhcp.gateway)
    val local = ip(dhcp.ipAddress)
    val mask = ip(dhcp.netmask)
    if (gateway == "0.0.0.0") return null
    val ports = listOf(80, 443, 8080, 8443, 7547).filter { port ->
        try { Socket().use { it.connect(InetSocketAddress(gateway, port), 350); true } } catch (_: Exception) { false }
    }
    return RouterScan(gateway, local, mask, ports, "gateway_found")
}
