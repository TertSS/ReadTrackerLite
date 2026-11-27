package com.example

import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.ChapterEntry
import com.example.data.model.LibraryTab
import com.example.data.model.VolumeEntry
import com.example.data.settings.AppSettings
import com.example.data.settings.CardStyle
import com.example.data.settings.DefaultColors
import com.example.data.settings.StatsMode
import com.example.data.settings.StatusDividerPosition
import com.example.data.settings.WordsCardStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadTrackerLogicTest {

    @Test
    fun webChapterRangeAndSingleChapterCalculation() {
        val entries = listOf(
            ChapterEntry(startChapter = 1, endChapter = 100, wordCount = 203_971, sortOrder = 0),
            ChapterEntry(startChapter = 101, endChapter = 101, wordCount = 2_100, sortOrder = 1),
        )
        val book = BookItem(
            id = "web-1",
            title = "Web Test",
            status = BookStatus.READING,
            format = BookFormat.WEB,
            useDetailedChapters = true,
            chapterEntries = entries,
            isOngoing = true,
        )

        assertEquals(206_071, book.effectiveWords)
        assertEquals(101, book.effectiveWebChapters)
        assertEquals("101/? гл.", book.chapterLabel())
        assertEquals("Гл. 1–100", entries[0].tileTitle())
        assertEquals("Гл. 101", entries[1].tileTitle())
        assertNull(book.progressFraction())
    }

    @Test
    fun webOverlappingRangesCountUniqueChapters() {
        val entries = listOf(
            ChapterEntry(startChapter = 1, endChapter = 50, wordCount = 100_000),
            ChapterEntry(startChapter = 40, endChapter = 80, wordCount = 60_000),
            ChapterEntry(startChapter = 100, endChapter = 100, wordCount = 2_000),
        )
        assertEquals(81, BookItem.countUniqueChapters(entries))
    }

    @Test
    fun seriesVolumeCalculationAndOngoingLabel() {
        val book = BookItem(
            id = "ser-1",
            title = "Series Test",
            status = BookStatus.READING,
            format = BookFormat.SERIES,
            countVolumes = true,
            isOngoing = true,
            useDetailedVolumes = true,
            volumeEntries = listOf(
                VolumeEntry(volumeNumber = 1.0, wordCount = 52_000),
                VolumeEntry(volumeNumber = 2.0, wordCount = 48_500),
                VolumeEntry(volumeNumber = 3.0, wordCount = 51_000),
                VolumeEntry(volumeNumber = 4.0, wordCount = 49_000),
                VolumeEntry(volumeNumber = 5.0, wordCount = 53_200),
            ),
        )

        assertEquals(253_700, book.effectiveWords)
        assertEquals(5, book.effectiveVolumes)
        assertEquals("5/? т.", book.volumeLabel())
    }

    @Test
    fun bookProgressFractionCalculatesSeriesAndWebTargets() {
        val series = BookItem(
            id = "ser-p",
            title = "Series",
            status = BookStatus.READING,
            format = BookFormat.SERIES,
            countVolumes = true,
            manualVolumes = 3,
            totalVolumes = 6,
        )
        assertEquals(0.5f, series.progressFraction() ?: -1f, 0.001f)

        val web = BookItem(
            id = "web-p",
            title = "Web",
            status = BookStatus.READING,
            format = BookFormat.WEB,
            manualWebChapters = 150,
            totalWebChapters = 100,
        )
        assertEquals(1.0f, web.progressFraction() ?: -1f, 0.001f)
    }

    @Test
    fun statsModeCodeMappingMatchesFlutter() {
        assertEquals(StatsMode.SERIES_VOLUMES, StatsMode.fromCode(0))
        assertEquals(StatsMode.SERIES_WEB, StatsMode.fromCode(1))
        assertEquals(StatsMode.ALL, StatsMode.fromCode(2))
        assertEquals(StatsMode.ALL, StatsMode.fromCode(3))
    }

    @Test
    fun tagColorsCardStylesAndDividerDefaults() {
        val defaults = AppSettings()
        assertEquals(DefaultColors.TAG_SERIES, defaults.colorForTag(BookFormat.SERIES))
        assertEquals(DefaultColors.TAG_WEB, defaults.colorForTag(BookFormat.WEB))
        assertEquals(DefaultColors.TAG_SINGLE, defaults.colorForTag(BookFormat.SINGLE))
        assertEquals(WordsCardStyle.ORIGINAL, defaults.wordsCardStyle)
        assertEquals(WordsCardStyle.INLINE, WordsCardStyle.fromName("INLINE"))
        assertEquals(WordsCardStyle.ORIGINAL, WordsCardStyle.fromName("UNKNOWN"))
        assertEquals(CardStyle.COMPACT, defaults.cardStyle)
        assertEquals(3, CardStyle.entries.size)
        assertEquals(CardStyle.COMPACT, CardStyle.fromName("RING"))
        assertEquals(CardStyle.NUMBERS, CardStyle.fromName("NUMBERS"))
        assertEquals(true, defaults.showCardArrow)
        assertEquals(true, defaults.smoothPhysics)
        assertEquals(false, defaults.singleLineTitle)
        assertEquals(1.0f, defaults.cardScale, 0.001f)
        assertEquals(1.0f, defaults.libraryTitleScale, 0.001f)
        assertEquals(StatusDividerPosition.BOTTOM, defaults.statusDividerPosition)
        assertEquals(StatusDividerPosition.BOTTOM, StatusDividerPosition.fromName("TOP"))
        assertEquals(StatusDividerPosition.HIDDEN, StatusDividerPosition.fromName("HIDDEN"))
        assertEquals(StatusDividerPosition.BOTTOM, StatusDividerPosition.fromName("UNKNOWN"))
        assertEquals(2, StatusDividerPosition.entries.size)
    }

    @Test
    fun cardAndLibraryTitleScaleClamping() {
        assertEquals(AppSettings.CARD_SCALE_MIN, AppSettings.clampCardScale(0.2f), 0.001f)
        assertEquals(AppSettings.CARD_SCALE_MAX, AppSettings.clampCardScale(2.5f), 0.001f)
        assertEquals(0.85f, AppSettings.clampCardScale(0.84f), 0.001f)
        assertEquals(1.0f, AppSettings.clampCardScale(Float.NaN), 0.001f)

        assertEquals(AppSettings.LIBRARY_TITLE_SCALE_MIN, AppSettings.clampLibraryTitleScale(0.1f), 0.001f)
        assertEquals(AppSettings.LIBRARY_TITLE_SCALE_MAX, AppSettings.clampLibraryTitleScale(3.0f), 0.001f)
        assertEquals(1.35f, AppSettings.clampLibraryTitleScale(1.36f), 0.001f)
        assertEquals(1.0f, AppSettings.clampLibraryTitleScale(Float.POSITIVE_INFINITY), 0.001f)
    }

    @Test
    fun libraryTabFromNameMapping() {
        LibraryTab.entries.forEach { tab ->
            assertEquals(tab, LibraryTab.fromName(tab.name))
        }
        assertEquals(LibraryTab.ALL, LibraryTab.fromName(null))
        assertEquals(LibraryTab.ALL, LibraryTab.fromName("UNKNOWN_TAB"))
    }
}
