package com.ezsearch.browser.ui.tabs

import android.webkit.WebView
import java.util.UUID

data class TabState(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "",
    var webView: WebView? = null,
    var isActive: Boolean = false
)
