package com.example.data.settings

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlin.math.roundToInt
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.model.LibraryTab
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "readtracker_lite_settings")

enum class ThemeMode(val label: String, val subtitle: String, val code: Int) {
    AMOLED("AMOLED", "Чистый чёрный #000000", 0),
    DARK("Тёмная", "Глубокий графитовый #0F0F0F", 1),
    LIGHT("Светлая", "Мягкий светлый #F2F2F7", 2);

    companion object {
        fun fromCode(code: Int): ThemeMode = entries.firstOrNull { it.code == code } ?: DARK
    }
}

enum class StatsMode(val code: Int, val label: String, val subtitle: String) {
    SERIES_VOLUMES(0, "Серии + тома", "Завершено серий и прочитано томов"),
    SERIES_WEB(1, "Серии + веб", "Завершено серий и завершено веб-новелл"),
    ALL(2, "Все метрики", "Серии, веб-новеллы и прочитано томов");

    companion object {
        fun fromCode(code: Int): StatsMode = when (code) {
            0 -> SERIES_VOLUMES
            1 -> SERIES_WEB
            else -> ALL
        }
    }
}

enum class CardStyle(val label: String, val subtitle: String) {
    COMPACT("Компактный", "Полоса статуса слева, аккуратный блок"),
    MINIMAL("Минимал", "Без лишних деталей: точка статуса и строка данных"),
    NUMBERS("Цифры", "Крупное число слов справа и компактная строка");

    companion object {
        fun fromName(name: String?): CardStyle =
            entries.firstOrNull { it.name == name } ?: COMPACT
    }
}

enum class StatusDividerPosition(val label: String, val subtitle: String) {
    BOTTOM("Под статусами", "Линия внизу блока со статусами"),
    HIDDEN("Скрыть", "Убрать разделительную линию");

    companion object {
        fun fromName(name: String?): StatusDividerPosition =
            if (name == HIDDEN.name) HIDDEN else BOTTOM
    }
}

enum class TitleDividerMode(val label: String, val subtitle: String) {
    ALL("Все", "Линия сверху, между тайтлами и снизу"),
    WITHOUT_TOP("Без верхнего", "Только верхний тайтл без линии сверху"),
    NONE("Без разделителей", "Убрать все разделители между тайтлами");

    companion object {
        fun fromName(name: String?): TitleDividerMode =
            entries.firstOrNull { it.name == name } ?: ALL
    }
}

enum class WordsCardStyle(val label: String, val subtitle: String) {
    ORIGINAL("Крупные карточки", "Отдельные карточки для сводки, форматов и целей"),
    INLINE("Компактный список", "Плотные единые блоки по всей аналитике");

    val isCompact: Boolean
        get() = this == INLINE

    companion object {
        fun fromName(name: String?): WordsCardStyle =
            entries.firstOrNull { it.name == name } ?: ORIGINAL
    }
}

enum class AnalyticsSectionId(val key: String, val label: String) {
    FORMAT_DETAIL("formatDetail", "Подробно по форматам"),
    TOP_WORDS("topWords", "Топ-5 по словам"),
    STATUS_BREAKDOWN("statusBreakdown", "По статусам"),
    GOALS("goals", "Цели");

    companion object {
        val defaultOrder: List<AnalyticsSectionId> = listOf(
            FORMAT_DETAIL,
            TOP_WORDS,
            STATUS_BREAKDOWN,
            GOALS,
        )

        fun fromKey(key: String): AnalyticsSectionId? =
            entries.firstOrNull { it.key == key }
    }
}

enum class GoalKey(val key: String, val label: String) {
    WORDS("words", "Слов прочитать"),
    VOLUMES("volumes", "Томов прочитать"),
    SERIES("series", "Серий завершить"),
    WEB("web", "Веб-новелл завершить");

    companion object {
        fun fromKey(key: String): GoalKey? = entries.firstOrNull { it.key == key }
    }
}

object DefaultColors {
    const val ACCENT: Long = 0xFFFF9F0AL
    const val PLANNED: Long = 0xFF60A5FAL
    const val READING: Long = 0xFF34D399L
    const val PAUSED: Long = 0xFFFBBF24L
    const val COMPLETED: Long = 0xFFA78BFAL
    const val DROPPED: Long = 0xFFF87171L
    const val TAG_SERIES: Long = 0xFFA78BFAL
    const val TAG_WEB: Long = 0xFFFBBF24L
    const val TAG_SINGLE: Long = 0xFFFF9F0AL
    const val FORMAT_SERIES: Long = 0xFFA78BFAL
    const val FORMAT_WEB: Long = 0xFF8297E8L
    const val FORMAT_SINGLE: Long = 0xFF8FB7A0L
}

