package com.ezsearch.browser.engine.adblock

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdBlocker @Inject constructor() {

    private val blockedDomains = listOf(
        "doubleclick.net",
        "googleadservices.com",
        "googlesyndication.com",
        "adservice.google.com",
        "adservice.google.cn",
        "google-analytics.com",
        "googletagmanager.com",
        "facebook.com/tr",
        "adsrvr.org",
        "adsymptotic.com",
        "adnxs.com",
        "adzerk.net",
        "taboola.com",
        "outbrain.com",
        "popads.net",
        "advertising.com",
        "scorecardresearch.com",
        "criteo.com",
        "criteo.net",
        "casalemedia.com",
        "openx.net",
        "pubmatic.com",
        "rubiconproject.com",
        "sovrn.com",
        "moatads.com",
        "amazon-adsystem.com",
        "baidustatic.com",
        "bdstatic.com",
        "cpro.baidu.com",
        "pos.baidu.com",
        "cb.baidu.com",
        "eiv.baidu.com",
        "dlswbr.baidu.com"
    )

    private val _totalBlocked = MutableStateFlow(0L)
    val totalBlocked: StateFlow<Long> = _totalBlocked.asStateFlow()

    private val _sessionBlocked = MutableStateFlow(0L)
    val sessionBlocked: StateFlow<Long> = _sessionBlocked.asStateFlow()

    fun shouldBlock(url: String): Boolean {
        if (url.isBlank()) return false
        val blocked = blockedDomains.any { domain ->
            url.contains(domain, ignoreCase = true)
        }
        if (blocked) {
            _totalBlocked.value++
            _sessionBlocked.value++
        }
        return blocked
    }

    fun resetSessionCount() {
        _sessionBlocked.value = 0
    }
}
