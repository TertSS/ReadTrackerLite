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
import com.example.data.model.ChapterRange
import com.example.data.model.VolumeEntry
import com.example.data.model.formatCountNumber
import com.example.data.model.formatWordCount
import kotlinx.coroutines.flow.Flow
import kotlin.math.round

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
    val manualVolumes: Double,
    val totalVolumes: Double?,
    val manualWebChapters: Double,
    val totalWebChapters: Double?,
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
    val startChapter: Double,
    val endChapter: Double,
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

fun BookWithEntries.toDomain(): BookItem {
    val parsedFormat = BookFormat.fromKeyOrLegacy(book.format) ?: BookFormat.SERIES
    val parsedStatus = BookStatus.fromKeyOrLegacy(book.status) ?: BookStatus.PLANNED
    val mappedVolumes = volumes
        .sortedBy { it.volumeNumber }
        .mapIndexed { idx, it ->
            VolumeEntry(
                id = it.id,
                bookId = it.bookId,
                volumeNumber = it.volumeNumber.takeIf { n -> n.isFinite() && n >= 0.0 } ?: (idx + 1).toDouble(),
                wordCount = it.wordCount.coerceAtLeast(0),
            )
        }
    val mappedRanges = chapters
        .sortedWith(compareBy<ChapterEntryEntity> { it.startChapter }.thenBy { it.endChapter }.thenBy { it.sortOrder })
        .map {
            val from = it.startChapter.takeIf { n -> n.isFinite() && n > 0.0 } ?: 1.0
            val to = it.endChapter.takeIf { n -> n.isFinite() }?.coerceAtLeast(from) ?: from
            ChapterRange(
                id = it.id,
                bookId = it.bookId,
                from = from,
                to = to,
                wordCount = it.wordCount.coerceAtLeast(0),
                sortOrder = it.sortOrder,
            )
        }

    // Automatic v1 -> v2 normalization so legacy manual entries work seamlessly in v2
    val normalizedVolumes = when (parsedFormat) {
        BookFormat.SINGLE -> if (mappedVolumes.isNotEmpty()) {
            listOf(mappedVolumes.first().copy(volumeNumber = 1.0))
        } else {
            listOf(VolumeEntry(bookId = book.id, volumeNumber = 1.0, wordCount = book.manualWords.coerceAtLeast(0)))
        }
        BookFormat.SERIES -> mappedVolumes
        BookFormat.WEB -> emptyList()
    }

    val perChapterMode = if (parsedFormat == BookFormat.WEB) {
        book.useDetailedChapters || (mappedRanges.isNotEmpty() && book.manualWords == 0 && book.manualWebChapters == 0.0)
    } else {
        true
    }

    val normalizedRanges = when (parsedFormat) {
        BookFormat.WEB -> if (!perChapterMode) {
            emptyList()
        } else if (mappedRanges.isNotEmpty()) {
            mappedRanges
        } else if (book.manualWebChapters > 0.0 || book.manualWords > 0) {
            listOf(
                ChapterRange(
                    bookId = book.id,
                    from = 1.0,
                    to = book.manualWebChapters.coerceAtLeast(1.0),
                    wordCount = book.manualWords.coerceAtLeast(0),
                    sortOrder = 0,
                ),
            )
        } else {
            emptyList()
        }
        else -> emptyList()
    }

    val perVolumeMode = if (parsedFormat == BookFormat.SERIES) {
        book.useDetailedVolumes || (normalizedVolumes.isNotEmpty() && book.manualWords == 0 && book.manualVolumes == 0.0)
    } else {
        true
    }

    return BookItem(
        id = book.id,
        name = book.title,
        status = parsedStatus,
        format = parsedFormat,
        countVolumes = if (parsedFormat == BookFormat.SERIES) book.countVolumes else parsedFormat == BookFormat.SINGLE,
        ongoing = if (parsedFormat == BookFormat.SINGLE) false else book.isOngoing,
        totalVolumes = if (parsedFormat == BookFormat.SINGLE) (book.totalVolumes ?: 1.0) else book.totalVolumes,
        totalChapters = book.totalWebChapters,
        perVolumeMode = perVolumeMode,
        perChapterMode = perChapterMode,
        manualWords = book.manualWords.coerceAtLeast(0),
        manualVolumes = book.manualVolumes.coerceAtLeast(0.0),
        manualChapters = if (parsedFormat == BookFormat.WEB && !perChapterMode) {
            book.manualWebChapters.coerceAtLeast(0.0)
        } else {
            0.0
        },
        volumes = normalizedVolumes,
        ranges = normalizedRanges,
        createdAt = book.createdAt,
        updatedAt = book.updatedAt,
    )
}

