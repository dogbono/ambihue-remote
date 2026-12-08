package sk.ambihue.remote

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.net.Uri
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
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private lateinit var errorLayout: LinearLayout
    private lateinit var tokenPanel: LinearLayout
    private val baseUrl = "http://192.168.86.28:8099/"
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
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (!hasError) {
                        errorLayout.visibility = View.GONE
                        webView.visibility = View.VISIBLE
                        checkTokenSaved()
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
                        tokenPanel.visibility = View.GONE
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
                    webView.loadUrl(baseUrl)
                }
            }

            addView(title)
            addView(subtitle)
            addView(retryBtn)
        }

        tokenPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1C1C1E"))
            setPadding(40, 32, 40, 40)
            visibility = View.GONE

            val info = TextView(this@MainActivity).apply {
                text = "Naskenuj QR kód z TV fotoaparátom/Google Lens, skopíruj odkaz a vlož ho sem (alebo zadaj len samotný kód z adresy):"
                setTextColor(Color.WHITE)
                textSize = 14f
                setPadding(0, 0, 0, 20)
            }

            val input = EditText(this@MainActivity).apply {
                hint = "http://192.168.86.28:8099/?t=... alebo kód"
                setHintTextColor(Color.parseColor("#8E8E93"))
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#2C2C2E"))
                setPadding(28, 24, 28, 24)
                isSingleLine = true
            }

            val saveBtn = Button(this@MainActivity).apply {
                text = "Pripojiť TV"
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#0A84FF"))
                setOnClickListener {
                    val raw = input.text.toString().trim()
                    if (raw.isNotEmpty()) {
                        val extractedToken = if (raw.contains("t=")) {
                            Uri.parse(raw).getQueryParameter("t") ?: raw.substringAfter("t=").substringBefore("&")
                        } else {
                            raw
                        }
                        tokenPanel.visibility = View.GONE
                        webView.loadUrl("${baseUrl}?t=$extractedToken")
                    }
                }
            }

            val btnParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 20 }

            addView(info)
            addView(input)
            addView(saveBtn, btnParams)
        }

        val panelParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM
        )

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
        root.addView(tokenPanel, panelParams)

        setContentView(root)
        webView.loadUrl(baseUrl)
    }

    private fun checkTokenSaved() {
        webView.evaluateJavascript("localStorage.getItem('ambihue-token')") { value ->
            val hasToken = value != null && value != "null" && value != "\"\""
            tokenPanel.visibility = if (hasToken) View.GONE else View.VISIBLE
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasError) {
            hasError = false
            webView.loadUrl(baseUrl)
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
