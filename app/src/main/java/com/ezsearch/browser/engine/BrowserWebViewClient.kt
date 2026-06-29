package com.ezsearch.browser.engine

import android.graphics.Bitmap
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.ezsearch.browser.engine.adblock.AdBlocker

class BrowserWebViewClient(
    private val onStateChanged: (WebViewState) -> Unit,
    private val adBlocker: AdBlocker? = null,
    private var isDarkMode: Boolean = false,
    private val onLoginDetected: ((String, String, String) -> Unit)? = null,
    private val savedCredentials: (suspend (String) -> Pair<String, String>?)? = null
) : WebViewClient() {

    fun updateDarkMode(dark: Boolean) {
        isDarkMode = dark
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        onStateChanged(WebViewState(
            url = url ?: "",
            title = view?.title ?: "",
            isLoading = true,
            progress = 0,
            canGoBack = view?.canGoBack() ?: false,
            canGoForward = view?.canGoForward() ?: false
        ))
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        val wv = view ?: return
        val pageUrl = url ?: ""

        // Inject dark mode CSS
        if (isDarkMode) {
            wv.evaluateJavascript(DARK_MODE_CSS, null)
        }

        // Inject password manager JS
        wv.addJavascriptInterface(PasswordJsInterface(
            domain = extractDomain(pageUrl),
            onLoginDetected = { domain, username, password ->
                onLoginDetected?.invoke(domain, username, password)
            }
        ), "__EZsearchPassword")
        wv.evaluateJavascript(PASSWORD_DETECT_JS, null)

        onStateChanged(WebViewState(
            url = pageUrl,
            title = wv.title ?: "",
            isLoading = false,
            progress = 100,
            canGoBack = wv.canGoBack() ?: false,
            canGoForward = wv.canGoForward() ?: false
        ))
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        return false
    }

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest
    ): WebResourceResponse? {
        val url = request.url.toString()
        if (adBlocker?.shouldBlock(url) == true) {
            return WebResourceResponse("text/plain", "UTF-8", null)
        }
        return super.shouldInterceptRequest(view, request)
    }

    private fun extractDomain(url: String): String {
        return try {
            val uri = java.net.URI(if (url.startsWith("http")) url else "https://$url")
            uri.host ?: url
        } catch (e: Exception) {
            url
        }
    }

    class PasswordJsInterface(
        private val domain: String,
        private val onLoginDetected: (String, String, String) -> Unit
    ) {
        @JavascriptInterface
        fun onFormSubmit(username: String, password: String) {
            if (username.isNotBlank() && password.isNotBlank()) {
                onLoginDetected(domain, username, password)
            }
        }
    }

    companion object {
        val DARK_MODE_CSS = """
            (function(){
                if(document.getElementById('ezsearch_dark')) return;
                var s=document.createElement('style');
                s.id='ezsearch_dark';
                s.textContent='html{background-color:#1a1a1a!important}body{color:#e0e0e0!important;background-color:#1a1a1a!important}a{color:#8ab4f8!important}input,textarea,select,button{background-color:#333!important;color:#e0e0e0!important;border-color:#555!important}img,video,canvas,svg{opacity:0.9!important}code,pre{background-color:#2a2a2a!important;color:#ccc!important}table{background-color:#1e1e1e!important}td,th{border-color:#444!important;color:#e0e0e0!important}';
                document.head.appendChild(s);
            })();
        """.trimIndent()

        val PASSWORD_DETECT_JS = """
            (function(){
                if(window.__ezsearch_pw) return;
                window.__ezsearch_pw=true;
                document.addEventListener('submit',function(e){
                    var f=e.target;
                    var inputs=f.querySelectorAll('input');
                    var user='',pass='';
                    inputs.forEach(function(inp){
                        var t=inp.type.toLowerCase();
                        var n=inp.name.toLowerCase();
                        var id=inp.id.toLowerCase();
                        if(t==='password')pass=inp.value;
                        if(!user && (t==='text'||t==='email')&&(n.indexOf('user')>-1||n.indexOf('login')>-1||n.indexOf('email')>-1||id.indexOf('user')>-1||id.indexOf('login')>-1||id.indexOf('email')>-1)){
                            user=inp.value;
                        }
                    });
                    if(!user){
                        inputs.forEach(function(inp){if(inp.type==='text'||inp.type==='email'){user=inp.value;}});
                    }
                    if(pass&&user){
                        window.__EZsearchPassword.onFormSubmit(user,pass);
                    }
                });
            })();
        """.trimIndent()
    }
}
