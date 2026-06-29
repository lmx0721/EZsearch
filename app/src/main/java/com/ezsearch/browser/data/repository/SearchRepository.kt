package com.ezsearch.browser.data.repository

import com.ezsearch.browser.data.local.dao.SearchEngineDao
import com.ezsearch.browser.data.local.entity.SearchEngineEntity
import com.ezsearch.browser.data.model.SearchEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchRepository @Inject constructor(
    private val searchEngineDao: SearchEngineDao
) {
    fun getAllEngines(): Flow<List<SearchEngine>> {
        return searchEngineDao.getAllEngines().map { entities ->
            entities.map { it.toModel() }
        }
    }

    suspend fun getDefaultEngine(): SearchEngine? {
        return searchEngineDao.getDefaultEngine()?.toModel()
    }

    suspend fun setDefaultEngine(id: String) {
        searchEngineDao.clearDefaults()
        searchEngineDao.setDefault(id)
    }

    private fun SearchEngineEntity.toModel() = SearchEngine(
        id = id,
        name = name,
        searchUrl = searchUrl,
        suggestUrl = suggestUrl,
        shortcut = shortcut,
        isDefault = isDefault
    )
}
