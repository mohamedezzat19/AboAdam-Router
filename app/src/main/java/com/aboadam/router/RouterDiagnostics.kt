package com.aboadam.router

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RouterDiagnostics {
    private const val PREFS = "aboadam_router_diagnostics"
    private const val KEY = "events"

    fun record(context: Context, message: String, error: Throwable? = null) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val line = buildString {
            append(time).append(" | ").append(message)
            if (error != null) append(" | ").append(error.javaClass.simpleName).append(": ").append(error.message ?: "بدون تفاصيل")
        }
        val old = prefs.getString(KEY, "").orEmpty().lines().filter { it.isNotBlank() }
        prefs.edit().putString(KEY, (old + line).takeLast(60).joinToString("\n")).apply()
    }

    fun buildReport(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val events = prefs.getString(KEY, "").orEmpty().ifBlank { "لا توجد أخطاء مسجلة حتى الآن." }
        val version = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "${info.versionName} (${if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()})"
        }.getOrDefault("غير معروف")
        return buildString {
            appendLine("AboAdam Router — Diagnostic Report")
            appendLine("time: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date()))
            appendLine("app: AboAdam Router")
            appendLine("version: " + version)
            appendLine("device: " + Build.MANUFACTURER + " " + Build.MODEL)
            appendLine("android: " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")")
            appendLine("events:")
            append(events)
            appendLine()
            appendLine("Privacy: لا يتضمن التقرير كلمات المرور أو بيانات تسجيل الدخول.")
        }
    }

    fun copyReport(context: Context) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("AboAdam Router Diagnostic", buildReport(context)))
        Toast.makeText(context, "تم نسخ تقرير التشخيص", Toast.LENGTH_SHORT).show()
    }
}
