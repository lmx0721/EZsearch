package com.ezsearch.browser.data.repository

import com.ezsearch.browser.data.local.dao.PasswordDao
import com.ezsearch.browser.data.local.entity.PasswordEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PasswordRepository @Inject constructor(
    private val passwordDao: PasswordDao
) {
    fun getAllPasswords(): Flow<List<PasswordEntity>> = passwordDao.getAllPasswords()

    suspend fun getPasswordForDomain(domain: String): PasswordEntity? =
        passwordDao.getPasswordForDomain(domain)

    suspend fun savePassword(domain: String, username: String, password: String) {
        passwordDao.insertPassword(PasswordEntity(
            domain = domain,
            username = username,
            password = password
        ))
    }

    suspend fun deleteById(id: Long) = passwordDao.deleteById(id)

    suspend fun clearAllPasswords() = passwordDao.clearAllPasswords()
}
