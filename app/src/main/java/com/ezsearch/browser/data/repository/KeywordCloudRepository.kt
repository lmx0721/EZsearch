package com.ezsearch.browser.data.repository

import com.ezsearch.browser.data.local.dao.KeywordCloudDao
import com.ezsearch.browser.data.local.entity.KeywordCloudEntity
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KeywordCloudRepository @Inject constructor(
    private val keywordCloudDao: KeywordCloudDao
) {
    fun getKeywordsByDate(date: String): Flow<List<KeywordCloudEntity>> = keywordCloudDao.getKeywordsByDate(date)

    fun getKeywordsByDateAndSource(date: String, source: String): Flow<List<KeywordCloudEntity>> =
        keywordCloudDao.getKeywordsByDateAndSource(date, source)

    suspend fun getKeywordsByDateList(date: String): List<KeywordCloudEntity> =
        keywordCloudDao.getKeywordsByDateList(date)

    suspend fun addKeyword(keyword: String, source: String = "url") {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val existing = keywordCloudDao.findByKeywordAndDate(keyword, today, source)
        if (existing != null) {
            keywordCloudDao.incrementCount(existing.id)
        } else {
            keywordCloudDao.insert(KeywordCloudEntity(
                keyword = keyword,
                source = source,
                count = 1,
                date = today
            ))
        }
    }

    suspend fun clearAll() = keywordCloudDao.clearAll()
}
