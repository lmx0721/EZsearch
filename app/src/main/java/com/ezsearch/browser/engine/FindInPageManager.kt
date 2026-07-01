package com.ezsearch.browser.engine

import android.webkit.WebView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FindInPageManager @Inject constructor() {

    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _matchCount = MutableStateFlow(0)
    val matchCount: StateFlow<Int> = _matchCount.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private var currentWebView: WebView? = null

    fun startSearch(webView: WebView?) {
        currentWebView = webView
        _isActive.value = true
        _searchQuery.value = ""
        _matchCount.value = 0
        _currentIndex.value = 0
    }

    fun stopSearch() {
        currentWebView?.clearMatches()
        _isActive.value = false
        _searchQuery.value = ""
        _matchCount.value = 0
        _currentIndex.value = 0
    }

    fun search(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            currentWebView?.clearMatches()
            _matchCount.value = 0
            _currentIndex.value = 0
            return
        }
        currentWebView?.findAllAsync(query)
        currentWebView?.setFindListener { activeCount, _matchCountVal, _isDoneCounting ->
            _matchCount.value = _matchCountVal
            if (!_isDoneCounting) {
                _currentIndex.value = activeCount
            }
        }
    }

    fun nextMatch() {
        currentWebView?.findNext(true)
    }

    fun previousMatch() {
        currentWebView?.findNext(false)
    }
}
