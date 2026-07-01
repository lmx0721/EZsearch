package com.ezsearch.browser.di

import android.content.Context
import androidx.room.Room
import com.ezsearch.browser.data.local.AppDatabase
import com.ezsearch.browser.data.local.dao.BookmarkDao
import com.ezsearch.browser.data.local.dao.DownloadDao
import com.ezsearch.browser.data.local.dao.HistoryDao
import com.ezsearch.browser.data.local.dao.KeywordCloudDao
import com.ezsearch.browser.data.local.dao.PasswordDao
import com.ezsearch.browser.data.local.dao.ProxyConfigDao
import com.ezsearch.browser.data.local.dao.SearchEngineDao
import com.ezsearch.browser.data.repository.SearchRepository
import com.ezsearch.browser.engine.WebViewManager
import com.ezsearch.browser.engine.adblock.AdBlocker
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideWebViewManager(
        @ApplicationContext context: Context,
        adBlocker: AdBlocker
    ): WebViewManager {
        return WebViewManager(context, adBlocker)
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        val db = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "ezsearch.db"
        ).fallbackToDestructiveMigration()
            .build()

        // Initialize default search engines
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Insert engines only if they don't exist (preserve user's default selection)
                val count = db.searchEngineDao().getCount()
                if (count == 0) {
                    val engines = listOf(
                        com.ezsearch.browser.data.local.entity.SearchEngineEntity(
                            id = "baidu",
                            name = "Baidu",
                            searchUrl = "https://www.baidu.com/s?wd={query}",
                            suggestUrl = "https://www.baidu.com/sugrec?pre=1&p=3&ie=utf-8&json=1&prod=pc&wd={query}",
                            shortcut = "bd",
                            isDefault = true
                        ),
                        com.ezsearch.browser.data.local.entity.SearchEngineEntity(
                            id = "google",
                            name = "Google",
                            searchUrl = "https://www.google.com/search?q={query}",
                            suggestUrl = "https://suggestqueries.google.com/complete/search?client=chrome&q={query}",
                            shortcut = "g",
                            isDefault = false
                        ),
                        com.ezsearch.browser.data.local.entity.SearchEngineEntity(
                            id = "bing",
                            name = "Bing",
                            searchUrl = "https://www.bing.com/search?q={query}",
                            suggestUrl = "https://api.bing.com/osjson.aspx?query={query}",
                            shortcut = "bi",
                            isDefault = false
                        ),
                        com.ezsearch.browser.data.local.entity.SearchEngineEntity(
                            id = "duckduckgo",
                            name = "DuckDuckGo",
                            searchUrl = "https://duckduckgo.com/?q={query}",
                            suggestUrl = "https://duckduckgo.com/ac/?q={query}&type=list",
                            shortcut = "ddg",
                            isDefault = false
                        ),
                        com.ezsearch.browser.data.local.entity.SearchEngineEntity(
                            id = "yahoo",
                            name = "Yahoo",
                            searchUrl = "https://search.yahoo.com/search?p={query}",
                            suggestUrl = "https://search.yahoo.com/sugg/ie?output=fxjson&command={query}",
                            shortcut = "yh",
                            isDefault = false
                        ),
                        com.ezsearch.browser.data.local.entity.SearchEngineEntity(
                            id = "yandex",
                            name = "Yandex",
                            searchUrl = "https://yandex.com/search/?text={query}",
                            suggestUrl = "https://suggest.yandex.com/suggest-ff.cgi?part={query}",
                            shortcut = "yx",
                            isDefault = false
                        ),
                        com.ezsearch.browser.data.local.entity.SearchEngineEntity(
                            id = "ecosia",
                            name = "Ecosia",
                            searchUrl = "https://www.ecosia.org/search?q={query}",
                            suggestUrl = "",
                            shortcut = "eco",
                            isDefault = false
                        ),
                        com.ezsearch.browser.data.local.entity.SearchEngineEntity(
                            id = "startpage",
                            name = "Startpage",
                            searchUrl = "https://www.startpage.com/do/dsearch?query={query}",
                            suggestUrl = "",
                            shortcut = "sp",
                            isDefault = false
                        ),
                        com.ezsearch.browser.data.local.entity.SearchEngineEntity(
                            id = "qwant",
                            name = "Qwant",
                            searchUrl = "https://www.qwant.com/?q={query}",
                            suggestUrl = "",
                            shortcut = "qw",
                            isDefault = false
                        )
                    )
                    engines.forEach { db.searchEngineDao().insertEngine(it) }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return db
    }

    @Provides
    @Singleton
    fun provideSearchEngineDao(db: AppDatabase): SearchEngineDao {
        return db.searchEngineDao()
    }

    @Provides
    @Singleton
    fun provideBookmarkDao(db: AppDatabase): BookmarkDao {
        return db.bookmarkDao()
    }

    @Provides
    @Singleton
    fun provideHistoryDao(db: AppDatabase): HistoryDao {
        return db.historyDao()
    }

    @Provides
    @Singleton
    fun provideDownloadDao(db: AppDatabase): DownloadDao {
        return db.downloadDao()
    }

    @Provides
    @Singleton
    fun providePasswordDao(db: AppDatabase): PasswordDao {
        return db.passwordDao()
    }

    @Provides
    @Singleton
    fun provideProxyConfigDao(db: AppDatabase): ProxyConfigDao {
        return db.proxyConfigDao()
    }

    @Provides
    @Singleton
    fun provideKeywordCloudDao(db: AppDatabase): KeywordCloudDao {
        return db.keywordCloudDao()
    }
}
