package com.example.data.model

import androidx.compose.runtime.Immutable
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.max

private val spaceSymbols = DecimalFormatSymbols(Locale.US).apply {
    groupingSeparator = ' '
}
private val numberFormat = DecimalFormat("#,###", spaceSymbols)

fun formatWordCount(value: Int): String = numberFormat.format(value)

fun pluralRu(count: Int, one: String, few: String, many: String): String {
    val absCount = kotlin.math.abs(count)
    val mod100 = absCount % 100
    val mod10 = absCount % 10
    return when {
        mod100 in 11..14 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
}

enum class BookStatus(
    val key: String,
    val label: String,
    val legacyIndex: Int,
) {
    PLANNED("planned", "В планах", 0),
    READING("reading", "Читаю", 1),
    PAUSED("paused", "На паузе", 2),
    DONE("done", "Завершено", 3),
    DROPPED("dropped", "Брошено", 4);

    companion object {
        fun fromKeyOrLegacy(raw: String?): BookStatus? {
            if (raw.isNullOrBlank()) return null
            val norm = raw.trim().lowercase()
            return when (norm) {
                "planned" -> PLANNED
                "reading" -> READING
                "paused" -> PAUSED
                "done", "completed" -> DONE
                "dropped" -> DROPPED
                else -> null
            }
        }

        fun fromLegacyIndex(idx: Int): BookStatus =
            entries.firstOrNull { it.legacyIndex == idx } ?: PLANNED
    }
}

enum class LibraryTab(val label: String, val status: BookStatus?) {
    ALL("Все", null),
    READING("Читаю", BookStatus.READING),
    PLANNED("В планах", BookStatus.PLANNED),
    PAUSED("На паузе", BookStatus.PAUSED),
    DONE("Завершено", BookStatus.DONE),
    DROPPED("Брошено", BookStatus.DROPPED);

    companion object {
        fun fromName(name: String?): LibraryTab =
            entries.firstOrNull { it.name == name } ?: ALL
    }
}

enum class BookFormat(
    val key: String,
    val label: String,
    val detailLabel: String,
    val sectionLabel: String,
) {
    SERIES("series", "Серия", "серия", "Серии"),
    WEB("web", "Веб", "веб", "Веб"),
    SINGLE("single", "Одиночный том", "одиночный том", "Одиночные");

    companion object {
        fun fromKeyOrLegacy(raw: String?): BookFormat? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) || it.name.equals(raw.trim(), ignoreCase = true) }
        }
    }
}

@Immutable
data class VolumeEntry(
    val id: Long = 0,
    val bookId: String = "",
    val volumeNumber: Int,
    val wordCount: Int,
)

@Immutable
data class ChapterRange(
    val id: Long = 0,
    val bookId: String = "",
    val from: Int,
    val to: Int,
    val wordCount: Int,
    val sortOrder: Int = 0,
) {
    val chapterCount: Int get() = (to - from + 1).coerceAtLeast(0)

    fun title(): String = "$from–$to гл."
}

