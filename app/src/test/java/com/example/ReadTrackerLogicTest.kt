package com.example

import com.example.data.backup.BackupSerializer
import com.example.data.backup.InvalidBackupFormatException
import com.example.data.backup.UnsupportedVersionException
import com.example.data.backup.WrongBackupTypeException
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.ChapterRange
import com.example.data.model.LibraryTab
import com.example.data.model.VolumeEntry
import com.example.data.model.pluralRu
import com.example.data.model.toSummary
import com.example.data.settings.AccentPresets
import com.example.data.settings.AppSettings
import com.example.data.settings.CardStyle
import com.example.data.settings.GoalsState
import com.example.data.settings.ThemeMode
import com.example.ui.computeAnalyticsMetrics
import com.example.ui.groupBookSummariesByTab
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.resolveLibraryColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReadTrackerLogicTest {

    @Test
    fun libraryTabOrderMatchesSpec() {
        assertEquals(
            listOf("Все", "Читаю", "В планах", "На паузе", "Завершено", "Брошено"),
            LibraryTab.entries.map { it.label },
        )
    }

    @Test
    fun webChapterRangeAndOverlapDetection() {
        val ranges = listOf(
            ChapterRange(from = 1, to = 100, wordCount = 203_971, sortOrder = 0),
            ChapterRange(from = 101, to = 101, wordCount = 2_100, sortOrder = 1),
        )
        val book = BookItem(
            id = "web-1",
            name = "Web Test",
            status = BookStatus.READING,
            format = BookFormat.WEB,
            ranges = ranges,
            ongoing = true,
        )

        assertEquals(206_071, book.totalWords)
        assertEquals(101.0, book.readChapters, 0.001)
        assertEquals("101/? гл.", book.progressLabel())
        assertNull(book.progressFraction())
        assertFalse(BookItem.hasOverlappingRanges(listOf(1.0 to 100.0, 101.0 to 101.0)))
        assertTrue(BookItem.hasOverlappingRanges(listOf(1.0 to 50.0, 50.0 to 80.0)))
    }

    @Test
    fun seriesVolumeCalculationAndOngoingLabel() {
        val book = BookItem(
            id = "ser-1",
            name = "Series Test",
            status = BookStatus.READING,
            format = BookFormat.SERIES,
            countVolumes = true,
            ongoing = true,
            volumes = listOf(
                VolumeEntry(volumeNumber = 1, wordCount = 52_000),
                VolumeEntry(volumeNumber = 2, wordCount = 48_500),
                VolumeEntry(volumeNumber = 3, wordCount = 51_000),
            ),
        )

        assertEquals(151_500, book.totalWords)
        assertEquals(3.0, book.readVolumes, 0.001)
        assertEquals("3/? т.", book.progressLabel())
    }

    @Test
    fun bookProgressFractionCalculatesSeriesAndWebTargets() {
        val series = BookItem(
            id = "ser-p",
            name = "Series",
            status = BookStatus.READING,
            format = BookFormat.SERIES,
            countVolumes = true,
            perVolumeMode = false,
            manualVolumes = 3.0,
            totalVolumes = 6.0,
        )
        assertEquals(0.5f, series.progressFraction() ?: -1f, 0.001f)

        val web = BookItem(
            id = "web-p",
            name = "Web",
            status = BookStatus.READING,
            format = BookFormat.WEB,
            ranges = listOf(ChapterRange(from = 1, to = 150, wordCount = 200_000)),
            totalChapters = 100.0,
        )
        assertEquals(1.0f, web.progressFraction() ?: -1f, 0.001f)
    }

    @Test
    fun fractionalVolumesAndWebManualChaptersWorkProperly() {
        val fracSeries = BookItem(
            id = "ser-frac",
            name = "LN 4.5",
            status = BookStatus.READING,
            format = BookFormat.SERIES,
            countVolumes = true,
            perVolumeMode = true,
            totalVolumes = 10.0,
            volumes = listOf(
                VolumeEntry(volumeNumber = 4.5, wordCount = 35_000),
            ),
        )
        assertEquals(4.5, fracSeries.volumes.first().volumeNumber, 0.001)
        assertEquals("1/10 т.", fracSeries.progressLabel())

        val manualFracSeries = BookItem(
            id = "ser-mfrac",
            name = "LN Manual 4.5",
            status = BookStatus.READING,
            format = BookFormat.SERIES,
            countVolumes = true,
            perVolumeMode = false,
            manualVolumes = 4.5,
            totalVolumes = 9.0,
            manualWords = 180_000,
        )
        assertEquals("4.5/9 т.", manualFracSeries.progressLabel())
        assertEquals(0.5f, manualFracSeries.progressFraction() ?: -1f, 0.001f)

        val manualWeb = BookItem(
            id = "web-man",
            name = "Web Manual",
            status = BookStatus.READING,
            format = BookFormat.WEB,
            perChapterMode = false,
            manualChapters = 4.5,
            totalChapters = 9.0,
            manualWords = 25_000,
        )
        assertEquals(25_000, manualWeb.totalWords)
        assertEquals(4.5, manualWeb.readChapters, 0.001)
        assertEquals("4.5/9 гл.", manualWeb.progressLabel())
        assertEquals(0.5f, manualWeb.progressFraction() ?: -1f, 0.001f)

        val json = BackupSerializer.exportLibraryJson(listOf(fracSeries, manualWeb), GoalsState())
        val parsed = BackupSerializer.parseLibraryJson(json)
        assertEquals(4.5, parsed.titles[0].volumes.first().volumeNumber, 0.001)
        assertFalse(parsed.titles[1].perChapterMode)
        assertEquals(4.5, parsed.titles[1].manualChapters, 0.001)
        assertEquals(25_000, parsed.titles[1].manualWords)
    }

    @Test
    fun themeContrastMatrixMeetsWcagAA() {
        for (theme in ThemeMode.entries) {
            for (sysDark in listOf(false, true)) {
                for (preset in AccentPresets.all) {
                    val c = resolveLibraryColorScheme(theme = theme, accentHex = preset.hex, systemIsDark = sysDark)
                    assertTrue(
                        "onSurface contrast fail on $theme sysDark=$sysDark",
                        contrastRatio(c.onSurface, c.surface) >= 4.5,
                    )
                    assertTrue(
                        "onSurfaceVariant contrast fail on $theme sysDark=$sysDark",
                        contrastRatio(c.onSurfaceVariant, c.surface) >= 4.5,
                    )
                    assertTrue(
                        "primary contrast fail on $theme sysDark=$sysDark hex=${preset.hex}",
                        contrastRatio(c.primary, c.surface) >= 4.5,
                    )
                    assertTrue(
                        "onPrimary contrast fail on $theme sysDark=$sysDark hex=${preset.hex}",
                        contrastRatio(c.onPrimary, c.primary) >= 4.5,
                    )
                    assertTrue(
                        "onPrimaryContainer contrast fail on $theme sysDark=$sysDark hex=${preset.hex}",
                        contrastRatio(c.onPrimaryContainer, c.primaryContainer) >= 4.5,
                    )
                }
            }
        }
    }

    @Test
    fun analyticsMetricsAndTabGroupingAggregateCorrectly() {
        val summaries = listOf(
            BookItem(
                id = "1",
                name = "Series A",
                status = BookStatus.DONE,
                format = BookFormat.SERIES,
                perVolumeMode = false,
                manualWords = 300_000,
                manualVolumes = 5.0,
                createdAt = 100L,
                updatedAt = 100L,
            ).toSummary(),
            BookItem(
                id = "2",
                name = "Web B",
                status = BookStatus.DONE,
                format = BookFormat.WEB,
                ranges = listOf(ChapterRange(from = 1, to = 120, wordCount = 500_000)),
                createdAt = 200L,
                updatedAt = 200L,
            ).toSummary(),
            BookItem(
                id = "3",
                name = "Single C",
                status = BookStatus.READING,
                format = BookFormat.SINGLE,
                volumes = listOf(VolumeEntry(volumeNumber = 1, wordCount = 80_000)),
                totalVolumes = 1.0,
                createdAt = 300L,
                updatedAt = 300L,
            ).toSummary(),
        )

        val metrics = computeAnalyticsMetrics(summaries)
        assertEquals(880_000, metrics.totalWords)
        assertEquals(6.0, metrics.volumesRead, 0.001)
        assertEquals(1, metrics.seriesDone)
        assertEquals(1, metrics.webDone)
        assertEquals(3, metrics.totalTitles)
        assertEquals(1, metrics.seriesBreakdown?.count)
        assertEquals(300_000, metrics.seriesBreakdown?.totalWords)
        assertEquals(1, metrics.singleBreakdown?.count)
        assertEquals("2", metrics.topByWords.first().id)

        val grouped = groupBookSummariesByTab(summaries)
        assertEquals(3, grouped[LibraryTab.ALL]?.size)
        assertEquals(2, grouped[LibraryTab.DONE]?.size)
        assertEquals(1, grouped[LibraryTab.READING]?.size)
        assertEquals(0, grouped[LibraryTab.PLANNED]?.size)
    }

    @Test
    fun backupSerializerRoundTripsV4LibraryAndSettingsAndImportsLegacy() {
        val titles = listOf(
            BookItem(
                id = "t1",
                name = "Re:Zero",
                status = BookStatus.READING,
                format = BookFormat.SERIES,
                countVolumes = true,
                ongoing = false,
                totalVolumes = 11.0,
                volumes = listOf(VolumeEntry(volumeNumber = 1, wordCount = 45_000)),
                createdAt = 10L,
                updatedAt = 20L,
            ),
        )
        val goals = GoalsState(words = 500_000, volumes = 10, series = null, web = 2)
        val libJson = BackupSerializer.exportLibraryJson(titles, goals)
        val parsedLib = BackupSerializer.parseLibraryJson(libJson)
        assertEquals(1, parsedLib.titles.size)
        assertEquals("Re:Zero", parsedLib.titles.first().name)
        assertEquals(500_000, parsedLib.goals?.words)
        assertNull(parsedLib.goals?.series)

        val settings = AppSettings(
            theme = ThemeMode.SYSTEM,
            useDynamicColor = false,
            accentHex = "#1A73E8",
            cardStyle = CardStyle.COMPACT,
            showSearchBar = false,
            showBlockBorders = false,
            analyticsBlockOrder = listOf(
                com.example.data.settings.AnalyticsBlock.GOALS,
                com.example.data.settings.AnalyticsBlock.SUMMARY,
                com.example.data.settings.AnalyticsBlock.FORMATS,
                com.example.data.settings.AnalyticsBlock.STATUSES,
                com.example.data.settings.AnalyticsBlock.TOP_WORDS,
            ),
            enabledAnalyticsBlocks = setOf(
                com.example.data.settings.AnalyticsBlock.SUMMARY,
                com.example.data.settings.AnalyticsBlock.GOALS,
            ),
            summaryMetrics = listOf(
                com.example.data.settings.SummaryMetricKey.WORDS,
                com.example.data.settings.SummaryMetricKey.VOLUMES_READ,
            ),
            statusSortOrder = listOf(
                BookStatus.READING,
                BookStatus.DONE,
                BookStatus.PAUSED,
                BookStatus.PLANNED,
                BookStatus.DROPPED,
            ),
            libraryTitle = "Моя полка",
        )
        val setJson = BackupSerializer.exportSettingsJson(settings)
        val parsedSet = BackupSerializer.parseSettingsJson(setJson, AppSettings())
        assertEquals(settings, parsedSet)

        val legacyV2SettingsJson = """{"version": 2, "settings": {"theme": "light", "accentHex": "#2D9D78", "cardStyle": "numbers"}}"""
        val migrated = BackupSerializer.parseSettingsJson(legacyV2SettingsJson, AppSettings())
        assertEquals(ThemeMode.LIGHT, migrated.theme)
        assertEquals("#2D9D78", migrated.accentHex)
        assertEquals(CardStyle.COZY, migrated.cardStyle)

        assertThrows(InvalidBackupFormatException::class.java) {
            BackupSerializer.parseLibraryJson("{not-valid")
        }
        assertThrows(UnsupportedVersionException::class.java) {
            BackupSerializer.parseLibraryJson("""{"version": 99, "titles": []}""")
        }
        assertThrows(UnsupportedVersionException::class.java) {
            BackupSerializer.parseSettingsJson("""{"version": 99, "settings": {}}""", AppSettings())
        }
        assertThrows(WrongBackupTypeException::class.java) {
            BackupSerializer.parseLibraryJson("""{"version": 4, "settings": {}}""")
        }
        assertThrows(WrongBackupTypeException::class.java) {
            BackupSerializer.parseSettingsJson("""{"version": 3, "titles": []}""", AppSettings())
        }
        val v4Lib = BackupSerializer.parseLibraryJson("""{"version": 4, "titles": []}""")
        assertEquals(0, v4Lib.titles.size)
    }

    @Test
    fun russianPluralsWorkProperly() {
        assertEquals("томов", pluralRu(0, "том", "тома", "томов"))
        assertEquals("том", pluralRu(1, "том", "тома", "томов"))
        assertEquals("тома", pluralRu(2, "том", "тома", "томов"))
        assertEquals("томов", pluralRu(11, "том", "тома", "томов"))
        assertEquals("глава", pluralRu(101, "глава", "главы", "глав"))
        assertEquals("глав", pluralRu(111, "глава", "главы", "глав"))
    }

    @Test
    fun groupBookSummariesSortsByDefaultAndCustomStatusOrder() {
        val books = listOf(
            BookItem(id = "done1", name = "Done", status = BookStatus.DONE, updatedAt = 500L).toSummary(),
            BookItem(id = "drop1", name = "Dropped", status = BookStatus.DROPPED, updatedAt = 400L).toSummary(),
            BookItem(id = "pause1", name = "Paused", status = BookStatus.PAUSED, updatedAt = 300L).toSummary(),
            BookItem(id = "read_old", name = "Read Old", status = BookStatus.READING, updatedAt = 100L).toSummary(),
            BookItem(id = "read_new", name = "Read New", status = BookStatus.READING, updatedAt = 200L).toSummary(),
            BookItem(id = "plan1", name = "Planned", status = BookStatus.PLANNED, updatedAt = 50L).toSummary(),
        )

        val defaultGrouped = groupBookSummariesByTab(books)
        assertEquals(
            listOf("plan1", "read_new", "read_old", "pause1", "drop1", "done1"),
            defaultGrouped[LibraryTab.ALL]?.map { it.id },
        )

        val customOrder = listOf(
            BookStatus.DONE,
            BookStatus.READING,
            BookStatus.PLANNED,
            BookStatus.PAUSED,
            BookStatus.DROPPED,
        )
        val customGrouped = groupBookSummariesByTab(books, customOrder)
        assertEquals(
            listOf("done1", "read_new", "read_old", "plan1", "pause1", "drop1"),
            customGrouped[LibraryTab.ALL]?.map { it.id },
        )
    }
}
