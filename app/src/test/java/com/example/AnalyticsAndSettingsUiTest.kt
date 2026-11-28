package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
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
import com.example.data.settings.GoalKey
import com.example.data.settings.StatsMode
import com.example.data.settings.ThemeMode
import com.example.data.settings.WordsCardStyle
import com.example.ui.AnalyticsMetrics
import com.example.ui.computeAnalyticsMetrics
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.theme.ReadTrackerTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
            title = "Web One Very Long Title That Should Ellipsize Cleanly Without Breaking Word Count",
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
    fun compactModeAppliesToEveryAnalyticsBlock() {
        val metrics = computeAnalyticsMetrics(sampleSummaries())

        composeRule.setContent {
            val settings = AppSettings(
                themeMode = ThemeMode.DARK,
                statsMode = StatsMode.ALL,
                wordsCardStyle = WordsCardStyle.INLINE,
                smoothPhysics = false,
                goals = mapOf(GoalKey.WORDS to 10_000_000),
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

        composeRule.onNodeWithTag("analytics_formats_compact").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_formats_normal").assertDoesNotExist()

        composeRule.onNodeWithTag("analytics_top_words_compact").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_top_words_normal").assertDoesNotExist()

        composeRule.onNodeWithTag("analytics_status_compact").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_status_normal").assertDoesNotExist()

        composeRule.onNodeWithTag("analytics_goals_compact").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_goals_normal").assertDoesNotExist()
    }

    @Test
    fun normalModeAppliesToEveryAnalyticsBlock() {
        val metrics = computeAnalyticsMetrics(sampleSummaries())

        composeRule.setContent {
            val settings = AppSettings(
                statsMode = StatsMode.ALL,
                wordsCardStyle = WordsCardStyle.ORIGINAL,
                smoothPhysics = false,
                goals = mapOf(GoalKey.WORDS to 10_000_000),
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
        composeRule.onNodeWithTag("analytics_formats_normal").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_formats_compact").assertDoesNotExist()
        composeRule.onNodeWithTag("analytics_top_words_normal").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_top_words_compact").assertDoesNotExist()
        composeRule.onNodeWithTag("analytics_status_normal").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_status_compact").assertDoesNotExist()
        composeRule.onNodeWithTag("analytics_goals_normal").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_goals_compact").assertDoesNotExist()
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
    fun formatDetailUsesStandaloneVolumesLabelAndCompactStatusTextLegend() {
        val summaries = listOf(
            BookItem(
                id = "s1",
                title = "Series One",
                status = BookStatus.READING,
                format = BookFormat.SERIES,
                manualWords = 100_000,
                manualVolumes = 2,
                createdAt = 100L,
            ).toSummary(),
            BookItem(
                id = "s2",
                title = "Series Two",
                status = BookStatus.COMPLETED,
                format = BookFormat.SERIES,
                manualWords = 200_000,
                manualVolumes = 3,
                createdAt = 200L,
            ).toSummary(),
            BookItem(
                id = "sg1",
                title = "Single One",
                status = BookStatus.PAUSED,
                format = BookFormat.SINGLE,
                manualWords = 45_000,
                manualVolumes = 1,
                createdAt = 300L,
            ).toSummary(),
        )
        val metrics = computeAnalyticsMetrics(summaries)

        composeRule.setContent {
            val settings = AppSettings(
                wordsCardStyle = WordsCardStyle.INLINE,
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
        composeRule.onNodeWithText("1 читаю · 1 завершено").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1 на паузе").performScrollTo().assertIsDisplayed()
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
    fun goalsSectionNormalModeShowsLargeNumbersDoneTextAndNoPercentages() {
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
                wordsCardStyle = WordsCardStyle.ORIGINAL,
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

        composeRule.onNodeWithTag("analytics_goals_normal").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("goal_card_words").performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText("5 870 855") and hasAnyAncestor(hasTestTag("goal_card_words")),
        ).assertIsDisplayed()
        composeRule.onNode(
            hasText("из 10 000 000") and hasAnyAncestor(hasTestTag("goal_card_words")),
        ).assertIsDisplayed()

        // Completed and exceeded goals show "выполнено" instead of "из …"
        composeRule.onNodeWithTag("goal_card_volumes").performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText("выполнено") and hasAnyAncestor(hasTestTag("goal_card_volumes")),
        ).assertIsDisplayed()
        composeRule.onNodeWithText("из 10").assertDoesNotExist()

        composeRule.onNodeWithTag("goal_card_series").performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText("выполнено") and hasAnyAncestor(hasTestTag("goal_card_series")),
        ).assertIsDisplayed()
        composeRule.onNodeWithText("из 5").assertDoesNotExist()

        // Percentages must not be rendered
        composeRule.onNodeWithText("%", substring = true).assertDoesNotExist()
    }

    @Test
    fun goalsSectionCompactModeShowsSlashProgressAndDoneText() {
        val metrics = AnalyticsMetrics(
            totalWords = 5_870_855,
            totalVolumes = 12,
            anyCountVolumes = true,
            completedSeries = 2,
            completedWeb = 0,
            totalBooks = 10,
        )

        composeRule.setContent {
            val settings = AppSettings(
                themeMode = ThemeMode.DARK,
                wordsCardStyle = WordsCardStyle.INLINE,
                smoothPhysics = true,
                goals = mapOf(
                    GoalKey.WORDS to 10_000_000,
                    GoalKey.VOLUMES to 10,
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

        composeRule.onNodeWithTag("analytics_goals_compact").performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText("5 870 855 / 10 000 000") and hasAnyAncestor(hasTestTag("goal_card_words")),
        ).assertIsDisplayed()
        composeRule.onNode(
            hasText("выполнено") and hasAnyAncestor(hasTestTag("goal_card_volumes")),
        ).assertIsDisplayed()
        composeRule.onNodeWithText("12 / 10").assertDoesNotExist()
        composeRule.onNodeWithText("%", substring = true).assertDoesNotExist()
    }

    @Test
    fun emptyLibraryAndNoGoalsShowCleanRussianEmptyStates() {
        val metrics = AnalyticsMetrics(totalBooks = 0)
        composeRule.setContent {
            val settings = AppSettings(
                wordsCardStyle = WordsCardStyle.INLINE,
                smoothPhysics = false,
                goals = emptyMap(),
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

        composeRule.onNodeWithText("Тайтлов пока нет — добавьте первый в библиотеке")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Нет тайтлов с подсчитанными словами")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Нет данных по статусам — библиотека пуста")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("goals_empty_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Цели не заданы. Укажите их в настройках").assertIsDisplayed()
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
}
