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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.model.ChapterEntry
import com.example.data.model.VolumeEntry
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "books",
    indices = [
        Index(value = ["status"]),
        Index(value = ["createdAt"]),
    ],
)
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

data class BookSummaryRow(
    val id: String,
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
    val detailedVolumeCount: Int,
    val detailedVolumeWords: Int,
    val detailedChapterWords: Int,
)

data class ChapterRangeRow(
    val bookId: String,
    val startChapter: Int,
    val endChapter: Int,
)

fun BookSummaryRow.toSummary(
    chapterRanges: List<Pair<Int, Int>>,
    formatNumber: (Int) -> String,
): BookSummary {
    val parsedStatus = BookStatus.fromNameOrNull(status) ?: BookStatus.PLANNED
    val parsedFormat = BookFormat.fromNameOrNull(format) ?: BookFormat.SERIES
    val effWords = when {
        parsedFormat == BookFormat.WEB && useDetailedChapters -> detailedChapterWords
        parsedFormat != BookFormat.WEB && useDetailedVolumes -> detailedVolumeWords
        else -> manualWords
    }
    val effVolumes = when {
        parsedFormat == BookFormat.WEB -> 0
        !countVolumes -> 0
        useDetailedVolumes -> detailedVolumeCount
        else -> manualVolumes
    }
    val effChapters = when {
        parsedFormat != BookFormat.WEB -> 0
        useDetailedChapters -> BookItem.countUniqueChapterRanges(chapterRanges)
        else -> manualWebChapters
    }
    val vLabel = if (parsedFormat == BookFormat.WEB || !countVolumes) {
        ""
    } else {
        when {
            isOngoing -> "$effVolumes/? т."
            totalVolumes != null && totalVolumes > 0 -> "$effVolumes/$totalVolumes т."
            else -> "$effVolumes т."
        }
    }
    val cLabel = if (parsedFormat != BookFormat.WEB) {
        ""
    } else {
        when {
            isOngoing -> "$effChapters/? гл."
            totalWebChapters != null && totalWebChapters > 0 -> "$effChapters/$totalWebChapters гл."
            else -> "$effChapters гл."
        }
    }
    val formattedWords = formatNumber(effWords)
    val mLine = buildList {
        add("$formattedWords сл.")
        if (vLabel.isNotEmpty()) add(vLabel)
        if (parsedFormat == BookFormat.WEB && cLabel.isNotEmpty()) add(cLabel)
    }.joinToString("  ·  ")
    val secStat = when {
        parsedFormat == BookFormat.WEB -> cLabel
        countVolumes -> vLabel
        else -> ""
    }
    return BookSummary(
        id = id,
        title = title,
        status = parsedStatus,
        format = parsedFormat,
        countVolumes = countVolumes,
        isOngoing = isOngoing,
        totalVolumes = totalVolumes,
        totalWebChapters = totalWebChapters,
        effectiveWords = effWords,
        effectiveVolumes = effVolumes,
        effectiveWebChapters = effChapters,
        createdAt = createdAt,
        updatedAt = updatedAt,
        formattedWords = formattedWords,
        volumeLabel = vLabel,
        chapterLabel = cLabel,
        metricsLine = mLine,
        secondaryStat = secStat,
    )
}

@Dao
interface BookDao {
    @Query(
        """
        SELECT b.id, b.title, b.status, b.format, b.countVolumes, b.isOngoing,
               b.manualWords, b.manualVolumes, b.totalVolumes, b.manualWebChapters,
               b.totalWebChapters, b.useDetailedVolumes, b.useDetailedChapters,
               b.createdAt, b.updatedAt,
               COALESCE(v.volCount, 0) AS detailedVolumeCount,
               COALESCE(v.volWords, 0) AS detailedVolumeWords,
               COALESCE(c.chapWords, 0) AS detailedChapterWords
        FROM books b
        LEFT JOIN (
            SELECT bookId, COUNT(*) AS volCount, COALESCE(SUM(wordCount), 0) AS volWords
            FROM volume_entries GROUP BY bookId
        ) v ON v.bookId = b.id
        LEFT JOIN (
            SELECT bookId, COALESCE(SUM(wordCount), 0) AS chapWords
            FROM chapter_entries GROUP BY bookId
        ) c ON c.bookId = b.id
        ORDER BY b.createdAt DESC
        """,
    )
    fun observeBookSummaries(): Flow<List<BookSummaryRow>>

    @Query(
        """
        SELECT c.bookId, c.startChapter, c.endChapter
        FROM chapter_entries c
        INNER JOIN books b ON b.id = c.bookId
        WHERE b.format = 'WEB' AND b.useDetailedChapters = 1
        ORDER BY c.bookId, c.startChapter, c.endChapter
        """,
    )
    suspend fun getDetailedChapterRangesSnapshot(): List<ChapterRangeRow>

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

    @Query("UPDATE books SET status = :status, updatedAt = :updatedAt WHERE id = :bookId")
    suspend fun updateBookStatus(bookId: String, status: String, updatedAt: Long)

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
    version = 2,
    exportSchema = false,
)
abstract class ReadTrackerDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_books_status` ON `books` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_books_createdAt` ON `books` (`createdAt`)")
            }
        }

        @Volatile
        private var INSTANCE: ReadTrackerDatabase? = null

        fun getInstance(context: Context): ReadTrackerDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReadTrackerDatabase::class.java,
                    "readtracker_lite.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
