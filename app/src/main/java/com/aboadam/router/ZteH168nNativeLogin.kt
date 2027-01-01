package com.aboadam.router

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aboadam.router.core.RouterClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private data class LoginForm(
    val action: String,
    val method: String,
    val usernameField: String?,
    val passwordField: String,
    val hiddenFields: Map<String, String>,
    val hasChallenge: Boolean,
    val exactH168n: Boolean
)

/**
 * Native, same-origin login experiment for the exact ZTE H168N page discovered at runtime.
 * It does not assume a vendor CGI path or a fixed token name. Unsupported/JS-only forms fail closed.
 */
private class ZteH168nNativeSession(private val baseUrl: String, private val expectedGateway: String) {
    private val cookies = linkedMapOf<String, String>()
    private var form: LoginForm? = null
    private var authenticated = false
    private var firmwareHint: String? = null
    private var hardwareHint: String? = null
    private var visibleClientRows: List<RouterClient> = emptyList()

    fun securityNotice(): String? = when (firmwareHint?.uppercase()) {
        "V3.5.0_EG1T5_TE" -> "تنبيه أمني: نشرة ZTE تذكر هذا الإصدار ضمن الإصدارات المتأثرة بمشكلة CSRF. لا نفعّل أوامر تغيير الإعدادات قبل التأكد من تحديث آمن من مزود الخدمة."
        else -> null
    }

    fun detectedClients(): List<RouterClient> = visibleClientRows

    fun detectedVersions(): String = listOfNotNull(
        firmwareHint?.let { "Firmware: $it" },
        hardwareHint?.let { "Hardware: $it" }
    ).joinToString(" • ")

    suspend fun inspect(): String = withContext(Dispatchers.IO) {
        // A fresh inspection must never inherit an earlier authenticated state or stale clients.
        authenticated = false
        visibleClientRows = emptyList()
        cookies.clear()
        form = null
        firmwareHint = null
        hardwareHint = null
        val page = request("GET", baseUrl)
        val html = page.second
        val title = Regex("(?is)<title[^>]*>(.*?)</title>").find(html)?.groupValues?.get(1).orEmpty()
        val pageText = title + " " + html
        val exact = Regex("(?i)\\bZXHN\\s*H168N\\b").containsMatchIn(pageText) &&
            Regex("(?i)\\bZTE\\b").containsMatchIn(pageText)
        firmwareHint = Regex("(?i)(?:firmware(?:\\s+version)?|software(?:\\s+version)?|sw\\s*version)\\s*[:=\\-]?\\s*([A-Z0-9][A-Z0-9._-]{3,40})")
            .find(pageText)?.groupValues?.get(1)
            ?: Regex("(?i)\\bV\\d+(?:\\.\\d+){1,4}(?:_[A-Z0-9]+)+\\b").find(pageText)?.value
        hardwareHint = Regex("(?i)(?:hardware|hw)(?:\\s+version)?\\s*[:=\\-]?\\s*([A-Z0-9][A-Z0-9._-]{1,24})")
            .find(pageText)?.groupValues?.get(1)
        val parsed = parseLoginForm(html, exact)
        // Some router firmwares render the challenge image/widget outside the form.
        // Fail closed if the full document advertises a CAPTCHA or verification code.
        form = parsed?.copy(hasChallenge = parsed.hasChallenge || hasDocumentChallenge(html))
        when {
            !exact -> "لم يتم تأكيد ZTE ZXHN H168N من صفحة الراوتر؛ لن نرسل بيانات الدخول."
            parsed == null -> "تم تأكيد الموديل، لكن نموذج الدخول غير قابل للاكتشاف تلقائيًا أو يعتمد على JavaScript."
            parsed.hasChallenge -> "نموذج الدخول يحتوي على تحقق إضافي أو CAPTCHA؛ أوقفنا الإرسال حتى ندعم التحقق بشكل صحيح."
            parsed.method != "POST" -> "نموذج الدخول يستخدم GET؛ أوقفنا الإرسال حتى لا تظهر كلمة المرور في عنوان URL."
            parsed.usernameField == null -> "تم اكتشاف نموذج يطلب كلمة مرور فقط."
            else -> "تم اكتشاف نموذج يطلب اسم المستخدم وكلمة المرور."
        }
    }

