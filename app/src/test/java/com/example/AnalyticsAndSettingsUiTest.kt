package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupSerializer
import com.example.data.local.ReadTrackerDatabase
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.model.ChapterEntry
import com.example.data.model.VolumeEntry
import com.example.data.model.toSummary
import com.example.data.repository.LibraryRepository
import com.example.data.settings.AppSettings
import com.example.data.settings.CardStyle
import com.example.data.settings.GoalKey
import com.example.data.settings.StatsMode
import com.example.data.settings.ThemeMode
import com.example.data.settings.TitleDividerMode
import com.example.data.settings.WordsCardStyle
import com.example.ui.AnalyticsMetrics
import com.example.ui.computeAnalyticsMetrics
import com.example.ui.groupBookSummariesByTab
import com.example.ui.screens.AddEditBookScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.TitleDetailScreen
import com.example.ui.theme.ReadTrackerTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnalyticsAndSettingsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleSummaries(): List<BookSummary> = listOf(
        BookItem(
            id = "s1",
            title = "Series One",
            status = BookStatus.COMPLETED,
            format = BookFormat.SERIES,
            manualWords = 120_000,
            manualVolumes = 4,
            createdAt = 100L,
        ).toSummary("120 000"),
        BookItem(
            id = "w1",
            title = "Web One",
            status = BookStatus.COMPLETED,
            format = BookFormat.WEB,
            countVolumes = false,
            manualWords = 5_750_855,
            manualWebChapters = 900,
            createdAt = 200L,
        ).toSummary("5 750 855"),
        BookItem(
            id = "sg1",
            title = "Single One",
            status = BookStatus.READING,
            format = BookFormat.SINGLE,
            manualWords = 45_000,
            manualVolumes = 1,
            createdAt = 300L,
        ).toSummary("45 000"),
    )

    @Test
    fun compactSummaryModeRendersAllFourRowsInSingleCardAndRespectsStatsMode() {
        val metrics = computeAnalyticsMetrics(sampleSummaries())

        composeRule.setContent {
            val settings = AppSettings(
                themeMode = ThemeMode.DARK,
                statsMode = StatsMode.ALL,
                wordsCardStyle = WordsCardStyle.INLINE,
                smoothPhysics = false,
            )
            ReadTrackerTheme(settings = settings) {
                AnalyticsScreen(
                    metrics = metrics,
                    settings = settings,
                    onBack = {},
                    onOpenBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("summary_cards_compact").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_cards_large").assertDoesNotExist()
        composeRule.onNodeWithTag("summary_row_series").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_row_web").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_row_volumes").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_row_words").assertIsDisplayed()
    }

    @Test
    fun compactSummaryModeHidesWebOrVolumesAccordingToStatsMode() {
        val metrics = computeAnalyticsMetrics(sampleSummaries())

        composeRule.setContent {
            val settings = AppSettings(
                statsMode = StatsMode.SERIES_VOLUMES,
                wordsCardStyle = WordsCardStyle.INLINE,
                smoothPhysics = false,
            )
            ReadTrackerTheme(settings = settings) {
                AnalyticsScreen(
                    metrics = metrics,
                    settings = settings,
                    onBack = {},
                    onOpenBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("summary_row_series").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_row_web").assertDoesNotExist()
        composeRule.onNodeWithTag("summary_row_volumes").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_row_words").assertIsDisplayed()
    }

    @Test
    fun originalSummaryModeUsesLargeCards() {
        val metrics = computeAnalyticsMetrics(sampleSummaries())

        composeRule.setContent {
            val settings = AppSettings(
                statsMode = StatsMode.ALL,
                wordsCardStyle = WordsCardStyle.ORIGINAL,
                smoothPhysics = false,
            )
            ReadTrackerTheme(settings = settings) {
                AnalyticsScreen(
                    metrics = metrics,
                    settings = settings,
                    onBack = {},
                    onOpenBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("summary_cards_large").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_cards_compact").assertDoesNotExist()
        composeRule.onNodeWithTag("formats_section_large").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("formats_section_compact").assertDoesNotExist()
        composeRule.onNodeWithTag("status_breakdown_large").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("status_breakdown_compact").assertDoesNotExist()
    }

    @Test
    fun compactAnalyticsModeAppliesUnifiedCompactCardsToAllSectionsIncludingGoals() {
        val metrics = computeAnalyticsMetrics(sampleSummaries())

        composeRule.setContent {
            val settings = AppSettings(
                themeMode = ThemeMode.AMOLED,
                statsMode = StatsMode.ALL,
                wordsCardStyle = WordsCardStyle.INLINE,
                smoothPhysics = false,
                goals = mapOf(
                    GoalKey.WORDS to 10_000_000,
                    GoalKey.VOLUMES to 4,
                    GoalKey.SERIES to 2,
                ),
            )
            ReadTrackerTheme(settings = settings) {
                AnalyticsScreen(
                    metrics = metrics,
                    settings = settings,
                    onBack = {},
                    onOpenBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("summary_cards_compact").assertIsDisplayed()
        composeRule.onNodeWithTag("formats_section_compact").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("formats_section_large").assertDoesNotExist()
        composeRule.onNodeWithTag("top_words_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("status_breakdown_compact").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("status_breakdown_large").assertDoesNotExist()
        composeRule.onNodeWithTag("goals_section_compact").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("goals_section_large").assertDoesNotExist()
        composeRule.onNodeWithTag("goal_card_words").performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText("5 915 855") and hasAnyAncestor(hasTestTag("goal_card_words")),
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("goal_card_volumes").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("goal_card_series").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun formatDetailUsesStandaloneVolumesLabelBothSeparateAndMerged() {
        val metrics = computeAnalyticsMetrics(sampleSummaries())

        composeRule.setContent {
            val settings = AppSettings(
                formatCompactMergePrint = false,
                smoothPhysics = false,
            )
            ReadTrackerTheme(settings = settings) {
                AnalyticsScreen(
                    metrics = metrics,
                    settings = settings,
                    onBack = {},
                    onOpenBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Одиночные тома").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Синглы").assertDoesNotExist()
    }

    @Test
    fun formatDetailMergedPrintUsesSeriesSlashStandaloneVolumesLabel() {
        val metrics = computeAnalyticsMetrics(sampleSummaries())

        composeRule.setContent {
            val settings = AppSettings(
                formatCompactMergePrint = true,
                smoothPhysics = false,
            )
            ReadTrackerTheme(settings = settings) {
                AnalyticsScreen(
                    metrics = metrics,
                    settings = settings,
                    onBack = {},
                    onOpenBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Серии/Одиночные тома").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Серии/Синглы").assertDoesNotExist()
    }

    @Test
    fun goalsSectionHandlesLargeNumbersDoneStateAndEmptyState() {
        val metrics = AnalyticsMetrics(
            totalWords = 5_870_855,
            totalVolumes = 12,
            anyCountVolumes = true,
            completedSeries = 5,
            completedWeb = 2,
            totalBooks = 10,
        )

        composeRule.setContent {
            val settings = AppSettings(
                themeMode = ThemeMode.LIGHT,
                smoothPhysics = false,
                goals = mapOf(
                    GoalKey.WORDS to 10_000_000,
                    GoalKey.VOLUMES to 10,
                    GoalKey.SERIES to 5,
                ),
            )
            ReadTrackerTheme(settings = settings) {
                AnalyticsScreen(
                    metrics = metrics,
                    settings = settings,
                    onBack = {},
                    onOpenBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("goals_section_large").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("goals_section_compact").assertDoesNotExist()
        composeRule.onNodeWithTag("goal_card_words").performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText("5 870 855") and hasAnyAncestor(hasTestTag("goal_card_words")),
        ).assertIsDisplayed()
        composeRule.onNodeWithText("из 10 000 000").assertIsDisplayed()
        composeRule.onNodeWithTag("goal_card_volumes").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("goal_card_series").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("из 10").assertIsDisplayed()
        composeRule.onNodeWithText("из 5").assertIsDisplayed()
    }

    @Test
    fun goalsSectionShowsEmptyStateWhenNoGoalsConfigured() {
        val metrics = AnalyticsMetrics(totalBooks = 3)
        composeRule.setContent {
            val settings = AppSettings(smoothPhysics = false, goals = emptyMap())
            ReadTrackerTheme(settings = settings) {
                AnalyticsScreen(
                    metrics = metrics,
                    settings = settings,
                    onBack = {},
                    onOpenBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("goals_empty_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Цели не заданы. Добавить их можно в настройках").assertIsDisplayed()
    }

    @Test
    fun backupSerializerPreservesBackwardsCompatibilityWithWordsCardStyle() {
        val legacyJson = """
            {
              "version": 2,
              "themeMode": 2,
              "statsMode": 1,
              "wordsCardStyle": "INLINE"
            }
        """.trimIndent()
        val parsed = BackupSerializer.parseSettingsJson(legacyJson, AppSettings())
        assertEquals(ThemeMode.LIGHT, parsed.themeMode)
        assertEquals(StatsMode.SERIES_WEB, parsed.statsMode)
        assertEquals(WordsCardStyle.INLINE, parsed.wordsCardStyle)

        val reExported = BackupSerializer.exportSettingsJson(parsed)
        val reParsed = BackupSerializer.parseSettingsJson(reExported, AppSettings())
        assertEquals(WordsCardStyle.INLINE, reParsed.wordsCardStyle)
    }

    @Test
    fun roomSummaryQueryAggregatesVolumesAndOverlappingChaptersAccurately() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ReadTrackerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LibraryRepository(db.bookDao())
            val seriesBook = BookItem(
                id = "ser-db",
                title = "Detailed Series",
                status = BookStatus.READING,
                format = BookFormat.SERIES,
                countVolumes = true,
                useDetailedVolumes = true,
                volumeEntries = listOf(
                    VolumeEntry(volumeNumber = 1.0, wordCount = 40_000),
                    VolumeEntry(volumeNumber = 2.0, wordCount = 55_000),
                ),
            )
            val webBook = BookItem(
                id = "web-db",
                title = "Detailed Web",
                status = BookStatus.COMPLETED,
                format = BookFormat.WEB,
                countVolumes = false,
                useDetailedChapters = true,
                chapterEntries = listOf(
                    ChapterEntry(startChapter = 1, endChapter = 50, wordCount = 100_000, sortOrder = 0),
                    ChapterEntry(startChapter = 40, endChapter = 80, wordCount = 60_000, sortOrder = 1),
                ),
            )
            repo.saveBook(seriesBook)
            repo.saveBook(webBook)

            val summaries = repo.bookSummariesFlow.first()
            assertEquals(2, summaries.size)
            val serSummary = summaries.first { it.id == "ser-db" }
            val webSummary = summaries.first { it.id == "web-db" }

            assertEquals(95_000, serSummary.effectiveWords)
            assertEquals(2, serSummary.effectiveVolumes)
            assertEquals(160_000, webSummary.effectiveWords)
            assertEquals(80, webSummary.effectiveWebChapters)
        } finally {
            db.close()
        }
    }

    @Test
    fun backupSerializerRoundTripsNoAiModeAndDefaultsToFalse() {
        val legacyJson = """{"version": 2, "themeMode": 1}"""
        val legacyParsed = BackupSerializer.parseSettingsJson(legacyJson, AppSettings())
        assertFalse(legacyParsed.noAiMode)
        assertEquals(TitleDividerMode.ALL, legacyParsed.titleDividerMode)

        val enabledSettings = AppSettings(
            noAiMode = true,
            cardStyle = CardStyle.NUMBERS,
            titleDividerMode = TitleDividerMode.WITHOUT_TOP,
        )
        val exported = BackupSerializer.exportSettingsJson(enabledSettings)
        val reparsed = BackupSerializer.parseSettingsJson(exported, AppSettings())
        assertTrue(reparsed.noAiMode)
        assertEquals(CardStyle.NUMBERS, reparsed.cardStyle)
        assertEquals(TitleDividerMode.WITHOUT_TOP, reparsed.titleDividerMode)
    }

    @Test
    fun noAiModeAnalyticsRendersEditorialSectionsAndIconOnlyBackButton() {
        val metrics = computeAnalyticsMetrics(sampleSummaries())

        composeRule.setContent {
            val settings = AppSettings(
                noAiMode = true,
                themeMode = ThemeMode.DARK,
                statsMode = StatsMode.ALL,
                wordsCardStyle = WordsCardStyle.ORIGINAL,
                smoothPhysics = false,
                goals = mapOf(
                    GoalKey.WORDS to 10_000_000,
                    GoalKey.SERIES to 5,
                ),
            )
            ReadTrackerTheme(settings = settings) {
                AnalyticsScreen(
                    metrics = metrics,
                    settings = settings,
                    onBack = {},
                    onOpenBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("analytics_back_button").assertIsDisplayed()
        composeRule.onNodeWithText("← Библиотека").assertDoesNotExist()
        composeRule.onNodeWithText("5 915 855").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_cards_large").assertIsDisplayed()
        composeRule.onNodeWithTag("goals_section_large").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("5 915 855 / 10 000 000").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("status_breakdown_large").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("formats_section_large").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("top_words_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun noAiModeLibraryRendersEditorialRowsAcrossAllCardStylesWithIconOnlyActions() {
        val summaries = sampleSummaries()
        val grouped = groupBookSummariesByTab(summaries)
        val cardStyleState = androidx.compose.runtime.mutableStateOf(CardStyle.COMPACT)

        composeRule.setContent {
            val settings = AppSettings(
                noAiMode = true,
                cardStyle = cardStyleState.value,
                smoothPhysics = false,
            )
            ReadTrackerTheme(settings = settings) {
                LibraryScreen(
                    allBooks = summaries,
                    booksByTab = grouped,
                    selectedTab = com.example.data.model.LibraryTab.ALL,
                    settings = settings,
                    onSelectTab = {},
                    onOpenAnalytics = {},
                    onOpenSettings = {},
                    onAddBook = {},
                    onOpenBook = {},
                    onDeleteBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("analytics_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("book_card_s1").assertIsDisplayed()
        composeRule.onNodeWithText("Аналитика").assertDoesNotExist()
        composeRule.onNodeWithText("Настройки").assertDoesNotExist()

        cardStyleState.value = CardStyle.MINIMAL
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("book_card_s1").assertIsDisplayed()

        cardStyleState.value = CardStyle.NUMBERS
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("book_card_s1").assertIsDisplayed()
    }

    @Test
    fun noAiModeTitleDetailUsesIconOnlyActionsAndEditorialBreakdown() {
        val detailBook = BookItem(
            id = "ser-ed",
            title = "Повелитель тайн",
            status = BookStatus.READING,
            format = BookFormat.SERIES,
            countVolumes = true,
            manualVolumes = 2,
            totalVolumes = 8,
            useDetailedVolumes = true,
            volumeEntries = listOf(
                VolumeEntry(volumeNumber = 1.0, wordCount = 180_000),
                VolumeEntry(volumeNumber = 2.0, wordCount = 210_000),
            ),
        )

        composeRule.setContent {
            val settings = AppSettings(noAiMode = true, smoothPhysics = false)
            ReadTrackerTheme(settings = settings) {
                TitleDetailScreen(
                    book = detailBook,
                    centeredTitle = false,
                    onBack = {},
                    onEdit = {},
                    onDelete = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("detail_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_edit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_delete_button").assertIsDisplayed()
        composeRule.onNodeWithText("← Библиотека").assertDoesNotExist()
        composeRule.onNodeWithText("Изменить").assertDoesNotExist()
        composeRule.onNodeWithText("Удалить").assertDoesNotExist()
        composeRule.onNodeWithText("Повелитель тайн").assertIsDisplayed()
        composeRule.onNodeWithText("Том 1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("210 000").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun noAiModeAddEditRendersEditorialStepperAndInputs() {
        composeRule.setContent {
            val settings = AppSettings(noAiMode = true, smoothPhysics = false)
            ReadTrackerTheme(settings = settings) {
                AddEditBookScreen(
                    existingBook = null,
                    centeredTitle = false,
                    onCancel = {},
                    onSaveBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("add_edit_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("input_book_title").assertIsDisplayed()
        composeRule.onNodeWithTag("step_next_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp")
    fun noAiModeLibraryOmitsFormatLabelsAndSingleVolumeProgress() {
        val summaries = sampleSummaries()
        val grouped = groupBookSummariesByTab(summaries)
        val cardStyleState = androidx.compose.runtime.mutableStateOf(CardStyle.COMPACT)

        composeRule.setContent {
            val settings = AppSettings(
                noAiMode = true,
                cardStyle = cardStyleState.value,
                showStatusLabel = true,
                smoothPhysics = false,
            )
            ReadTrackerTheme(settings = settings) {
                LibraryScreen(
                    allBooks = summaries,
                    booksByTab = grouped,
                    selectedTab = com.example.data.model.LibraryTab.ALL,
                    settings = settings,
                    onSelectTab = {},
                    onOpenAnalytics = {},
                    onOpenSettings = {},
                    onAddBook = {},
                    onOpenBook = {},
                    onDeleteBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        CardStyle.entries.forEach { style ->
            cardStyleState.value = style
            composeRule.waitForIdle()

            composeRule.onNodeWithText("1 т.").assertDoesNotExist()
            composeRule.onNodeWithText("одиночный том").assertDoesNotExist()
            composeRule.onNodeWithText("серия").assertDoesNotExist()
            composeRule.onNodeWithText("веб").assertDoesNotExist()
            composeRule.onNode(
                hasText("Читаю") and hasAnyAncestor(hasTestTag("book_card_sg1")),
                useUnmergedTree = true,
            ).assertIsDisplayed()
        }
    }

    @Test
    fun noAiModeLibraryHidesStatusLabelInRowsOutsideAllTab() {
        val summaries = sampleSummaries()
        val grouped = groupBookSummariesByTab(summaries)

        composeRule.setContent {
            val settings = AppSettings(
                noAiMode = true,
                cardStyle = CardStyle.COMPACT,
                showStatusLabel = true,
                smoothPhysics = false,
            )
            ReadTrackerTheme(settings = settings) {
                LibraryScreen(
                    allBooks = summaries,
                    booksByTab = grouped,
                    selectedTab = com.example.data.model.LibraryTab.READING,
                    settings = settings,
                    onSelectTab = {},
                    onOpenAnalytics = {},
                    onOpenSettings = {},
                    onAddBook = {},
                    onOpenBook = {},
                    onDeleteBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(
            hasTestTag("book_card_sg1") and hasAnyAncestor(hasTestTag("library_page_reading")),
        ).assertIsDisplayed()
        composeRule.onNode(
            hasText("Читаю") and hasAnyAncestor(hasTestTag("library_page_reading")),
            useUnmergedTree = true,
        ).assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp")
    fun noAiModeStatusTabsSitFlushUnderLibraryHeader() {
        val summaries = sampleSummaries()
        val grouped = groupBookSummariesByTab(summaries)

        composeRule.setContent {
            val settings = AppSettings(
                noAiMode = true,
                titleDividerMode = TitleDividerMode.WITHOUT_TOP,
                smoothPhysics = false,
            )
            ReadTrackerTheme(settings = settings) {
                LibraryScreen(
                    allBooks = summaries,
                    booksByTab = grouped,
                    selectedTab = com.example.data.model.LibraryTab.ALL,
                    settings = settings,
                    onSelectTab = {},
                    onOpenAnalytics = {},
                    onOpenSettings = {},
                    onAddBook = {},
                    onOpenBook = {},
                    onDeleteBook = {},
                )
            }
        }
        composeRule.waitForIdle()

        val headerBottom = composeRule.onNodeWithTag("settings_button")
            .fetchSemanticsNode()
            .boundsInRoot
            .bottom
        val tabBounds = composeRule.onNodeWithTag("tab_all")
            .fetchSemanticsNode()
            .boundsInRoot

        val gap = tabBounds.top - headerBottom
        assertTrue(
            "Expected compact 34dp header bar (headerBottom=${headerBottom}px)",
            headerBottom <= 36f,
        )
        assertTrue(
            "Expected status tabs directly beneath 34dp header (gap=${gap}px)",
            gap in 0f..2f,
        )
        assertTrue(
            "Expected compact tab height without 48dp top void (height=${tabBounds.height}px)",
            tabBounds.height < 48f,
        )
    }
}
