package com.ezsearch.browser.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "search_engines")
data class SearchEngineEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val searchUrl: String,
    val suggestUrl: String?,
    val shortcut: String,
    val isDefault: Boolean = false
)
