package com.ezsearch.browser.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class CloudDriveLink(
    val originalUrl: String,
    val provider: String // "baidu", "aliyundrive", "unknown"
)

@Singleton
class CloudDriveHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val BAIDU_PAN_PATTERNS = listOf(
            Regex("https?://pan\\.baidu\\.com/s/[a-zA-Z0-9_-]+"),
            Regex("https?://(www\\.)?baidu\\.com/link\\?url=.*"),
            Regex("https?://(www\\.)?baidu\\.com/s\\?.*wd=.*")
        )
        private val ALIYUN_DRIVE_PATTERNS = listOf(
            Regex("https?://www\\.aliyundrive\\.com/s/[a-zA-Z0-9]+"),
            Regex("https?://(www\\.)?aliyundrive\\.com/drive/.*")
        )
        private val PAN_BAIDU_DL = Regex("https?://pan\\.baidu\\.com/s/1[a-zA-Z0-9_-]+")

        // Known third-party tools for high-speed download
        val THIRD_PARTY_TOOLS = mapOf(
            "baidu" to listOf(
                ToolInfo("BaiduPCS", "com.baidu.netdisk", "https://pan.baidu.com/download"),
                ToolInfo("SpeedPan", "com.speedpan", "https://www.speedpan.com"),
                ToolInfo("KinhDown", "com.kinhdown", "https://kinhdown.com")
            ),
            "aliyundrive" to listOf(
                ToolInfo("AliyunDrive Official", "com.aliyun.aliyundrive", "https://www.aliyundrive.com"),
                ToolInfo("AList", "com.alist", "https://alist.nn.ci")
            )
        )
    }

    data class ToolInfo(val name: String, val packageName: String, val url: String)

    fun detectCloudLink(url: String): CloudDriveLink? {
        val normalizedUrl = url.trim()
        for (pattern in BAIDU_PAN_PATTERNS) {
            if (pattern.containsMatchIn(normalizedUrl)) {
                return CloudDriveLink(normalizedUrl, "baidu")
            }
        }
        for (pattern in ALIYUN_DRIVE_PATTERNS) {
            if (pattern.containsMatchIn(normalizedUrl)) {
                return CloudDriveLink(normalizedUrl, "aliyundrive")
            }
        }
        return null
    }

    fun isPanBaiduDownloadUrl(url: String): Boolean {
        return PAN_BAIDU_DL.containsMatchIn(url)
    }

    fun getAvailableTools(provider: String): List<ToolInfo> {
        val tools = THIRD_PARTY_TOOLS[provider] ?: return emptyList()
        return tools.filter { isAppInstalled(it.packageName) }
    }

    fun openTool(webView: WebView?, tool: ToolInfo, cloudLink: CloudDriveLink) {
        if (isAppInstalled(tool.packageName)) {
            try {
                val intent = context.packageManager.getLaunchIntentForPackage(tool.packageName)
                if (intent != null) {
                    context.startActivity(intent)
                    return
                }
            } catch (e: Exception) { /* fallback to web */ }
        }
        // Fallback: open tool website
        webView?.loadUrl(tool.url)
    }

    fun isAppInstalled(packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun injectCloudDriveHint(webView: WebView?) {
        val js = """
            (function(){
                if (window.__ezsearch_clouddrive) return;
                window.__ezsearch_clouddrive = true;
                
                // Check for Baidu Pan links
                var links = document.querySelectorAll('a[href*="pan.baidu.com"]');
                links.forEach(function(a) {
                    var hint = document.createElement('span');
                    hint.textContent = ' ⚡EZsearch高速下载';
                    hint.style.cssText = 'color:#1a73e8;font-size:12px;cursor:pointer;margin-left:4px;';
                    hint.onclick = function() {
                        window.__EZsearchCloudDrive.onDetected(a.href, 'baidu');
                    };
                    a.parentNode.insertBefore(hint, a.nextSibling);
                });
                
                // Check for Aliyun Drive links
                var aliLinks = document.querySelectorAll('a[href*="aliyundrive.com"]');
                aliLinks.forEach(function(a) {
                    var hint = document.createElement('span');
                    hint.textContent = ' ⚡EZsearch高速下载';
                    hint.style.cssText = 'color:#1a73e8;font-size:12px;cursor:pointer;margin-left:4px;';
                    hint.onclick = function() {
                        window.__EZsearchCloudDrive.onDetected(a.href, 'aliyundrive');
                    };
                    a.parentNode.insertBefore(hint, a.nextSibling);
                });
            })();
        """.trimIndent()
        webView?.evaluateJavascript(js, null)
    }
}