    suspend fun login(username: String, password: CharArray): String = withContext(Dispatchers.IO) {
        // A failed retry must not leave a previous success or its device list visible.
        authenticated = false
        visibleClientRows = emptyList()
        if (!RouterInputValidation.isAllowedRouterUrl(baseUrl, expectedGateway)) return@withContext "عنوان إدارة الراوتر غير آمن؛ أوقفنا تسجيل الدخول."
        val detected = form ?: return@withContext "افحص صفحة الراوتر أولًا."
        if (!detected.exactH168n) return@withContext "الموديل غير مؤكد؛ تم إيقاف تسجيل الدخول."
        if (detected.hasChallenge) return@withContext "نموذج الدخول يتطلب تحققًا إضافيًا غير مدعوم بعد؛ لم نرسل كلمة المرور."
        if (detected.method != "POST") return@withContext "لن نرسل كلمة المرور عبر GET حتى لا تظهر في سجل العناوين أو السجلات."
        if (detected.usernameField != null && username.isBlank()) return@withContext "اكتب اسم المستخدم."
        if (password.isEmpty()) return@withContext "اكتب كلمة المرور."

        val values = LinkedHashMap(detected.hiddenFields)
        // Never allow a malformed form to reuse the same parameter for two credentials.
        if (detected.usernameField != null && detected.usernameField == detected.passwordField) {
            return@withContext "نموذج الدخول غير صالح: حقلا اسم المستخدم وكلمة المرور متطابقان."
        }
        detected.usernameField?.let { values[it] = username }
        values[detected.passwordField] = String(password)
        val body = values.entries.joinToString("&") {
            URLEncoder.encode(it.key, "UTF-8") + "=" + URLEncoder.encode(it.value, "UTF-8")
        }
        val target = URL(URL(baseUrl), detected.action)
        val origin = URL(baseUrl)
        if (target.host != origin.host || target.port != origin.port ||
            target.protocol != origin.protocol || (target.protocol != "http" && target.protocol != "https")) {
            return@withContext "رفضنا نموذج الدخول لأنه لا يطابق عنوان الراوتر المحلي الأصلي."
        }
        val response = request("POST", target.toString(), body)
        val html = response.second
        val stillLogin = parseLoginForm(html, true) != null
        val hasSessionCookie = cookies.keys.any {
            it.contains("session", true) || it.contains("sid", true) || it.contains("stok", true)
        }
        val dashboardMarkers = listOf("logout", "log out", "wlan devices", "lan devices", "device list", "device information", "internet status")
        val looksLikeDashboard = dashboardMarkers.any { html.contains(it, ignoreCase = true) }
        authenticated = response.first in 200..299 && !stillLogin && hasSessionCookie && looksLikeDashboard
        visibleClientRows = if (authenticated) parseVisibleClientRows(html) else emptyList()
        if (authenticated) "تم قبول الدخول مبدئيًا. عُرضت فقط صفوف الأجهزة التي أمكن قراءتها من الصفحة الحالية."
        else "لم نتمكن من إثبات نجاح الدخول. قد يتطلب هذا الـFirmware رمزًا أو JavaScript أو تحققًا إضافيًا."
    }

    fun isAuthenticated(): Boolean = authenticated

