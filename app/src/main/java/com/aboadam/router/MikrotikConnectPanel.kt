package com.aboadam.router

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MikrotikConnectPanelFileCopy(discoveredGateway: String?) {
    var host by remember(discoveredGateway) { mutableStateOf(discoveredGateway.orEmpty()) }
    var username by remember { mutableStateOf("admin") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("أدخل بيانات مستخدم قراءة من MikroTik لعرض معلومات الراوتر والأجهزة.") }
    var snapshot by remember { mutableStateOf<RouterOsSnapshot?>(null) }
    val scope = rememberCoroutineScope()
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xD91A2B48)), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("MikroTik RouterOS", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("اتصال قراءة فقط — API TCP المحلي 8728", color = Color(0xFF54D6A3), style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(host, { host = it }, label = { Text("IP أو اسم الراوتر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(username, { username = it }, label = { Text("اسم المستخدم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text("كلمة المرور") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Text("تنبيه أمان: منفذ 8728 يرسل بيانات الدخول دون تشفير. استخدمه فقط على شبكة محلية موثوقة، وأنشئ حسابًا محدود الصلاحيات للقراءة. لا تحفظ كلمة المرور داخل التطبيق.", color = Color(0xFFFFC857), style = MaterialTheme.typography.bodySmall)
            Button(enabled = !busy && host.isNotBlank() && username.isNotBlank() && password.isNotEmpty(), onClick = {
                busy = true
                status = "جارٍ الاتصال والتحقق من بيانات الدخول..."
                val secret = password.toCharArray()
                password = ""
                scope.launch {
                    val result = withContext(Dispatchers.IO) { runCatching { RouterOsApi(host.trim()).readSnapshot(username.trim(), secret) } }
                    result.onSuccess { snapshot = it; status = "تم الاتصال بنجاح. البيانات التالية مقروءة من الراوتر مباشرة." }
                        .onFailure { snapshot = null; status = "فشل الاتصال: " + (it.message ?: "تحقق من IP والمنفذ والصلاحيات.") }
                    busy = false
                }
            }, modifier = Modifier.fillMaxWidth()) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("اتصال وقراءة بيانات الراوتر")
            }
            Text(status, color = Color(0xFF9BAEC4), style = MaterialTheme.typography.bodySmall)
            snapshot?.let { d ->
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Text("هوية الراوتر", color = Color.White, fontWeight = FontWeight.Bold)
                InfoLine("الاسم", d.identity["name"])
                InfoLine("الموديل", d.resources["board-name"])
                InfoLine("RouterOS", d.resources["version"])
                InfoLine("المعمارية", d.resources["architecture-name"])
                InfoLine("مدة التشغيل", d.resources["uptime"])
                InfoLine("CPU", d.resources["cpu-load"]?.plus("%"))
                InfoLine("الذاكرة الحرة", d.resources["free-memory"]?.let { v -> v.toLongOrNull()?.let { String.format("%.1f MB", it / 1048576.0) } ?: v })
                Text("عقود DHCP (" + d.leases.size + ")", color = Color.White, fontWeight = FontWeight.Bold)
                d.leases.forEach { InfoLine(it["host-name"] ?: "جهاز بدون اسم", listOfNotNull(it["address"], it["mac-address"], it["status"]).joinToString(" • ")) }
                Text("جدول ARP (" + d.arp.size + ")", color = Color.White, fontWeight = FontWeight.Bold)
                d.arp.take(40).forEach { InfoLine(it["address"] ?: "IP غير معروف", listOfNotNull(it["mac-address"], it["interface"]).joinToString(" • ")) }
                if (d.arp.size > 40) Text("تم عرض أول 40 سجلًا فقط.", color = Color(0xFF9BAEC4))
            }
        }
    }
}
@Composable
private fun InfoLine(label: String, value: String?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFF9BAEC4), modifier = Modifier.weight(1f))
        Text(value ?: "غير متاح", color = Color.White, modifier = Modifier.weight(1f))
    }
}
