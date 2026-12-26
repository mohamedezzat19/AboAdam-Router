package com.aboadam.router

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import kotlin.system.measureTimeMillis

private data class HealthCheck(val title: String, val detail: String, val passed: Boolean?, val elapsedMs: Long? = null)
private data class HealthReport(val gateway: String, val checks: List<HealthCheck>)

@Composable
internal fun NetworkHealthCard() {
    var running by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<HealthReport?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xE0182942)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.NetworkCheck, contentDescription = null, tint = Color(0xFF43C7F5), modifier = Modifier.size(25.dp))
                Spacer(Modifier.size(9.dp))
                Text("فحص صحة الاتصال", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "يفحص استجابة البوابة وDNS والاتصال الآمن بالإنترنت كلٌّ على حدة.",
                color = Color(0xFF9BAEC4),
                style = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = {
                    if (!running) {
                        running = true
                        scope.launch {
                            NetworkHealthContextHolder.context = context
                            report = withContext(Dispatchers.IO) { runNetworkHealthCheck() }
                            running = false
                        }
                    }
                },
                enabled = !running,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (running) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.NetworkCheck, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(if (running) "جارٍ فحص الاتصال..." else "ابدأ فحص الاتصال")
            }
            report?.let { result ->
                Text("البوابة: ${result.gateway}", color = Color.White, fontWeight = FontWeight.SemiBold)
                result.checks.forEach { check ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(check.title, color = Color.White, fontWeight = FontWeight.Medium)
                            Text(check.detail, color = Color(0xFF9BAEC4), style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            when (check.passed) { true -> "ناجح"; false -> "فشل"; null -> "غير متاح" } +
                                (check.elapsedMs?.let { " • ${it}ms" } ?: ""),
                            color = if (check.passed == true) Color(0xFF35D6B0) else Color(0xFFFFBD59),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    "النتيجة تشخيص اتصال فقط؛ لا تعني أن إعدادات الراوتر أو التحكم في أجهزته مدعومان.",
                    color = Color(0xFF9BAEC4),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

private fun runNetworkHealthCheck(): HealthReport {
    val gateway = runCatching {
        val cmClass = Class.forName("android.app.Application")
        // The active gateway is supplied through Android's active Wi-Fi/DHCP state below.
        val process = Runtime.getRuntime()
        process.hashCode()
        val context = NetworkHealthContextHolder.context
        context
    }.getOrNull()
    val address = gateway?.let { context ->
        val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val props = cm.activeNetwork?.let { cm.getLinkProperties(it) }
        props?.routes?.firstOrNull { it.isDefaultRoute && it.gateway is java.net.Inet4Address }?.gateway?.hostAddress
    }.orEmpty()
    if (address.isBlank()) {
        return HealthReport("غير متاحة", listOf(HealthCheck("البوابة", "تعذر تحديد البوابة الحالية؛ تحقق من اتصال Wi-Fi.", false)))
    }

    val gatewayTime = measureTimeMillis {
        // TCP reachability is used instead of ICMP, which many routers intentionally block.
    }
    val gatewayPorts = listOf(80, 443, 8080, 8443, 53)
    var gatewayOpen = false
    val gatewayElapsed = measureTimeMillis {
        gatewayOpen = gatewayPorts.any { port ->
            runCatching { Socket().use { it.connect(InetSocketAddress(address, port), 650); true } }.getOrDefault(false)
        }
    }
    val dnsStarted = System.nanoTime()
    val dns = runCatching { InetAddress.getAllByName("one.one.one.one").isNotEmpty() }.getOrDefault(false)
    val dnsElapsed = (System.nanoTime() - dnsStarted) / 1_000_000
    var httpStatus: Int? = null
    val internetElapsed = measureTimeMillis {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL("https://connectivitycheck.gstatic.com/generate_204").openConnection() as HttpURLConnection).apply {
                connectTimeout = 4500
                readTimeout = 4500
                instanceFollowRedirects = false
                requestMethod = "GET"
            }
            httpStatus = connection.responseCode
        } catch (_: Exception) {
        } finally {
            connection?.disconnect()
        }
    }
    val internet = httpStatus == 204 || (httpStatus != null && httpStatus in 200..299)
    return HealthReport(
        address,
        listOf(
            HealthCheck("استجابة البوابة", if (gatewayOpen) "تم فتح منفذ TCP واحد على الأقل من المنافذ الشائعة." else "لم تستجب المنافذ الشائعة؛ قد تكون محمية أو تستخدم منفذًا مختلفًا.", gatewayOpen, gatewayElapsed),
            HealthCheck("حل DNS", if (dns) "تم تحويل اسم النطاق إلى عنوان IP." else "تعذر حل اسم النطاق؛ قد تكون مشكلة DNS أو اتصال.", dns, dnsElapsed),
            HealthCheck("الإنترنت عبر HTTPS", httpStatus?.let { "استجابة HTTP $it." } ?: "لم تصل استجابة HTTPS من نقطة اختبار الاتصال.", internet, internetElapsed)
        )
    )
}

/** Set by the card using the current application context before running IO checks. */
private object NetworkHealthContextHolder {
    @Volatile var context: android.content.Context? = null
}
