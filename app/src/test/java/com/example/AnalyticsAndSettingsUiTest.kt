package com.example

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ReadTrackerDatabase
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.model.ChapterRange
import com.example.data.model.LibraryTab
import com.example.data.model.VolumeEntry
import com.example.data.model.toSummary
import com.example.data.repository.LibraryRepository
import com.example.data.settings.AppSettings
import com.example.data.settings.CardStyle
import com.example.data.settings.GoalsState
import com.example.data.settings.ThemeMode
import com.example.ui.computeAnalyticsMetrics
import com.example.ui.groupBookSummariesByTab
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.TitleDetailScreen
import com.example.ui.screens.WizardScreen
import com.example.ui.theme.LibraryAppTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
            name = "Re:Zero",
            status = BookStatus.DONE,
            format = BookFormat.SERIES,
            volumes = listOf(
                VolumeEntry(volumeNumber = 1, wordCount = 60_000),
                VolumeEntry(volumeNumber = 2, wordCount = 60_000),
            ),
            totalVolumes = 4.0,
            createdAt = 100L,
            updatedAt = 100L,
        ).toSummary("120 000"),
        BookItem(
            id = "w1",
            name = "Повелитель тайн",
            status = BookStatus.DONE,
            format = BookFormat.WEB,
            ranges = listOf(ChapterRange(from = 1, to = 900, wordCount = 5_750_855)),
            ongoing = true,
            createdAt = 200L,
            updatedAt = 200L,
        ).toSummary("5 750 855"),
        BookItem(
            id = "sg1",
            name = "Одинокий том",
            status = BookStatus.READING,
            format = BookFormat.SINGLE,
            volumes = listOf(VolumeEntry(volumeNumber = 1, wordCount = 45_000)),
            totalVolumes = 1.0,
            createdAt = 300L,
            updatedAt = 300L,
        ).toSummary("45 000"),
    )

    @Test
    fun libraryRendersAllCardStylesWithoutFormatGroupingAndHonorsSearchToggle() {
        val summaries = sampleSummaries()
        val grouped = groupBookSummariesByTab(summaries)
        val styleState = mutableStateOf(CardStyle.COZY)
        val showSearchState = mutableStateOf(true)

        composeRule.setContent {
            val settings = AppSettings(
                theme = ThemeMode.DARK,
                cardStyle = styleState.value,
                showSearchBar = showSearchState.value,
            )
            LibraryAppTheme(settings = settings) {
                LibraryScreen(
                    allTitlesCount = summaries.size,
                    totalWordsCount = summaries.sumOf { it.totalWords },
                    booksByTab = grouped,
                    selectedTab = LibraryTab.ALL,
                    settings = settings,
                    onSelectTab = {},
                    onAddTitle = {},
                    onOpenTitle = {},
                    onEditTitle = {},
                    onChangeStatus = { _, _ -> },
                    onDeleteTitle = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("book_card_sg1").assertIsDisplayed()
        composeRule.onNodeWithTag("library_list").performScrollToNode(hasTestTag("book_card_w1"))
        composeRule.onNodeWithTag("book_card_w1").assertIsDisplayed()
        composeRule.onNodeWithTag("library_list").performScrollToNode(hasTestTag("book_card_s1"))
        composeRule.onNodeWithTag("book_card_s1").assertIsDisplayed()
        assertTrue(composeRule.onAllNodes(hasTestTag("section_header_series")).fetchSemanticsNodes().isEmpty())

        showSearchState.value = false
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodes(hasTestTag("search_input")).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("format_filter_button").assertIsDisplayed()

        styleState.value = CardStyle.COMPACT
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_list").performScrollToNode(hasTestTag("book_card_w1"))
        composeRule.onNodeWithTag("book_card_w1").assertIsDisplayed()

        styleState.value = CardStyle.MINIMAL
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_list").performScrollToNode(hasTestTag("book_card_w1"))
        composeRule.onNodeWithTag("book_card_w1").assertIsDisplayed()
    }

    @Test
    fun analyticsRendersSummaryMetricsAndReadOnlyConfiguredGoals() {
        val metrics = computeAnalyticsMetrics(sampleSummaries())
        val settingsState = mutableStateOf(AppSettings(theme = ThemeMode.AMOLED))
        val goalsState = mutableStateOf(GoalsState(words = 10_000_000))

        composeRule.setContent {
            LibraryAppTheme(settings = settingsState.value) {
                AnalyticsScreen(
                    metrics = metrics,
                    goals = goalsState.value,
                    settings = settingsState.value,
                    onOpenTitle = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("5 915 855").assertIsDisplayed()
        composeRule.onNodeWithText("Серий завершено").assertIsDisplayed()
        composeRule.onNodeWithText("Прочитано томов").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_list").performScrollToNode(hasText("Слов прочитать"))
        composeRule.onNodeWithText("Слов прочитать").assertIsDisplayed()
        composeRule.onNodeWithText("5 915 855 / 10 000 000 · 59%").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Томов прочитать").fetchSemanticsNodes().isEmpty())

        goalsState.value = GoalsState()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_list").performScrollToNode(hasText("Цели не выбраны"))
        composeRule.onNodeWithText("Цели не выбраны").assertIsDisplayed()

        settingsState.value = settingsState.value.copy(
            enabledAnalyticsBlocks = setOf(com.example.data.settings.AnalyticsBlock.SUMMARY),
        )
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Цели не выбраны").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun wizardValidatesNameAndSavesSinglePageForm() {
        var savedBook: BookItem? = null
        composeRule.setContent {
            LibraryAppTheme(settings = AppSettings()) {
                WizardScreen(
                    existingBook = null,
                    onCancel = {},
                    onSave = { book, _ -> savedBook = book },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("wizard_save").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Введите название тайтла").assertIsDisplayed()

        composeRule.onNodeWithTag("wizard_name_input").performTextInput("Моя книга")
        composeRule.onNodeWithTag("format_web").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ДИАПАЗОН 1").assertExists()
        composeRule.onNodeWithTag("wizard_save").performClick()
        composeRule.waitForIdle()
        assertEquals("Моя книга", savedBook?.name)
        assertEquals(BookFormat.WEB, savedBook?.format)
    }

    @Test
    fun wizardEditCancelWithoutChangesClosesImmediately() {
        var cancelled = false
        val existing = BookItem(
            id = "ed-1",
            name = "Re:Zero",
            status = BookStatus.READING,
            format = BookFormat.SERIES,
            volumes = listOf(VolumeEntry(volumeNumber = 1, wordCount = 50_000)),
        )
        composeRule.setContent {
            LibraryAppTheme(settings = AppSettings()) {
                WizardScreen(
                    existingBook = existing,
                    onCancel = { cancelled = true },
                    onSave = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Отмена").performClick()
        composeRule.waitForIdle()
        assertTrue(cancelled)
        assertTrue(composeRule.onAllNodesWithText("Выйти без сохранения?").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun titleDetailRendersBreakdown() {
        val detailBook = BookItem(
            id = "ser-ed",
            name = "Повелитель тайн",
            status = BookStatus.READING,
            format = BookFormat.SERIES,
            countVolumes = true,
            totalVolumes = 8.0,
            volumes = listOf(
                VolumeEntry(volumeNumber = 1, wordCount = 180_000),
                VolumeEntry(volumeNumber = 2, wordCount = 210_000),
            ),
        )

        composeRule.setContent {
            LibraryAppTheme(settings = AppSettings(theme = ThemeMode.LIGHT)) {
                TitleDetailScreen(
                    book = detailBook,
                    onBack = {},
                    onEdit = {},
                    onDelete = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Повелитель тайн").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_list").performScrollToNode(hasText("25%"))
        composeRule.onNodeWithText("25%").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_list").performScrollToNode(hasText("Том 1"))
        composeRule.onNodeWithText("Том 1").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_list").performScrollToNode(hasText("210 000 слов"))
        composeRule.onNodeWithText("210 000 слов").assertIsDisplayed()
    }

    @Test
    fun roomSummaryQueryAggregatesVolumesAndChaptersAccurately() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ReadTrackerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LibraryRepository(db.bookDao())
            val seriesBook = BookItem(
                id = "ser-db",
                name = "Detailed Series",
                status = BookStatus.READING,
                format = BookFormat.SERIES,
                countVolumes = true,
                perVolumeMode = true,
                volumes = listOf(
                    VolumeEntry(volumeNumber = 1, wordCount = 40_000),
                    VolumeEntry(volumeNumber = 2, wordCount = 55_000),
                ),
            )
            val webBook = BookItem(
                id = "web-db",
                name = "Detailed Web",
                status = BookStatus.DONE,
                format = BookFormat.WEB,
                ranges = listOf(
                    ChapterRange(from = 1, to = 50, wordCount = 100_000, sortOrder = 0),
                    ChapterRange(from = 51, to = 80, wordCount = 60_000, sortOrder = 1),
                ),
            )
            repo.saveBook(seriesBook)
            repo.saveBook(webBook)

            val summaries = repo.bookSummariesFlow.first()
            assertEquals(2, summaries.size)
            val serSummary = summaries.first { it.id == "ser-db" }
            val webSummary = summaries.first { it.id == "web-db" }

            assertEquals(95_000, serSummary.totalWords)
            assertEquals(2.0, serSummary.readVolumes, 0.001)
            assertEquals(160_000, webSummary.totalWords)
            assertEquals(80.0, webSummary.readChapters, 0.001)

            val fracSeries = BookItem(
                id = "ser-frac-db",
                name = "Extra Volume Series",
                status = BookStatus.READING,
                format = BookFormat.SERIES,
                countVolumes = true,
                perVolumeMode = true,
                totalVolumes = 5.5,
                volumes = listOf(VolumeEntry(volumeNumber = 4.5, wordCount = 32_000)),
            )
            val manualWeb = BookItem(
                id = "web-man-db",
                name = "Manual Web",
                status = BookStatus.READING,
                format = BookFormat.WEB,
                perChapterMode = false,
                manualChapters = 4.5,
                totalChapters = 10.0,
                manualWords = 18_000,
            )
            repo.saveBook(fracSeries)
            repo.saveBook(manualWeb)

            val reloadedSeries = repo.observeBook("ser-frac-db").first()!!
            val reloadedWeb = repo.observeBook("web-man-db").first()!!
            assertEquals(4.5, reloadedSeries.volumes.first().volumeNumber, 0.001)
            assertEquals(5.5, reloadedSeries.totalVolumes ?: 0.0, 0.001)
            assertEquals(4.5, reloadedWeb.manualChapters, 0.001)
            assertEquals(18_000, reloadedWeb.manualWords)
            assertEquals(false, reloadedWeb.perChapterMode)
        } finally {
            db.close()
        }
    }

    @Test
    fun wizardAllowsFractionalVolumeNumberAndManualWebChapters() {
        var savedBook: BookItem? = null
        composeRule.setContent {
            LibraryAppTheme(settings = AppSettings()) {
                WizardScreen(
                    existingBook = null,
                    onCancel = {},
                    onSave = { book, _ -> savedBook = book },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("wizard_name_input").performTextInput("Ранобэ")
        composeRule.onNodeWithTag("volume_number_0").performScrollTo().performTextReplacement("4.5")
        composeRule.onNodeWithTag("volume_words_0").performScrollTo().performTextInput("42000")
        composeRule.onNodeWithTag("wizard_save").performClick()
        composeRule.waitForIdle()
        assertEquals(4.5, savedBook?.volumes?.firstOrNull()?.volumeNumber ?: 0.0, 0.001)
        assertEquals(42_000, savedBook?.totalWords)

        composeRule.onNodeWithTag("format_web").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Вручную").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("web_manual_chapters").performScrollTo().performTextInput("4.5")
        composeRule.onNodeWithTag("web_manual_words").performScrollTo().performTextInput("19500")
        composeRule.onNodeWithTag("wizard_save").performClick()
        composeRule.waitForIdle()
        assertEquals(BookFormat.WEB, savedBook?.format)
        assertEquals(false, savedBook?.perChapterMode)
        assertEquals(4.5, savedBook?.manualChapters ?: 0.0, 0.001)
        assertEquals(19_500, savedBook?.totalWords)
    }
}
