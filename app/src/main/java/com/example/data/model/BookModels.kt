package com.example.data.model

import androidx.compose.runtime.Immutable
import kotlin.math.max

enum class BookStatus(
    val label: String,
    val sortPriority: Int,
    val flutterIndex: Int,
) {
    PLANNED("В планах", 0, 0),
    READING("Читаю", 1, 1),
    PAUSED("На паузе", 2, 2),
    COMPLETED("Завершено", 3, 3),
    DROPPED("Брошено", 2, 4);

    companion object {
        fun fromFlutterIndex(idx: Int): BookStatus =
            entries.firstOrNull { it.flutterIndex == idx } ?: PLANNED

        fun fromNameOrNull(name: String): BookStatus? =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}

enum class LibraryTab(val label: String, val status: BookStatus?) {
    ALL("Все", null),
    READING("Читаю", BookStatus.READING),
    PLANNED("В планах", BookStatus.PLANNED),
    COMPLETED("Завершено", BookStatus.COMPLETED),
    PAUSED("На паузе", BookStatus.PAUSED),
    DROPPED("Брошено", BookStatus.DROPPED);

    companion object {
        fun fromName(name: String?): LibraryTab =
            entries.firstOrNull { it.name == name } ?: ALL
    }
}

enum class BookFormat(
    val badgeLabel: String,
    val fullLabel: String,
    val analyticsLabel: String,
) {
    SERIES("Серия", "Серии", "Серии"),
    WEB("Веб", "Веб", "Веб-новеллы"),
    SINGLE("Сингл", "Одиночный том", "Синглы");

    companion object {
        fun fromNameOrNull(name: String): BookFormat? =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}

@Immutable
data class VolumeEntry(
    val id: Long = 0,
    val bookId: String = "",
    val volumeNumber: Double,
    val wordCount: Int,
)

@Immutable
data class ChapterEntry(
    val id: Long = 0,
    val bookId: String = "",
    val startChapter: Int,
    val endChapter: Int,
    val wordCount: Int,
    val sortOrder: Int = 0,
) {
    val isRange: Boolean get() = endChapter > startChapter

    fun tileTitle(): String = if (isRange) {
        "Гл. $startChapter–$endChapter"
    } else {
        "Гл. $startChapter"
    }
}

@Immutable
data class BookItem(
    val id: String,
    val title: String,
    val status: BookStatus,
    val format: BookFormat,
    val countVolumes: Boolean = true,
    val isOngoing: Boolean = false,
    val manualWords: Int = 0,
    val manualVolumes: Int = 0,
    val totalVolumes: Int? = null,
    val manualWebChapters: Int = 0,
    val totalWebChapters: Int? = null,
    val useDetailedVolumes: Boolean = false,
    val useDetailedChapters: Boolean = false,
    val volumeEntries: List<VolumeEntry> = emptyList(),
    val chapterEntries: List<ChapterEntry> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val effectiveWords: Int
        get() = when {
            format == BookFormat.WEB && useDetailedChapters -> chapterEntries.sumOf { it.wordCount }
            format != BookFormat.WEB && useDetailedVolumes -> volumeEntries.sumOf { it.wordCount }
            else -> manualWords
        }

    val effectiveVolumes: Int
        get() = when {
            format == BookFormat.WEB -> 0
            !countVolumes -> 0
            useDetailedVolumes -> volumeEntries.size
            else -> manualVolumes
        }

    val effectiveWebChapters: Int
        get() = when {
            format != BookFormat.WEB -> 0
            useDetailedChapters -> countUniqueChapters(chapterEntries)
            else -> manualWebChapters
        }

    fun progressFraction(): Float? = when {
        format == BookFormat.WEB && totalWebChapters != null && totalWebChapters > 0 ->
            (effectiveWebChapters.toFloat() / totalWebChapters.toFloat()).coerceIn(0f, 1f)
        format != BookFormat.WEB && countVolumes && totalVolumes != null && totalVolumes > 0 ->
            (effectiveVolumes.toFloat() / totalVolumes.toFloat()).coerceIn(0f, 1f)
        else -> null
    }

    fun volumeLabel(): String {
        if (format == BookFormat.WEB || !countVolumes) return ""
        val v = effectiveVolumes
        return when {
            isOngoing -> "$v/? т."
            totalVolumes != null && totalVolumes > 0 -> "$v/$totalVolumes т."
            else -> "$v т."
        }
    }

    fun chapterLabel(): String {
        if (format != BookFormat.WEB) return ""
        val c = effectiveWebChapters
        return when {
            isOngoing -> "$c/? гл."
            totalWebChapters != null && totalWebChapters > 0 -> "$c/$totalWebChapters гл."
            else -> "$c гл."
        }
    }

    companion object {
        fun countUniqueChapters(entries: List<ChapterEntry>): Int {
            if (entries.isEmpty()) return 0
            val sorted = entries
                .filter { it.startChapter > 0 && it.endChapter >= it.startChapter }
                .sortedWith(compareBy<ChapterEntry> { it.startChapter }.thenBy { it.endChapter })
            if (sorted.isEmpty()) return 0
            var total = 0
            var curStart = sorted.first().startChapter
            var curEnd = sorted.first().endChapter
            for (i in 1 until sorted.size) {
                val e = sorted[i]
                if (e.startChapter <= curEnd + 1) {
                    curEnd = max(curEnd, e.endChapter)
                } else {
                    total += curEnd - curStart + 1
                    curStart = e.startChapter
                    curEnd = e.endChapter
                }
            }
            total += curEnd - curStart + 1
            return total
        }
    }
}
