package com.sitoappy

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.sitoappy.databinding.ActivityWebAppBinding
import com.sitoappy.manager.WebAppManager
import com.sitoappy.web.SitoWebChromeClient
import com.sitoappy.web.SitoWebViewClient

class WebAppActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_APP_ID = "app_id"
        const val EXTRA_URL = "url"
        const val EXTRA_NAME = "name"
    }

    private lateinit var binding: ActivityWebAppBinding
    private var appId: String? = null
    private var initialUrl: String = ""

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityWebAppBinding.inflate(layoutInflater)
        setContentView(binding.root)

        appId = intent.getStringExtra(EXTRA_APP_ID)
        initialUrl = intent.getStringExtra(EXTRA_URL) ?: "about:blank"
        val appName = intent.getStringExtra(EXTRA_NAME) ?: ""

        hideSystemBars()
        setupWebView()
        setupOverlay(appName)

        binding.webView.loadUrl(initialUrl)
    }

    private fun hideSystemBars() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        with(binding.webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportMultipleWindows(false)
            allowFileAccess = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mediaPlaybackRequiresUserGesture = false
        }

        binding.webView.webViewClient = SitoWebViewClient(
            onPageStarted = {
                binding.progressBar.visibility = View.VISIBLE
            },
            onPageFinished = {
                binding.progressBar.visibility = View.GONE
            }
        )

        binding.webView.webChromeClient = SitoWebChromeClient(
            onProgressChanged = { progress ->
                binding.progressBar.progress = progress
            }
        )

        // Long-press shows the mini controls overlay
        binding.webView.setOnLongClickListener {
            toggleOverlay()
            true
        }
    }

    private fun setupOverlay(appName: String) {
        binding.tvAppName.text = appName

        binding.btnOverlayBack.setOnClickListener {
            if (binding.webView.canGoBack()) binding.webView.goBack()
            else finish()
        }

        binding.btnOverlayForward.setOnClickListener {
            if (binding.webView.canGoForward()) binding.webView.goForward()
        }

        binding.btnOverlayRefresh.setOnClickListener {
            binding.webView.reload()
            hideOverlay()
        }

        binding.btnOverlayShare.setOnClickListener {
            val url = binding.webView.url ?: return@setOnClickListener
            startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, url)
                    },
                    getString(R.string.share_url)
                )
            )
            hideOverlay()
        }

        binding.btnOverlayClose.setOnClickListener { finish() }

        binding.overlayRoot.setOnClickListener { hideOverlay() }
    }

    private fun toggleOverlay() {
        if (binding.overlayRoot.visibility == View.VISIBLE) {
            hideOverlay()
        } else {
            showOverlay()
        }
    }

    private fun showOverlay() {
        binding.overlayRoot.visibility = View.VISIBLE
        binding.overlayRoot.animate().alpha(1f).setDuration(200).start()
        updateNavButtons()
    }

    private fun hideOverlay() {
        binding.overlayRoot.animate().alpha(0f).setDuration(200).withEndAction {
            binding.overlayRoot.visibility = View.GONE
        }.start()
    }

    private fun updateNavButtons() {
        binding.btnOverlayBack.alpha = if (binding.webView.canGoBack()) 1f else 0.4f
        binding.btnOverlayForward.alpha = if (binding.webView.canGoForward()) 1f else 0.4f
    }

    override fun onBackPressed() {
        when {
            binding.overlayRoot.visibility == View.VISIBLE -> hideOverlay()
            binding.webView.canGoBack() -> binding.webView.goBack()
            else -> super.onBackPressed()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val url = intent.getStringExtra(EXTRA_URL) ?: return
        initialUrl = url
        binding.tvAppName.text = intent.getStringExtra(EXTRA_NAME) ?: ""
        binding.webView.loadUrl(url)
    }

    override fun onPause() {
        super.onPause()
        binding.webView.onPause()
    }

    override fun onResume() {
        super.onResume()
        binding.webView.onResume()
        hideSystemBars()
    }

    override fun onDestroy() {
        binding.webView.destroy()
        super.onDestroy()
    }
}
