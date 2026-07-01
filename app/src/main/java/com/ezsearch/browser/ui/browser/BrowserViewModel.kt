package com.ezsearch.browser.ui.browser

import android.content.BroadcastReceiver
import android.content.Context
import android.app.DownloadManager
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Environment
import android.webkit.MimeTypeMap
import android.webkit.WebView
import android.webkit.PermissionRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezsearch.browser.data.local.entity.DownloadEntity
import com.ezsearch.browser.data.local.entity.KeywordCloudEntity
import com.ezsearch.browser.data.local.entity.PasswordEntity
import com.ezsearch.browser.data.local.entity.ProxyConfigEntity
import com.ezsearch.browser.data.repository.BookmarkRepository
import com.ezsearch.browser.data.repository.DownloadRepository
import com.ezsearch.browser.data.repository.HistoryRepository
import com.ezsearch.browser.data.repository.KeywordCloudRepository
import com.ezsearch.browser.data.repository.PasswordRepository
import com.ezsearch.browser.data.repository.ProxyConfigRepository
import com.ezsearch.browser.data.repository.QuickLinkManager
import com.ezsearch.browser.data.repository.SearchRepository
import com.ezsearch.browser.engine.*
import com.ezsearch.browser.engine.adblock.AdBlocker
import com.ezsearch.browser.engine.download.DownloadProgress
import com.ezsearch.browser.engine.download.MultiThreadDownloader
import com.ezsearch.browser.engine.proxy.ProxyManager
import com.ezsearch.browser.ui.locale.LocaleManager
import com.ezsearch.browser.ui.tabs.TabManager
import com.ezsearch.browser.ui.theme.ThemeManager
import com.ezsearch.browser.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.text.SimpleDateFormat
import java.util.*

