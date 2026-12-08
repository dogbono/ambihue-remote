package sk.ambihue.remote

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private lateinit var errorLayout: LinearLayout
    private lateinit var debugPanel: LinearLayout
    private lateinit var debugText: TextView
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
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (!hasError) {
                        errorLayout.visibility = View.GONE
                        webView.visibility = View.VISIBLE
                        checkPageContent()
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
                        debugPanel.visibility = View.GONE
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

        debugPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1C1C1E"))
            setPadding(32, 24, 32, 32)
            visibility = View.GONE

            val label = TextView(this@MainActivity).apply {
                text = "Diagnostika stránky (skopíruj a pošli, ak sa ovládanie nenačítalo):"
                setTextColor(Color.parseColor("#FF9F0A"))
                textSize = 13f
                setPadding(0, 0, 0, 12)
            }

            val scroll = ScrollView(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    360
                )
            }

            debugText = TextView(this@MainActivity).apply {
                setTextColor(Color.parseColor("#E5E5EA"))
                textSize = 11f
            }
            scroll.addView(debugText)

            val copyBtn = Button(this@MainActivity).apply {
                text = "Kopírovať kód stránky"
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#0A84FF"))
                setOnClickListener {
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("HTML", debugText.text))
                    Toast.makeText(this@MainActivity, "Skopírované", Toast.LENGTH_SHORT).show()
                }
            }

            addView(label)
            addView(scroll)
            addView(copyBtn)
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
        root.addView(
            debugPanel,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        )

        setContentView(root)
        webView.loadUrl(targetUrl)
    }

    private fun checkPageContent() {
        webView.evaluateJavascript("document.documentElement.outerHTML") { rawHtml ->
            if (rawHtml != null && rawHtml.contains("scan the QR code", ignoreCase = true)) {
                val unescaped = rawHtml
                    .removeSurrounding("\"")
                    .replace("\\u003C", "<")
                    .replace("\\n", "\n")
                    .replace("\\\"", "\"")
                debugText.text = unescaped
                debugPanel.visibility = View.VISIBLE
            } else {
                debugPanel.visibility = View.GONE
            }
        }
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
