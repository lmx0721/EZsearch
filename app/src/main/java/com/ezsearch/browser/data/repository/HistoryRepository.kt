package com.ezsearch.browser.data.repository

import com.ezsearch.browser.data.local.dao.HistoryDao
import com.ezsearch.browser.data.local.entity.HistoryEntity
import kotlinx.coroutines.flow.Flow
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HistoryRepository @Inject constructor(
    private val historyDao: HistoryDao
) {
    fun getRecentHistory(): Flow<List<HistoryEntity>> = historyDao.getRecentHistory()

    suspend fun addHistory(title: String, url: String) {
        // Dedup: if latest entry has same URL and is from today, replace it
        val latest = historyDao.getLatestEntry()
        if (latest != null && latest.url == url) {
            val now = Calendar.getInstance()
            val latestTime = Calendar.getInstance().apply { timeInMillis = latest.visitedAt }
            if (now.get(Calendar.YEAR) == latestTime.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == latestTime.get(Calendar.DAY_OF_YEAR)) {
                historyDao.deleteById(latest.id)
            }
        }
        historyDao.insertHistory(HistoryEntity(title = title, url = url))
    }

    suspend fun clearAllHistory() {
        historyDao.clearAllHistory()
    }

    suspend fun deleteById(id: Long) {
        historyDao.deleteById(id)
    }
}
