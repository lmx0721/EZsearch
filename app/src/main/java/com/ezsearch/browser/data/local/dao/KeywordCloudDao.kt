package com.ezsearch.browser.data.local.dao

import androidx.room.*
import com.ezsearch.browser.data.local.entity.KeywordCloudEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface KeywordCloudDao {
    @Query("SELECT * FROM keyword_cloud WHERE date = :date ORDER BY count DESC")
    fun getKeywordsByDate(date: String): Flow<List<KeywordCloudEntity>>

    @Query("SELECT * FROM keyword_cloud WHERE date = :date AND source = :source ORDER BY count DESC")
    fun getKeywordsByDateAndSource(date: String, source: String): Flow<List<KeywordCloudEntity>>

    @Query("SELECT * FROM keyword_cloud WHERE date = :date ORDER BY count DESC")
    suspend fun getKeywordsByDateList(date: String): List<KeywordCloudEntity>

    @Query("SELECT * FROM keyword_cloud WHERE keyword = :keyword AND date = :date AND source = :source LIMIT 1")
    suspend fun findByKeywordAndDate(keyword: String, date: String, source: String): KeywordCloudEntity?

    @Insert
    suspend fun insert(keyword: KeywordCloudEntity): Long

    @Update
    suspend fun update(keyword: KeywordCloudEntity)

    @Query("UPDATE keyword_cloud SET count = count + 1 WHERE id = :id")
    suspend fun incrementCount(id: Long)

    @Query("DELETE FROM keyword_cloud WHERE date < :beforeDate")
    suspend fun deleteOlderThan(beforeDate: String)

    @Query("DELETE FROM keyword_cloud")
    suspend fun clearAll()
}