fun BookItem.toEntity(): BookEntity = BookEntity(
    id = id,
    title = name,
    status = status.key,
    format = format.key,
    countVolumes = countVolumes,
    isOngoing = ongoing,
    manualWords = manualWords,
    manualVolumes = manualVolumes,
    totalVolumes = totalVolumes,
    manualWebChapters = if (format == BookFormat.WEB && !perChapterMode) manualChapters else readChapters,
    totalWebChapters = totalChapters,
    useDetailedVolumes = perVolumeMode,
    useDetailedChapters = if (format == BookFormat.WEB) perChapterMode else true,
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
    val manualVolumes: Double,
    val totalVolumes: Double?,
    val manualWebChapters: Double,
    val totalWebChapters: Double?,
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
    val startChapter: Double,
    val endChapter: Double,
)

fun BookSummaryRow.toSummary(
    chapterRanges: List<Pair<Double, Double>>,
    formatNumber: (Int) -> String = ::formatWordCount,
): BookSummary {
    val parsedStatus = BookStatus.fromKeyOrLegacy(status) ?: BookStatus.PLANNED
    val parsedFormat = BookFormat.fromKeyOrLegacy(format) ?: BookFormat.SERIES
    val hasDetailedRanges = chapterRanges.isNotEmpty()
    val useChapterRanges = parsedFormat == BookFormat.WEB &&
        (useDetailedChapters || (hasDetailedRanges && manualWords == 0 && manualWebChapters == 0.0))
    val effWords = when (parsedFormat) {
        BookFormat.WEB -> if (useChapterRanges && (hasDetailedRanges || useDetailedChapters)) detailedChapterWords else manualWords
        BookFormat.SINGLE -> if (detailedVolumeCount > 0) detailedVolumeWords else manualWords
        BookFormat.SERIES -> if (countVolumes && (useDetailedVolumes || (detailedVolumeCount > 0 && manualWords == 0 && manualVolumes == 0.0))) {
            detailedVolumeWords
        } else {
            manualWords
        }
    }
    val effVolumes = when (parsedFormat) {
        BookFormat.WEB -> 0.0
        BookFormat.SINGLE -> if (detailedVolumeCount > 0) detailedVolumeCount.toDouble() else 1.0
        BookFormat.SERIES -> if (!countVolumes) {
            0.0
        } else if (useDetailedVolumes || (detailedVolumeCount > 0 && manualWords == 0 && manualVolumes == 0.0)) {
            detailedVolumeCount.toDouble()
        } else {
            manualVolumes
        }
    }
    val effChapters = when (parsedFormat) {
        BookFormat.WEB -> if (useChapterRanges && hasDetailedRanges) {
            round(chapterRanges.sumOf { (it.second - it.first + 1.0).coerceAtLeast(0.0) } * 100.0) / 100.0
        } else {
            manualWebChapters
        }
        else -> 0.0
    }
    val effTotalVolumes = if (parsedFormat == BookFormat.SINGLE) (totalVolumes ?: 1.0) else totalVolumes
    val pLabel = when (parsedFormat) {
        BookFormat.SERIES -> if (!countVolumes) {
            ""
        } else {
            val denom = if (isOngoing || effTotalVolumes == null || effTotalVolumes <= 0.0) "?" else formatCountNumber(effTotalVolumes)
            "${formatCountNumber(effVolumes)}/$denom т."
        }
        BookFormat.SINGLE -> {
            val denom = effTotalVolumes?.takeIf { it > 0.0 }?.let(::formatCountNumber) ?: "1"
            "${formatCountNumber(effVolumes)}/$denom т."
        }
        BookFormat.WEB -> {
            val denom = if (isOngoing || totalWebChapters == null || totalWebChapters <= 0.0) "?" else formatCountNumber(totalWebChapters)
            "${formatCountNumber(effChapters)}/$denom гл."
        }
    }
    return BookSummary(
        id = id,
        name = title,
        status = parsedStatus,
        format = parsedFormat,
        countVolumes = if (parsedFormat == BookFormat.SERIES) countVolumes else parsedFormat == BookFormat.SINGLE,
        ongoing = if (parsedFormat == BookFormat.SINGLE) false else isOngoing,
        totalVolumes = effTotalVolumes,
        totalChapters = totalWebChapters,
        totalWords = effWords.coerceAtLeast(0),
        readVolumes = effVolumes.coerceAtLeast(0.0),
        readChapters = effChapters.coerceAtLeast(0.0),
        createdAt = createdAt,
        updatedAt = updatedAt,
        formattedWords = formatNumber(effWords.coerceAtLeast(0)),
        progressLabel = pLabel,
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
        WHERE UPPER(b.format) = 'WEB'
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
        if (item.volumes.isNotEmpty()) {
            insertVolumes(
                item.volumes.map {
                    VolumeEntryEntity(
                        bookId = item.id,
                        volumeNumber = it.volumeNumber,
                        wordCount = it.wordCount,
                    )
                },
            )
        }
        if (item.ranges.isNotEmpty()) {
            insertChapters(
                item.ranges.mapIndexed { idx, it ->
                    ChapterEntryEntity(
                        bookId = item.id,
                        startChapter = it.from,
                        endChapter = it.to,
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
}

@Database(
    entities = [BookEntity::class, VolumeEntryEntity::class, ChapterEntryEntity::class],
    version = 3,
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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `books_new` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `format` TEXT NOT NULL,
                        `countVolumes` INTEGER NOT NULL,
                        `isOngoing` INTEGER NOT NULL,
                        `manualWords` INTEGER NOT NULL,
                        `manualVolumes` REAL NOT NULL,
                        `totalVolumes` REAL,
                        `manualWebChapters` REAL NOT NULL,
                        `totalWebChapters` REAL,
                        `useDetailedVolumes` INTEGER NOT NULL,
                        `useDetailedChapters` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `books_new` (
                        `id`, `title`, `status`, `format`, `countVolumes`, `isOngoing`,
                        `manualWords`, `manualVolumes`, `totalVolumes`, `manualWebChapters`,
                        `totalWebChapters`, `useDetailedVolumes`, `useDetailedChapters`,
                        `createdAt`, `updatedAt`
                    )
                    SELECT
                        `id`, `title`, `status`, `format`, `countVolumes`, `isOngoing`,
                        `manualWords`, CAST(`manualVolumes` AS REAL), CAST(`totalVolumes` AS REAL),
                        CAST(`manualWebChapters` AS REAL), CAST(`totalWebChapters` AS REAL),
                        `useDetailedVolumes`, `useDetailedChapters`, `createdAt`, `updatedAt`
                    FROM `books`
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `books`")
                db.execSQL("ALTER TABLE `books_new` RENAME TO `books`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_books_status` ON `books` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_books_createdAt` ON `books` (`createdAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chapter_entries_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookId` TEXT NOT NULL,
                        `startChapter` REAL NOT NULL,
                        `endChapter` REAL NOT NULL,
                        `wordCount` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `chapter_entries_new` (
                        `id`, `bookId`, `startChapter`, `endChapter`, `wordCount`, `sortOrder`
                    )
                    SELECT
                        `id`, `bookId`, CAST(`startChapter` AS REAL), CAST(`endChapter` AS REAL), `wordCount`, `sortOrder`
                    FROM `chapter_entries`
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `chapter_entries`")
                db.execSQL("ALTER TABLE `chapter_entries_new` RENAME TO `chapter_entries`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chapter_entries_bookId` ON `chapter_entries` (`bookId`)")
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
