package com.ezsearch.browser.data.local.dao

import androidx.room.*
import com.ezsearch.browser.data.local.entity.SearchEngineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchEngineDao {
    @Query("SELECT * FROM search_engines ORDER BY name")
    fun getAllEngines(): Flow<List<SearchEngineEntity>>

    @Query("SELECT * FROM search_engines WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultEngine(): SearchEngineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEngine(engine: SearchEngineEntity)

    @Update
    suspend fun updateEngine(engine: SearchEngineEntity)

    @Query("UPDATE search_engines SET isDefault = 0")
    suspend fun clearDefaults()

    @Query("UPDATE search_engines SET isDefault = 1 WHERE id = :id")
    suspend fun setDefault(id: String)

    @Query("SELECT COUNT(*) FROM search_engines")
    suspend fun getCount(): Int
}
