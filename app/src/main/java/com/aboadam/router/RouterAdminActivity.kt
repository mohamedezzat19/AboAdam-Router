package com.aboadam.router

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.net.http.SslError
import android.widget.LinearLayout
import android.widget.TextView
import java.net.InetAddress

/** Displays the router's own local administration page without collecting credentials. */
class RouterAdminActivity : Activity() {
    companion object {
        const val EXTRA_URL = "router_admin_url"
        const val EXTRA_GATEWAY = "router_gateway"
    }

    private var routerWebView: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val gateway = intent.getStringExtra(EXTRA_GATEWAY).orEmpty()
        val startUrl = intent.getStringExtra(EXTRA_URL).orEmpty()
        if (!isAllowedRouterUrl(startUrl, gateway)) {
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(7, 21, 46))
        }
        val heading = TextView(this).apply {
            text = "إدارة الراوتر • سجّل الدخول في الصفحة الأصلية"
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(18, 18, 18, 18)
        }
        val warning = TextView(this).apply {
            text = "لا تشارك كلمة المرور. اتصال HTTP المحلي قد لا يكون مشفرًا؛ استخدم شبكة موثوقة فقط."
            setTextColor(Color.rgb(255, 190, 90))
            textSize = 12f
            setPadding(18, 0, 18, 12)
        }
        val web = WebView(this)
        routerWebView = web
        web.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        )
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            safeBrowsingEnabled = true
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return !isAllowedRouterUrl(request.url.toString(), gateway)
            }

            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                return !isAllowedRouterUrl(url, gateway)
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                handler.cancel()
            }
        }
        root.addView(heading)
        root.addView(warning)
        root.addView(web)
        setContentView(root)
        web.loadUrl(startUrl)
    }

    private fun isAllowedRouterUrl(rawUrl: String, gateway: String): Boolean {
        return try {
            val uri = Uri.parse(rawUrl)
            val host = uri.host ?: return false
            if (uri.scheme != "http" && uri.scheme != "https") return false
            if (uri.userInfo != null || host != gateway) return false
            val address = InetAddress.getByName(host)
            address.isSiteLocalAddress || address.isLoopbackAddress
        } catch (_: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        val web = routerWebView
        if (web?.canGoBack() == true) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        routerWebView?.apply {
            stopLoading()
            loadUrl("about:blank")
            removeAllViews()
            destroy()
        }
        routerWebView = null
        super.onDestroy()
    }
}
