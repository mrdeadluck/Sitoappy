package com.sitoappy.web

import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream

class SitoWebViewClient(
    private val onPageStarted: (String) -> Unit = {},
    private val onPageFinished: (String) -> Unit = {},
    private val onLoadError: (String) -> Unit = {}
) : WebViewClient() {

    private val emptyResponse = WebResourceResponse(
        "text/plain", "utf-8",
        ByteArrayInputStream(ByteArray(0))
    )

    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
        val host = request?.url?.host
        return if (AdBlocker.isBlocked(host)) emptyResponse
        else super.shouldInterceptRequest(view, request)
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        url?.let { onPageStarted(it) }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        url?.let { onPageFinished(it) }
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val url = request?.url?.toString() ?: return false
        // Open http/https inside the WebView
        return if (url.startsWith("http://") || url.startsWith("https://")) {
            view?.loadUrl(url)
            true
        } else {
            false
        }
    }
}
