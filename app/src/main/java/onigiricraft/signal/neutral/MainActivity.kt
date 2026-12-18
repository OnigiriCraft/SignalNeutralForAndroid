package onigiricraft.signal.neutral

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var loadingPanel: MaterialCardView
    private lateinit var errorLayout: LinearLayout
    private lateinit var errorReasonTextView: TextView
    private lateinit var errorCodeTextView: TextView
    private lateinit var retryButton: Button

    private var hasLoadError = false
    private var isAppContentStarted = false
    private val targetUrl = "https://onigiricraft.github.io/SignalNeutral/"

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startAppContent()
            } else {
                Toast.makeText(this, "通知が許可されていないため終了します", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val mainView = findViewById<View>(R.id.main)
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView) { v, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                insets
            }
        }

        if (hasNotificationPermission()) {
            startAppContent()
        } else {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun startAppContent() {
        if (isAppContentStarted) return
        isAppContentStarted = true

        webView = findViewById(R.id.webView)
        loadingPanel = findViewById(R.id.loadingPanel)
        errorLayout = findViewById(R.id.errorLayout)
        errorReasonTextView = findViewById(R.id.errorReasonTextView)
        errorCodeTextView = findViewById(R.id.errorCodeTextView)
        retryButton = findViewById(R.id.retryButton)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (hasLoadError) {
                    loadingPanel.visibility = View.GONE
                    return
                }
                loadingPanel.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                hasLoadError = false
                errorLayout.visibility = View.GONE
                webView.visibility = View.VISIBLE
                loadingPanel.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                loadingPanel.visibility = View.GONE
                if (!hasLoadError) {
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
                    hasLoadError = true
                    loadingPanel.visibility = View.GONE
                    webView.visibility = View.GONE

                    val description = error?.description?.toString()?.takeIf { it.isNotBlank() }
                        ?: "ページの読み込みに失敗しました"
                    val code = error?.errorCode ?: -1

                    errorReasonTextView.text = description
                    errorCodeTextView.text = "エラーコード: $code"
                    errorLayout.visibility = View.VISIBLE
                }
            }
        }

        retryButton.setOnClickListener {
            hasLoadError = false
            errorLayout.visibility = View.GONE
            webView.visibility = View.VISIBLE
            loadingPanel.visibility = View.VISIBLE
            webView.reload()
        }

        webView.loadUrl(targetUrl)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.webChromeClient = null
            webView.destroy()
        }
        super.onDestroy()
    }
}
