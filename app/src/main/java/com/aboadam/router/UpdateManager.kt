package com.aboadam.router

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipFile

private data class RouterRelease(val versionName: String, val versionCode: Long, val apkUrl: String)

@Composable
fun UpdateManagerCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("جارٍ التحقق من وجود تحديثات...") }
    var latest by remember { mutableStateOf<RouterRelease?>(null) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    val currentInfo = remember {
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    val currentCode = if (Build.VERSION.SDK_INT >= 28) currentInfo.longVersionCode else @Suppress("DEPRECATION") currentInfo.versionCode.toLong()
    val currentName = currentInfo.versionName ?: "—"

    suspend fun checkLatest() {
        checking = true
        status = "جارٍ الاتصال بخادم التحديثات..."
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val connection = URL("https://api.github.com/repos/mohamedezzat19/AboAdam-Router/releases/tags/latest").openConnection() as HttpURLConnection
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("User-Agent", "AboAdam-Router-Updater")
                try {
                    if (connection.responseCode !in 200..299) error("خادم التحديثات أعاد HTTP ${connection.responseCode}")
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val assets = json.getJSONArray("assets")
                    var apk: String? = null
                    val expectedAssetName = "AboAdam-Router-v" + json.optString("name")
                        .removePrefix("AboAdam Router ").removePrefix("v") + ".apk"
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        // A release may retain APKs from older versions. Never take the first APK:
                        // select only the asset whose filename matches this release version.
                        if (asset.optString("name") == expectedAssetName && asset.optString("state") == "uploaded") {
                            apk = asset.optString("browser_download_url")
                            break
                        }
                    }
                    val body = json.optString("body")
                    val code = Regex("(?i)version\\s*code\\s*:\\s*(\\d+)").find(body)?.groupValues?.get(1)?.toLongOrNull()
                        ?: error("بيانات الإصدار المنشورة لا تحتوي رقم versionCode.")
                    val tag = json.optString("name").ifBlank { json.optString("tag_name") }
                        .removePrefix("AboAdam Router ").removePrefix("v")
                    val url = apk ?: error("ملف APK غير موجود في الإصدار المنشور.")
                    RouterRelease(tag, code, url)
                } finally { connection.disconnect() }
            }
        }
        result.onSuccess {
            latest = it
            status = if (it.versionCode > currentCode) "يتوفر تحديث جديد: ${it.versionName}" else "أنت تستخدم أحدث إصدار متاح."
        }.onFailure { status = "تعذر التحقق: " + (it.message ?: "خطأ اتصال") }
        checking = false
    }

    LaunchedEffect(Unit) { checkLatest() }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xD91A2B48)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("تحديث AboAdam Router", color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Text("الإصدار الحالي: $currentName ($currentCode)", color = Color(0xFFB7C8DC))
            Text(status, color = Color(0xFFB7C8DC))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(enabled = !checking && !downloading, onClick = { scope.launch { checkLatest() } }, modifier = Modifier.weight(1f)) {
                    if (checking) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Icon(Icons.Default.Refresh, null)
                    Spacer(Modifier.width(6.dp))
                    Text("فحص التحديث")
                }
                Button(enabled = latest != null && latest!!.versionCode > currentCode && !downloading, onClick = {
                    val release = latest ?: return@Button
                    downloading = true
                    status = "جارٍ تنزيل الإصدار ${release.versionName} داخل التطبيق..."
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching { downloadAndValidateUpdate(context, release) }
                        }
                        result.onSuccess { apkFile ->
                            status = "تم تنزيل الملف والتحقق منه. جارٍ فتح شاشة تثبيت Android..."
                            try {
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
                                if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                                    val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(settings)
                                    status = "اسمح للتطبيق بتثبيت التحديثات، ثم ارجع واضغط «تنزيل وتثبيت» مرة أخرى."
                                } else {
                                    val install = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/vnd.android.package-archive")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(install)
                                    status = "الملف محفوظ داخل التطبيق. أكّد التثبيت من شاشة Android."
                                }
                            } catch (e: Exception) {
                                status = "الملف سليم ومحفوظ داخل التطبيق، لكن تعذر فتح المثبّت: ${e.message ?: "خطأ غير معروف"}"
                            }
                        }.onFailure {
                            status = "فشل تنزيل/فحص التحديث: ${it.message ?: "ملف غير صالح"}. لم يتم فتح المثبّت."
                        }
                        downloading = false
                    }
                }, modifier = Modifier.weight(1f)) {
                    if (downloading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Icon(Icons.Default.Download, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (downloading) "جارٍ التنزيل" else "تنزيل وتثبيت")
                }
            }
        }
    }
}

private fun downloadAndValidateUpdate(context: Context, release: RouterRelease): File {
    val updatesDir = File(context.filesDir, "updates").apply { if (!exists() && !mkdirs()) error("تعذر إنشاء مجلد التحديث الداخلي.") }
    val apkFile = File(updatesDir, "AboAdam-Router-${release.versionName}.apk")
    val tempFile = File(updatesDir, "update-${release.versionCode}.part")
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 30000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "AboAdam-Router-Updater")
            setRequestProperty("Accept", "application/octet-stream")
        }
        if (connection.responseCode !in 200..299) error("فشل خادم التنزيل: HTTP ${connection.responseCode}")
        val contentType = connection.contentType.orEmpty()
        if (contentType.contains("text/html", true)) error("الخادم أرسل صفحة ويب بدل ملف APK.")
        connection.inputStream.use { input ->
            tempFile.outputStream().buffered().use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                }
                output.flush()
            }
        }
        if (!tempFile.isFile || tempFile.length() < 1_000_000L) error("حجم ملف APK غير مكتمل.")
        val header = ByteArray(4)
        tempFile.inputStream().use { if (it.read(header) != 4) error("ملف التحديث فارغ.") }
        if (header[0] != 0x50.toByte() || header[1] != 0x4b.toByte()) error("الملف المستلم ليس حزمة APK صحيحة.")
        ZipFile(tempFile).use { zip ->
            if (zip.getEntry("AndroidManifest.xml") == null || zip.getEntry("classes.dex") == null) error("مكونات APK الأساسية ناقصة.")
        }
        val archiveInfo = context.packageManager.getPackageArchiveInfo(tempFile.absolutePath, 0)
            ?: error("تعذر قراءة معلومات حزمة APK.")
        val archiveCode = if (Build.VERSION.SDK_INT >= 28) archiveInfo.longVersionCode else @Suppress("DEPRECATION") archiveInfo.versionCode.toLong()
        if (archiveInfo.packageName != context.packageName) error("الحزمة لا تخص AboAdam Router.")
        if (archiveCode != release.versionCode) error("رقم إصدار الملف لا يطابق الإصدار المعلن.")
        if (apkFile.exists() && !apkFile.delete()) error("تعذر استبدال ملف التحديث القديم.")
        if (!tempFile.renameTo(apkFile)) error("تعذر حفظ ملف التحديث داخل التطبيق.")
        updatesDir.listFiles()?.filter { it.isFile && it.name != apkFile.name }?.forEach { it.delete() }
        return apkFile
    } finally {
        connection?.disconnect()
        if (tempFile.exists()) tempFile.delete()
    }
}
