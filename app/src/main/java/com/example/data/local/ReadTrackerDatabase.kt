package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.ChapterEntry
import com.example.data.model.VolumeEntry
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val status: String,
    val format: String,
    val countVolumes: Boolean,
    val isOngoing: Boolean,
    val manualWords: Int,
    val manualVolumes: Int,
    val totalVolumes: Int?,
    val manualWebChapters: Int,
    val totalWebChapters: Int?,
    val useDetailedVolumes: Boolean,
    val useDetailedChapters: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "volume_entries",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["bookId"])],
)
data class VolumeEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val volumeNumber: Double,
    val wordCount: Int,
)

@Entity(
    tableName = "chapter_entries",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["bookId"])],
)
data class ChapterEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val startChapter: Int,
    val endChapter: Int,
    val wordCount: Int,
    val sortOrder: Int,
)

data class BookWithEntries(
    @Embedded val book: BookEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "bookId",
    )
    val volumes: List<VolumeEntryEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "bookId",
    )
    val chapters: List<ChapterEntryEntity>,
)

fun BookWithEntries.toDomain(): BookItem = BookItem(
    id = book.id,
    title = book.title,
    status = BookStatus.fromNameOrNull(book.status) ?: BookStatus.PLANNED,
    format = BookFormat.fromNameOrNull(book.format) ?: BookFormat.SERIES,
    countVolumes = book.countVolumes,
    isOngoing = book.isOngoing,
    manualWords = book.manualWords,
    manualVolumes = book.manualVolumes,
    totalVolumes = book.totalVolumes,
    manualWebChapters = book.manualWebChapters,
    totalWebChapters = book.totalWebChapters,
    useDetailedVolumes = book.useDetailedVolumes,
    useDetailedChapters = book.useDetailedChapters,
    volumeEntries = volumes
        .sortedBy { it.volumeNumber }
        .map { VolumeEntry(it.id, it.bookId, it.volumeNumber, it.wordCount) },
    chapterEntries = chapters
        .sortedWith(compareBy<ChapterEntryEntity> { it.startChapter }.thenBy { it.endChapter }.thenBy { it.sortOrder })
        .map { ChapterEntry(it.id, it.bookId, it.startChapter, it.endChapter, it.wordCount, it.sortOrder) },
    createdAt = book.createdAt,
    updatedAt = book.updatedAt,
)

fun BookItem.toEntity(): BookEntity = BookEntity(
    id = id,
    title = title,
    status = status.name,
    format = format.name,
    countVolumes = countVolumes,
    isOngoing = isOngoing,
    manualWords = manualWords,
    manualVolumes = manualVolumes,
    totalVolumes = totalVolumes,
    manualWebChapters = manualWebChapters,
    totalWebChapters = totalWebChapters,
    useDetailedVolumes = useDetailedVolumes,
    useDetailedChapters = useDetailedChapters,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

@Dao
interface BookDao {
    @Transaction
    @Query("SELECT * FROM books ORDER BY createdAt DESC")
    fun observeAllBooks(): Flow<List<BookWithEntries>>

    @Transaction
    @Query("SELECT * FROM books WHERE id = :id LIMIT 1")
    fun observeBookById(id: String): Flow<BookWithEntries?>

    @Transaction
    @Query("SELECT * FROM books ORDER BY createdAt DESC")
    suspend fun getAllBooksSnapshot(): List<BookWithEntries>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookEntity)

    @Insert
    suspend fun insertVolumes(entries: List<VolumeEntryEntity>)

    @Insert
    suspend fun insertChapters(entries: List<ChapterEntryEntity>)

    @Query("DELETE FROM volume_entries WHERE bookId = :bookId")
    suspend fun deleteVolumesByBookId(bookId: String)

    @Query("DELETE FROM chapter_entries WHERE bookId = :bookId")
    suspend fun deleteChaptersByBookId(bookId: String)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBookById(bookId: String)

    @Query("DELETE FROM books")
    suspend fun deleteAllBooks()

    @Transaction
    suspend fun upsertBookWithEntries(item: BookItem) {
        insertBook(item.toEntity())
        deleteVolumesByBookId(item.id)
        deleteChaptersByBookId(item.id)
        if (item.volumeEntries.isNotEmpty()) {
            insertVolumes(
                item.volumeEntries.map {
                    VolumeEntryEntity(
                        bookId = item.id,
                        volumeNumber = it.volumeNumber,
                        wordCount = it.wordCount,
                    )
                },
            )
        }
        if (item.chapterEntries.isNotEmpty()) {
            insertChapters(
                item.chapterEntries.mapIndexed { idx, it ->
                    ChapterEntryEntity(
                        bookId = item.id,
                        startChapter = it.startChapter,
                        endChapter = it.endChapter,
                        wordCount = it.wordCount,
                        sortOrder = idx,
                    )
                },
            )
        }
    }

    @Transaction
    suspend fun replaceAll(items: List<BookItem>) {
        deleteAllBooks()
        items.forEach { upsertBookWithEntries(it) }
    }

    @Transaction
    suspend fun mergeAll(items: List<BookItem>) {
        items.forEach { upsertBookWithEntries(it) }
    }
}

@Database(
    entities = [BookEntity::class, VolumeEntryEntity::class, ChapterEntryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ReadTrackerDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    companion object {
        @Volatile
        private var INSTANCE: ReadTrackerDatabase? = null

        fun getInstance(context: Context): ReadTrackerDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReadTrackerDatabase::class.java,
                    "readtracker_lite.db",
                ).build().also { INSTANCE = it }
            }
    }
}