    private fun request(method: String, rawUrl: String, postBody: String? = null, redirectCount: Int = 0): Pair<Int, String> {
        // Validate every request, including the initial inspection and redirect target, before opening a socket.
        if (!RouterInputValidation.isAllowedRouterUrl(rawUrl, expectedGateway)) return 0 to ""
        val connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 3500
            readTimeout = 4500
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "AboAdamRouter/1.0")
            setRequestProperty("Accept", "text/html,application/xhtml+xml,*/*")
            if (cookies.isNotEmpty()) setRequestProperty("Cookie", cookies.entries.joinToString("; ") { it.key + "=" + it.value })
            if (postBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }
        }
        try {
            if (postBody != null) connection.outputStream.use { it.write(postBody.toByteArray(StandardCharsets.UTF_8)) }
            val code = connection.responseCode
            connection.headerFields["Set-Cookie"].orEmpty().forEach { header ->
                val pair = header.substringBefore(";").split("=", limit = 2)
                if (pair.size == 2 && pair[0].isNotBlank()) cookies[pair[0]] = pair[1]
            }
            val location = connection.getHeaderField("Location")
            if (code in 300..399 && !location.isNullOrBlank()) {
                if (redirectCount >= 3) return code to ""
                val origin = URL(baseUrl)
                val next = URL(URL(rawUrl), location)
                if (next.protocol != origin.protocol || next.host != origin.host || next.port != origin.port) {
                    return code to ""
                }
                // Never replay POST credentials after a redirect. Follow only with a clean GET.
                return request("GET", next.toString(), null, redirectCount + 1)
            }
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            val text = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { reader ->
                val output = StringBuilder()
                val buffer = CharArray(8192)
                while (output.length < 160_000) {
                    val count = reader.read(buffer, 0, minOf(buffer.size, 160_000 - output.length))
                    if (count <= 0) break
                    output.append(buffer, 0, count)
                }
                output.toString()
            }.orEmpty()
            return code to text
        } finally {
            connection.disconnect()
        }
    }

    private fun parseVisibleClientRows(html: String): List<RouterClient> {
        val rows = Regex("(?is)<tr\\b[^>]*>(.*?)</tr>").findAll(html)
        val result = linkedMapOf<String, RouterClient>()
        val ipPattern = Regex("(?<![0-9])(?:[0-9]{1,3}\\.){3}[0-9]{1,3}(?![0-9])")
        val macPattern = Regex("(?i)(?<![0-9a-f])(?:[0-9a-f]{2}[:-]){5}[0-9a-f]{2}(?![0-9a-f])")
        rows.forEach { row ->
            val content = row.groupValues[1]
            val ips = ipPattern.findAll(content)
                .map { it.value }
                .filter(RouterInputValidation::isValidRouterClientIpv4)
                .distinct()
                .toList()
            val macs = macPattern.findAll(content)
                .map { it.value.replace('-', ':').uppercase() }
                .filter(RouterInputValidation::isValidUnicastMac)
                .distinct().toList()
            if (ips.size == 1 && macs.size == 1) {
                val firstOctet = macs[0].substringBefore(":").toIntOrNull(16) ?: return@forEach
                if ((firstOctet and 1) != 0 || macs[0] == "00:00:00:00:00:00") return@forEach
                val plain = content.replace(Regex("(?is)<[^>]+>"), " ").replace("&nbsp;", " ")
                    .replace(Regex("\\s+"), " ").trim()
                val name = plain.takeIf { it.isNotBlank() && it != ips[0] && it != macs[0] }?.take(80)
                result[macs[0]] = RouterClient(
                    ipAddress = ips[0],
                    macAddress = macs[0],
                    hostname = name,
                    connectionType = null,
                    isOnline = true,
                    isKnown = false
                )
            }
        }
        return result.values.toList()
    }

    private fun hasDocumentChallenge(html: String): Boolean {
        val markers = Regex(
            "(?i)captcha|check[_-]?code|validate[_-]?code|verify[_-]?code|security[_-]?code|verification code"
        )
        if (markers.containsMatchIn(html)) return true
        val challengeResource = Regex(
            """(?is)<(?:img|iframe|script|input)\b[^>]*(?:src|id|name|class)\s*=\s*["'][^"']*(?:captcha|checkcode|validatecode|verifycode|securitycode)[^"']*["']"""
        )
        return challengeResource.containsMatchIn(html)
    }

    private fun parseLoginForm(html: String, exact: Boolean): LoginForm? {
        val forms = Regex("(?is)<form\\b([^>]*)>(.*?)</form>").findAll(html)
        for (match in forms) {
            val attrs = match.groupValues[1]
            val contents = match.groupValues[2]
            val inputs = Regex("(?is)<input\\b([^>]*)>").findAll(contents).map { it.groupValues[1] }.toList()
            fun attr(raw: String, name: String): String? {
                val match = Regex("(?is)\\b$name\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))").find(raw)
                return match?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() }
            }
            fun isDisabled(raw: String): Boolean =
                Regex("(?i)(?:^|\\s)disabled(?:\\s|=|$)").containsMatchIn(raw)
            fun isReadOnly(raw: String): Boolean =
                Regex("(?i)(?:^|\\s)readonly(?:\\s|=|$)").containsMatchIn(raw)
            val password = inputs.firstOrNull {
                !isDisabled(it) && !isReadOnly(it) && attr(it, "type").equals("password", true)
            } ?: continue
            val passwordName = attr(password, "name")?.takeIf { it.isNotBlank() } ?: continue
            val visibleTextInputs = inputs.filter {
                val type = attr(it, "type").orEmpty().lowercase()
                !isDisabled(it) && !isReadOnly(it) && (type == "text" || type == "email")
            }
            val username = (visibleTextInputs.firstOrNull {
                val name = attr(it, "name").orEmpty().lowercase()
                name.contains("user") || name.contains("login") || name.contains("account")
            } ?: visibleTextInputs.firstOrNull {
                val name = attr(it, "name").orEmpty().lowercase()
                !name.contains("captcha") && !name.contains("verify") && !name.contains("validate") &&
                    !name.contains("token") && !name.contains("code")
            })?.let { attr(it, "name")?.takeIf(String::isNotBlank) }
            val hasChallenge = inputs.any { input ->
                val name = attr(input, "name").orEmpty().lowercase()
                name.contains("captcha") || name.contains("validate") || name.contains("verify") || name.contains("checkcode")
            } || Regex("(?i)captcha|verify[_ -]?code|check[_ -]?code|validation code|verification code")
                .containsMatchIn(contents)
            val hidden = linkedMapOf<String, String>()
            inputs.forEach { input ->
                val type = attr(input, "type").orEmpty().lowercase()
                if (!isDisabled(input) && (type == "hidden" || type == "submit")) {
                    val name = attr(input, "name")
                    if (!name.isNullOrBlank()) hidden[name] = attr(input, "value").orEmpty()
                }
            }
            Regex("(?is)<button\\b([^>]*)>(.*?)</button>").findAll(contents).forEach { button ->
                val buttonAttrs = button.groupValues[1]
                val buttonType = attr(buttonAttrs, "type").orEmpty().lowercase()
                if (isDisabled(buttonAttrs) || buttonType == "button" || buttonType == "reset") return@forEach
                val name = attr(buttonAttrs, "name")
                if (!name.isNullOrBlank()) {
                    val value = attr(button.groupValues[1], "value") ?: button.groupValues[2].replace(Regex("<[^>]+>"), "").trim()
                    hidden[name] = value
                }
            }
            return LoginForm(
                action = attr(attrs, "action") ?: "/",
                // HTML defaults an omitted or invalid form method to GET; fail closed rather than assuming POST.
                method = (attr(attrs, "method") ?: "GET").uppercase().takeIf { it == "GET" || it == "POST" } ?: "GET",
                usernameField = username,
                passwordField = passwordName,
                hiddenFields = hidden,
                hasChallenge = hasChallenge,
                exactH168n = exact
            )
        }
        return null
    }
}

