package com.example.data.repository

import com.example.data.local.BookDao
import com.example.data.local.toDomain
import com.example.data.local.toSummary
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.model.formatWordCount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class LibraryRepository(private val bookDao: BookDao) {
    val bookSummariesFlow: Flow<List<BookSummary>> = bookDao.observeBookSummaries()
        .map { rows ->
            val hasWeb = rows.any { BookFormat.fromKeyOrLegacy(it.format) == BookFormat.WEB }
            val rangesByBook = if (hasWeb) {
                bookDao.getDetailedChapterRangesSnapshot()
                    .groupBy({ it.bookId }, { it.startChapter to it.endChapter })
            } else {
                emptyMap()
            }
            rows.map { row ->
                row.toSummary(rangesByBook[row.id].orEmpty(), ::formatWordCount)
            }
        }
        .flowOn(Dispatchers.Default)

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

    suspend fun updateBookStatus(id: String, status: BookStatus) {
        bookDao.updateBookStatus(id, status.key, System.currentTimeMillis())
    }

    suspend fun deleteBook(id: String) {
        bookDao.deleteBookById(id)
    }

    suspend fun replaceAllBooks(books: List<BookItem>) {
        bookDao.replaceAll(books)
    }
}
