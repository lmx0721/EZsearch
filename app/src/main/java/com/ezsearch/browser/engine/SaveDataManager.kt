package com.ezsearch.browser.engine

import android.content.Context
import android.webkit.WebView
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SaveDataManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("ezsearch_save_data", Context.MODE_PRIVATE)

    var isSaveDataMode: Boolean
        get() = prefs.getBoolean("save_data_mode", false)
        set(value) {
            prefs.edit().putBoolean("save_data_mode", value).apply()
        }

    var blockImages: Boolean
        get() = prefs.getBoolean("block_images", false)
        set(value) {
            prefs.edit().putBoolean("block_images", value).apply()
        }

    var maxImageSize: Int
        get() = prefs.getInt("max_image_size", 500) // KB
        set(value) {
            prefs.edit().putInt("max_image_size", value).apply()
        }

    var blockLargeResources: Boolean
        get() = prefs.getBoolean("block_large_resources", false)
        set(value) {
            prefs.edit().putBoolean("block_large_resources", value).apply()
        }

    var maxResourceSize: Long
        get() = prefs.getLong("max_resource_size", 5 * 1024 * 1024L) // 5MB
        set(value) {
            prefs.edit().putLong("max_resource_size", value).apply()
        }

    fun applyToWebView(webView: WebView) {
        if (isSaveDataMode) {
            webView.settings.loadWithOverviewMode = true
            if (blockImages) {
                webView.settings.blockNetworkImage = true
            }
        }
    }

    fun shouldBlockResource(url: String, contentLength: Long): Boolean {
        if (!isSaveDataMode) return false
        if (blockImages && isImageUrl(url)) return true
        if (blockLargeResources && contentLength > maxResourceSize && contentLength > 0) return true
        return false
    }

    private fun isImageUrl(url: String): Boolean {
        val imageExtensions = listOf(".jpg", ".jpeg", ".png", ".gif", ".webp", ".bmp", ".svg", ".ico")
        val path = url.substringAfter("://").substringBefore("?").lowercase()
        return imageExtensions.any { path.endsWith(it) }
    }
}
