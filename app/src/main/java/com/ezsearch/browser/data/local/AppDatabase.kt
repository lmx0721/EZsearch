package com.ezsearch.browser.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ezsearch.browser.data.local.dao.BookmarkDao
import com.ezsearch.browser.data.local.dao.DownloadDao
import com.ezsearch.browser.data.local.dao.HistoryDao
import com.ezsearch.browser.data.local.dao.KeywordCloudDao
import com.ezsearch.browser.data.local.dao.PasswordDao
import com.ezsearch.browser.data.local.dao.ProxyConfigDao
import com.ezsearch.browser.data.local.dao.SearchEngineDao
import com.ezsearch.browser.data.local.entity.BookmarkEntity
import com.ezsearch.browser.data.local.entity.DownloadEntity
import com.ezsearch.browser.data.local.entity.HistoryEntity
import com.ezsearch.browser.data.local.entity.KeywordCloudEntity
import com.ezsearch.browser.data.local.entity.PasswordEntity
import com.ezsearch.browser.data.local.entity.ProxyConfigEntity
import com.ezsearch.browser.data.local.entity.SearchEngineEntity

@Database(
    entities = [
        SearchEngineEntity::class,
        BookmarkEntity::class,
        HistoryEntity::class,
        DownloadEntity::class,
        PasswordEntity::class,
        ProxyConfigEntity::class,
        KeywordCloudEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun searchEngineDao(): SearchEngineDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun downloadDao(): DownloadDao
    abstract fun passwordDao(): PasswordDao
    abstract fun proxyConfigDao(): ProxyConfigDao
    abstract fun keywordCloudDao(): KeywordCloudDao
}
