package com.ezsearch.browser.ui.tabs

import android.webkit.WebView
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.ezsearch.browser.engine.*
import com.ezsearch.browser.engine.WebViewManager
import com.ezsearch.browser.engine.WebViewState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TabManager @Inject constructor(
    private val webViewManager: WebViewManager
) {
    private val _tabs = mutableStateListOf<TabState>()
    val tabs: List<TabState> get() = _tabs

    private val _currentTabIndex = mutableStateOf(0)
    val currentTabIndex: Int get() = _currentTabIndex.value

    val currentTab: TabState?
        get() = if (_tabs.isEmpty()) null else _tabs.getOrNull(_currentTabIndex.value)

    var onTabStateChanged: ((WebViewState) -> Unit)? = null
    var onDownloadRequested: ((String, String, String, String, Long) -> Unit)? = null
    var onLoginDetected: ((String, String, String) -> Unit)? = null

    // New engine feature callbacks
    var saveDataManager: SaveDataManager? = null
    var advancedProtectionManager: AdvancedProtectionManager? = null
    var onPopupBlocked: ((String) -> Unit)? = null
    var onClipboardRead: ((String) -> Unit)? = null
    var cloudDriveHelper: CloudDriveHelper? = null
    var onPageLoadedCallback: ((WebView, String) -> Unit)? = null
    var onPopupRequested: ((String) -> Unit)? = null
    var onPermissionRequested: ((android.webkit.PermissionRequest) -> Unit)? = null
    var onResourceIntercepted: ((String, String) -> Unit)? = null

    private val _isIncognitoMode = mutableStateOf(false)
    val isIncognitoMode get() = _isIncognitoMode.value

    fun toggleIncognitoMode() {
        _isIncognitoMode.value = !_isIncognitoMode.value
    }

    fun createNewIncognitoTab(onStateChanged: (WebViewState) -> Unit = {}): TabState {
        val wv = webViewManager.createWebView(
            onStateChanged = { state -> onStateChanged(state) },
            isIncognito = true,
            onDownloadRequested = { url, userAgent, contentDisposition, mimeType, contentLength ->
                onDownloadRequested?.invoke(url, userAgent, contentDisposition, mimeType, contentLength)
            },
            onLoginDetected = { domain, user, pass ->
                onLoginDetected?.invoke(domain, user, pass)
            },
            saveDataManager = saveDataManager,
            advancedProtectionManager = advancedProtectionManager,
            onPopupBlocked = onPopupBlocked,
            onClipboardRead = onClipboardRead,
            cloudDriveHelper = cloudDriveHelper,
            onPageLoadedCallback = onPageLoadedCallback,
            onPopupRequested = onPopupRequested,
            onPermissionRequested = onPermissionRequested,
            onResourceIntercepted = onResourceIntercepted
        )
        val tab = TabState(
            title = "Incognito Tab",
            url = "",
            webView = wv,
            isActive = true
        )
        _tabs.add(tab)
        _currentTabIndex.value = _tabs.size - 1
        optimizeMemory()
        return tab
    }

    fun createNewTab(onStateChanged: (WebViewState) -> Unit = {}, isDarkMode: Boolean = false): TabState {
        val wv = if (webViewManager.hasPreloadedWebView()) {
            webViewManager.getPreloadedWebView(
                onStateChanged = { state -> onTabStateChanged?.invoke(state) },
                onDownloadRequested = { url, userAgent, cd, mime, len ->
                    onDownloadRequested?.invoke(url, userAgent, cd, mime, len)
                },
                onLoginDetected = { domain, user, pass ->
                    onLoginDetected?.invoke(domain, user, pass)
                },
                isDarkMode = isDarkMode,
                saveDataManager = saveDataManager,
                advancedProtectionManager = advancedProtectionManager,
                onPopupBlocked = onPopupBlocked,
                onClipboardRead = onClipboardRead,
                cloudDriveHelper = cloudDriveHelper,
                onPageLoadedCallback = onPageLoadedCallback,
                onPopupRequested = onPopupRequested,
                onPermissionRequested = onPermissionRequested,
                onResourceIntercepted = onResourceIntercepted
            )!!
        } else {
            webViewManager.createWebView(
                onStateChanged = { state ->
                    onTabStateChanged?.invoke(state)
                },
                isDarkMode = isDarkMode,
                onDownloadRequested = { url, userAgent, cd, mime, len ->
                    onDownloadRequested?.invoke(url, userAgent, cd, mime, len)
                },
                onLoginDetected = { domain, user, pass ->
                    onLoginDetected?.invoke(domain, user, pass)
                },
                saveDataManager = saveDataManager,
                advancedProtectionManager = advancedProtectionManager,
                onPopupBlocked = onPopupBlocked,
                onClipboardRead = onClipboardRead,
                cloudDriveHelper = cloudDriveHelper,
                onPageLoadedCallback = onPageLoadedCallback,
                onPopupRequested = onPopupRequested,
                onPermissionRequested = onPermissionRequested,
                onResourceIntercepted = onResourceIntercepted
            )
        }
        val tab = TabState(
            title = "New Tab",
            url = "",
            webView = wv,
            isActive = true
        )
        _tabs.add(tab)
        _currentTabIndex.value = _tabs.size - 1
        optimizeMemory()
        return tab
    }

    fun switchTab(index: Int) {
        if (index in _tabs.indices) {
            _tabs.forEach { it.isActive = false }
            _currentTabIndex.value = index
            _tabs[index].isActive = true
        }
    }

    fun closeTab(index: Int): Boolean {
        if (index !in _tabs.indices) return false
        val tab = _tabs[index]
        tab.webView?.destroy()
        _tabs.removeAt(index)

        if (_tabs.isEmpty()) {
            _currentTabIndex.value = 0
            return true
        }

        if (_currentTabIndex.value >= _tabs.size) {
            _currentTabIndex.value = _tabs.size - 1
        }
        _tabs[_currentTabIndex.value].isActive = true
        return false
    }

    fun closeAllTabs() {
        _tabs.forEach { it.webView?.destroy() }
        _tabs.clear()
        _currentTabIndex.value = 0
    }

    fun updateTabInfo(id: String, title: String, url: String) {
        val tab = _tabs.find { it.id == id } ?: return
        val index = _tabs.indexOf(tab)
        _tabs[index] = tab.copy(title = title.ifBlank { "New Tab" }, url = url)
    }

    val currentWebView: WebView?
        get() = currentTab?.webView

    val tabCount: Int get() = _tabs.size

    companion object {
        private const val MAX_ACTIVE_TABS = 10
    }

    fun updateDarkModeOnAllTabs(dark: Boolean) {
        _tabs.forEach { tab ->
            tab.webView?.let { wv ->
                val client = wv.webViewClient
                if (client is com.ezsearch.browser.engine.BrowserWebViewClient) {
                    client.updateDarkMode(dark)
                }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    wv.settings.forceDark = if (dark) android.webkit.WebSettings.FORCE_DARK_ON else android.webkit.WebSettings.FORCE_DARK_OFF
                }
                if (dark) {
                    wv.evaluateJavascript(com.ezsearch.browser.engine.BrowserWebViewClient.DARK_MODE_CSS, null)
                }
            }
        }
    }

    fun optimizeMemory() {
        if (_tabs.size > MAX_ACTIVE_TABS) {
            val activeTabId = _tabs.getOrNull(_currentTabIndex.value)?.id
            _tabs.forEach { tab ->
                if (tab.id != activeTabId && _tabs.indexOf(tab) > MAX_ACTIVE_TABS - 3) {
                    webViewManager.recycleWebView(tab.webView)
                }
            }
        }
    }
}
