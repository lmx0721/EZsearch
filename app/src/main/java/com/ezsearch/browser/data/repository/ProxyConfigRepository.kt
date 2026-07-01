package com.ezsearch.browser.data.repository

import com.ezsearch.browser.data.local.dao.ProxyConfigDao
import com.ezsearch.browser.data.local.entity.ProxyConfigEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProxyConfigRepository @Inject constructor(
    private val proxyConfigDao: ProxyConfigDao
) {
    fun getAllConfigs(): Flow<List<ProxyConfigEntity>> = proxyConfigDao.getAllConfigs()

    suspend fun getEnabledConfig(): ProxyConfigEntity? = proxyConfigDao.getEnabledConfig()

    suspend fun insert(config: ProxyConfigEntity) = proxyConfigDao.insert(config)

    suspend fun update(config: ProxyConfigEntity) = proxyConfigDao.update(config)

    suspend fun deleteById(id: Long) = proxyConfigDao.deleteById(id)

    suspend fun disableAll() = proxyConfigDao.disableAll()

    suspend fun enableById(id: Long) = proxyConfigDao.enableById(id)
}
