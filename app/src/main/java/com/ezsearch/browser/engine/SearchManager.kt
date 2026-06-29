package com.ezsearch.browser.engine

import android.net.Uri
import com.ezsearch.browser.data.repository.SearchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchManager @Inject constructor(
    private val searchRepository: SearchRepository,
    private val okHttpClient: OkHttpClient
) {
    companion object {
        private val URL_PATTERN = Regex(
            "^(https?://)?([\\w-]+\\.)+[\\w-]+(:\\d+)?(/[\\w-./?%&=]*)?$"
        )
    }

    fun isUrl(text: String): Boolean {
        return text.startsWith("http://") ||
                text.startsWith("https://") ||
                URL_PATTERN.matches(text.trim())
    }

    fun buildUrl(text: String): String {
        return when {
            text.startsWith("http://") || text.startsWith("https://") -> text.trim()
            text.contains('.') && !text.contains(' ') -> "https://$text"
            else -> ""
        }
    }

    suspend fun buildSearchUrl(query: String): String {
        val engine = searchRepository.getDefaultEngine()
        val searchUrl = engine?.searchUrl ?: "https://www.baidu.com/s?wd={query}"
        val encodedQuery = URLEncoder.encode(query.trim(), "UTF-8")
        return searchUrl.replace("{query}", encodedQuery)
    }

    fun getSearchSuggestionsFlow(query: String): Flow<List<String>> {
        return searchRepository.getAllEngines().map { engines ->
            val defaultEngine = engines.find { it.isDefault } ?: engines.firstOrNull()
            val suggestUrl = defaultEngine?.suggestUrl ?: return@map emptyList()
            try {
                val encodedQuery = URLEncoder.encode(query, "UTF-8")
                val url = suggestUrl.replace("{query}", encodedQuery)
                val request = Request.Builder().url(url).build()
                val response = okHttpClient.newCall(request).execute()
                val body = response.body?.string() ?: return@map emptyList()
                parseSuggestions(body, defaultEngine.id)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    private fun parseSuggestions(json: String, engineId: String): List<String> {
        return try {
            when (engineId) {
                "baidu" -> {
                    val obj = org.json.JSONObject(json)
                    val arr = obj.optJSONArray("g")
                    val result = mutableListOf<String>()
                    arr?.let {
                        for (i in 0 until it.length()) {
                            val item = it.optJSONObject(i)
                            item?.optString("q")?.let { q -> result.add(q) }
                        }
                    }
                    result
                }
                "google" -> {
                    val arr = JSONArray(json)
                    val result = mutableListOf<String>()
                    if (arr.length() > 1) {
                        val suggestions = arr.getJSONArray(1)
                        for (i in 0 until suggestions.length()) {
                            result.add(suggestions.getString(i))
                        }
                    }
                    result
                }
                "bing" -> {
                    val arr = JSONArray(json)
                    val result = mutableListOf<String>()
                    if (arr.length() > 1) {
                        val suggestions = arr.getJSONArray(1)
                        for (i in 0 until suggestions.length()) {
                            result.add(suggestions.getString(i))
                        }
                    }
                    result
                }
                "duckduckgo" -> {
                    val arr = JSONArray(json)
                    val result = mutableListOf<String>()
                    if (arr.length() > 1) {
                        for (i in 1 until arr.length()) {
                            val item = arr.optJSONObject(i)
                            item?.optString("phrase")?.let { result.add(it) }
                        }
                    }
                    result
                }
                "yahoo" -> {
                    try {
                        val obj = org.json.JSONObject(json)
                        val items = obj.optJSONArray("items")
                        val result = mutableListOf<String>()
                        if (items != null) {
                            for (i in 0 until items.length()) {
                                val item = items.optJSONObject(i)
                                item?.optString("text")?.let { result.add(it) }
                            }
                        }
                        result
                    } catch (e: Exception) {
                        emptyList()
                    }
                }
                "yandex" -> {
                    val arr = JSONArray(json)
                    val result = mutableListOf<String>()
                    if (arr.length() > 1) {
                        val suggestions = arr.optJSONArray(1)
                        if (suggestions != null) {
                            for (i in 0 until suggestions.length()) {
                                suggestions.optString(i)?.let {
                                    if (it.isNotEmpty()) result.add(it)
                                }
                            }
                        }
                    }
                    result
                }
                else -> emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
