package com.ezsearch.browser.engine

import android.webkit.WebChromeClient
import android.webkit.WebView

class BrowserWebChromeClient(
    private val onStateChanged: (WebViewState) -> Unit
) : WebChromeClient() {

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        onStateChanged(WebViewState(
            url = view?.url ?: "",
            title = view?.title ?: "",
            isLoading = newProgress < 100,
            progress = newProgress,
            canGoBack = view?.canGoBack() ?: false,
            canGoForward = view?.canGoForward() ?: false
        ))
    }

    override fun onReceivedTitle(view: WebView?, title: String?) {
        super.onReceivedTitle(view, title)
        onStateChanged(WebViewState(
            url = view?.url ?: "",
            title = title ?: "",
            isLoading = false,
            progress = 100,
            canGoBack = view?.canGoBack() ?: false,
            canGoForward = view?.canGoForward() ?: false
        ))
    }
}
