package com.example.data.repository

import com.example.data.local.BookDao
import com.example.data.local.toDomain
import com.example.data.model.BookItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class LibraryRepository(private val bookDao: BookDao) {
    val booksFlow: Flow<List<BookItem>> = bookDao.observeAllBooks()
        .map { list -> list.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    fun observeBook(id: String): Flow<BookItem?> =
        bookDao.observeBookById(id)
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    suspend fun getAllSnapshot(): List<BookItem> =
        bookDao.getAllBooksSnapshot().map { it.toDomain() }

    suspend fun saveBook(book: BookItem) {
        bookDao.upsertBookWithEntries(book)
    }

    suspend fun deleteBook(id: String) {
        bookDao.deleteBookById(id)
    }

    suspend fun importBooks(books: List<BookItem>, merge: Boolean) {
        if (merge) {
            bookDao.mergeAll(books)
        } else {
            bookDao.replaceAll(books)
        }
    }
}