enum class ColorTarget(val key: String, val label: String, val defaultColor: Long) {
    ACCENT("accentValue", "Акцент", DefaultColors.ACCENT),
    PLANNED("cPlannedValue", "В планах", DefaultColors.PLANNED),
    READING("cReadingValue", "Читаю", DefaultColors.READING),
    PAUSED("cPausedValue", "На паузе", DefaultColors.PAUSED),
    COMPLETED("cCompletedValue", "Завершено", DefaultColors.COMPLETED),
    DROPPED("cDroppedValue", "Брошено", DefaultColors.DROPPED),
    TAG_SERIES("tagSeriesValue", "Тег «Серия»", DefaultColors.TAG_SERIES),
    TAG_WEB("tagWebValue", "Тег «Веб»", DefaultColors.TAG_WEB),
    TAG_SINGLE("tagSingleValue", "Тег «Сингл»", DefaultColors.TAG_SINGLE),
    FORMAT_SERIES("formatSeriesValue", "Формат: Серии", DefaultColors.FORMAT_SERIES),
    FORMAT_WEB("formatWebValue", "Формат: Веб", DefaultColors.FORMAT_WEB),
    FORMAT_SINGLE("formatSingleValue", "Формат: Одиночные тома", DefaultColors.FORMAT_SINGLE),
}

