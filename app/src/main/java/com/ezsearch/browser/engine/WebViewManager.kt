package com.ezsearch.browser.engine

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import com.ezsearch.browser.engine.adblock.AdBlocker
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@androidx.compose.runtime.Stable
data class WebViewState(
    val url: String = "",
    val title: String = "",
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false
)

@Singleton
class WebViewManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val adBlocker: AdBlocker
) {
    private var preloadedWebView: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    fun createWebView(
        onStateChanged: (WebViewState) -> Unit = {},
        isIncognito: Boolean = false,
        isDarkMode: Boolean = false,
        onDownloadRequested: ((String, String, String, String, Long) -> Unit)? = null,
        onLoginDetected: ((String, String, String) -> Unit)? = null,
        saveDataManager: SaveDataManager? = null,
        advancedProtectionManager: AdvancedProtectionManager? = null,
        onPopupBlocked: ((String) -> Unit)? = null,
        onClipboardRead: ((String) -> Unit)? = null,
        cloudDriveHelper: CloudDriveHelper? = null,
        onPageLoadedCallback: ((WebView, String) -> Unit)? = null,
        onPopupRequested: ((String) -> Unit)? = null,
        onPermissionRequested: ((android.webkit.PermissionRequest) -> Unit)? = null,
        onResourceIntercepted: ((String, String) -> Unit)? = null
    ): WebView {
        return WebView(context.applicationContext).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                cacheMode = WebSettings.LOAD_DEFAULT
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                loadWithOverviewMode = true
                useWideViewPort = true
                userAgentString = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                setGeolocationEnabled(true)

                if (isDarkMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    forceDark = WebSettings.FORCE_DARK_ON
                }
            }

            if (isIncognito) {
                CookieManager.getInstance().setAcceptCookie(false)
            }

            webViewClient = BrowserWebViewClient(
                onStateChanged, adBlocker, isDarkMode, onLoginDetected,
                saveDataManager = saveDataManager,
                advancedProtectionManager = advancedProtectionManager,
                onPopupBlocked = onPopupBlocked,
                onClipboardRead = onClipboardRead,
                cloudDriveHelper = cloudDriveHelper,
                onPageLoadedCallback = onPageLoadedCallback,
                onResourceIntercepted = onResourceIntercepted
            )
            webChromeClient = BrowserWebChromeClient(
                onStateChanged,
                onPopupRequested = onPopupRequested,
                onPermissionRequested = onPermissionRequested
            )

            setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
                onDownloadRequested?.invoke(url, userAgent, contentDisposition ?: "", mimeType ?: "", contentLength)
            }
        }
    }

    fun preloadWebView(
        onStateChanged: (WebViewState) -> Unit = {},
        onDownloadRequested: ((String, String, String, String, Long) -> Unit)? = null,
        onLoginDetected: ((String, String, String) -> Unit)? = null
    ) {
        if (preloadedWebView == null) {
            preloadedWebView = createWebView(onStateChanged,
                onDownloadRequested = onDownloadRequested,
                onLoginDetected = onLoginDetected)
            preloadedWebView?.loadUrl("about:blank")
        }
    }

    fun getPreloadedWebView(
        onStateChanged: (WebViewState) -> Unit = {},
        onDownloadRequested: ((String, String, String, String, Long) -> Unit)? = null,
        onLoginDetected: ((String, String, String) -> Unit)? = null,
        isDarkMode: Boolean = false,
        saveDataManager: SaveDataManager? = null,
        advancedProtectionManager: AdvancedProtectionManager? = null,
        onPopupBlocked: ((String) -> Unit)? = null,
        onClipboardRead: ((String) -> Unit)? = null,
        cloudDriveHelper: CloudDriveHelper? = null,
        onPageLoadedCallback: ((WebView, String) -> Unit)? = null,
        onPopupRequested: ((String) -> Unit)? = null,
        onPermissionRequested: ((android.webkit.PermissionRequest) -> Unit)? = null,
        onResourceIntercepted: ((String, String) -> Unit)? = null
    ): WebView? {
        val wv = preloadedWebView
        preloadedWebView = null
        wv?.let {
            it.webViewClient = BrowserWebViewClient(
                onStateChanged, adBlocker, isDarkMode, onLoginDetected,
                saveDataManager = saveDataManager,
                advancedProtectionManager = advancedProtectionManager,
                onPopupBlocked = onPopupBlocked,
                onClipboardRead = onClipboardRead,
                cloudDriveHelper = cloudDriveHelper,
                onPageLoadedCallback = onPageLoadedCallback,
                onResourceIntercepted = onResourceIntercepted
            )
            it.webChromeClient = BrowserWebChromeClient(
                onStateChanged,
                onPopupRequested = onPopupRequested,
                onPermissionRequested = onPermissionRequested
            )
            it.setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
                onDownloadRequested?.invoke(url, userAgent, contentDisposition ?: "", mimeType ?: "", contentLength)
            }
        }
        return wv
    }

    fun hasPreloadedWebView(): Boolean = preloadedWebView != null

    fun clearAllCookies() {
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies(null)
        cookieManager.flush()
    }

    fun recycleWebView(webView: WebView?) {
        webView?.apply {
            stopLoading()
            loadUrl("about:blank")
            clearHistory()
            clearCache(true)
            onPause()
        }
    }

    fun releaseWebView(webView: WebView?) {
        webView?.apply {
            stopLoading()
            loadUrl("about:blank")
            clearHistory()
            clearCache(true)
            destroy()
        }
    }

    data class CacheInfo(
        val domain: String,
        val origin: String,
        val storageSize: Long
    )

    fun getStorageOrigins(callback: (List<CacheInfo>) -> Unit) {
        try {
            WebStorage.getInstance().getOrigins { rawMap ->
                @Suppress("UNCHECKED_CAST")
                val map = (rawMap as? Map<String, android.webkit.WebStorage.Origin>) ?: emptyMap()
                val info = map.map { (originUrl, originData) ->
                    CacheInfo(
                        domain = try { java.net.URI(originUrl).host ?: originUrl } catch (_: Exception) { originUrl },
                        origin = originUrl,
                        storageSize = originData.quota
                    )
                }
                callback(info)
            }
        } catch (e: Exception) {
            callback(emptyList())
        }
    }

    fun clearStorageForOrigin(origin: String) {
        try {
            WebStorage.getInstance().deleteOrigin(origin)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun clearAllStorage() {
        try {
            WebStorage.getInstance().deleteAllData()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getTotalCacheSize(): Long {
        val cacheDir = context.cacheDir
        var totalSize = 0L
        try {
            cacheDir?.let { dir ->
                if (dir.exists()) {
                    dir.walkTopDown().forEach { file ->
                        if (file.isFile) totalSize += file.length()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return totalSize
    }

    fun clearWebViewCache() {
        try {
            val cacheDir = context.cacheDir
            cacheDir?.let { dir ->
                if (dir.exists()) {
                    dir.listFiles()?.forEach { file ->
                        if (file.isDirectory) file.deleteRecursively()
                        else file.delete()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
