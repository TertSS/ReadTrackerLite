package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupSerializer
import com.example.data.local.ReadTrackerDatabase
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.model.LibraryTab
import com.example.data.repository.LibraryRepository
import com.example.data.settings.AnalyticsSectionId
import com.example.data.settings.AppSettings
import com.example.data.settings.CardStyle
import com.example.data.settings.ColorTarget
import com.example.data.settings.GoalKey
import com.example.data.settings.SettingsRepository
import com.example.data.settings.StatsMode
import com.example.data.settings.StatusDividerPosition
import com.example.data.settings.ThemeMode
import com.example.data.settings.TitleDividerMode
import com.example.data.settings.WordsCardStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class FormatBreakdownStats(
    val count: Int,
    val totalWords: Int,
    val countByStatus: Map<BookStatus, Int>,
)

@Immutable
data class TopWordBook(
    val id: String,
    val title: String,
    val effectiveWords: Int,
)

@Immutable
data class AnalyticsMetrics(
    val totalWords: Int = 0,
    val totalVolumes: Int = 0,
    val anyCountVolumes: Boolean = false,
    val completedSeries: Int = 0,
    val completedWeb: Int = 0,
    val totalBooks: Int = 0,
    val countByStatus: Map<BookStatus, Int> = emptyMap(),
    val topByWords: List<TopWordBook> = emptyList(),
    val seriesBreakdown: FormatBreakdownStats? = null,
    val webBreakdown: FormatBreakdownStats? = null,
    val singleBreakdown: FormatBreakdownStats? = null,
    val mergedPrintBreakdown: FormatBreakdownStats? = null,
) {
    fun goalCurrent(key: GoalKey): Int = when (key) {
        GoalKey.WORDS -> totalWords
        GoalKey.VOLUMES -> totalVolumes
        GoalKey.SERIES -> completedSeries
        GoalKey.WEB -> completedWeb
    }
}

sealed interface BookDetailState {
    data object Loading : BookDetailState
    data class Loaded(val book: BookItem?) : BookDetailState
}

internal fun computeAnalyticsMetrics(list: List<BookSummary>): AnalyticsMetrics {
    if (list.isEmpty()) return AnalyticsMetrics()

    val statusCounts = IntArray(BookStatus.entries.size)
    val seriesCounts = IntArray(BookStatus.entries.size)
    val webCounts = IntArray(BookStatus.entries.size)
    val singleCounts = IntArray(BookStatus.entries.size)

    var totalWords = 0
    var totalVolumes = 0
    var anyCountVolumes = false
    var completedSeries = 0
    var completedWeb = 0

    var seriesTotal = 0
    var seriesWords = 0
    var webTotal = 0
    var webWords = 0
    var singleTotal = 0
    var singleWords = 0

    for (item in list) {
        val stIdx = item.status.ordinal
        statusCounts[stIdx]++

        val words = item.effectiveWords
        totalWords += words
        totalVolumes += item.effectiveVolumes
        if (item.format != BookFormat.WEB && item.countVolumes) {
            anyCountVolumes = true
        }

        when (item.format) {
            BookFormat.SERIES -> {
                seriesTotal++
                seriesWords += words
                seriesCounts[stIdx]++
                if (item.status == BookStatus.COMPLETED) completedSeries++
            }
            BookFormat.WEB -> {
                webTotal++
                webWords += words
                webCounts[stIdx]++
                if (item.status == BookStatus.COMPLETED) completedWeb++
            }
            BookFormat.SINGLE -> {
                singleTotal++
                singleWords += words
                singleCounts[stIdx]++
            }
        }
    }

    fun IntArray.toStatusMap(): Map<BookStatus, Int> =
        BookStatus.entries.associateWith { this[it.ordinal] }

    val seriesBreakdown = if (seriesTotal > 0) {
        FormatBreakdownStats(
            count = seriesTotal,
            totalWords = seriesWords,
            countByStatus = seriesCounts.toStatusMap(),
        )
    } else null

    val webBreakdown = if (webTotal > 0) {
        FormatBreakdownStats(
            count = webTotal,
            totalWords = webWords,
            countByStatus = webCounts.toStatusMap(),
        )
    } else null

    val singleBreakdown = if (singleTotal > 0) {
        FormatBreakdownStats(
            count = singleTotal,
            totalWords = singleWords,
            countByStatus = singleCounts.toStatusMap(),
        )
    } else null

    val mergedCount = seriesTotal + singleTotal
    val mergedPrintBreakdown = if (mergedCount > 0) {
        val mergedStatusMap = BookStatus.entries.associateWith {
            seriesCounts[it.ordinal] + singleCounts[it.ordinal]
        }
        FormatBreakdownStats(
            count = mergedCount,
            totalWords = seriesWords + singleWords,
            countByStatus = mergedStatusMap,
        )
    } else null

    val topByWords = list
        .asSequence()
        .filter { it.effectiveWords > 0 }
        .sortedByDescending { it.effectiveWords }
        .take(5)
        .map { TopWordBook(id = it.id, title = it.title, effectiveWords = it.effectiveWords) }
        .toList()

    return AnalyticsMetrics(
        totalWords = totalWords,
        totalVolumes = totalVolumes,
        anyCountVolumes = anyCountVolumes,
        completedSeries = completedSeries,
        completedWeb = completedWeb,
        totalBooks = list.size,
        countByStatus = statusCounts.toStatusMap(),
        topByWords = topByWords,
        seriesBreakdown = seriesBreakdown,
        webBreakdown = webBreakdown,
        singleBreakdown = singleBreakdown,
        mergedPrintBreakdown = mergedPrintBreakdown,
    )
}

