package com.example

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.native.NativeEngineBridge

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val engineInfo = NativeEngineBridge.statusLabel(applicationInfo.nativeLibraryDir)
        webView = findViewById(R.id.dashWebView)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val safe = engineInfo.replace("'", "")
                view?.evaluateJavascript("window.setNativeEngineStatus && window.setNativeEngineStatus('$safe');", null)
            }
        }
        webView.addJavascriptInterface(DashBridge(), "AndroidBridge")
        webView.loadUrl("file:///android_asset/web/index.html")
    }

    inner class DashBridge {
        @JavascriptInterface fun onEvent(channel: String, detail: String) {
            runOnUiThread { Toast.makeText(this@MainActivity, "$channel: $detail", Toast.LENGTH_SHORT).show() }
        }
    }
}
