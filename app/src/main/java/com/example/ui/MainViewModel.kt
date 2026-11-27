package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupSerializer
import com.example.data.local.ReadTrackerDatabase
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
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
import com.example.data.settings.WordsCardStyle
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class AnalyticsMetrics(
    val totalWords: Int = 0,
    val totalVolumes: Int = 0,
    val anyCountVolumes: Boolean = false,
    val completedSeries: Int = 0,
    val completedWeb: Int = 0,
    val totalBooks: Int = 0,
    val countByStatus: Map<BookStatus, Int> = emptyMap(),
    val topByWords: List<BookItem> = emptyList(),
) {
    fun goalCurrent(key: GoalKey): Int = when (key) {
        GoalKey.WORDS -> totalWords
        GoalKey.VOLUMES -> totalVolumes
        GoalKey.SERIES -> completedSeries
        GoalKey.WEB -> completedWeb
    }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ReadTrackerDatabase.getInstance(application)
    private val libraryRepository = LibraryRepository(database.bookDao())
    private val settingsRepository = SettingsRepository(application)

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings(),
        )

    val books: StateFlow<List<BookItem>> = libraryRepository.booksFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private val _selectedTab = MutableStateFlow<LibraryTab?>(null)
    val selectedTab: StateFlow<LibraryTab?> = _selectedTab.asStateFlow()

    init {
        viewModelScope.launch {
            val savedTab = settingsRepository.getLastSelectedTab()
            if (_selectedTab.value == null) {
                _selectedTab.value = savedTab
            }
        }
    }

    val booksByTab: StateFlow<Map<LibraryTab, List<BookItem>>> = books
        .map { list ->
            val sortedAll = list.sortedWith(
                compareBy<BookItem> { it.status.sortPriority }
                    .thenByDescending { it.createdAt }
                    .thenBy { it.id },
            )
            val byStatus = list
                .sortedWith(
                    compareByDescending<BookItem> { it.createdAt }
                        .thenBy { it.id },
                )
                .groupBy { it.status }

            LibraryTab.entries.associateWith { tab ->
                if (tab == LibraryTab.ALL) {
                    sortedAll
                } else {
                    byStatus[tab.status].orEmpty()
                }
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LibraryTab.entries.associateWith { emptyList() },
        )

    val analyticsMetrics: StateFlow<AnalyticsMetrics> = books
        .map { list ->
            val statusCounts = BookStatus.entries.associateWith { s ->
                list.count { it.status == s }
            }
            val totalWords = list.sumOf { it.effectiveWords }
            val totalVolumes = list.sumOf { it.effectiveVolumes }
            val anyCountVolumes = list.any { it.format != BookFormat.WEB && it.countVolumes }
            val completedSeries = list.count {
                it.status == BookStatus.COMPLETED && it.format == BookFormat.SERIES
            }
            val completedWeb = list.count {
                it.status == BookStatus.COMPLETED && it.format == BookFormat.WEB
            }
            val topByWords = list
                .filter { it.effectiveWords > 0 }
                .sortedByDescending { it.effectiveWords }
                .take(5)
            AnalyticsMetrics(
                totalWords = totalWords,
                totalVolumes = totalVolumes,
                anyCountVolumes = anyCountVolumes,
                completedSeries = completedSeries,
                completedWeb = completedWeb,
                totalBooks = list.size,
                countByStatus = statusCounts,
                topByWords = topByWords,
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AnalyticsMetrics(),
        )

    fun observeBook(id: String): Flow<BookItem?> = libraryRepository.observeBook(id)

    fun selectTab(tab: LibraryTab) {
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

    fun setCenterAppBarTitle(center: Boolean) {
        viewModelScope.launch { settingsRepository.updateCenterAppBarTitle(center) }
    }

    fun setSmoothPhysics(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateSmoothPhysics(enabled) }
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
