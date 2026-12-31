package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupSerializer
import com.example.data.backup.ImportedLibraryData
import com.example.data.backup.UnsupportedVersionException
import com.example.data.backup.WrongBackupTypeException
import com.example.data.local.ReadTrackerDatabase
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.model.LibraryTab
import com.example.data.repository.LibraryRepository
import com.example.data.settings.AnalyticsBlock
import com.example.data.settings.AppFontOption
import com.example.data.settings.AppSettings
import com.example.data.settings.BookStatusOrder
import com.example.data.settings.CardStyle
import com.example.data.settings.ColorRole
import com.example.data.settings.ColorThemePreset
import com.example.data.settings.GoalKey
import com.example.data.settings.GoalsState
import com.example.data.settings.SettingsRepository
import com.example.data.settings.StatusTabStyle
import com.example.data.settings.SummaryMetricKey
import com.example.data.settings.ThemeMode
import com.example.ui.components.SnackbarMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
    val name: String,
    val format: BookFormat,
    val status: BookStatus,
    val totalWords: Int,
)

@Immutable
data class AnalyticsMetrics(
    val totalWords: Int = 0,
    val volumesRead: Double = 0.0,
    val seriesDone: Int = 0,
    val webDone: Int = 0,
    val totalTitles: Int = 0,
    val countByStatus: Map<BookStatus, Int> = emptyMap(),
    val topByWords: List<TopWordBook> = emptyList(),
    val seriesBreakdown: FormatBreakdownStats? = null,
    val webBreakdown: FormatBreakdownStats? = null,
    val singleBreakdown: FormatBreakdownStats? = null,
) {
    fun goalCurrent(key: GoalKey): Double = when (key) {
        GoalKey.WORDS -> totalWords.toDouble()
        GoalKey.VOLUMES -> volumesRead
        GoalKey.SERIES -> seriesDone.toDouble()
        GoalKey.WEB -> webDone.toDouble()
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
    var volumesRead = 0.0
    var seriesDone = 0
    var webDone = 0

    var seriesTotal = 0
    var seriesWords = 0
    var webTotal = 0
    var webWords = 0
    var singleTotal = 0
    var singleWords = 0

    for (item in list) {
        val stIdx = item.status.ordinal
        statusCounts[stIdx]++

        val words = item.totalWords
        totalWords += words
        if (item.format == BookFormat.SERIES || item.format == BookFormat.SINGLE) {
            volumesRead += item.readVolumes
        }

        when (item.format) {
            BookFormat.SERIES -> {
                seriesTotal++
                seriesWords += words
                seriesCounts[stIdx]++
                if (item.status == BookStatus.DONE) seriesDone++
            }
            BookFormat.WEB -> {
                webTotal++
                webWords += words
                webCounts[stIdx]++
                if (item.status == BookStatus.DONE) webDone++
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
        FormatBreakdownStats(seriesTotal, seriesWords, seriesCounts.toStatusMap())
    } else null

    val webBreakdown = if (webTotal > 0) {
        FormatBreakdownStats(webTotal, webWords, webCounts.toStatusMap())
    } else null

    val singleBreakdown = if (singleTotal > 0) {
        FormatBreakdownStats(singleTotal, singleWords, singleCounts.toStatusMap())
    } else null

    val topByWords = list
        .asSequence()
        .sortedWith(compareByDescending<BookSummary> { it.totalWords }.thenBy { it.name.lowercase() })
        .take(5)
        .map {
            TopWordBook(
                id = it.id,
                name = it.name,
                format = it.format,
                status = it.status,
                totalWords = it.totalWords,
            )
        }
        .toList()

    return AnalyticsMetrics(
        totalWords = totalWords,
        volumesRead = kotlin.math.round(volumesRead * 100.0) / 100.0,
        seriesDone = seriesDone,
        webDone = webDone,
        totalTitles = list.size,
        countByStatus = statusCounts.toStatusMap(),
        topByWords = topByWords,
        seriesBreakdown = seriesBreakdown,
        webBreakdown = webBreakdown,
        singleBreakdown = singleBreakdown,
    )
}

internal fun groupBookSummariesByTab(
    list: List<BookSummary>,
    statusOrder: List<BookStatus> = BookStatusOrder.DEFAULT_ORDER,
): Map<LibraryTab, List<BookSummary>> {
    val orderRank = BookStatusOrder.normalizeOrder(statusOrder)
        .withIndex()
        .associate { it.value to it.index }
    val sorted = list.sortedWith(
        compareBy<BookSummary> { orderRank[it.status] ?: Int.MAX_VALUE }
            .thenByDescending { it.updatedAt }
            .thenByDescending { it.createdAt }
            .thenBy { it.id },
    )
    val byStatus = sorted.groupBy { it.status }
    return LibraryTab.entries.associateWith { tab ->
        if (tab == LibraryTab.ALL) sorted else byStatus[tab.status].orEmpty()
    }
}

private data class ProcessedLibraryState(
    val loaded: Boolean,
    val summaries: List<BookSummary>,
    val metrics: AnalyticsMetrics,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ReadTrackerDatabase.getInstance(application)
    private val libraryRepository = LibraryRepository(database.bookDao())
    private val settingsRepository = SettingsRepository(application)

    private val initialCachedThemeMode: ThemeMode = settingsRepository.getCachedThemeMode()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettings(theme = initialCachedThemeMode),
        )

    val goals: StateFlow<GoalsState> = settingsRepository.goalsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = GoalsState(),
        )

    private val processedLibrary: StateFlow<ProcessedLibraryState> = libraryRepository.bookSummariesFlow
        .map { list ->
            ProcessedLibraryState(
                loaded = true,
                summaries = list,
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

    val booksByTab: StateFlow<Map<LibraryTab, List<BookSummary>>> = combine(
        processedLibrary,
        settings.map { it.statusSortOrder }.distinctUntilChanged(),
    ) { state, statusOrder ->
        groupBookSummariesByTab(state.summaries, statusOrder)
    }
        .flowOn(Dispatchers.Default)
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

    private val _snackbar = MutableStateFlow<SnackbarMessage?>(null)
    val snackbar: StateFlow<SnackbarMessage?> = _snackbar.asStateFlow()

    private var lastDeletedBook: BookItem? = null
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

    fun observeBookState(id: String): Flow<BookDetailState> =
        libraryRepository.observeBook(id).map { BookDetailState.Loaded(it) }

    fun showSnackbar(
        text: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
        isError: Boolean = false,
    ) {
        _snackbar.value = SnackbarMessage(
            text = text,
            actionLabel = actionLabel,
            onAction = onAction,
            isError = isError,
        )
    }

    fun dismissSnackbar() {
        _snackbar.value = null
    }

    fun selectTab(tab: LibraryTab) {
        userChangedTabEarly = true
        if (_selectedTab.value == tab) return
        _selectedTab.value = tab
        viewModelScope.launch {
            settingsRepository.updateLastSelectedTab(tab)
        }
    }

    fun saveBook(book: BookItem, isEdit: Boolean) {
        viewModelScope.launch {
            libraryRepository.saveBook(book)
            showSnackbar(if (isEdit) "Изменения сохранены" else "Тайтл сохранён")
        }
    }

    fun updateBookStatus(id: String, status: BookStatus) {
        viewModelScope.launch {
            libraryRepository.updateBookStatus(id, status)
            showSnackbar("Статус обновлён")
        }
    }

    fun deleteBookWithUndo(id: String) {
        viewModelScope.launch {
            val snapshot = libraryRepository.observeBook(id).first()
            if (snapshot != null) {
                lastDeletedBook = snapshot
            }
            libraryRepository.deleteBook(id)
            showSnackbar(
                text = "Тайтл удалён",
                actionLabel = if (snapshot != null) "Отмена" else null,
                onAction = if (snapshot != null) {
                    {
                        val toRestore = lastDeletedBook
                        if (toRestore != null) {
                            lastDeletedBook = null
                            viewModelScope.launch {
                                libraryRepository.saveBook(toRestore)
                            }
                        }
                    }
                } else null,
            )
        }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.updateTheme(mode) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateUseDynamicColor(enabled) }
    }

    fun setAccentHex(hex: String) {
        viewModelScope.launch { settingsRepository.updateAccentHex(hex) }
    }

    fun setCustomColor(role: ColorRole, hex: String?) {
        viewModelScope.launch { settingsRepository.updateCustomColor(role, hex) }
    }

    fun resetCustomColors() {
        viewModelScope.launch {
            settingsRepository.resetCustomColors()
            showSnackbar("Цвета сброшены")
        }
    }

    fun applyColorThemePreset(preset: ColorThemePreset) {
        viewModelScope.launch {
            settingsRepository.applyColorThemePreset(preset)
            showSnackbar("Тема «${preset.name}» применена")
        }
    }

    fun saveCurrentColorTheme(name: String) {
        val current = settings.value
        viewModelScope.launch {
            val saved = settingsRepository.saveCustomColorTheme(
                name = name,
                themeMode = current.theme,
                accentHex = current.accentHex,
                customColors = current.customColors,
            )
            showSnackbar("Тема «${saved.name}» сохранена")
        }
    }

    fun deleteSavedColorTheme(preset: ColorThemePreset) {
        viewModelScope.launch {
            settingsRepository.deleteSavedColorTheme(preset.id)
            showSnackbar("Тема «${preset.name}» удалена")
        }
    }

    fun setFontOption(option: AppFontOption) {
        viewModelScope.launch { settingsRepository.updateFontOption(option) }
    }

    fun setCustomFont(name: String, path: String) {
        viewModelScope.launch {
            settingsRepository.saveCustomFont(name, path)
            showSnackbar("Шрифт «$name» применён")
        }
    }

    fun clearCustomFont() {
        viewModelScope.launch {
            settingsRepository.clearCustomFont()
            showSnackbar("Свой шрифт удалён")
        }
    }

    fun setCardStyle(style: CardStyle) {
        viewModelScope.launch { settingsRepository.updateCardStyle(style) }
    }

    fun setStatusTabStyle(style: StatusTabStyle) {
        viewModelScope.launch { settingsRepository.updateStatusTabStyle(style) }
    }

    fun setShowSearchBar(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowSearchBar(enabled) }
    }

    fun setShowAnalyticsBlockTitles(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowAnalyticsBlockTitles(enabled) }
    }

    fun setShowBlockBorders(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowBlockBorders(enabled) }
    }

    fun toggleAnalyticsBlock(block: AnalyticsBlock, enabled: Boolean) {
        viewModelScope.launch { settingsRepository.toggleAnalyticsBlock(block, enabled) }
    }

    fun moveAnalyticsBlock(block: AnalyticsBlock, delta: Int) {
        viewModelScope.launch { settingsRepository.moveAnalyticsBlock(block, delta) }
    }

    fun toggleSummaryMetric(metric: SummaryMetricKey, enabled: Boolean) {
        viewModelScope.launch { settingsRepository.toggleSummaryMetric(metric, enabled) }
    }

    fun moveStatusOrder(status: BookStatus, delta: Int) {
        viewModelScope.launch { settingsRepository.moveStatusOrder(status, delta) }
    }

    fun resetStatusOrder() {
        viewModelScope.launch {
            settingsRepository.resetStatusOrder()
            showSnackbar("Порядок статусов сброшен")
        }
    }

    fun setLibraryTitle(title: String) {
        viewModelScope.launch {
            settingsRepository.updateLibraryTitle(title)
            showSnackbar("Заголовок обновлён")
        }
    }

    fun setGoal(goal: GoalKey, target: Int?) {
        viewModelScope.launch { settingsRepository.updateGoal(goal, target) }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            settingsRepository.resetAllSettings()
            showSnackbar("Настройки сброшены")
        }
    }

    suspend fun buildLibraryExportJson(): String {
        val snapshot = libraryRepository.getAllSnapshot()
        val goalsSnapshot = settingsRepository.getGoalsSnapshot()
        return BackupSerializer.exportLibraryJson(snapshot, goalsSnapshot)
    }

    fun parseLibraryImport(rawJson: String): Result<ImportedLibraryData> = runCatching {
        BackupSerializer.parseLibraryJson(rawJson)
    }

    suspend fun applyLibraryImport(data: ImportedLibraryData) {
        libraryRepository.replaceAllBooks(data.titles)
        if (data.goals != null) {
            settingsRepository.applyGoals(data.goals)
        }
        showSnackbar("Импортировано: ${data.titles.size} тайтлов")
    }

    suspend fun buildSettingsExportJson(): String {
        val snapshot = settingsRepository.getSettingsSnapshot()
        return BackupSerializer.exportSettingsJson(snapshot)
    }

    suspend fun parseSettingsImport(rawJson: String): Result<AppSettings> = runCatching {
        val current = settingsRepository.getSettingsSnapshot()
        BackupSerializer.parseSettingsJson(rawJson, current)
    }

    suspend fun applySettingsImport(imported: AppSettings) {
        settingsRepository.applySettings(imported)
        showSnackbar("Настройки применены")
    }

    fun mapImportErrorMessage(error: Throwable): String = when (error) {
        is WrongBackupTypeException -> error.message ?: "Выбран другой тип файла"
        is UnsupportedVersionException -> error.message ?: "Версия файла не поддерживается"
        else -> "Неверный формат файла"
    }
}