@OptIn(FlowPreview::class)
@HiltViewModel
class BrowserViewModel @Inject constructor(
    private val webViewManager: WebViewManager,
    private val searchManager: SearchManager,
    private val searchRepository: SearchRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val historyRepository: HistoryRepository,
    private val downloadRepository: DownloadRepository,
    private val passwordRepository: PasswordRepository,
    val adBlocker: AdBlocker,
    val tabManager: TabManager,
    val themeManager: ThemeManager,
    val localeManager: LocaleManager,
    val quickLinkManager: QuickLinkManager,
    // New managers
    val saveDataManager: SaveDataManager,
    val advancedProtectionManager: AdvancedProtectionManager,
    val userAgentManager: UserAgentManager,
    val proxyManager: ProxyManager,
    val passwordEncryptionManager: PasswordEncryptionManager,
    val findInPageManager: FindInPageManager,
    val multiThreadDownloader: MultiThreadDownloader,
    val cloudDriveHelper: CloudDriveHelper,
    val proxyConfigRepository: ProxyConfigRepository,
    val keywordCloudRepository: KeywordCloudRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _webViewState = MutableStateFlow(WebViewState())
    val webViewState: StateFlow<WebViewState> = _webViewState.asStateFlow()

    private val _addressBarText = MutableStateFlow("")
    val addressBarText: StateFlow<String> = _addressBarText.asStateFlow()

    private val _suggestions = MutableStateFlow<List<String>>(emptyList())
    val suggestions: StateFlow<List<String>> = _suggestions.asStateFlow()

    private val _showSuggestions = MutableStateFlow(false)
    val showSuggestions: StateFlow<Boolean> = _showSuggestions.asStateFlow()

    private val _showNewTabPage = MutableStateFlow(true)
    val showNewTabPage: StateFlow<Boolean> = _showNewTabPage.asStateFlow()

    private val _showTabSwitcher = MutableStateFlow(false)
    val showTabSwitcher: StateFlow<Boolean> = _showTabSwitcher.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _engines = MutableStateFlow<List<com.ezsearch.browser.data.model.SearchEngine>>(emptyList())
    val engines: StateFlow<List<com.ezsearch.browser.data.model.SearchEngine>> = _engines.asStateFlow()

    private val _isBookmarked = MutableStateFlow(false)
    val isBookmarked: StateFlow<Boolean> = _isBookmarked.asStateFlow()

    private val _isIncognitoMode = MutableStateFlow(false)
    val isIncognitoMode: StateFlow<Boolean> = _isIncognitoMode.asStateFlow()

    val currentLanguage: String
        get() = localeManager.currentLanguage

    private val _homePageStyle = MutableStateFlow(NewTabPageStyle.MODERN)
    val homePageStyle: StateFlow<NewTabPageStyle> = _homePageStyle.asStateFlow()

    fun onHomeStyleChanged(style: NewTabPageStyle) {
        _homePageStyle.value = style
    }

    var isWebViewDarkMode: Boolean = false

    fun updateWebViewDarkMode(dark: Boolean) {
        isWebViewDarkMode = dark
        tabManager.updateDarkModeOnAllTabs(dark)
    }

    val customQuickLinks: List<QuickLink>
        get() = quickLinkManager.getAllLinks().map {
            QuickLink(it.title, it.url)
        }

    fun refreshQuickLinks(): List<QuickLink> = customQuickLinks

    private val _focusAddressBar = MutableStateFlow(0L)
    val focusAddressBarEvent: StateFlow<Long> = _focusAddressBar.asStateFlow()

    fun focusAddressBar() {
        _focusAddressBar.value = System.currentTimeMillis()
    }

    val recentHistory: StateFlow<List<com.ezsearch.browser.data.local.entity.HistoryEntity>> =
        historyRepository.getRecentHistory()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ===== Download state =====
    data class PendingDownload(
        val url: String,
        val fileName: String,
        val mimeType: String,
        val fileSize: Long
    )

    private val _pendingDownload = MutableStateFlow<PendingDownload?>(null)
    val pendingDownload: StateFlow<PendingDownload?> = _pendingDownload.asStateFlow()

    val downloads: StateFlow<List<DownloadEntity>> =
        downloadRepository.getAllDownloads()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val multiThreadDownloads: StateFlow<Map<Long, DownloadProgress>> = multiThreadDownloader.downloads

    // ===== Password manager state =====
    data class PendingPassword(
        val domain: String,
        val username: String,
        val password: String
    )

    private val _pendingPassword = MutableStateFlow<PendingPassword?>(null)
    val pendingPassword: StateFlow<PendingPassword?> = _pendingPassword.asStateFlow()

    val savedPasswords: StateFlow<List<PasswordEntity>> =
        passwordRepository.getAllPasswords()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Privacy report state
    val blockedTrackers: StateFlow<Long> = adBlocker.totalBlocked
    val sessionBlocked: StateFlow<Long> = adBlocker.sessionBlocked

    // ===== New Feature States =====

    // Advanced protection warning
    private val _showAdvancedProtectionWarning = MutableStateFlow(false)
    val showAdvancedProtectionWarning: StateFlow<Boolean> = _showAdvancedProtectionWarning.asStateFlow()

    // Popup blocker state
    private val _pendingPopup = MutableStateFlow<String?>(null)
    val pendingPopup: StateFlow<String?> = _pendingPopup.asStateFlow()

    // Privacy permission state
    data class PendingPermission(
        val request: PermissionRequest,
        val type: String // "camera", "file", "clipboard"
    )
    private val _pendingPermission = MutableStateFlow<PendingPermission?>(null)
    val pendingPermission: StateFlow<PendingPermission?> = _pendingPermission.asStateFlow()

    // Edit mode
    private val _isEditMode = MutableStateFlow(false)
    val isEditMode: StateFlow<Boolean> = _isEditMode.asStateFlow()

    // Split screen
    private val _isSplitScreen = MutableStateFlow(false)
    val isSplitScreen: StateFlow<Boolean> = _isSplitScreen.asStateFlow()

    private val _splitRatio = MutableStateFlow(0.5f)
    val splitRatio: StateFlow<Float> = _splitRatio.asStateFlow()

    private var splitSecondWebView: WebView? = null
    private var splitSecondUrl: String = ""

    // UA selection
    private val _showUADialog = MutableStateFlow(false)
    val showUADialog: StateFlow<Boolean> = _showUADialog.asStateFlow()

    // Proxy configs
    val proxyConfigs: StateFlow<List<ProxyConfigEntity>> =
        proxyConfigRepository.getAllConfigs()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Keyword cloud
    private val _keywordCloud = MutableStateFlow<List<KeywordCloudEntity>>(emptyList())
    val keywordCloud: StateFlow<List<KeywordCloudEntity>> = _keywordCloud.asStateFlow()

    // Cloud drive detection
    private val _detectedCloudLink = MutableStateFlow<CloudDriveLink?>(null)
    val detectedCloudLink: StateFlow<CloudDriveLink?> = _detectedCloudLink.asStateFlow()

    // Master password verification
    private val _pendingMasterPassword = MutableStateFlow(false)
    val pendingMasterPassword: StateFlow<Boolean> = _pendingMasterPassword.asStateFlow()
    private var pendingFillPassword: PasswordEntity? = null

    // Find in page
    private val _showFindInPage = MutableStateFlow(false)
    val showFindInPage: StateFlow<Boolean> = _showFindInPage.asStateFlow()

    // ===== Download completion receiver =====
    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == DownloadManager.ACTION_DOWNLOAD_COMPLETE) {
                val downloadId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
                if (downloadId != -1L) {
                    viewModelScope.launch {
                        try {
                            val dm = context?.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                            val query = DownloadManager.Query().setFilterById(downloadId)
                            dm?.query(query)?.use { cursor ->
                                if (cursor.moveToFirst()) {
                                    val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                                    val localUri = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
                                    when (status) {
                                        DownloadManager.STATUS_SUCCESSFUL -> {
                                            val path = localUri?.replace("file://", "") ?: ""
                                            downloadRepository.updateStatus(downloadId, 1, path)
                                        }
                                        DownloadManager.STATUS_FAILED -> {
                                            downloadRepository.updateStatus(downloadId, 2)
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        }
    }

    fun confirmDownload() {
        val pending = _pendingDownload.value ?: return
        _pendingDownload.value = null
        // Use enhanced downloader
        multiThreadDownloader.startDownload(pending.url, pending.fileName, pending.mimeType, pending.fileSize)
    }

    fun cancelDownload() {
        _pendingDownload.value = null
    }

    fun deleteDownload(id: Long) {
        viewModelScope.launch {
            downloadRepository.deleteById(id)
        }
    }

    fun clearAllDownloads() {
        viewModelScope.launch {
            downloadRepository.clearAllDownloads()
        }
    }

    // ===== Password Manager =====
    fun confirmSavePassword() {
        val pending = _pendingPassword.value ?: return
        _pendingPassword.value = null
        viewModelScope.launch {
            // Encrypt password before saving
            val encryptedPassword = passwordEncryptionManager.encrypt(pending.password)
            passwordRepository.savePassword(pending.domain, pending.username, encryptedPassword)
        }
    }

    fun dismissSavePassword() {
        _pendingPassword.value = null
    }

    fun deletePassword(id: Long) {
        viewModelScope.launch {
            passwordRepository.deleteById(id)
        }
    }

    fun clearAllPasswords() {
        viewModelScope.launch {
            passwordRepository.clearAllPasswords()
        }
    }

    // Master password
    fun isMasterPasswordSet(): Boolean = passwordEncryptionManager.isMasterPasswordSet()

    fun setMasterPassword(password: String) {
        passwordEncryptionManager.setMasterPassword(password)
    }

    fun verifyMasterPasswordAndFill(password: String): Boolean {
        val valid = passwordEncryptionManager.verifyMasterPassword(password)
        if (valid && pendingFillPassword != null) {
            // Decrypt and autofill
            val pwd = pendingFillPassword!!
            val decryptedPassword = passwordEncryptionManager.decrypt(pwd.password)
            val wv = tabManager.currentWebView
            wv?.evaluateJavascript("""
                (function(){
                    var inputs = document.querySelectorAll('input');
                    var userFilled = false, passFilled = false;
                    inputs.forEach(function(inp){
                        var t = inp.type.toLowerCase();
                        var n = inp.name.toLowerCase();
                        var id = inp.id.toLowerCase();
                        if ((t === 'text' || t === 'email') && (n.indexOf('user') > -1 || n.indexOf('login') > -1 || n.indexOf('email') > -1 || id.indexOf('user') > -1 || id.indexOf('login') > -1 || id.indexOf('email') > -1)) {
                            inp.value = '${pwd.username.replace("'", "\\'")}';
                            userFilled = true;
                        }
                        if (t === 'password') {
                            inp.value = '${decryptedPassword.replace("'", "\\'")}';
                            passFilled = true;
                        }
                    });
                    if (!userFilled) {
                        var textInputs = document.querySelectorAll('input[type="text"], input[type="email"]');
                        if (textInputs.length > 0) {
                            textInputs[0].value = '${pwd.username.replace("'", "\\'")}';
                        }
                    }
                })();
            """.trimIndent(), null)
            pendingFillPassword = null
        }
        _pendingMasterPassword.value = false
        return valid
    }

    fun requestAutofill() {
        val wv = tabManager.currentWebView
        val url = wv?.url ?: return
        val domain = extractDomain(url)
        viewModelScope.launch {
            val password = passwordRepository.getPasswordForDomain(domain)
            if (password != null) {
                pendingFillPassword = password
                _pendingMasterPassword.value = true
            }
        }
    }

    fun generatePassword(): String = passwordEncryptionManager.generatePassword()

    // ===== User Agent =====
    fun changeUserAgent(uaId: String) {
        val ua = userAgentManager.setUserAgent(uaId)
        val wv = tabManager.currentWebView
        wv?.settings?.userAgentString = ua
        wv?.reload()
    }

    // ===== Resource Sniffing =====
    data class SniffedResource(val url: String, val type: String)

    private val _sniffedResources = MutableStateFlow<List<SniffedResource>>(emptyList())
    val sniffedResources: StateFlow<List<SniffedResource>> = _sniffedResources.asStateFlow()

    private val _showSnifferDialog = MutableStateFlow(false)
    val showSnifferDialog: StateFlow<Boolean> = _showSnifferDialog.asStateFlow()

    // Intercepted resources from shouldInterceptRequest
    private val _interceptedResources = mutableListOf<SniffedResource>()

    fun addInterceptedResource(url: String, type: String) {
        synchronized(_interceptedResources) {
            if (_interceptedResources.none { it.url == url }) {
                _interceptedResources.add(SniffedResource(url, type))
            }
        }
    }

    fun triggerResourceSniffing() {
        val wv = tabManager.currentWebView ?: return

        // Combine intercepted resources with DOM-scanned resources
        val domResources = mutableListOf<SniffedResource>()
        val interceptCopy = synchronized(_interceptedResources) { _interceptedResources.toList() }

        wv.evaluateJavascript(RESOURCE_SNIFFER_JS) { result ->
            try {
                if (result != null && result != "null" && result.isNotBlank()) {
                    val json = org.json.JSONArray(result)
                    for (i in 0 until json.length()) {
                        val obj = json.getJSONObject(i)
                        domResources.add(SniffedResource(
                            url = obj.getString("url"),
                            type = obj.getString("type")
                        ))
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Merge: DOM results take priority, then add intercepted not already in DOM
            val allResources = domResources.toMutableList()
            val domUrls = domResources.map { it.url }.toSet()
            interceptCopy.forEach { res ->
                if (res.url !in domUrls) allResources.add(res)
            }

            _sniffedResources.value = allResources
            _showSnifferDialog.value = true
        }
    }

    fun dismissSnifferDialog() {
        _showSnifferDialog.value = false
    }

    fun downloadSniffedResource(url: String, fileName: String) {
        multiThreadDownloader.startDownload(url, fileName)
    }

    // ===== Screenshot =====
    fun captureScreenshot(bitmap: android.graphics.Bitmap?) {
        if (bitmap == null) return
        viewModelScope.launch {
            try {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "Screenshot_${System.currentTimeMillis()}.png")
                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/EZsearch")
                    }
                }
                val uri = context.contentResolver.insert(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
                )
                uri?.let {
                    context.contentResolver.openOutputStream(it)?.use { out ->
                        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // ===== Text Zoom =====
    val textZoomPrefs = context.getSharedPreferences("ezsearch_zoom", Context.MODE_PRIVATE)

    private val _textZoom = MutableStateFlow(textZoomPrefs.getInt("zoom", 100))
    val textZoom: StateFlow<Int> = _textZoom.asStateFlow()

    fun setTextZoom(zoom: Int) {
        _textZoom.value = zoom
        textZoomPrefs.edit().putInt("zoom", zoom).apply()
        tabManager.tabs.forEach { tab ->
            tab.webView?.settings?.textZoom = zoom
        }
    }

    companion object {
        val RESOURCE_SNIFFER_JS = """
            (function(){
                var items=[];
                document.querySelectorAll('img[src]').forEach(function(el){items.push({url:el.src,type:'image'});});
                document.querySelectorAll('img[data-src], img[data-original], img[data-lazy-src]').forEach(function(el){var u=el.getAttribute('data-src')||el.getAttribute('data-original')||el.getAttribute('data-lazy-src');if(u)items.push({url:u,type:'image'});});
                document.querySelectorAll('source[srcset], source[data-srcset]').forEach(function(el){var s=el.srcset||el.getAttribute('data-srcset');if(s){s.split(',').forEach(function(p){var u=p.trim().split(' ')[0];if(u)items.push({url:u,type:'image'});});}});
                document.querySelectorAll('video source[src], video[src]').forEach(function(el){items.push({url:el.src||el.getAttribute('src'),type:'video'});});
                document.querySelectorAll('video[poster]').forEach(function(el){items.push({url:el.poster,type:'image'});});
                document.querySelectorAll('audio source[src], audio[src]').forEach(function(el){items.push({url:el.src||el.getAttribute('src'),type:'audio'});});
                document.querySelectorAll('picture source[srcset]').forEach(function(el){var s=el.srcset;if(s){s.split(',').forEach(function(p){var u=p.trim().split(' ')[0];if(u)items.push({url:u,type:'image'});});}});
                document.querySelectorAll('iframe[src]').forEach(function(el){var s=el.src;if(/youtube\.com|youtu\.be|vimeo\.com|bilibili\.com|dailymotion\.com/i.test(s))items.push({url:s,type:'video'});});
                document.querySelectorAll('embed[src]').forEach(function(el){var s=el.src;if(/\.(mp4|webm|mkv|mp3|wav|ogg|flac)(\?.*)?$/i.test(s))items.push({url:s,type:'video'});});
                document.querySelectorAll('object[data]').forEach(function(el){var s=el.getAttribute('data');if(s&&/\.(mp4|webm|mkv|mp3|wav|ogg|flac)(\?.*)?$/i.test(s))items.push({url:s,type:'video'});});
                document.querySelectorAll('a[href]').forEach(function(a){var h=a.href;if(/\.(mp4|webm|mkv|mov|avi|wmv|flv|m3u8|ts)(\?.*)?$/i.test(h))items.push({url:h,type:'video'});else if(/\.(mp3|wav|ogg|flac|aac|m4a|wma)(\?.*)?$/i.test(h))items.push({url:h,type:'audio'});else if(/\.(jpg|jpeg|png|gif|webp|bmp|svg|ico)(\?.*)?$/i.test(h))items.push({url:h,type:'image'});});
                document.querySelectorAll('[style]').forEach(function(el){var s=el.getAttribute('style')||'';var m=s.match(/url\([\'\"]?([^)\'\"]+)[\'\"]?\)/g);if(m){m.forEach(function(u){var url=u.replace(/url\([\'\"]?/,'').replace(/[\'\"]?\)/,'');if(url&&/^https?:\/\//.test(url))items.push({url:url,type:'image'});});}});
                try{document.querySelectorAll('div,section,span,a,li,figure').forEach(function(el){var bg=window.getComputedStyle(el).backgroundImage;if(bg&&bg!=='none'){var m=bg.match(/url\([\'\"]?([^)\'\"]+)[\'\"]?\)/g);if(m){m.forEach(function(u){var url=u.replace(/url\([\'\"]?/,'').replace(/[\'\"]?\)/,'');if(url&&/^https?:\/\//.test(url)&&!url.includes('data:'))items.push({url:url,type:'image'});});}}});}catch(e){}
                document.querySelectorAll('meta[property="og:image"], meta[name="twitter:image"]').forEach(function(el){var c=el.getAttribute('content');if(c)items.push({url:c,type:'image'});});
                var seen=new Set();var filtered=[];items.forEach(function(i){var k=i.url+'|'+i.type;if(!seen.has(k)){seen.add(k);filtered.push(i);}});
                JSON.stringify(filtered);
            })();
        """.trimIndent()
    }

    // ===== File operations =====
    fun openDownload(filePath: String) {
        if (filePath.isNotBlank()) {
            try {
                val file = java.io.File(filePath)
                if (file.exists()) {
                    val mimeType = android.webkit.MimeTypeMap.getSingleton()
                        .getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                        setDataAndType(
                            androidx.core.content.FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file
                            ),
                            mimeType
                        )
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(intent)
                }
            } catch (e: Exception) {
                try {
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                        setDataAndType(android.net.Uri.parse(filePath), "*/*")
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (e2: Exception) {
                    e2.printStackTrace()
                }
            }
        }
    }

    fun renameDownload(id: Long, newName: String) {
        viewModelScope.launch {
            downloadRepository.renameDownload(id, newName)
        }
    }

    fun deleteDownloadRecord(id: Long) {
        viewModelScope.launch {
            downloadRepository.deleteById(id)
        }
    }

    fun deleteDownloadFile(id: Long) {
        viewModelScope.launch {
            val download = downloadRepository.getById(id)
            if (download != null) {
                if (download.filePath.isNotBlank()) {
                    try {
                        val file = java.io.File(download.filePath)
                        if (file.exists()) file.delete()
                    } catch (e: Exception) { e.printStackTrace() }
                }
                try {
                    val publicFile = java.io.File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        download.fileName
                    )
                    if (publicFile.exists()) publicFile.delete()
                } catch (e: Exception) { e.printStackTrace() }
                downloadRepository.deleteById(id)
            }
        }
    }

    private fun extractFileName(url: String, contentDisposition: String, mimeType: String): String {
        val cdPattern = Regex("filename[^;=\n]*=((['\"]).*?\\2|[^;\n]*)")
        val cdMatch = cdPattern.find(contentDisposition)
        if (cdMatch != null) {
            val name = cdMatch.groupValues[1].trim().trim('"', '\'')
            if (name.isNotBlank()) return name
        }
        val urlPath = Uri.parse(url).lastPathSegment
        if (urlPath != null && urlPath.contains(".")) return urlPath
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: ""
        return if (ext.isNotEmpty()) "download.$ext" else "download"
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteById(id)
        }
    }

    // ===== Init =====
    init {
        // Register download completion receiver
        try {
            context.registerReceiver(
                downloadReceiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                Context.RECEIVER_NOT_EXPORTED
            )
        } catch (e: Exception) { e.printStackTrace() }

        try {
            webViewManager.preloadWebView()
        } catch (e: Exception) { e.printStackTrace() }

        // Wire up TabManager with new engine dependencies
        tabManager.saveDataManager = saveDataManager
        tabManager.advancedProtectionManager = advancedProtectionManager
        tabManager.cloudDriveHelper = cloudDriveHelper

        tabManager.onPopupBlocked = { url ->
            _pendingPopup.value = url
        }

        tabManager.onClipboardRead = { text ->
            _pendingPermission.value = PendingPermission(
                request = object : PermissionRequest() {
                    override fun getOrigin() = android.net.Uri.parse("about:blank")
                    override fun getResources() = arrayOf("clipboard-read")
                    override fun grant(resources: Array<out String>?) {}
                    override fun deny() {}
                },
                type = "clipboard"
            )
        }

        tabManager.onPermissionRequested = { request ->
            _pendingPermission.value = PendingPermission(request, "camera")
        }

        tabManager.onPopupRequested = { url ->
            _pendingPopup.value = url
        }

        tabManager.onResourceIntercepted = { url, type ->
            addInterceptedResource(url, type)
        }

        tabManager.onPageLoadedCallback = { wv, url ->
            // Track keyword cloud
            if (!_isIncognitoMode.value && !_showNewTabPage.value && url.isNotBlank()) {
                viewModelScope.launch {
                    try {
                        val keywords = extractKeywords(url)
                        keywords.forEach { kw ->
                            keywordCloudRepository.addKeyword(kw, "url")
                        }
                    } catch (e: Exception) { /* ignore */ }
                }
            }
        }

        // Set up download callback
        tabManager.onDownloadRequested = { url, _, contentDisposition, mimeType, contentLength ->
            if (!_isIncognitoMode.value) {
                val fileName = extractFileName(url, contentDisposition, mimeType)
                _pendingDownload.value = PendingDownload(
                    url = url,
                    fileName = fileName,
                    mimeType = mimeType,
                    fileSize = contentLength
                )
            }
        }

        // Set up password save callback
        tabManager.onLoginDetected = { domain, username, password ->
            if (!_isIncognitoMode.value) {
                _pendingPassword.value = PendingPassword(domain, username, password)
            }
        }

        tabManager.onTabStateChanged = { state ->
            _webViewState.value = state
            val url = state.url
            if (url.isNotEmpty() && url != "about:blank") {
                _addressBarText.value = url
                _showNewTabPage.value = false
            }
            state.title.takeIf { it.isNotEmpty() }?.let { title ->
                tabManager.currentTab?.let { tab ->
                    tabManager.updateTabInfo(tab.id, title, state.url)
                }
            }
            if (state.url.isNotEmpty() && !state.isLoading && state.url != "about:blank") {
                viewModelScope.launch {
                    _isBookmarked.value = bookmarkRepository.isBookmarked(state.url)
                }
                if (state.title.isNotEmpty()) {
                    addHistoryEntry(state.title, state.url)
                }
            }
        }

        _addressBarText
            .debounce(300)
            .filter { it.length >= 2 }
            .onEach { query ->
                try {
                    val result = searchManager.getSearchSuggestionsFlow(query).first()
                    _suggestions.value = result
                } catch (e: Exception) {
                    _suggestions.value = emptyList()
                }
            }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            searchRepository.getAllEngines().collect { _engines.value = it }
        }
    }

    private fun extractKeywords(url: String): List<String> {
        val keywords = mutableListOf<String>()
        try {
            val uri = android.net.Uri.parse(url)
            // Extract path segments
            uri.pathSegments?.forEach { segment ->
                if (segment.length > 3 && segment.length < 30 && !segment.contains(".")) {
                    keywords.add(segment.lowercase())
                }
            }
            // Extract query parameters
            val query = uri.getQueryParameter("q") ?: uri.getQueryParameter("wd") ?: uri.getQueryParameter("query")
            if (!query.isNullOrBlank()) {
                query.split(Regex("[+\\s]")).filter { it.length > 1 }.forEach { keywords.add(it.lowercase()) }
            }
        } catch (e: Exception) { /* ignore */ }
        return keywords.distinct().take(10)
    }

    fun getOrCreateCurrentTab(): WebView {
        val current = tabManager.currentTab
        if (current != null && current.webView != null) {
            current.webView?.settings?.textZoom = _textZoom.value
            return current.webView!!
        }
        val tab = tabManager.createNewTab(isDarkMode = isWebViewDarkMode)
        tab.webView?.settings?.textZoom = _textZoom.value
        return tab.webView!!
    }

    fun onAddressBarTextChanged(text: String) {
        _addressBarText.value = text
        if (text.length >= 2) {
            _showSuggestions.value = true
        } else {
            _showSuggestions.value = false
            _suggestions.value = emptyList()
        }
    }

    fun onAddressBarSubmit(text: String) {
        _showSuggestions.value = false
        _showNewTabPage.value = false

        val wv = tabManager.currentWebView

        if (searchManager.isUrl(text)) {
            val url = searchManager.buildUrl(text)
            if (url.isNotEmpty()) {
                // Check for cloud drive link
                val cloudLink = cloudDriveHelper.detectCloudLink(url)
                if (cloudLink != null) {
                    _detectedCloudLink.value = cloudLink
                }
                wv?.loadUrl(url)
                _addressBarText.value = url
                addHistoryEntry(text, url)
            }
        } else if (text.isNotBlank()) {
            viewModelScope.launch {
                val searchUrl = searchManager.buildSearchUrl(text)
                wv?.loadUrl(searchUrl)
                _addressBarText.value = text
                addHistoryEntry(text, searchUrl)
            }
        }
    }

    fun onSuggestionClick(suggestion: String) {
        _showSuggestions.value = false
        _addressBarText.value = suggestion
        onAddressBarSubmit(suggestion)
    }

    fun dismissSuggestions() {
        _showSuggestions.value = false
    }

    fun goBack() {
        tabManager.currentWebView?.takeIf { it.canGoBack() }?.goBack()
    }

    fun goForward() {
        tabManager.currentWebView?.takeIf { it.canGoForward() }?.goForward()
    }

    fun reload() {
        tabManager.currentWebView?.reload()
    }

    fun goHome() {
        _showNewTabPage.value = true
        _addressBarText.value = ""
        tabManager.currentWebView?.loadUrl("about:blank")
    }

    fun toggleBookmark() {
        val url = _webViewState.value.url
        val title = _webViewState.value.title
        if (url.isNotEmpty()) {
            viewModelScope.launch {
                val bookmarked = bookmarkRepository.toggleBookmark(title, url)
                _isBookmarked.value = bookmarked
            }
        }
    }

    fun checkBookmarkStatus(url: String) {
        viewModelScope.launch {
            _isBookmarked.value = bookmarkRepository.isBookmarked(url)
        }
    }

    fun toggleIncognitoMode() {
        _isIncognitoMode.value = !_isIncognitoMode.value
        tabManager.toggleIncognitoMode()
    }

    fun createIncognitoTab() {
        tabManager.createNewIncognitoTab { state -> _webViewState.value = state }
        _showNewTabPage.value = true
        _addressBarText.value = ""
    }

    fun addHistoryEntry(title: String, url: String) {
        if (!_isIncognitoMode.value && url.isNotBlank()) {
            viewModelScope.launch {
                historyRepository.addHistory(title, url)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepository.clearAllHistory()
        }
    }

    fun clearCookies() {
        webViewManager.clearAllCookies()
    }

    fun clearCache() {
        webViewManager.clearWebViewCache()
    }

    fun clearAllStorage() {
        webViewManager.clearAllStorage()
    }

    fun clearStorageForOrigin(origin: String) {
        webViewManager.clearStorageForOrigin(origin)
    }

    fun getStorageOrigins(callback: (List<WebViewManager.CacheInfo>) -> Unit) {
        webViewManager.getStorageOrigins(callback)
    }

    fun getTotalCacheSize(): Long = webViewManager.getTotalCacheSize()

    fun toggleTabSwitcher() {
        _showTabSwitcher.value = !_showTabSwitcher.value
    }

    private var lastSettingsToggleMs = 0L

    fun toggleSettings() {
        val now = System.currentTimeMillis()
        if (now - lastSettingsToggleMs < 350) return
        lastSettingsToggleMs = now
        _showSettings.value = !_showSettings.value
    }

    fun onSelectDefaultEngine(engineId: String) {
        viewModelScope.launch {
            searchRepository.setDefaultEngine(engineId)
        }
    }

    fun getCurrentDefaultEngineId(): String {
        return _engines.value.find { it.isDefault }?.id ?: "baidu"
    }

    fun onTabSelected(index: Int) {
        tabManager.switchTab(index)
        _showTabSwitcher.value = false
        _showNewTabPage.value = false
        tabManager.currentTab?.let { tab ->
            _addressBarText.value = tab.url
        }
    }

    fun onTabClosed(index: Int) {
        val needNewTab = tabManager.closeTab(index)
        if (needNewTab) {
            tabManager.createNewTab(isDarkMode = isWebViewDarkMode)
            _showNewTabPage.value = true
            _addressBarText.value = ""
        } else if (!_showTabSwitcher.value) {
            tabManager.currentTab?.let { tab ->
                _addressBarText.value = tab.url
                _showNewTabPage.value = tab.url.isEmpty()
            }
        }
    }

    fun onNewTab() {
        tabManager.createNewTab()
        _showNewTabPage.value = true
        _addressBarText.value = ""
        tabManager.currentWebView?.loadUrl("about:blank")
    }

    fun onLanguageChanged(language: String) {
        localeManager.setLanguage(language)
    }

    // ===== New Feature Methods =====

    // Save Data Mode
    fun toggleSaveDataMode() {
        saveDataManager.isSaveDataMode = !saveDataManager.isSaveDataMode
        tabManager.currentWebView?.let { saveDataManager.applyToWebView(it) }
    }

    fun toggleBlockImages() {
        saveDataManager.blockImages = !saveDataManager.blockImages
        tabManager.currentWebView?.let { saveDataManager.applyToWebView(it) }
    }

    // Advanced Protection
    fun toggleAdvancedProtection() {
        val newState = !advancedProtectionManager.isAdvancedProtectionEnabled
        if (newState) {
            _showAdvancedProtectionWarning.value = true
        } else {
            advancedProtectionManager.isAdvancedProtectionEnabled = false
            tabManager.currentWebView?.reload()
        }
    }

    fun confirmAdvancedProtection() {
        advancedProtectionManager.isAdvancedProtectionEnabled = true
        _showAdvancedProtectionWarning.value = false
        tabManager.currentWebView?.evaluateJavascript(advancedProtectionManager.jsRestrictionCode, null)
        tabManager.currentWebView?.reload()
    }

    fun dismissAdvancedProtectionWarning() {
        _showAdvancedProtectionWarning.value = false
    }

    // Popup blocker
    fun allowPopup() {
        val url = _pendingPopup.value ?: return
        _pendingPopup.value = null
        val wv = tabManager.currentWebView
        wv?.loadUrl(url)
    }

    fun blockPopup() {
        _pendingPopup.value = null
    }

    // Permission
    fun allowPermission() {
        val pending = _pendingPermission.value ?: return
        pending.request.grant(pending.request.resources)
        _pendingPermission.value = null
    }

    fun denyPermission() {
        val pending = _pendingPermission.value ?: return
        pending.request.deny()
        _pendingPermission.value = null
    }

    // Edit mode
    fun toggleEditMode() {
        _isEditMode.value = !_isEditMode.value
        val wv = tabManager.currentWebView
        if (_isEditMode.value) {
            wv?.evaluateJavascript(BrowserWebViewClient.EDIT_MODE_JS, null)
        } else {
            wv?.evaluateJavascript(BrowserWebViewClient.EDIT_MODE_OFF_JS, null)
        }
    }

    // Split screen
    fun toggleSplitScreen() {
        _isSplitScreen.value = !_isSplitScreen.value
        if (!_isSplitScreen.value) {
            // Close second WebView
            splitSecondWebView?.destroy()
            splitSecondWebView = null
        }
    }

    fun updateSplitRatio(ratio: Float) {
        _splitRatio.value = ratio
    }

    fun loadSplitScreenUrl(url: String) {
        if (splitSecondWebView == null) {
            val wv = webViewManager.createWebView(
                isDarkMode = isWebViewDarkMode,
                saveDataManager = saveDataManager,
                advancedProtectionManager = advancedProtectionManager
            )
            splitSecondWebView = wv
        }
        splitSecondWebView?.loadUrl(url)
        splitSecondUrl = url
    }

    fun getSplitSecondWebView(): WebView? = splitSecondWebView

    // Find in page
    fun toggleFindInPage() {
        if (_showFindInPage.value) {
            findInPageManager.stopSearch()
            _showFindInPage.value = false
        } else {
            findInPageManager.startSearch(tabManager.currentWebView)
            _showFindInPage.value = true
        }
    }

    // Proxy
    fun addProxyConfig(config: ProxyConfigEntity) {
        viewModelScope.launch {
            proxyConfigRepository.insert(config)
        }
    }

    fun deleteProxyConfig(id: Long) {
        viewModelScope.launch {
            proxyConfigRepository.deleteById(id)
        }
    }

    fun enableProxy(id: Long) {
        viewModelScope.launch {
            proxyManager.enableProxy(id)
        }
    }

    fun disableProxy() {
        viewModelScope.launch {
            proxyManager.disableProxy()
        }
    }

    fun importProxySubscription(url: String, onResult: (Int) -> Unit) {
        proxyManager.fetchSubscription(url) { proxies ->
            viewModelScope.launch {
                proxies.forEach { proxyConfigRepository.insert(it) }
                onResult(proxies.size)
            }
        }
    }

    // Keyword cloud
    fun loadKeywordCloud(source: String = "url") {
        viewModelScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val keywords = keywordCloudRepository.getKeywordsByDateList(today)
            _keywordCloud.value = keywords.filter { it.source == source }
        }
    }

    // Cloud drive
    fun openCloudDriveTool() {
        val link = _detectedCloudLink.value ?: return
        val tools = cloudDriveHelper.getAvailableTools(link.provider)
        if (tools.isNotEmpty()) {
            cloudDriveHelper.openTool(tabManager.currentWebView, tools.first(), link)
        }
        _detectedCloudLink.value = null
    }

    fun dismissCloudDrive() {
        _detectedCloudLink.value = null
    }

    private fun extractDomain(url: String): String {
        return try {
            val uri = android.net.Uri.parse(url)
            uri.host ?: url
        } catch (e: Exception) { url }
    }

    // Ad blocker enhanced stats
    val blockedAdsCount = adBlocker.totalBlocked
    val trackerBlockedCount = adBlocker.sessionBlocked

    // Reset ad blocker session
    fun resetAdBlockSession() {
        adBlocker.resetSessionCount()
    }

    override fun onCleared() {
        super.onCleared()
        try { context.unregisterReceiver(downloadReceiver) } catch (_: Exception) {}
        splitSecondWebView?.destroy()
        tabManager.closeAllTabs()
    }
}
