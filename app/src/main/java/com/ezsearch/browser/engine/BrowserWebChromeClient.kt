package com.ezsearch.browser.engine

import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest

class BrowserWebChromeClient(
    private val onStateChanged: (WebViewState) -> Unit,
    private val onPopupRequested: ((String) -> Unit)? = null,
    private val onPermissionRequested: ((PermissionRequest) -> Unit)? = null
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

    // Popup / new window handling
    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: android.os.Message?
    ): Boolean {
        val url = view?.url ?: ""
        onPopupRequested?.invoke(url)
        // Block the popup by returning true without creating a new WebView
        return true
    }

    // Permission request handling (camera, microphone, etc.)
    override fun onPermissionRequest(request: PermissionRequest?) {
        request?.let {
            onPermissionRequested?.invoke(it)
        }
    }

    // Geolocation permission
    override fun onGeolocationPermissionsShowPrompt(
        origin: String?,
        callback: GeolocationPermissions.Callback?
    ) {
        // Default: deny geolocation
        callback?.invoke(origin ?: "", false, false)
    }
}
