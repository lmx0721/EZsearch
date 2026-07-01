package com.ezsearch.browser.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "proxy_configs")
data class ProxyConfigEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val serverAddress: String = "", // e.g. 127.0.0.1:7890
    var subscriptionUrl: String = "", // Clash subscription link
    val configContent: String = "", // JSON content from subscription
    val proxyType: String = "socks5", // socks5, http, https
    val isEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
