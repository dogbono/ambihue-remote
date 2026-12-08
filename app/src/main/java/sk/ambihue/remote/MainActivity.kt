package sk.ambihue.remote

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private lateinit var errorLayout: LinearLayout
    private val targetUrl = "http://192.168.86.28:8099/"
    private var hasError = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = Color.parseColor("#0E1522")
        window.navigationBarColor = Color.parseColor("#0E1522")

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0E1522"))
        }

        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#0E1522"))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.useWideViewPort = false
            settings.loadWithOverviewMode = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            settings.userAgentString = settings.userAgentString.replace("; wv", "")

            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (!hasError) {
                        errorLayout.visibility = View.GONE
                        webView.visibility = View.VISIBLE
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        hasError = true
                        webView.visibility = View.GONE
                        errorLayout.visibility = View.VISIBLE
                    }
                }
            }
        }

        errorLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            visibility = View.GONE

            val title = TextView(this@MainActivity).apply {
                text = "TV nie je dostupná"
                setTextColor(Color.WHITE)
                textSize = 22f
                gravity = Gravity.CENTER
            }

            val subtitle = TextView(this@MainActivity).apply {
                text = "Skontroluj, či je televízor zapnutý a pripojený k Wi-Fi (192.168.86.28:8099)."
                setTextColor(Color.parseColor("#98989D"))
                textSize = 15f
                gravity = Gravity.CENTER
                setPadding(0, 24, 0, 48)
            }

            val retryBtn = Button(this@MainActivity).apply {
                text = "Skúsiť znova"
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#0A84FF"))
                setPadding(48, 24, 48, 24)
                setOnClickListener {
                    hasError = false
                    errorLayout.visibility = View.GONE
                    webView.visibility = View.VISIBLE
                    webView.loadUrl(targetUrl)
                }
            }

            addView(title)
            addView(subtitle)
            addView(retryBtn)
        }

        root.addView(
            webView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        root.addView(
            errorLayout,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(root)
        webView.loadUrl(targetUrl)
    }

    override fun onResume() {
        super.onResume()
        if (hasError) {
            hasError = false
            webView.loadUrl(targetUrl)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