@Immutable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val statsMode: StatsMode = StatsMode.ALL,
    val wordsCardStyle: WordsCardStyle = WordsCardStyle.ORIGINAL,
    val cardStyle: CardStyle = CardStyle.COMPACT,
    val showStatusLabel: Boolean = true,
    val showCardArrow: Boolean = true,
    val singleLineTitle: Boolean = false,
    val cardScale: Float = 1.0f,
    val libraryTitleScale: Float = 1.0f,
    val statusDividerPosition: StatusDividerPosition = StatusDividerPosition.BOTTOM,
    val titleDividerMode: TitleDividerMode = TitleDividerMode.ALL,
    val centerAppBarTitle: Boolean = false,
    val smoothPhysics: Boolean = true,
    val noAiMode: Boolean = false,
    val noAiSolidProgressBar: Boolean = false,
    val noAiStandardFont: Boolean = true,
    val customLibraryTitle: String = "",
    val analyticsSections: List<AnalyticsSectionId> = AnalyticsSectionId.defaultOrder,
    val formatCompactHideIcons: Boolean = false,
    val formatCompactBoxIcons: Boolean = false,
    val formatCompactHideCount: Boolean = false,
    val formatCompactBoxCount: Boolean = false,
    val formatCompactMergePrint: Boolean = false,
    val formatCompactPrintNames: Boolean = false,
    val goals: Map<GoalKey, Int> = emptyMap(),
    val accentColor: Long = DefaultColors.ACCENT,
    val plannedColor: Long = DefaultColors.PLANNED,
    val readingColor: Long = DefaultColors.READING,
    val pausedColor: Long = DefaultColors.PAUSED,
    val completedColor: Long = DefaultColors.COMPLETED,
    val droppedColor: Long = DefaultColors.DROPPED,
    val tagSeriesColor: Long = DefaultColors.TAG_SERIES,
    val tagWebColor: Long = DefaultColors.TAG_WEB,
    val tagSingleColor: Long = DefaultColors.TAG_SINGLE,
    val formatSeriesColor: Long = DefaultColors.FORMAT_SERIES,
    val formatWebColor: Long = DefaultColors.FORMAT_WEB,
    val formatSingleColor: Long = DefaultColors.FORMAT_SINGLE,
) {
    val effectiveLibraryTitle: String
        get() = customLibraryTitle.trim().ifEmpty { "Библиотека" }

    companion object {
        const val CARD_SCALE_MIN = 0.80f
        const val CARD_SCALE_MAX = 1.30f
        const val LIBRARY_TITLE_SCALE_MIN = 0.75f
        const val LIBRARY_TITLE_SCALE_MAX = 1.50f

        fun clampCardScale(value: Float): Float {
            if (!value.isFinite()) return 1.0f
            val clamped = value.coerceIn(CARD_SCALE_MIN, CARD_SCALE_MAX)
            return ((clamped * 20f).roundToInt() / 20f)
        }

        fun clampLibraryTitleScale(value: Float): Float {
            if (!value.isFinite()) return 1.0f
            val clamped = value.coerceIn(LIBRARY_TITLE_SCALE_MIN, LIBRARY_TITLE_SCALE_MAX)
            return ((clamped * 20f).roundToInt() / 20f)
        }
    }

    fun colorForStatus(status: BookStatus): Long = when (status) {
        BookStatus.PLANNED -> plannedColor
        BookStatus.READING -> readingColor
        BookStatus.PAUSED -> pausedColor
        BookStatus.COMPLETED -> completedColor
        BookStatus.DROPPED -> droppedColor
    }

    fun colorForTag(format: BookFormat): Long = when (format) {
        BookFormat.SERIES -> tagSeriesColor
        BookFormat.WEB -> tagWebColor
        BookFormat.SINGLE -> tagSingleColor
    }

    fun colorForFormat(format: BookFormat): Long = when (format) {
        BookFormat.SERIES -> formatSeriesColor
        BookFormat.WEB -> formatWebColor
        BookFormat.SINGLE -> formatSingleColor
    }

    fun colorForTarget(target: ColorTarget): Long = when (target) {
        ColorTarget.ACCENT -> accentColor
        ColorTarget.PLANNED -> plannedColor
        ColorTarget.READING -> readingColor
        ColorTarget.PAUSED -> pausedColor
        ColorTarget.COMPLETED -> completedColor
        ColorTarget.DROPPED -> droppedColor
        ColorTarget.TAG_SERIES -> tagSeriesColor
        ColorTarget.TAG_WEB -> tagWebColor
        ColorTarget.TAG_SINGLE -> tagSingleColor
        ColorTarget.FORMAT_SERIES -> formatSeriesColor
        ColorTarget.FORMAT_WEB -> formatWebColor
        ColorTarget.FORMAT_SINGLE -> formatSingleColor
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = intPreferencesKey("theme_mode")
        val STATS_MODE = intPreferencesKey("stats_mode")
        val WORDS_CARD_STYLE = stringPreferencesKey("words_card_style")
        val CARD_STYLE = stringPreferencesKey("card_style")
        val SHOW_STATUS_LABEL = booleanPreferencesKey("show_status_label")
        val SHOW_CARD_ARROW = booleanPreferencesKey("show_card_arrow")
        val SINGLE_LINE_TITLE = booleanPreferencesKey("single_line_title")
        val CARD_SCALE = floatPreferencesKey("card_scale")
        val LIBRARY_TITLE_SCALE = floatPreferencesKey("library_title_scale")
        val STATUS_DIVIDER_POSITION = stringPreferencesKey("status_divider_position")
        val TITLE_DIVIDER_MODE = stringPreferencesKey("title_divider_mode")
        val CENTER_APPBAR_TITLE = booleanPreferencesKey("center_appbar_title")
        val SMOOTH_PHYSICS = booleanPreferencesKey("smooth_physics")
        val NO_AI_MODE = booleanPreferencesKey("no_ai_mode")
        val NO_AI_SOLID_PROGRESS_BAR = booleanPreferencesKey("no_ai_solid_progress_bar")
        val NO_AI_STANDARD_FONT = booleanPreferencesKey("no_ai_standard_font")
        val CUSTOM_LIBRARY_TITLE = stringPreferencesKey("custom_library_title")
        val ANALYTICS_SECTIONS = stringPreferencesKey("analytics_sections")
        val FMT_HIDE_ICONS = booleanPreferencesKey("fmt_hide_icons")
        val FMT_BOX_ICONS = booleanPreferencesKey("fmt_box_icons")
        val FMT_HIDE_COUNT = booleanPreferencesKey("fmt_hide_count")
        val FMT_BOX_COUNT = booleanPreferencesKey("fmt_box_count")
        val FMT_MERGE_PRINT = booleanPreferencesKey("fmt_merge_print")
        val FMT_PRINT_NAMES = booleanPreferencesKey("fmt_print_names")
        val GOALS = stringPreferencesKey("goals")
        val ACCENT = longPreferencesKey("color_accent")
        val PLANNED = longPreferencesKey("color_planned")
        val READING = longPreferencesKey("color_reading")
        val PAUSED = longPreferencesKey("color_paused")
        val COMPLETED = longPreferencesKey("color_completed")
        val DROPPED = longPreferencesKey("color_dropped")
        val TAG_SERIES = longPreferencesKey("color_tag_series")
        val TAG_WEB = longPreferencesKey("color_tag_web")
        val TAG_SINGLE = longPreferencesKey("color_tag_single")
        val FMT_SERIES = longPreferencesKey("color_fmt_series")
        val FMT_WEB = longPreferencesKey("color_fmt_web")
        val FMT_SINGLE = longPreferencesKey("color_fmt_single")
        val LAST_SELECTED_TAB = stringPreferencesKey("last_selected_tab")
    }

    data class InitialAppPrefs(
        val settings: AppSettings,
        val lastSelectedTab: LibraryTab,
    )

    private val themeCachePrefs by lazy {
        context.applicationContext.getSharedPreferences("readtracker_theme_cache", Context.MODE_PRIVATE)
    }

    fun getCachedThemeMode(): ThemeMode {
        val code = themeCachePrefs.getInt("theme_mode", ThemeMode.DARK.code)
        return ThemeMode.fromCode(code)
    }

    fun getCachedNoAiMode(): Boolean =
        themeCachePrefs.getBoolean("no_ai_mode", false)

    private fun cacheVisualPrefs(mode: ThemeMode, noAiMode: Boolean) {
        themeCachePrefs.edit()
            .putInt("theme_mode", mode.code)
            .putBoolean("no_ai_mode", noAiMode)
            .apply()
    }

    private fun mapPrefsToSettings(prefs: Preferences): AppSettings {
        val parsedSections = prefs[Keys.ANALYTICS_SECTIONS]?.let { raw ->
            try {
                val arr = JSONArray(raw)
                val list = mutableListOf<AnalyticsSectionId>()
                for (i in 0 until arr.length()) {
                    AnalyticsSectionId.fromKey(arr.optString(i))?.let {
                        if (!list.contains(it)) list.add(it)
                    }
                }
                list
            } catch (_: Exception) {
                AnalyticsSectionId.defaultOrder
            }
        } ?: AnalyticsSectionId.defaultOrder

        val parsedGoals = prefs[Keys.GOALS]?.let { raw ->
            try {
                val obj = JSONObject(raw)
                val map = mutableMapOf<GoalKey, Int>()
                obj.keys().forEach { k ->
                    val gk = GoalKey.fromKey(k)
                    val v = obj.optInt(k, 0)
                    if (gk != null && v > 0) map[gk] = v
                }
                map
            } catch (_: Exception) {
                emptyMap()
            }
        } ?: emptyMap()

        val printNames = prefs[Keys.FMT_PRINT_NAMES] ?: false
        val mergePrint = if (printNames) false else (prefs[Keys.FMT_MERGE_PRINT] ?: false)
        val themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.code)

        return AppSettings(
            themeMode = themeMode,
            statsMode = StatsMode.fromCode(prefs[Keys.STATS_MODE] ?: StatsMode.ALL.code),
            wordsCardStyle = WordsCardStyle.fromName(prefs[Keys.WORDS_CARD_STYLE]),
            cardStyle = CardStyle.fromName(prefs[Keys.CARD_STYLE]),
            showStatusLabel = prefs[Keys.SHOW_STATUS_LABEL] ?: true,
            showCardArrow = prefs[Keys.SHOW_CARD_ARROW] ?: true,
            singleLineTitle = prefs[Keys.SINGLE_LINE_TITLE] ?: false,
            cardScale = AppSettings.clampCardScale(prefs[Keys.CARD_SCALE] ?: 1.0f),
            libraryTitleScale = AppSettings.clampLibraryTitleScale(prefs[Keys.LIBRARY_TITLE_SCALE] ?: 1.0f),
            statusDividerPosition = StatusDividerPosition.fromName(prefs[Keys.STATUS_DIVIDER_POSITION]),
            titleDividerMode = TitleDividerMode.fromName(prefs[Keys.TITLE_DIVIDER_MODE]),
            centerAppBarTitle = prefs[Keys.CENTER_APPBAR_TITLE] ?: false,
            smoothPhysics = prefs[Keys.SMOOTH_PHYSICS] ?: true,
            noAiMode = prefs[Keys.NO_AI_MODE] ?: false,
            noAiSolidProgressBar = prefs[Keys.NO_AI_SOLID_PROGRESS_BAR] ?: false,
            noAiStandardFont = prefs[Keys.NO_AI_STANDARD_FONT] ?: true,
            customLibraryTitle = prefs[Keys.CUSTOM_LIBRARY_TITLE] ?: "",
            analyticsSections = parsedSections,
            formatCompactHideIcons = prefs[Keys.FMT_HIDE_ICONS] ?: false,
            formatCompactBoxIcons = prefs[Keys.FMT_BOX_ICONS] ?: false,
            formatCompactHideCount = prefs[Keys.FMT_HIDE_COUNT] ?: false,
            formatCompactBoxCount = prefs[Keys.FMT_BOX_COUNT] ?: false,
            formatCompactMergePrint = mergePrint,
            formatCompactPrintNames = printNames,
            goals = parsedGoals,
            accentColor = prefs[Keys.ACCENT] ?: DefaultColors.ACCENT,
            plannedColor = prefs[Keys.PLANNED] ?: DefaultColors.PLANNED,
            readingColor = prefs[Keys.READING] ?: DefaultColors.READING,
            pausedColor = prefs[Keys.PAUSED] ?: DefaultColors.PAUSED,
            completedColor = prefs[Keys.COMPLETED] ?: DefaultColors.COMPLETED,
            droppedColor = prefs[Keys.DROPPED] ?: DefaultColors.DROPPED,
            tagSeriesColor = prefs[Keys.TAG_SERIES] ?: DefaultColors.TAG_SERIES,
            tagWebColor = prefs[Keys.TAG_WEB] ?: DefaultColors.TAG_WEB,
            tagSingleColor = prefs[Keys.TAG_SINGLE] ?: DefaultColors.TAG_SINGLE,
            formatSeriesColor = prefs[Keys.FMT_SERIES] ?: DefaultColors.FORMAT_SERIES,
            formatWebColor = prefs[Keys.FMT_WEB] ?: DefaultColors.FORMAT_WEB,
            formatSingleColor = prefs[Keys.FMT_SINGLE] ?: DefaultColors.FORMAT_SINGLE,
        )
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        mapPrefsToSettings(prefs).also { cacheVisualPrefs(it.themeMode, it.noAiMode) }
    }

    suspend fun getInitialPrefs(): InitialAppPrefs {
        val prefs = context.settingsDataStore.data.first()
        val settings = mapPrefsToSettings(prefs)
        cacheVisualPrefs(settings.themeMode, settings.noAiMode)
        val tab = LibraryTab.fromName(prefs[Keys.LAST_SELECTED_TAB])
        return InitialAppPrefs(settings = settings, lastSelectedTab = tab)
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun getLastSelectedTab(): LibraryTab {
        val prefs = context.settingsDataStore.data.first()
        return LibraryTab.fromName(prefs[Keys.LAST_SELECTED_TAB])
    }

    suspend fun updateLastSelectedTab(tab: LibraryTab) {
        context.settingsDataStore.edit { it[Keys.LAST_SELECTED_TAB] = tab.name }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        cacheVisualPrefs(mode, getCachedNoAiMode())
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun updateStatsMode(mode: StatsMode) {
        context.settingsDataStore.edit { it[Keys.STATS_MODE] = mode.code }
    }

    suspend fun updateWordsCardStyle(style: WordsCardStyle) {
        context.settingsDataStore.edit { it[Keys.WORDS_CARD_STYLE] = style.name }
    }

    suspend fun updateCardStyle(style: CardStyle) {
        context.settingsDataStore.edit { it[Keys.CARD_STYLE] = style.name }
    }

    suspend fun updateShowStatusLabel(show: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_STATUS_LABEL] = show }
    }

    suspend fun updateShowCardArrow(show: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_CARD_ARROW] = show }
    }

    suspend fun updateSingleLineTitle(singleLine: Boolean) {
        context.settingsDataStore.edit { it[Keys.SINGLE_LINE_TITLE] = singleLine }
    }

    suspend fun updateCardScale(scale: Float) {
        context.settingsDataStore.edit { it[Keys.CARD_SCALE] = AppSettings.clampCardScale(scale) }
    }

    suspend fun updateLibraryTitleScale(scale: Float) {
        context.settingsDataStore.edit { it[Keys.LIBRARY_TITLE_SCALE] = AppSettings.clampLibraryTitleScale(scale) }
    }

    suspend fun updateStatusDividerPosition(position: StatusDividerPosition) {
        context.settingsDataStore.edit { it[Keys.STATUS_DIVIDER_POSITION] = position.name }
    }

    suspend fun updateTitleDividerMode(mode: TitleDividerMode) {
        context.settingsDataStore.edit { it[Keys.TITLE_DIVIDER_MODE] = mode.name }
    }

    suspend fun updateCenterAppBarTitle(center: Boolean) {
        context.settingsDataStore.edit { it[Keys.CENTER_APPBAR_TITLE] = center }
    }

    suspend fun updateSmoothPhysics(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SMOOTH_PHYSICS] = enabled }
    }

    suspend fun updateNoAiMode(enabled: Boolean) {
        cacheVisualPrefs(getCachedThemeMode(), enabled)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.NO_AI_MODE] = enabled
            if (enabled) {
                prefs[Keys.NO_AI_STANDARD_FONT] = true
            }
        }
    }

    suspend fun updateNoAiSolidProgressBar(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NO_AI_SOLID_PROGRESS_BAR] = enabled }
    }

    suspend fun updateNoAiStandardFont(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NO_AI_STANDARD_FONT] = enabled }
    }

    suspend fun updateCustomLibraryTitle(title: String) {
        context.settingsDataStore.edit { it[Keys.CUSTOM_LIBRARY_TITLE] = title.trim() }
    }

    suspend fun updateAnalyticsSections(sections: List<AnalyticsSectionId>) {
        val arr = JSONArray()
        sections.distinct().forEach { arr.put(it.key) }
        context.settingsDataStore.edit { it[Keys.ANALYTICS_SECTIONS] = arr.toString() }
    }

    suspend fun updateFormatCompactHideIcons(v: Boolean) {
        context.settingsDataStore.edit { it[Keys.FMT_HIDE_ICONS] = v }
    }

    suspend fun updateFormatCompactBoxIcons(v: Boolean) {
        context.settingsDataStore.edit { it[Keys.FMT_BOX_ICONS] = v }
    }

    suspend fun updateFormatCompactHideCount(v: Boolean) {
        context.settingsDataStore.edit { it[Keys.FMT_HIDE_COUNT] = v }
    }

    suspend fun updateFormatCompactBoxCount(v: Boolean) {
        context.settingsDataStore.edit { it[Keys.FMT_BOX_COUNT] = v }
    }

    suspend fun updateFormatCompactMergePrint(v: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.FMT_MERGE_PRINT] = v
            if (v) it[Keys.FMT_PRINT_NAMES] = false
        }
    }

    suspend fun updateFormatCompactPrintNames(v: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.FMT_PRINT_NAMES] = v
            if (v) it[Keys.FMT_MERGE_PRINT] = false
        }
    }

    suspend fun updateGoal(goal: GoalKey, target: Int) {
        context.settingsDataStore.edit { prefs ->
            val obj = try {
                JSONObject(prefs[Keys.GOALS] ?: "{}")
            } catch (_: Exception) {
                JSONObject()
            }
            if (target > 0) obj.put(goal.key, target) else obj.remove(goal.key)
            prefs[Keys.GOALS] = obj.toString()
        }
    }

    suspend fun updateColor(target: ColorTarget, argb: Long) {
        context.settingsDataStore.edit { prefs ->
            val key = when (target) {
                ColorTarget.ACCENT -> Keys.ACCENT
                ColorTarget.PLANNED -> Keys.PLANNED
                ColorTarget.READING -> Keys.READING
                ColorTarget.PAUSED -> Keys.PAUSED
                ColorTarget.COMPLETED -> Keys.COMPLETED
                ColorTarget.DROPPED -> Keys.DROPPED
                ColorTarget.TAG_SERIES -> Keys.TAG_SERIES
                ColorTarget.TAG_WEB -> Keys.TAG_WEB
                ColorTarget.TAG_SINGLE -> Keys.TAG_SINGLE
                ColorTarget.FORMAT_SERIES -> Keys.FMT_SERIES
                ColorTarget.FORMAT_WEB -> Keys.FMT_WEB
                ColorTarget.FORMAT_SINGLE -> Keys.FMT_SINGLE
            }
            prefs[key] = argb
        }
    }

    suspend fun resetColors() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ACCENT] = DefaultColors.ACCENT
            prefs[Keys.PLANNED] = DefaultColors.PLANNED
            prefs[Keys.READING] = DefaultColors.READING
            prefs[Keys.PAUSED] = DefaultColors.PAUSED
            prefs[Keys.COMPLETED] = DefaultColors.COMPLETED
            prefs[Keys.DROPPED] = DefaultColors.DROPPED
            prefs[Keys.TAG_SERIES] = DefaultColors.TAG_SERIES
            prefs[Keys.TAG_WEB] = DefaultColors.TAG_WEB
            prefs[Keys.TAG_SINGLE] = DefaultColors.TAG_SINGLE
            prefs[Keys.FMT_SERIES] = DefaultColors.FORMAT_SERIES
            prefs[Keys.FMT_WEB] = DefaultColors.FORMAT_WEB
            prefs[Keys.FMT_SINGLE] = DefaultColors.FORMAT_SINGLE
        }
    }

    suspend fun applySettings(settings: AppSettings) {
        cacheVisualPrefs(settings.themeMode, settings.noAiMode)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.code
            prefs[Keys.STATS_MODE] = settings.statsMode.code
            prefs[Keys.WORDS_CARD_STYLE] = settings.wordsCardStyle.name
            prefs[Keys.CARD_STYLE] = settings.cardStyle.name
            prefs[Keys.SHOW_STATUS_LABEL] = settings.showStatusLabel
            prefs[Keys.SHOW_CARD_ARROW] = settings.showCardArrow
            prefs[Keys.SINGLE_LINE_TITLE] = settings.singleLineTitle
            prefs[Keys.CARD_SCALE] = AppSettings.clampCardScale(settings.cardScale)
            prefs[Keys.LIBRARY_TITLE_SCALE] = AppSettings.clampLibraryTitleScale(settings.libraryTitleScale)
            prefs[Keys.STATUS_DIVIDER_POSITION] = settings.statusDividerPosition.name
            prefs[Keys.TITLE_DIVIDER_MODE] = settings.titleDividerMode.name
            prefs[Keys.CENTER_APPBAR_TITLE] = settings.centerAppBarTitle
            prefs[Keys.SMOOTH_PHYSICS] = settings.smoothPhysics
            prefs[Keys.NO_AI_MODE] = settings.noAiMode
            prefs[Keys.NO_AI_SOLID_PROGRESS_BAR] = settings.noAiSolidProgressBar
            prefs[Keys.CUSTOM_LIBRARY_TITLE] = settings.customLibraryTitle.trim()

            val arr = JSONArray()
            settings.analyticsSections.distinct().forEach { arr.put(it.key) }
            prefs[Keys.ANALYTICS_SECTIONS] = arr.toString()

            prefs[Keys.FMT_HIDE_ICONS] = settings.formatCompactHideIcons
            prefs[Keys.FMT_BOX_ICONS] = settings.formatCompactBoxIcons
            prefs[Keys.FMT_HIDE_COUNT] = settings.formatCompactHideCount
            prefs[Keys.FMT_BOX_COUNT] = settings.formatCompactBoxCount
            prefs[Keys.FMT_MERGE_PRINT] = settings.formatCompactMergePrint
            prefs[Keys.FMT_PRINT_NAMES] = settings.formatCompactPrintNames

            val goalObj = JSONObject()
            settings.goals.forEach { (k, v) -> if (v > 0) goalObj.put(k.key, v) }
            prefs[Keys.GOALS] = goalObj.toString()

            prefs[Keys.ACCENT] = settings.accentColor
            prefs[Keys.PLANNED] = settings.plannedColor
            prefs[Keys.READING] = settings.readingColor
            prefs[Keys.PAUSED] = settings.pausedColor
            prefs[Keys.COMPLETED] = settings.completedColor
            prefs[Keys.DROPPED] = settings.droppedColor
            prefs[Keys.TAG_SERIES] = settings.tagSeriesColor
            prefs[Keys.TAG_WEB] = settings.tagWebColor
            prefs[Keys.TAG_SINGLE] = settings.tagSingleColor
            prefs[Keys.FMT_SERIES] = settings.formatSeriesColor
            prefs[Keys.FMT_WEB] = settings.formatWebColor
            prefs[Keys.FMT_SINGLE] = settings.formatSingleColor
        }
    }

    suspend fun resetAllSettings() {
        applySettings(AppSettings())
    }
}
