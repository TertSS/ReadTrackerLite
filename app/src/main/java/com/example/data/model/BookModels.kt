package com.example.data.model

import androidx.compose.runtime.Immutable
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt

private val spaceSymbols = DecimalFormatSymbols(Locale.US).apply {
    groupingSeparator = ' '
}
private val numberFormat = DecimalFormat("#,###", spaceSymbols)

fun formatWordCount(value: Int): String = numberFormat.format(value)

fun formatCountNumber(value: Double): String {
    if (!value.isFinite()) return "0"
    val rounded = round(value).toLong()
    return if (abs(value - rounded.toDouble()) < 1e-6) {
        rounded.toString()
    } else {
        String.format(Locale.US, "%.2f", value)
            .trimEnd('0')
            .trimEnd('.')
    }
}

fun formatMetricNumber(value: Double): String {
    if (!value.isFinite()) return "0"
    val rounded = round(value).toLong()
    return if (abs(value - rounded.toDouble()) < 1e-6) {
        if (rounded in Int.MIN_VALUE..Int.MAX_VALUE) formatWordCount(rounded.toInt()) else rounded.toString()
    } else {
        val rounded2 = round(value * 100.0) / 100.0
        val intPart = rounded2.toLong()
        val fracPart = round((rounded2 - intPart) * 100.0).toInt().coerceIn(0, 99)
        val intStr = if (intPart in Int.MIN_VALUE..Int.MAX_VALUE) {
            formatWordCount(intPart.toInt())
        } else {
            intPart.toString()
        }
        if (fracPart == 0) {
            intStr
        } else {
            "$intStr.${fracPart.toString().padStart(2, '0').trimEnd('0')}"
        }
    }
}

fun sanitizeDecimalInput(raw: String, maxLen: Int = 9): String {
    val sb = StringBuilder()
    var hasDot = false
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if ((ch == '.' || ch == ',') && !hasDot) {
            if (sb.isEmpty()) sb.append('0')
            sb.append('.')
            hasDot = true
        }
        if (sb.length >= maxLen) break
    }
    return sb.toString()
}

fun parseDecimalOrNull(raw: String): Double? {
    val normalized = raw.trim().replace(',', '.')
    if (normalized.isEmpty()) return null
    val parsed = normalized.toDoubleOrNull() ?: return null
    if (!parsed.isFinite()) return null
    return round(parsed * 100.0) / 100.0
}

