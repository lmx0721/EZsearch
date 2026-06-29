package com.ezsearch.browser.data.repository

import com.ezsearch.browser.data.local.dao.DownloadDao
import com.ezsearch.browser.data.local.entity.DownloadEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadRepository @Inject constructor(
    private val downloadDao: DownloadDao
) {
    fun getAllDownloads(): Flow<List<DownloadEntity>> = downloadDao.getAllDownloads()

    suspend fun addDownload(fileName: String, url: String, mimeType: String, fileSize: Long): Long {
        val entity = DownloadEntity(
            fileName = fileName,
            url = url,
            mimeType = mimeType,
            fileSize = fileSize,
            status = 0
        )
        return downloadDao.insertDownload(entity)
    }

    suspend fun updateStatus(id: Long, status: Int, filePath: String = "") {
        downloadDao.updateDownloadStatus(id, status, filePath)
    }

    suspend fun deleteById(id: Long) {
        downloadDao.deleteById(id)
    }

    suspend fun clearAllDownloads() {
        downloadDao.clearAllDownloads()
    }

    suspend fun getById(id: Long): DownloadEntity? {
        return downloadDao.getById(id)
    }

    suspend fun renameDownload(id: Long, newName: String) {
        downloadDao.renameDownload(id, newName)
    }
}
