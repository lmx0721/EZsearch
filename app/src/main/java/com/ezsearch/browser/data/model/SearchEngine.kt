package com.ezsearch.browser.data.model

data class SearchEngine(
    val id: String,
    val name: String,
    val searchUrl: String,
    val suggestUrl: String?,
    val shortcut: String,
    val isDefault: Boolean = false
)
