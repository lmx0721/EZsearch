package com.ezsearch.browser.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "keyword_cloud")
data class KeywordCloudEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val keyword: String,
    val source: String = "url", // "url" or "tab"
    val count: Int = 1,
    val date: String = "", // yyyy-MM-dd format
    val createdAt: Long = System.currentTimeMillis()
)
