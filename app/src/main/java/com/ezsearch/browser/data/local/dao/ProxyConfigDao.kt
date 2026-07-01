package com.ezsearch.browser.data.local.dao

import androidx.room.*
import com.ezsearch.browser.data.local.entity.ProxyConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProxyConfigDao {
    @Query("SELECT * FROM proxy_configs ORDER BY createdAt DESC")
    fun getAllConfigs(): Flow<List<ProxyConfigEntity>>

    @Query("SELECT * FROM proxy_configs WHERE isEnabled = 1 LIMIT 1")
    suspend fun getEnabledConfig(): ProxyConfigEntity?

    @Insert
    suspend fun insert(config: ProxyConfigEntity): Long

    @Update
    suspend fun update(config: ProxyConfigEntity)

    @Delete
    suspend fun delete(config: ProxyConfigEntity)

    @Query("DELETE FROM proxy_configs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE proxy_configs SET isEnabled = 0")
    suspend fun disableAll()

    @Query("UPDATE proxy_configs SET isEnabled = 1 WHERE id = :id")
    suspend fun enableById(id: Long)
}
