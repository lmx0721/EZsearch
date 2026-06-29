package com.ezsearch.browser.data.repository

import com.ezsearch.browser.data.local.dao.BookmarkDao
import com.ezsearch.browser.data.local.entity.BookmarkEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookmarkRepository @Inject constructor(
    private val bookmarkDao: BookmarkDao
) {
    fun getAllBookmarks(): Flow<List<BookmarkEntity>> = bookmarkDao.getAllBookmarks()

    suspend fun addBookmark(title: String, url: String) {
        bookmarkDao.insertBookmark(BookmarkEntity(title = title, url = url))
    }

    suspend fun removeBookmark(bookmark: BookmarkEntity) {
        bookmarkDao.deleteBookmark(bookmark)
    }

    suspend fun removeBookmarkByUrl(url: String) {
        bookmarkDao.deleteByUrl(url)
    }

    suspend fun isBookmarked(url: String): Boolean = bookmarkDao.isBookmarked(url)

    suspend fun toggleBookmark(title: String, url: String): Boolean {
        return if (isBookmarked(url)) {
            removeBookmarkByUrl(url)
            false
        } else {
            addBookmark(title, url)
            true
        }
    }
}
