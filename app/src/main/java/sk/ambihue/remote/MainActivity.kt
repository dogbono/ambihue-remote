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
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private lateinit var errorLayout: LinearLayout
    private lateinit var scanPanel: LinearLayout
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
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (!hasError) {
                        errorLayout.visibility = View.GONE
                        webView.visibility = View.VISIBLE
                        checkTokenStatus()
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
                        scanPanel.visibility = View.GONE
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

        scanPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1C1C1E"))
            setPadding(48, 36, 48, 48)
            visibility = View.GONE

            val scanBtn = Button(this@MainActivity).apply {
                text = "Skenovať QR kód z TV"
                setTextColor(Color.WHITE)
                textSize = 17f
                setBackgroundColor(Color.parseColor("#0A84FF"))
                setPadding(32, 32, 32, 32)
                setOnClickListener { startQrScanner() }
            }

            addView(
                scanBtn,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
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
            scanPanel,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        )

        setContentView(root)
        webView.loadUrl(baseUrl)
    }

    private fun startQrScanner() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        val scanner = GmsBarcodeScanning.getClient(this, options)

        scanner.startScan()
            .addOnSuccessListener { barcode ->
                val raw = barcode.rawValue?.trim().orEmpty()
                if (raw.isNotEmpty()) {
                    val token = if (raw.contains("t=")) {
                        Uri.parse(raw).getQueryParameter("t")
                            ?: raw.substringAfter("t=").substringBefore("&")
                    } else {
                        raw
                    }
                    scanPanel.visibility = View.GONE
                    webView.loadUrl("${baseUrl}?t=$token")
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    this,
                    "Chyba skenera: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun checkTokenStatus() {
        webView.evaluateJavascript("document.body.innerText") { text ->
            val needsQr = text != null && text.contains("scan the QR code", ignoreCase = true)
            scanPanel.visibility = if (needsQr) View.VISIBLE else View.GONE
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