@Composable
fun ZteH168nNativeLoginCard(gateway: String, adminUrl: String) {
    val baseUrl = remember(gateway, adminUrl) { adminUrl.takeIf { it.startsWith("http://") || it.startsWith("https://") } ?: "http://$gateway/" }
    val session = remember(gateway, baseUrl) { ZteH168nNativeSession(baseUrl, gateway) }
    val scope = rememberCoroutineScope()
    var username by remember(gateway, baseUrl) { mutableStateOf("") }
    var password by remember(gateway, baseUrl) { mutableStateOf("") }
    var status by remember(gateway, baseUrl) { mutableStateOf("جارٍ فحص صفحة الراوتر لاكتشاف نموذج الدخول...") }
    var usernameRequired by remember(gateway, baseUrl) { mutableStateOf(true) }
    var busy by remember(gateway, baseUrl) { mutableStateOf(false) }
    var inspected by remember(gateway, baseUrl) { mutableStateOf(false) }

    LaunchedEffect(gateway, baseUrl) {
        busy = true
        status = runCatching { session.inspect() }.getOrElse { "تعذر قراءة صفحة الراوتر: ${it.javaClass.simpleName}" }
        usernameRequired = !status.contains("كلمة مرور فقط")
        inspected = true
        busy = false
    }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xE0182942)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("دخول أصلي إلى ZTE ZXHN H168N", color = Color.White, style = MaterialTheme.typography.titleMedium)
            Text("البوابة: $gateway", color = Color(0xFF9BAEC4))
            session.detectedVersions().takeIf { it.isNotBlank() }?.let { Text("$it • قراءة أولية من الصفحة", color = Color(0xFF9BAEC4), style = MaterialTheme.typography.labelSmall) }
            session.securityNotice()?.let { Text(it, color = Color(0xFFFFBD59), style = MaterialTheme.typography.bodySmall) }
            Text(status, color = Color(0xFFFFBD59), style = MaterialTheme.typography.bodySmall)
            if (session.isAuthenticated()) {
                Text("أجهزة ظهرت في صفحة الراوتر: ${session.detectedClients().size}", color = Color.White, style = MaterialTheme.typography.titleSmall)
                session.detectedClients().take(12).forEach { client ->
                    Text("${client.hostname ?: "جهاز"} • ${client.ipAddress} • ${client.macAddress}", color = Color(0xFF9BAEC4), style = MaterialTheme.typography.bodySmall)
                }
            }
            if (usernameRequired) {
                OutlinedTextField(
                    value = username, onValueChange = { username = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("اسم المستخدم") }, singleLine = true
                )
            }
            OutlinedTextField(
                value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("كلمة المرور") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
            Button(
                onClick = {
                    busy = true
                    scope.launch {
                        val secret = password.toCharArray()
                        status = runCatching { session.login(username, secret) }
                            .getOrElse { "فشل الاتصال أو قراءة رد الراوتر: ${it.javaClass.simpleName}" }
                        secret.fill(0.toChar())
                        password = ""
                        busy = false
                    }
                },
                enabled = inspected && status.startsWith("تم اكتشاف نموذج") && !busy && password.isNotEmpty() && (!usernameRequired || username.isNotBlank()),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator()
                else Text("تسجيل الدخول")
            }
            Text(
                if (session.isAuthenticated()) "الجلسة مقبولة مبدئيًا داخل ذاكرة التطبيق فقط؛ التحكم غير مفعل حتى اعتماد طلبات هذا الـFirmware."
                else "لا تُحفظ كلمة المرور أو الجلسة. الاتصال المحلي عبر HTTP غير مشفر؛ استخدم شبكة موثوقة.",
                color = Color(0xFF9BAEC4), style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
