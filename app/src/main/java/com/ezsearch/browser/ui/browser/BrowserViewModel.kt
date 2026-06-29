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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezsearch.browser.data.repository.BookmarkRepository
import com.ezsearch.browser.data.repository.DownloadRepository
import com.ezsearch.browser.data.repository.HistoryRepository
import com.ezsearch.browser.data.repository.PasswordRepository
import com.ezsearch.browser.data.repository.QuickLinkManager
import com.ezsearch.browser.data.repository.SearchRepository
import com.ezsearch.browser.engine.SearchManager
import com.ezsearch.browser.engine.WebViewManager
import com.ezsearch.browser.engine.WebViewState
import com.ezsearch.browser.engine.adblock.AdBlocker
import com.ezsearch.browser.ui.locale.LocaleManager
import com.ezsearch.browser.ui.tabs.TabManager
import com.ezsearch.browser.ui.theme.ThemeManager
import com.ezsearch.browser.ui.theme.ThemeMode
import com.ezsearch.browser.data.local.entity.DownloadEntity
import com.ezsearch.browser.data.local.entity.PasswordEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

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

    // Download state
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

    // Password manager state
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

    // Download completion receiver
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
        viewModelScope.launch {
            try {
                val request = DownloadManager.Request(Uri.parse(pending.url)).apply {
                    setTitle(pending.fileName)
                    setDescription("Downloading...")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, pending.fileName)
                    if (pending.mimeType.isNotEmpty()) {
                        setMimeType(pending.mimeType)
                    }
                }
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
                downloadRepository.addDownload(pending.fileName, pending.url, pending.mimeType, pending.fileSize)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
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

    fun confirmSavePassword() {
        val pending = _pendingPassword.value ?: return
        _pendingPassword.value = null
        viewModelScope.launch {
            passwordRepository.savePassword(pending.domain, pending.username, pending.password)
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

    // ===== Desktop Mode =====
    private val _isDesktopMode = MutableStateFlow(false)
    val isDesktopMode: StateFlow<Boolean> = _isDesktopMode.asStateFlow()

    fun toggleDesktopMode() {
        _isDesktopMode.value = !_isDesktopMode.value
        val wv = tabManager.currentWebView
        wv?.settings?.userAgentString = if (_isDesktopMode.value) {
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        } else {
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
        }
        wv?.reload()
    }

    // ===== Resource Sniffing =====
    data class SniffedResource(val url: String, val type: String) // type: image, video, audio

    private val _sniffedResources = MutableStateFlow<List<SniffedResource>>(emptyList())
    val sniffedResources: StateFlow<List<SniffedResource>> = _sniffedResources.asStateFlow()

    private val _showSnifferDialog = MutableStateFlow(false)
    val showSnifferDialog: StateFlow<Boolean> = _showSnifferDialog.asStateFlow()

    fun triggerResourceSniffing() {
        val wv = tabManager.currentWebView ?: return
        wv.evaluateJavascript(RESOURCE_SNIFFER_JS) { result ->
            val items = mutableListOf<SniffedResource>()
            try {
                val json = org.json.JSONArray(result)
                for (i in 0 until json.length()) {
                    val obj = json.getJSONObject(i)
                    items.add(SniffedResource(
                        url = obj.getString("url"),
                        type = obj.getString("type")
                    ))
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            _sniffedResources.value = items
            _showSnifferDialog.value = true
        }
    }

    fun dismissSnifferDialog() {
        _showSnifferDialog.value = false
    }

    fun downloadSniffedResource(url: String, fileName: String) {
        viewModelScope.launch {
            try {
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    setTitle(fileName)
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                }
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
                downloadRepository.addDownload(fileName, url, "", -1)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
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
        // Apply to all tabs
        tabManager.tabs.forEach { tab ->
            tab.webView?.settings?.textZoom = zoom
        }
    }

    // ===== Workflow Automation =====
    data class Workflow(val name: String, val steps: List<String>, val createdAt: Long = System.currentTimeMillis())

    val workflowPrefs = context.getSharedPreferences("ezsearch_workflows", Context.MODE_PRIVATE)

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordedSteps = mutableListOf<String>()

    private val _workflows = MutableStateFlow<List<Workflow>>(loadWorkflows())
    val workflows: StateFlow<List<Workflow>> = _workflows.asStateFlow()

    private val _showWorkflowDialog = MutableStateFlow(false)
    val showWorkflowDialog: StateFlow<Boolean> = _showWorkflowDialog.asStateFlow()

    fun toggleRecording() {
        if (_isRecording.value) {
            _isRecording.value = false
            if (_recordedSteps.isNotEmpty()) {
                _showWorkflowDialog.value = true
            }
        } else {
            _isRecording.value = true
            _recordedSteps.clear()
            _recordedSteps.add(tabManager.currentWebView?.url ?: "")
        }
    }

    fun addRecordedStep(url: String) {
        if (_isRecording.value && url.isNotBlank() && url != _recordedSteps.lastOrNull()) {
            _recordedSteps.add(url)
        }
    }

    fun saveWorkflow(name: String) {
        if (name.isBlank() || _recordedSteps.isEmpty()) return
        val workflows = loadWorkflows().toMutableList()
        workflows.add(Workflow(name, _recordedSteps.toList()))
        saveWorkflows(workflows)
        _workflows.value = workflows
        _recordedSteps.clear()
        _showWorkflowDialog.value = false
    }

    fun dismissWorkflowDialog() {
        _showWorkflowDialog.value = false
        _recordedSteps.clear()
    }

    fun deleteWorkflow(index: Int) {
        val workflows = loadWorkflows().toMutableList()
        if (index in workflows.indices) {
            workflows.removeAt(index)
            saveWorkflows(workflows)
            _workflows.value = workflows
        }
    }

    fun replayWorkflow(index: Int) {
        val workflows = _workflows.value
        if (index !in workflows.indices) return
        val steps = workflows[index].steps
        viewModelScope.launch {
            val wv = tabManager.currentWebView ?: return@launch
            for ((i, url) in steps.withIndex()) {
                wv.loadUrl(url)
                kotlinx.coroutines.delay(if (i == 0) 1500L else 2000L)
            }
        }
    }

    private fun loadWorkflows(): List<Workflow> {
        val json = workflowPrefs.getString("workflows", "[]") ?: "[]"
        return try {
            val arr = org.json.JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val stepsArr = obj.getJSONArray("steps")
                val steps = (0 until stepsArr.length()).map { stepsArr.getString(it) }
                Workflow(
                    name = obj.getString("name"),
                    steps = steps,
                    createdAt = obj.optLong("createdAt", 0)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveWorkflows(workflows: List<Workflow>) {
        val arr = org.json.JSONArray()
        workflows.forEach { wf ->
            val obj = org.json.JSONObject()
            obj.put("name", wf.name)
            obj.put("steps", org.json.JSONArray(wf.steps))
            obj.put("createdAt", wf.createdAt)
            arr.put(obj)
        }
        workflowPrefs.edit().putString("workflows", arr.toString()).apply()
    }

    companion object {
        val RESOURCE_SNIFFER_JS = """
            (function(){
                var items=[];
                // Standard img/video/audio with src
                document.querySelectorAll('img[src]').forEach(function(el){items.push({url:el.src,type:'image'});});
                document.querySelectorAll('img[data-src], img[data-original], img[data-lazy-src]').forEach(function(el){var u=el.getAttribute('data-src')||el.getAttribute('data-original')||el.getAttribute('data-lazy-src');if(u)items.push({url:u,type:'image'});});
                document.querySelectorAll('source[srcset], source[data-srcset]').forEach(function(el){var s=el.srcset||el.getAttribute('data-srcset');if(s){s.split(',').forEach(function(p){var u=p.trim().split(' ')[0];if(u)items.push({url:u,type:'image'});});}});
                document.querySelectorAll('video source[src], video[src]').forEach(function(el){items.push({url:el.src||el.getAttribute('src'),type:'video'});});
                document.querySelectorAll('video[poster]').forEach(function(el){items.push({url:el.poster,type:'image'});});
                document.querySelectorAll('audio source[src], audio[src]').forEach(function(el){items.push({url:el.src||el.getAttribute('src'),type:'audio'});});
                // Picture elements
                document.querySelectorAll('picture source[srcset]').forEach(function(el){var s=el.srcset;if(s){s.split(',').forEach(function(p){var u=p.trim().split(' ')[0];if(u)items.push({url:u,type:'image'});});}});
                // Embedded media
                document.querySelectorAll('iframe[src]').forEach(function(el){var s=el.src;if(/youtube\.com|youtu\.be|vimeo\.com|bilibili\.com|dailymotion\.com/i.test(s))items.push({url:s,type:'video'});});
                document.querySelectorAll('embed[src]').forEach(function(el){var s=el.src;if(/\.(mp4|webm|mkv|mp3|wav|ogg|flac)(\?.*)?$/i.test(s))items.push({url:s,type:'video'});});
                document.querySelectorAll('object[data]').forEach(function(el){var s=el.getAttribute('data');if(s&&/\.(mp4|webm|mkv|mp3|wav|ogg|flac)(\?.*)?$/i.test(s))items.push({url:s,type:'video'});});
                // Anchor links to media files
                document.querySelectorAll('a[href]').forEach(function(a){var h=a.href;if(/\.(mp4|webm|mkv|mov|avi|wmv|flv|m3u8|ts)(\?.*)?$/i.test(h))items.push({url:h,type:'video'});else if(/\.(mp3|wav|ogg|flac|aac|m4a|wma)(\?.*)?$/i.test(h))items.push({url:h,type:'audio'});else if(/\.(jpg|jpeg|png|gif|webp|bmp|svg|ico)(\?.*)?$/i.test(h))items.push({url:h,type:'image'});});
                // Background images from style
                document.querySelectorAll('[style]').forEach(function(el){var s=el.getAttribute('style')||'';var m=s.match(/url\([\'\"]?([^)\'\"]+)[\'\"]?\)/g);if(m){m.forEach(function(u){var url=u.replace(/url\([\'\"]?/,'').replace(/[\'\"]?\)/,'');if(url&&/^https?:\/\//.test(url))items.push({url:url,type:'image'});});}});
                // CSS background-image from computed style
                try{document.querySelectorAll('div,section,span,a,li,figure').forEach(function(el){var bg=window.getComputedStyle(el).backgroundImage;if(bg&&bg!=='none'){var m=bg.match(/url\([\'\"]?([^)\'\"]+)[\'\"]?\)/g);if(m){m.forEach(function(u){var url=u.replace(/url\([\'\"]?/,'').replace(/[\'\"]?\)/,'');if(url&&/^https?:\/\//.test(url)&&!url.includes('data:'))items.push({url:url,type:'image'});});}}});}catch(e){}
                // Meta og:image
                document.querySelectorAll('meta[property="og:image"], meta[name="twitter:image"]').forEach(function(el){var c=el.getAttribute('content');if(c)items.push({url:c,type:'image'});});
                // Dedup
                var seen=new Set();var filtered=[];items.forEach(function(i){var k=i.url+'|'+i.type;if(!seen.has(k)){seen.add(k);filtered.push(i);}});
                JSON.stringify(filtered);
            })();
        """.trimIndent()
    }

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
                // Fallback: try opening with system file picker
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
                // Delete the physical file
                if (download.filePath.isNotBlank()) {
                    try {
                        val file = java.io.File(download.filePath)
                        if (file.exists()) file.delete()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                // Delete from public Downloads via Environment
                try {
                    val publicFile = java.io.File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        download.fileName
                    )
                    if (publicFile.exists()) publicFile.delete()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                // Delete record
                downloadRepository.deleteById(id)
            }
        }
    }

    private fun extractFileName(url: String, contentDisposition: String, mimeType: String): String {
        // Try to get filename from Content-Disposition header
        val cdPattern = Regex("filename[^;=\n]*=((['\"]).*?\\2|[^;\n]*)")
        val cdMatch = cdPattern.find(contentDisposition)
        if (cdMatch != null) {
            val name = cdMatch.groupValues[1].trim().trim('"', '\'')
            if (name.isNotBlank()) return name
        }
        // Try to get filename from URL
        val urlPath = Uri.parse(url).lastPathSegment
        if (urlPath != null && urlPath.contains(".")) return urlPath
        // Generate filename from mimeType
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: ""
        return if (ext.isNotEmpty()) "download.$ext" else "download"
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteById(id)
        }
    }

    init {
        // Register download completion receiver
        try {
            context.registerReceiver(
                downloadReceiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                Context.RECEIVER_NOT_EXPORTED
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            webViewManager.preloadWebView()
        } catch (e: Exception) {
            e.printStackTrace()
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
            // Update bookmark status and update history with real page title
            if (state.url.isNotEmpty() && !state.isLoading && state.url != "about:blank") {
                viewModelScope.launch {
                    _isBookmarked.value = bookmarkRepository.isBookmarked(state.url)
                }
                // Update history entry with actual page title (dedup will replace the initial entry)
                if (state.title.isNotEmpty()) {
                    addHistoryEntry(state.title, state.url)
                }
                // Record step for workflow automation
                if (!state.isLoading && state.url.isNotEmpty()) {
                    addRecordedStep(state.url)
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
        // Load about:blank on current tab instead of creating new one to avoid stale WebView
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

    fun toggleSettings() {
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
        // Load about:blank to clear old content
        tabManager.currentWebView?.loadUrl("about:blank")
    }

    fun onLanguageChanged(language: String) {
        localeManager.setLanguage(language)
    }

    override fun onCleared() {
        super.onCleared()
        try { context.unregisterReceiver(downloadReceiver) } catch (_: Exception) {}
        tabManager.closeAllTabs()
    }
}