fun pluralRu(count: Int, one: String, few: String, many: String): String {
    val absCount = abs(count)
    val mod100 = absCount % 100
    val mod10 = absCount % 10
    return when {
        mod100 in 11..14 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
}

fun pluralDecimalRu(value: Double, one: String, few: String, many: String): String {
    val rounded = round(value).toInt()
    return if (abs(value - rounded.toDouble()) < 1e-6) {
        pluralRu(rounded, one, few, many)
    } else {
        few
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
    val volumeNumber: Double,
    val wordCount: Int,
) {
    constructor(
        id: Long = 0,
        bookId: String = "",
        volumeNumber: Int,
        wordCount: Int,
    ) : this(id = id, bookId = bookId, volumeNumber = volumeNumber.toDouble(), wordCount = wordCount)
}

@Immutable
data class ChapterRange(
    val id: Long = 0,
    val bookId: String = "",
    val from: Double,
    val to: Double,
    val wordCount: Int,
    val sortOrder: Int = 0,
) {
    constructor(
        id: Long = 0,
        bookId: String = "",
        from: Int,
        to: Int,
        wordCount: Int,
        sortOrder: Int = 0,
    ) : this(
        id = id,
        bookId = bookId,
        from = from.toDouble(),
        to = to.toDouble(),
        wordCount = wordCount,
        sortOrder = sortOrder,
    )

    val chapterCount: Double
        get() = if (to >= from) (round((to - from + 1.0) * 100.0) / 100.0).coerceAtLeast(0.0) else 0.0

    fun title(): String = if (abs(from - to) < 1e-6) {
        "${formatCountNumber(from)} гл."
    } else {
        "${formatCountNumber(from)}–${formatCountNumber(to)} гл."
    }
}

@Immutable
data class BookItem(
    val id: String,
    val name: String,
    val status: BookStatus = BookStatus.PLANNED,
    val format: BookFormat = BookFormat.SERIES,
    val countVolumes: Boolean = true,
    val ongoing: Boolean = false,
    val totalVolumes: Double? = null,
    val totalChapters: Double? = null,
    val perVolumeMode: Boolean = true,
    val perChapterMode: Boolean = true,
    val manualWords: Int = 0,
    val manualVolumes: Double = 0.0,
    val manualChapters: Double = 0.0,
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
            BookFormat.WEB -> if (perChapterMode) {
                ranges.sumOf { it.wordCount }
            } else {
                manualWords
            }
            BookFormat.SINGLE -> volumes.sumOf { it.wordCount }.let { if (volumes.isEmpty()) manualWords else it }
        }

    val readVolumes: Double
        get() = when (format) {
            BookFormat.SERIES -> if (!countVolumes) {
                0.0
            } else if (perVolumeMode) {
                volumes.size.toDouble()
            } else {
                manualVolumes
            }
            BookFormat.SINGLE -> if (volumes.isNotEmpty()) volumes.size.toDouble() else 1.0
            BookFormat.WEB -> 0.0
        }

    val readChapters: Double
        get() = when (format) {
            BookFormat.WEB -> if (perChapterMode) {
                round(ranges.sumOf { it.chapterCount } * 100.0) / 100.0
            } else {
                manualChapters
            }
            else -> 0.0
        }

    fun progressLabel(): String = when (format) {
        BookFormat.SERIES -> if (!countVolumes) {
            ""
        } else {
            val denom = if (ongoing || totalVolumes == null || totalVolumes <= 0.0) "?" else formatCountNumber(totalVolumes)
            "${formatCountNumber(readVolumes)}/$denom т."
        }
        BookFormat.SINGLE -> {
            val denom = totalVolumes?.takeIf { it > 0.0 }?.let(::formatCountNumber) ?: "1"
            "${formatCountNumber(readVolumes)}/$denom т."
        }
        BookFormat.WEB -> {
            val denom = if (ongoing || totalChapters == null || totalChapters <= 0.0) "?" else formatCountNumber(totalChapters)
            "${formatCountNumber(readChapters)}/$denom гл."
        }
    }

    fun progressFraction(): Float? = when (format) {
        BookFormat.SERIES -> if (!countVolumes || ongoing || totalVolumes == null || totalVolumes <= 0.0) {
            null
        } else {
            (readVolumes.toFloat() / totalVolumes.toFloat()).coerceIn(0f, 1f)
        }
        BookFormat.SINGLE -> {
            val denom = totalVolumes?.takeIf { it > 0.0 } ?: 1.0
            (readVolumes.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
        }
        BookFormat.WEB -> if (ongoing || totalChapters == null || totalChapters <= 0.0) {
            null
        } else {
            (readChapters.toFloat() / totalChapters.toFloat()).coerceIn(0f, 1f)
        }
    }

    companion object {
        fun hasOverlappingRanges(ranges: List<Pair<Double, Double>>): Boolean {
            if (ranges.size < 2) return false
            val sorted = ranges.sortedWith(compareBy<Pair<Double, Double>> { it.first }.thenBy { it.second })
            for (i in 1 until sorted.size) {
                if (sorted[i].first <= sorted[i - 1].second + 1e-6) return true
            }
            return false
        }

        fun countUniqueChapterRanges(ranges: List<Pair<Double, Double>>): Double {
            if (ranges.isEmpty()) return 0.0
            val sorted = ranges
                .filter { it.first > 0.0 && it.second >= it.first }
                .sortedWith(compareBy<Pair<Double, Double>> { it.first }.thenBy { it.second })
            if (sorted.isEmpty()) return 0.0
            var total = 0.0
            var curStart = sorted.first().first
            var curEnd = sorted.first().second
            for (i in 1 until sorted.size) {
                val e = sorted[i]
                if (e.first <= curEnd + 1.0) {
                    curEnd = max(curEnd, e.second)
                } else {
                    total += curEnd - curStart + 1.0
                    curStart = e.first
                    curEnd = e.second
                }
            }
            total += curEnd - curStart + 1.0
            return round(total * 100.0) / 100.0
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
    val totalVolumes: Double? = null,
    val totalChapters: Double? = null,
    val totalWords: Int = 0,
    val readVolumes: Double = 0.0,
    val readChapters: Double = 0.0,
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
