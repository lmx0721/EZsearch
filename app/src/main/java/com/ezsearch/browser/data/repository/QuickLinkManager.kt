package com.ezsearch.browser.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class QuickLinkEntry(
    val title: String,
    val url: String
)

private val defaultLinks = listOf(
    QuickLinkEntry("Baidu", "https://www.baidu.com"),
    QuickLinkEntry("Google", "https://www.google.com"),
    QuickLinkEntry("GitHub", "https://github.com"),
    QuickLinkEntry("Bilibili", "https://www.bilibili.com"),
    QuickLinkEntry("Zhihu", "https://www.zhihu.com"),
    QuickLinkEntry("Weibo", "https://weibo.com"),
    QuickLinkEntry("Wikipedia", "https://www.wikipedia.org"),
    QuickLinkEntry("Douyin", "https://www.douyin.com")
)

@Singleton
class QuickLinkManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("ezsearch_quicklinks", Context.MODE_PRIVATE)

    fun getAllLinks(): List<QuickLinkEntry> {
        val json = prefs.getString("links", null)
        if (json == null) {
            // First time: save defaults
            saveLinks(defaultLinks)
            return defaultLinks
        }
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                QuickLinkEntry(obj.getString("title"), obj.getString("url"))
            }
        } catch (e: Exception) {
            defaultLinks
        }
    }

    private fun saveLinks(links: List<QuickLinkEntry>) {
        val arr = JSONArray()
        links.forEach {
            val obj = JSONObject()
            obj.put("title", it.title)
            obj.put("url", it.url)
            arr.put(obj)
        }
        prefs.edit().putString("links", arr.toString()).apply()
    }

    fun addLink(title: String, url: String) {
        val links = getAllLinks().toMutableList()
        links.add(QuickLinkEntry(title, url))
        saveLinks(links)
    }

    fun removeLink(index: Int) {
        val links = getAllLinks().toMutableList()
        if (index in links.indices) {
            links.removeAt(index)
            saveLinks(links)
        }
    }

    fun updateLink(index: Int, title: String, url: String) {
        val links = getAllLinks().toMutableList()
        if (index in links.indices) {
            links[index] = QuickLinkEntry(title, url)
            saveLinks(links)
        }
    }
}
