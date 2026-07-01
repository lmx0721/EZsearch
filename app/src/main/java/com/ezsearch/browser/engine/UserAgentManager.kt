package com.ezsearch.browser.engine

import android.content.Context
import android.webkit.WebView
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class UserAgentOption(
    val id: String,
    val label: String,
    val uaString: String
)

@Singleton
class UserAgentManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("ezsearch_ua", Context.MODE_PRIVATE)

    companion object {
        val PRESET_AGENTS = listOf(
            UserAgentOption(
                "android", "Android（默认）",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            ),
            UserAgentOption(
                "desktop", "Windows 桌面版",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            ),
            UserAgentOption(
                "iphone", "iPhone",
                "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1"
            ),
            UserAgentOption(
                "ipad", "iPad",
                "Mozilla/5.0 (iPad; CPU OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1"
            ),
            UserAgentOption(
                "macos", "macOS Safari",
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_0) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Safari/605.1.15"
            ),
            UserAgentOption(
                "linux", "Linux Chrome",
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            ),
            UserAgentOption(
                "samsung", "三星 Galaxy",
                "Mozilla/5.0 (Linux; Android 14; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            ),
            UserAgentOption(
                "pixel", "Google Pixel",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            )
        )
    }

    val currentUaId: String
        get() = prefs.getString("ua_id", "android") ?: "android"

    val currentUaString: String
        get() = PRESET_AGENTS.find { it.id == currentUaId }?.uaString ?: PRESET_AGENTS[0].uaString

    fun setUserAgent(id: String): String {
        prefs.edit().putString("ua_id", id).apply()
        val ua = PRESET_AGENTS.find { it.id == id }?.uaString ?: PRESET_AGENTS[0].uaString
        return ua
    }

    fun applyToWebView(webView: WebView?) {
        webView?.settings?.userAgentString = currentUaString
    }

    fun applyToWebView(webView: WebView?, uaId: String) {
        val ua = PRESET_AGENTS.find { it.id == uaId }?.uaString ?: PRESET_AGENTS[0].uaString
        webView?.settings?.userAgentString = ua
    }
}