internal fun groupBookSummariesByTab(list: List<BookSummary>): Map<LibraryTab, List<BookSummary>> {
    val sortedAll = list.sortedWith(
        compareBy<BookSummary> { it.status.sortPriority }
            .thenByDescending { it.createdAt }
            .thenBy { it.id },
    )
    val byStatus = list
        .sortedWith(
            compareByDescending<BookSummary> { it.createdAt }
                .thenBy { it.id },
        )
        .groupBy { it.status }

    return LibraryTab.entries.associateWith { tab ->
        if (tab == LibraryTab.ALL) {
            sortedAll
        } else {
            byStatus[tab.status].orEmpty()
        }
    }
}

private data class ProcessedLibraryState(
    val loaded: Boolean,
    val summaries: List<BookSummary>,
    val byTab: Map<LibraryTab, List<BookSummary>>,
    val metrics: AnalyticsMetrics,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ReadTrackerDatabase.getInstance(application)
    private val libraryRepository = LibraryRepository(database.bookDao())
    private val settingsRepository = SettingsRepository(application)

    private val initialCachedThemeMode: ThemeMode = settingsRepository.getCachedThemeMode()
    private val initialCachedNoAiMode: Boolean = settingsRepository.getCachedNoAiMode()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettings(
                themeMode = initialCachedThemeMode,
                noAiMode = initialCachedNoAiMode,
            ),
        )

    private val processedLibrary: StateFlow<ProcessedLibraryState> = libraryRepository.bookSummariesFlow
        .map { list ->
            ProcessedLibraryState(
                loaded = true,
                summaries = list,
                byTab = groupBookSummariesByTab(list),
                metrics = computeAnalyticsMetrics(list),
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ProcessedLibraryState(
                loaded = false,
                summaries = emptyList(),
                byTab = LibraryTab.entries.associateWith { emptyList() },
                metrics = AnalyticsMetrics(),
            ),
        )

    val bookSummaries: StateFlow<List<BookSummary>> = processedLibrary
        .map { it.summaries }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    val booksByTab: StateFlow<Map<LibraryTab, List<BookSummary>>> = processedLibrary
        .map { it.byTab }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = LibraryTab.entries.associateWith { emptyList() },
        )

    val analyticsMetrics: StateFlow<AnalyticsMetrics> = processedLibrary
        .map { it.metrics }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AnalyticsMetrics(),
        )

    private val _selectedTab = MutableStateFlow(LibraryTab.ALL)
    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private var userChangedTabEarly = false

    init {
        viewModelScope.launch {
            val prefsDeferred = async(Dispatchers.IO) { settingsRepository.getInitialPrefs() }
            val booksLoadedDeferred = async { processedLibrary.first { it.loaded } }

            val initialPrefs = prefsDeferred.await()
            if (!userChangedTabEarly) {
                _selectedTab.value = initialPrefs.lastSelectedTab
            }
            booksLoadedDeferred.await()
            _isReady.value = true
        }
        viewModelScope.launch {
            delay(950)
            _isReady.value = true
        }
    }

    fun getCachedThemeMode(): ThemeMode = initialCachedThemeMode

    fun getCachedNoAiMode(): Boolean = initialCachedNoAiMode

    fun observeBookState(id: String): Flow<BookDetailState> =
        libraryRepository.observeBook(id).map { BookDetailState.Loaded(it) }

    fun selectTab(tab: LibraryTab) {
        userChangedTabEarly = true
        if (_selectedTab.value == tab) return
        _selectedTab.value = tab
        viewModelScope.launch {
            settingsRepository.updateLastSelectedTab(tab)
        }
    }

    fun saveBook(book: BookItem) {
        viewModelScope.launch {
            libraryRepository.saveBook(book)
        }
    }

    fun deleteBook(id: String) {
        viewModelScope.launch {
            libraryRepository.deleteBook(id)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.updateThemeMode(mode) }
    }

    fun setStatsMode(mode: StatsMode) {
        viewModelScope.launch { settingsRepository.updateStatsMode(mode) }
    }

    fun setWordsCardStyle(style: WordsCardStyle) {
        viewModelScope.launch { settingsRepository.updateWordsCardStyle(style) }
    }

    fun setCardStyle(style: CardStyle) {
        viewModelScope.launch { settingsRepository.updateCardStyle(style) }
    }

    fun setShowStatusLabel(show: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowStatusLabel(show) }
    }

    fun setShowCardArrow(show: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowCardArrow(show) }
    }

    fun setSingleLineTitle(singleLine: Boolean) {
        viewModelScope.launch { settingsRepository.updateSingleLineTitle(singleLine) }
    }

    fun setCardScale(scale: Float) {
        viewModelScope.launch { settingsRepository.updateCardScale(scale) }
    }

    fun setLibraryTitleScale(scale: Float) {
        viewModelScope.launch { settingsRepository.updateLibraryTitleScale(scale) }
    }

    fun setStatusDividerPosition(position: StatusDividerPosition) {
        viewModelScope.launch { settingsRepository.updateStatusDividerPosition(position) }
    }

    fun setTitleDividerMode(mode: TitleDividerMode) {
        viewModelScope.launch { settingsRepository.updateTitleDividerMode(mode) }
    }

    fun setCenterAppBarTitle(center: Boolean) {
        viewModelScope.launch { settingsRepository.updateCenterAppBarTitle(center) }
    }

    fun setSmoothPhysics(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateSmoothPhysics(enabled) }
    }

    fun setNoAiMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateNoAiMode(enabled) }
    }

    fun setNoAiSolidProgressBar(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateNoAiSolidProgressBar(enabled) }
    }

    fun setNoAiStandardFont(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateNoAiStandardFont(enabled) }
    }

    fun setCustomLibraryTitle(title: String) {
        viewModelScope.launch { settingsRepository.updateCustomLibraryTitle(title) }
    }

    fun toggleAnalyticsSection(section: AnalyticsSectionId, enabled: Boolean) {
        viewModelScope.launch {
            val current = settings.value.analyticsSections.toMutableList()
            if (enabled) {
                if (!current.contains(section)) current.add(section)
            } else {
                current.remove(section)
            }
            settingsRepository.updateAnalyticsSections(current)
        }
    }

    fun moveAnalyticsSection(index: Int, delta: Int) {
        viewModelScope.launch {
            val current = settings.value.analyticsSections.toMutableList()
            val target = index + delta
            if (index in current.indices && target in current.indices) {
                val moved = current.removeAt(index)
                current.add(target, moved)
                settingsRepository.updateAnalyticsSections(current)
            }
        }
    }

    fun reorderAnalyticsSection(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            val current = settings.value.analyticsSections.toMutableList()
            if (fromIndex in current.indices && toIndex in current.indices && fromIndex != toIndex) {
                val moved = current.removeAt(fromIndex)
                current.add(toIndex, moved)
                settingsRepository.updateAnalyticsSections(current)
            }
        }
    }

    fun setFormatCompactHideIcons(v: Boolean) {
        viewModelScope.launch { settingsRepository.updateFormatCompactHideIcons(v) }
    }

    fun setFormatCompactBoxIcons(v: Boolean) {
        viewModelScope.launch { settingsRepository.updateFormatCompactBoxIcons(v) }
    }

    fun setFormatCompactHideCount(v: Boolean) {
        viewModelScope.launch { settingsRepository.updateFormatCompactHideCount(v) }
    }

    fun setFormatCompactBoxCount(v: Boolean) {
        viewModelScope.launch { settingsRepository.updateFormatCompactBoxCount(v) }
    }

    fun setFormatCompactMergePrint(v: Boolean) {
        viewModelScope.launch { settingsRepository.updateFormatCompactMergePrint(v) }
    }

    fun setFormatCompactPrintNames(v: Boolean) {
        viewModelScope.launch { settingsRepository.updateFormatCompactPrintNames(v) }
    }

    fun setGoal(goal: GoalKey, target: Int) {
        viewModelScope.launch { settingsRepository.updateGoal(goal, target) }
    }

    fun setColor(target: ColorTarget, argb: Long) {
        viewModelScope.launch { settingsRepository.updateColor(target, argb) }
    }

    fun resetColors() {
        viewModelScope.launch { settingsRepository.resetColors() }
    }

    fun resetAllSettings() {
        viewModelScope.launch { settingsRepository.resetAllSettings() }
    }

    suspend fun buildLibraryExportJson(): String {
        val snapshot = libraryRepository.getAllSnapshot()
        return BackupSerializer.exportLibraryJson(snapshot)
    }

    fun parseLibraryImport(rawJson: String): Result<List<BookItem>> = runCatching {
        BackupSerializer.parseLibraryJson(rawJson)
    }

    suspend fun applyLibraryImport(books: List<BookItem>, merge: Boolean) {
        libraryRepository.importBooks(books, merge = merge)
    }

    suspend fun buildSettingsExportJson(): String {
        val snapshot = settingsRepository.getSnapshot()
        return BackupSerializer.exportSettingsJson(snapshot)
    }

    suspend fun importSettingsFromJson(rawJson: String): Result<Unit> = runCatching {
        val current = settingsRepository.getSnapshot()
        val parsed = BackupSerializer.parseSettingsJson(rawJson, current)
        settingsRepository.applySettings(parsed)
    }
}