@Immutable
data class BookItem(
    val id: String,
    val name: String,
    val status: BookStatus = BookStatus.PLANNED,
    val format: BookFormat = BookFormat.SERIES,
    val countVolumes: Boolean = true,
    val ongoing: Boolean = false,
    val totalVolumes: Int? = null,
    val totalChapters: Int? = null,
    val perVolumeMode: Boolean = true,
    val manualWords: Int = 0,
    val manualVolumes: Int = 0,
    val volumes: List<VolumeEntry> = emptyList(),
    val ranges: List<ChapterRange> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val totalWords: Int
        get() = when (format) {
            BookFormat.SERIES -> if (countVolumes && perVolumeMode) {
                volumes.sumOf { it.wordCount }
            } else {
                manualWords
            }
            BookFormat.WEB -> ranges.sumOf { it.wordCount }
            BookFormat.SINGLE -> volumes.sumOf { it.wordCount }.let { if (volumes.isEmpty()) manualWords else it }
        }

    val readVolumes: Int
        get() = when (format) {
            BookFormat.SERIES -> if (!countVolumes) {
                0
            } else if (perVolumeMode) {
                volumes.size
            } else {
                manualVolumes
            }
            BookFormat.SINGLE -> if (volumes.isNotEmpty()) volumes.size else 1
            BookFormat.WEB -> 0
        }

    val readChapters: Int
        get() = when (format) {
            BookFormat.WEB -> ranges.sumOf { (it.to - it.from + 1).coerceAtLeast(0) }
            else -> 0
        }

    fun progressLabel(): String = when (format) {
        BookFormat.SERIES -> if (!countVolumes) {
            ""
        } else {
            val denom = if (ongoing || totalVolumes == null || totalVolumes <= 0) "?" else totalVolumes.toString()
            "$readVolumes/$denom т."
        }
        BookFormat.SINGLE -> {
            val denom = totalVolumes?.takeIf { it > 0 }?.toString() ?: "1"
            "$readVolumes/$denom т."
        }
        BookFormat.WEB -> {
            val denom = if (ongoing || totalChapters == null || totalChapters <= 0) "?" else totalChapters.toString()
            "$readChapters/$denom гл."
        }
    }

    fun progressFraction(): Float? = when (format) {
        BookFormat.SERIES -> if (!countVolumes || ongoing || totalVolumes == null || totalVolumes <= 0) {
            null
        } else {
            (readVolumes.toFloat() / totalVolumes.toFloat()).coerceIn(0f, 1f)
        }
        BookFormat.SINGLE -> {
            val denom = totalVolumes?.takeIf { it > 0 } ?: 1
            (readVolumes.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
        }
        BookFormat.WEB -> if (ongoing || totalChapters == null || totalChapters <= 0) {
            null
        } else {
            (readChapters.toFloat() / totalChapters.toFloat()).coerceIn(0f, 1f)
        }
    }

    companion object {
        fun hasOverlappingRanges(ranges: List<Pair<Int, Int>>): Boolean {
            if (ranges.size < 2) return false
            val sorted = ranges.sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
            for (i in 1 until sorted.size) {
                if (sorted[i].first <= sorted[i - 1].second) return true
            }
            return false
        }

        fun countUniqueChapterRanges(ranges: List<Pair<Int, Int>>): Int {
            if (ranges.isEmpty()) return 0
            val sorted = ranges
                .filter { it.first > 0 && it.second >= it.first }
                .sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
            if (sorted.isEmpty()) return 0
            var total = 0
            var curStart = sorted.first().first
            var curEnd = sorted.first().second
            for (i in 1 until sorted.size) {
                val e = sorted[i]
                if (e.first <= curEnd + 1) {
                    curEnd = max(curEnd, e.second)
                } else {
                    total += curEnd - curStart + 1
                    curStart = e.first
                    curEnd = e.second
                }
            }
            total += curEnd - curStart + 1
            return total
        }
    }
}

@Immutable
data class BookSummary(
    val id: String,
    val name: String,
    val status: BookStatus,
    val format: BookFormat,
    val countVolumes: Boolean = true,
    val ongoing: Boolean = false,
    val totalVolumes: Int? = null,
    val totalChapters: Int? = null,
    val totalWords: Int = 0,
    val readVolumes: Int = 0,
    val readChapters: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val formattedWords: String = "",
    val progressLabel: String = "",
)

fun BookItem.toSummary(formattedWordsStr: String = formatWordCount(totalWords)): BookSummary =
    BookSummary(
        id = id,
        name = name,
        status = status,
        format = format,
        countVolumes = countVolumes,
        ongoing = ongoing,
        totalVolumes = totalVolumes,
        totalChapters = totalChapters,
        totalWords = totalWords,
        readVolumes = readVolumes,
        readChapters = readChapters,
        createdAt = createdAt,
        updatedAt = updatedAt,
        formattedWords = formattedWordsStr,
        progressLabel = progressLabel(),
    )
