package com.ezsearch.browser.data.local.dao

import androidx.room.*
import com.ezsearch.browser.data.local.entity.DownloadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun getAllDownloads(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(download: DownloadEntity): Long

    @Query("UPDATE downloads SET status = :status, filePath = :filePath WHERE id = :id")
    suspend fun updateDownloadStatus(id: Long, status: Int, filePath: String)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun clearAllDownloads()

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun getById(id: Long): DownloadEntity?

    @Query("UPDATE downloads SET fileName = :newName WHERE id = :id")
    suspend fun renameDownload(id: Long, newName: String)
}
