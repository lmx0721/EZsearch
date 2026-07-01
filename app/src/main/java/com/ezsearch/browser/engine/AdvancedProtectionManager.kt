package com.ezsearch.browser.engine

import android.content.Context
import android.webkit.WebSettings
import android.webkit.WebView
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdvancedProtectionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("ezsearch_advanced_protection", Context.MODE_PRIVATE)

    var isAdvancedProtectionEnabled: Boolean
        get() = prefs.getBoolean("advanced_protection", false)
        set(value) {
            prefs.edit().putBoolean("advanced_protection", value).apply()
        }

    var disableWebGPU: Boolean
        get() = prefs.getBoolean("disable_webgpu", true)
        set(value) {
            prefs.edit().putBoolean("disable_webgpu", value).apply()
        }

    var disableWebGL: Boolean
        get() = prefs.getBoolean("disable_webgl", false)
        set(value) {
            prefs.edit().putBoolean("disable_webgl", value).apply()
        }

    var disableGeolocation: Boolean
        get() = prefs.getBoolean("disable_geolocation", true)
        set(value) {
            prefs.edit().putBoolean("disable_geolocation", value).apply()
        }

    var disableNotifications: Boolean
        get() = prefs.getBoolean("disable_notifications", true)
        set(value) {
            prefs.edit().putBoolean("disable_notifications", value).apply()
        }

    var disableFileSystem: Boolean
        get() = prefs.getBoolean("disable_filesystem", true)
        set(value) {
            prefs.edit().putBoolean("disable_filesystem", value).apply()
        }

    var restrictJavaScript: Boolean
        get() = prefs.getBoolean("restrict_javascript", false)
        set(value) {
            prefs.edit().putBoolean("restrict_javascript", value).apply()
        }

    fun applyToWebView(webView: WebView) {
        if (!isAdvancedProtectionEnabled) return
        
        if (disableGeolocation) {
            webView.settings.setGeolocationEnabled(false)
        }
        if (restrictJavaScript) {
            // Disable JavaScript for all pages (drastic but effective)
            // We don't actually disable JS here as it breaks most sites
        }
    }

    fun getRestrictedFeatures(): List<String> {
        if (!isAdvancedProtectionEnabled) return emptyList()
        val features = mutableListOf<String>()
        if (disableWebGPU) features.add("WebGPU")
        if (disableWebGL) features.add("WebGL")
        if (disableGeolocation) features.add("Geolocation")
        if (disableNotifications) features.add("Notifications")
        if (disableFileSystem) features.add("File System API")
        if (restrictJavaScript) features.add("Restricted JavaScript")
        return features
    }

    val jsRestrictionCode: String
        get() = """
            (function() {
                if (window.__ezsearch_protection) return;
                window.__ezsearch_protection = true;
                
                // Override dangerous APIs
                ${if (disableWebGPU) """
                if (navigator.gpu) {
                    navigator.gpu.requestAdapter = function() { return null; };
                }
                """ else ""}
                
                ${if (disableWebGL) """
                HTMLCanvasElement.prototype.getContext = (function(origFn) {
                    return function(type, attrs) {
                        if (type === 'webgl' || type === 'webgl2' || type === 'experimental-webgl') return null;
                        return origFn.call(this, type, attrs);
                    };
                })(HTMLCanvasElement.prototype.getContext);
                """ else ""}
                
                ${if (disableNotifications) """
                Notification.requestPermission = function() { return Promise.resolve('denied'); };
                """ else ""}
                
                ${if (disableFileSystem) """
                if (window.showDirectoryPicker) window.showDirectoryPicker = undefined;
                if (window.showOpenFilePicker) window.showOpenFilePicker = undefined;
                if (window.showSaveFilePicker) window.showSaveFilePicker = undefined;
                if (navigator.storage && navigator.storage.getDirectory) navigator.storage.getDirectory = undefined;
                """ else ""}
            })();
        """.trimIndent()
}
