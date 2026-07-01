package com.ezsearch.browser.engine.proxy

import android.content.Context
import android.util.Base64
import com.ezsearch.browser.data.local.entity.ProxyConfigEntity
import com.ezsearch.browser.data.repository.ProxyConfigRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URLDecoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProxyManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val proxyConfigRepository: ProxyConfigRepository
) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val httpClient = OkHttpClient()

    var currentProxy: Proxy? = null
    var proxyAddress: String? = null

    suspend fun getEnabledConfig(): ProxyConfigEntity? = proxyConfigRepository.getEnabledConfig()

    suspend fun enableProxy(configId: Long) {
        proxyConfigRepository.disableAll()
        proxyConfigRepository.enableById(configId)
        val config = proxyConfigRepository.getEnabledConfig()
        config?.let { connectProxy(it) }
    }

    suspend fun disableProxy() {
        proxyConfigRepository.disableAll()
        currentProxy = null
        proxyAddress = null
    }

    fun connectProxy(config: ProxyConfigEntity) {
        try {
            if (config.serverAddress.isNotBlank()) {
                val parts = config.serverAddress.split(":")
                val host = parts[0]
                val port = parts.getOrNull(1)?.toIntOrNull() ?: 7890
                currentProxy = when (config.proxyType) {
                    "socks5" -> Proxy(Proxy.Type.SOCKS, InetSocketAddress(host, port))
                    "http", "https" -> Proxy(Proxy.Type.HTTP, InetSocketAddress(host, port))
                    else -> Proxy(Proxy.Type.HTTP, InetSocketAddress(host, port))
                }
                proxyAddress = "$host:$port"
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun parseClashSubscription(content: String): List<ProxyConfigEntity> {
        val proxies = mutableListOf<ProxyConfigEntity>()
        val trimmed = content.trim()

        // 1. Try JSON format
        try {
            if (trimmed.startsWith("{")) {
                val json = JSONObject(trimmed)
                val proxyArr = json.optJSONArray("proxies") ?: JSONArray()
                for (i in 0 until proxyArr.length()) {
                    val proxy = proxyArr.getJSONObject(i)
                    val type = proxy.optString("type", "")
                    if (type in listOf("ss", "ssr", "vmess", "trojan", "socks5", "http")) {
                        val name = proxy.optString("name", "Node $i")
                        val server = proxy.optString("server", "")
                        val port = proxy.optInt("port", 0)
                        proxies.add(ProxyConfigEntity(
                            name = name,
                            serverAddress = "$server:$port",
                            proxyType = if (type == "socks5") "socks5" else "http"
                        ))
                    }
                }
                if (proxies.isNotEmpty()) return proxies
            }
        } catch (_: Exception) {}

        // 2. Try Base64 decode then parse
        val decoded = try {
            String(Base64.decode(trimmed, Base64.DEFAULT)).trim()
        } catch (_: Exception) { null }

        val rawContent = decoded ?: trimmed

        // 3. Parse YAML-style "proxies:" section
        parseYamlProxies(rawContent, proxies)
        if (proxies.isNotEmpty()) return proxies

        // 4. Parse URI schemes (vmess://, ss://, trojan://, ssr://) line by line
        parseUriProxies(rawContent, proxies)

        return proxies
    }

    private fun parseYamlProxies(content: String, proxies: MutableList<ProxyConfigEntity>) {
        val lines = content.lines()
        var inProxies = false
        var currentName = ""
        var currentType = ""
        var currentServer = ""
        var currentPort = ""

        for (line in lines) {
            val trimmedLine = line.trim()
            when {
                trimmedLine.startsWith("proxies:") -> inProxies = true
                inProxies && trimmedLine.matches(Regex("^- \\{.*")) -> {
                    // Flush previous
                    flushProxy(proxies, currentName, currentType, currentServer, currentPort)
                    currentName = ""; currentType = ""; currentServer = ""; currentPort = ""
                    // Parse inline: - { name: xxx, type: xxx, server: xxx, port: xxx }
                    currentName = extractValue(trimmedLine, "name:")
                    currentType = extractValue(trimmedLine, "type:")
                    currentServer = extractValue(trimmedLine, "server:")
                    currentPort = extractValue(trimmedLine, "port:")
                    flushProxy(proxies, currentName, currentType, currentServer, currentPort)
                    currentName = ""; currentType = ""; currentServer = ""; currentPort = ""
                }
                inProxies && trimmedLine.startsWith("- name:") -> {
                    flushProxy(proxies, currentName, currentType, currentServer, currentPort)
                    currentName = extractValue(trimmedLine, "name:")
                    currentType = ""; currentServer = ""; currentPort = ""
                }
                inProxies && trimmedLine.startsWith("type:") -> currentType = extractValue(trimmedLine, "type:")
                inProxies && trimmedLine.startsWith("server:") -> currentServer = extractValue(trimmedLine, "server:")
                inProxies && trimmedLine.startsWith("port:") -> currentPort = extractValue(trimmedLine, "port:")
            }
        }
        flushProxy(proxies, currentName, currentType, currentServer, currentPort)
    }

    private fun flushProxy(proxies: MutableList<ProxyConfigEntity>, name: String, type: String, server: String, port: String) {
        if (name.isBlank() || server.isBlank()) return
        val proxyType = when (type.lowercase()) {
            "ss", "ssr", "vmess", "trojan" -> "http"
            "socks5" -> "socks5"
            else -> "http"
        }
        proxies.add(ProxyConfigEntity(
            name = name,
            serverAddress = "$server:${port.ifBlank { "0" }}",
            proxyType = proxyType
        ))
    }

    private fun extractValue(line: String, key: String): String {
        val afterKey = line.substringAfter(key, "").trim()
        return afterKey.trimStart(':').trim().trim('"').trim('\'').trimEnd(',').trim()
    }

    private fun parseUriProxies(content: String, proxies: MutableList<ProxyConfigEntity>) {
        content.lines().forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("vmess://") -> parseVmessUri(trimmed, proxies)
                trimmed.startsWith("ss://") -> parseSsUri(trimmed, proxies)
                trimmed.startsWith("ssr://") -> parseSsrUri(trimmed, proxies)
                trimmed.startsWith("trojan://") -> parseTrojanUri(trimmed, proxies)
                trimmed.startsWith("vless://") -> parseVlessUri(trimmed, proxies)
            }
        }
    }

    private fun parseVmessUri(uri: String, proxies: MutableList<ProxyConfigEntity>) {
        try {
            val b64 = uri.removePrefix("vmess://").trim()
            val json = String(Base64.decode(b64, Base64.DEFAULT))
            val obj = JSONObject(json)
            val name = obj.optString("ps", obj.optString("add", "VMess"))
            val server = obj.optString("add", "")
            val port = obj.optString("port", "0")
            proxies.add(ProxyConfigEntity(name = name, serverAddress = "$server:$port", proxyType = "http"))
        } catch (_: Exception) {}
    }

    private fun parseSsUri(uri: String, proxies: MutableList<ProxyConfigEntity>) {
        try {
            var content = uri.removePrefix("ss://")
            // Handle fragment (#) for name
            val name = if (content.contains("#")) content.substringAfterLast("#") else "SS"
            content = content.substringBefore("#")
            // Decode base64 userinfo part (before @)
            val atIndex = content.lastIndexOf('@')
            if (atIndex > 0) {
                val serverPart = content.substring(atIndex + 1)
                val parts = serverPart.split(":")
                val server = parts[0]
                val port = parts.getOrNull(1)?.trim() ?: "8388"
                proxies.add(ProxyConfigEntity(name = try { URLDecoder.decode(name, "UTF-8") } catch (_: Exception) { name }, serverAddress = "$server:$port", proxyType = "socks5"))
            }
        } catch (_: Exception) {}
    }

    private fun parseSsrUri(uri: String, proxies: MutableList<ProxyConfigEntity>) {
        try {
            val b64 = uri.removePrefix("ssr://").trim()
            val decoded = String(Base64.decode(b64, Base64.DEFAULT))
            // Format: server:port:protocol:method:obfs:base64params/?...
            val parts = decoded.split(":")
            if (parts.size >= 6) {
                val server = parts[0]
                val port = parts[1]
                val name = if (decoded.contains("remarks=")) {
                    val remarksB64 = decoded.substringAfter("remarks=").substringBefore("&")
                    try { String(Base64.decode(remarksB64, Base64.DEFAULT)) } catch (_: Exception) { "SSR" }
                } else "SSR"
                proxies.add(ProxyConfigEntity(name = name, serverAddress = "$server:$port", proxyType = "socks5"))
            }
        } catch (_: Exception) {}
    }

    private fun parseTrojanUri(uri: String, proxies: MutableList<ProxyConfigEntity>) {
        try {
            // trojan://password@server:port?...#name
            val content = uri.removePrefix("trojan://")
            val name = if (content.contains("#")) {
                try { URLDecoder.decode(content.substringAfterLast("#"), "UTF-8") } catch (_: Exception) { "Trojan" }
            } else "Trojan"
            val hostPart = content.substringBefore("#").substringBefore("?")
            val atIndex = hostPart.lastIndexOf('@')
            if (atIndex > 0) {
                val serverPart = hostPart.substring(atIndex + 1)
                val parts = serverPart.split(":")
                proxies.add(ProxyConfigEntity(name = name, serverAddress = "${parts[0]}:${parts.getOrNull(1) ?: "443"}", proxyType = "http"))
            }
        } catch (_: Exception) {}
    }

    private fun parseVlessUri(uri: String, proxies: MutableList<ProxyConfigEntity>) {
        try {
            val content = uri.removePrefix("vless://")
            val name = if (content.contains("#")) {
                try { URLDecoder.decode(content.substringAfterLast("#"), "UTF-8") } catch (_: Exception) { "VLESS" }
            } else "VLESS"
            val hostPart = content.substringBefore("#").substringBefore("?")
            val atIndex = hostPart.lastIndexOf('@')
            if (atIndex > 0) {
                val serverPart = hostPart.substring(atIndex + 1)
                val parts = serverPart.split(":")
                proxies.add(ProxyConfigEntity(name = name, serverAddress = "${parts[0]}:${parts.getOrNull(1) ?: "443"}", proxyType = "http"))
            }
        } catch (_: Exception) {}
    }

    fun fetchSubscription(url: String, onResult: (List<ProxyConfigEntity>) -> Unit) {
        scope.launch {
            try {
                val request = Request.Builder().url(url).header("User-Agent", "clash-verge/v1").build()
                val response = httpClient.newCall(request).execute()
                val body = response.body?.string() ?: ""
                val proxies = parseClashSubscription(body)
                if (proxies.isNotEmpty()) {
                    proxies.forEach { it.subscriptionUrl = url }
                }
                onResult(proxies)
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(emptyList())
            }
        }
    }
}
