package com.ezsearch.browser.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fileName: String,
    val url: String,
    val mimeType: String = "",
    val fileSize: Long = -1,
    val filePath: String = "",
    val status: Int = 0, // 0=downloading, 1=completed, 2=failed
    val createdAt: Long = System.currentTimeMillis()
)
