package com.example.data.settings

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LibraryTab
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "readtracker_lite_settings")

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "Система"),
    LIGHT("light", "Светлая"),
    DARK("dark", "Тёмная"),
    AMOLED("amoled", "AMOLED");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull {
                it.key.equals(key?.trim(), ignoreCase = true) ||
                    it.name.equals(key?.trim(), ignoreCase = true)
            } ?: SYSTEM

        fun fromLegacyCode(code: Int): ThemeMode = when (code) {
            0 -> AMOLED
            1 -> DARK
            2 -> LIGHT
            else -> SYSTEM
        }
    }
}

enum class CardStyle(val key: String, val label: String, val subtitle: String) {
    COZY("cozy", "Уютный", "Контрастная карточка с бейджами, прогрессом и словами"),
    COMPACT("compact", "Компактный", "Плотное отображение в списке с полосой статуса"),
    MINIMAL("minimal", "Минимал", "Чистая строка: название, статус и количество слов");

    companion object {
        fun fromKey(raw: String?): CardStyle =
            entries.firstOrNull {
                it.key.equals(raw?.trim(), ignoreCase = true) ||
                    it.name.equals(raw?.trim(), ignoreCase = true)
            } ?: COZY
    }
}

enum class GoalKey(val key: String, val label: String) {
    WORDS("words", "Слов прочитать"),
    VOLUMES("volumes", "Томов прочитать"),
    SERIES("series", "Серий завершить"),
    WEB("web", "Веб-новелл завершить");

    companion object {
        fun fromKey(key: String?): GoalKey? =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) }
    }
}

enum class AnalyticsBlock(
    val key: String,
    val label: String,
    val subtitle: String,
) {
    SUMMARY("summary", "Сводка", "Главные показатели чтения"),
    FORMATS("formats", "По форматам", "Доля слов по форматам"),
    STATUSES("statuses", "По статусам", "Тайтлы по статусам"),
    TOP_WORDS("top_words", "Топ по словам", "Самые объёмные тайтлы"),
    GOALS("goals", "Цели чтения", "Прогресс по целям");

    companion object {
        val DEFAULT_ORDER: List<AnalyticsBlock> = listOf(SUMMARY, FORMATS, STATUSES, TOP_WORDS, GOALS)
        val DEFAULT_ENABLED: Set<AnalyticsBlock> = entries.toSet()

        fun fromKey(key: String?): AnalyticsBlock? =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) }

        fun normalizeOrder(raw: List<AnalyticsBlock>): List<AnalyticsBlock> {
            val distinct = raw.distinct()
            val missing = DEFAULT_ORDER.filter { it !in distinct }
            return distinct + missing
        }

        fun parseOrder(raw: String?): List<AnalyticsBlock> {
            if (raw.isNullOrBlank()) return DEFAULT_ORDER
            val parsed = raw.split(",").mapNotNull { fromKey(it) }
            return normalizeOrder(parsed)
        }

        fun serializeOrder(order: List<AnalyticsBlock>): String =
            normalizeOrder(order).joinToString(",") { it.key }

        fun parseEnabled(raw: String?): Set<AnalyticsBlock> {
            if (raw == null) return DEFAULT_ENABLED
            if (raw.isBlank()) return emptySet()
            return raw.split(",").mapNotNull { fromKey(it) }.toSet()
        }

        fun serializeEnabled(enabled: Set<AnalyticsBlock>): String =
            entries.filter { it in enabled }.joinToString(",") { it.key }
    }
}

enum class SummaryMetricKey(
    val key: String,
    val label: String,
) {
    WORDS("words", "Прочитано слов"),
    SERIES_DONE("series_done", "Серий завершено"),
    VOLUMES_READ("volumes_read", "Прочитано томов"),
    WEB_DONE("web_done", "Веб завершено"),
    TOTAL_TITLES("total_titles", "Всего тайтлов");

    companion object {
        val DEFAULT_ENABLED: List<SummaryMetricKey> = listOf(WORDS, SERIES_DONE, VOLUMES_READ)

        fun fromKey(key: String?): SummaryMetricKey? =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) }

        fun parseList(raw: String?): List<SummaryMetricKey> {
            if (raw == null) return DEFAULT_ENABLED
            val parsed = raw.split(",").mapNotNull { fromKey(it) }.distinct()
            return if (parsed.isEmpty()) listOf(WORDS) else parsed
        }

        fun serializeList(list: List<SummaryMetricKey>): String =
            entries.filter { it in list }.joinToString(",") { it.key }
    }
}

@Immutable
data class AccentPreset(val name: String, val hex: String)

object AccentPresets {
    const val DEFAULT_HEX = "#1A73E8"

    val all: List<AccentPreset> = listOf(
        AccentPreset("Google Blue", "#1A73E8"),
        AccentPreset("Pixel Teal", "#006A6A"),
        AccentPreset("Android Green", "#146C2E"),
        AccentPreset("Classic Indigo", "#3F51B5"),
        AccentPreset("M3 Lavender", "#6750A4"),
        AccentPreset("Coral Red", "#B3261E"),
    )

    fun normalizeHexOrNull(raw: String): String? {
        val clean = raw.trim().removePrefix("#").uppercase()
        if (clean.length != 6) return null
        if (!clean.all { it in '0'..'9' || it in 'A'..'F' }) return null
        return "#$clean"
    }
}

@Immutable
data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val accentHex: String = AccentPresets.DEFAULT_HEX,
    val cardStyle: CardStyle = CardStyle.COZY,
    val showSearchBar: Boolean = true,
    val analyticsBlockOrder: List<AnalyticsBlock> = AnalyticsBlock.DEFAULT_ORDER,
    val enabledAnalyticsBlocks: Set<AnalyticsBlock> = AnalyticsBlock.DEFAULT_ENABLED,
    val summaryMetrics: List<SummaryMetricKey> = SummaryMetricKey.DEFAULT_ENABLED,
)

@Immutable
data class GoalsState(
    val words: Int? = null,
    val volumes: Int? = null,
    val series: Int? = null,
    val web: Int? = null,
) {
    fun valueFor(key: GoalKey): Int? = when (key) {
        GoalKey.WORDS -> words
        GoalKey.VOLUMES -> volumes
        GoalKey.SERIES -> series
        GoalKey.WEB -> web
    }

    fun withValue(key: GoalKey, value: Int?): GoalsState = when (key) {
        GoalKey.WORDS -> copy(words = value)
        GoalKey.VOLUMES -> copy(volumes = value)
        GoalKey.SERIES -> copy(series = value)
        GoalKey.WEB -> copy(web = value)
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
        val THEME = stringPreferencesKey("v4_theme")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("v4_dynamic_color")
        val ACCENT_HEX = stringPreferencesKey("v4_accent_hex")
        val CARD_STYLE = stringPreferencesKey("v4_card_style")
        val SHOW_SEARCH_BAR = booleanPreferencesKey("v4_show_search_bar")
        val ANALYTICS_ORDER = stringPreferencesKey("v4_analytics_order")
        val ANALYTICS_ENABLED = stringPreferencesKey("v4_analytics_enabled")
        val SUMMARY_METRICS = stringPreferencesKey("v4_summary_metrics")
        val GOALS_JSON = stringPreferencesKey("goals")
        val LAST_SELECTED_TAB = stringPreferencesKey("last_selected_tab")

        val V3_CARD_STYLE = stringPreferencesKey("v3_card_style")
    }

    data class InitialAppPrefs(
        val settings: AppSettings,
        val goals: GoalsState,
        val lastSelectedTab: LibraryTab,
    )

    private val themeCachePrefs by lazy {
        context.applicationContext.getSharedPreferences("readtracker_theme_cache", Context.MODE_PRIVATE)
    }

    fun getCachedThemeMode(): ThemeMode =
        ThemeMode.fromKey(themeCachePrefs.getString("v4_theme_key", ThemeMode.SYSTEM.key))

    private fun cacheTheme(mode: ThemeMode) {
        themeCachePrefs.edit().putString("v4_theme_key", mode.key).apply()
    }

    private fun parseGoals(raw: String?): GoalsState {
        if (raw.isNullOrBlank()) return GoalsState()
        return try {
            val obj = JSONObject(raw)
            fun optPos(key: String): Int? =
                if (obj.has(key) && !obj.isNull(key)) obj.optInt(key, 0).takeIf { it > 0 } else null
            GoalsState(
                words = optPos(GoalKey.WORDS.key),
                volumes = optPos(GoalKey.VOLUMES.key),
                series = optPos(GoalKey.SERIES.key),
                web = optPos(GoalKey.WEB.key),
            )
        } catch (_: Exception) {
            GoalsState()
        }
    }

    private fun serializeGoals(goals: GoalsState): String = JSONObject().apply {
        put(GoalKey.WORDS.key, goals.words ?: JSONObject.NULL)
        put(GoalKey.VOLUMES.key, goals.volumes ?: JSONObject.NULL)
        put(GoalKey.SERIES.key, goals.series ?: JSONObject.NULL)
        put(GoalKey.WEB.key, goals.web ?: JSONObject.NULL)
    }.toString()

    private fun mapPrefsToSettings(prefs: Preferences): AppSettings {
        val theme = if (prefs.contains(Keys.THEME)) {
            ThemeMode.fromKey(prefs[Keys.THEME])
        } else {
            ThemeMode.SYSTEM
        }
        val useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true
        val accentHex = AccentPresets.normalizeHexOrNull(prefs[Keys.ACCENT_HEX] ?: "")
            ?: AccentPresets.DEFAULT_HEX
        val cardStyle = when {
            prefs.contains(Keys.CARD_STYLE) -> CardStyle.fromKey(prefs[Keys.CARD_STYLE])
            prefs.contains(Keys.V3_CARD_STYLE) -> CardStyle.fromKey(prefs[Keys.V3_CARD_STYLE])
            else -> CardStyle.COZY
        }
        val showSearchBar = prefs[Keys.SHOW_SEARCH_BAR] ?: true
        val order = AnalyticsBlock.parseOrder(prefs[Keys.ANALYTICS_ORDER])
        val enabled = AnalyticsBlock.parseEnabled(prefs[Keys.ANALYTICS_ENABLED])
        val summaryMetrics = SummaryMetricKey.parseList(prefs[Keys.SUMMARY_METRICS])
        return AppSettings(
            theme = theme,
            useDynamicColor = useDynamicColor,
            accentHex = accentHex,
            cardStyle = cardStyle,
            showSearchBar = showSearchBar,
            analyticsBlockOrder = order,
            enabledAnalyticsBlocks = enabled,
            summaryMetrics = summaryMetrics,
        )
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        mapPrefsToSettings(prefs).also { cacheTheme(it.theme) }
    }

    val goalsFlow: Flow<GoalsState> = context.settingsDataStore.data.map { prefs ->
        parseGoals(prefs[Keys.GOALS_JSON])
    }

    suspend fun getInitialPrefs(): InitialAppPrefs {
        val prefs = context.settingsDataStore.data.first()
        val settings = mapPrefsToSettings(prefs)
        if ((prefs[Keys.SCHEMA_VERSION] ?: 1) < 4) {
            applySettings(settings)
        }
        cacheTheme(settings.theme)
        val goals = parseGoals(prefs[Keys.GOALS_JSON])
        val tab = LibraryTab.fromName(prefs[Keys.LAST_SELECTED_TAB])
        return InitialAppPrefs(settings = settings, goals = goals, lastSelectedTab = tab)
    }

    suspend fun getSettingsSnapshot(): AppSettings = settingsFlow.first()

    suspend fun getGoalsSnapshot(): GoalsState = goalsFlow.first()

    suspend fun updateLastSelectedTab(tab: LibraryTab) {
        context.settingsDataStore.edit { it[Keys.LAST_SELECTED_TAB] = tab.name }
    }

    suspend fun updateTheme(mode: ThemeMode) {
        cacheTheme(mode)
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = 4
            it[Keys.THEME] = mode.key
        }
    }

    suspend fun updateUseDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = 4
            it[Keys.USE_DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun updateAccentHex(hex: String) {
        val norm = AccentPresets.normalizeHexOrNull(hex) ?: AccentPresets.DEFAULT_HEX
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = 4
            it[Keys.ACCENT_HEX] = norm
            it[Keys.USE_DYNAMIC_COLOR] = false
        }
    }

    suspend fun updateCardStyle(style: CardStyle) {
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = 4
            it[Keys.CARD_STYLE] = style.key
        }
    }

    suspend fun updateShowSearchBar(enabled: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = 4
            it[Keys.SHOW_SEARCH_BAR] = enabled
        }
    }

    suspend fun toggleAnalyticsBlock(block: AnalyticsBlock, enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = 4
            val cur = AnalyticsBlock.parseEnabled(prefs[Keys.ANALYTICS_ENABLED]).toMutableSet()
            if (enabled) cur.add(block) else cur.remove(block)
            prefs[Keys.ANALYTICS_ENABLED] = AnalyticsBlock.serializeEnabled(cur)
        }
    }

    suspend fun moveAnalyticsBlock(block: AnalyticsBlock, delta: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = 4
            val list = AnalyticsBlock.parseOrder(prefs[Keys.ANALYTICS_ORDER]).toMutableList()
            val index = list.indexOf(block)
            val targetIndex = index + delta
            if (index != -1 && targetIndex in list.indices) {
                list.removeAt(index)
                list.add(targetIndex, block)
                prefs[Keys.ANALYTICS_ORDER] = AnalyticsBlock.serializeOrder(list)
            }
        }
    }

    suspend fun toggleSummaryMetric(metric: SummaryMetricKey, enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = 4
            val cur = SummaryMetricKey.parseList(prefs[Keys.SUMMARY_METRICS]).toMutableList()
            if (enabled) {
                if (metric !in cur) cur.add(metric)
            } else if (cur.size > 1) {
                cur.remove(metric)
            }
            prefs[Keys.SUMMARY_METRICS] = SummaryMetricKey.serializeList(cur)
        }
    }

    suspend fun updateGoal(goal: GoalKey, target: Int?) {
        val clean = target?.takeIf { it > 0 }
        context.settingsDataStore.edit { prefs ->
            val next = parseGoals(prefs[Keys.GOALS_JSON]).withValue(goal, clean)
            prefs[Keys.GOALS_JSON] = serializeGoals(next)
        }
    }

    suspend fun applyGoals(goals: GoalsState) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.GOALS_JSON] = serializeGoals(goals)
        }
    }

    suspend fun applySettings(settings: AppSettings) {
        cacheTheme(settings.theme)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = 4
            prefs[Keys.THEME] = settings.theme.key
            prefs[Keys.USE_DYNAMIC_COLOR] = settings.useDynamicColor
            prefs[Keys.ACCENT_HEX] = AccentPresets.normalizeHexOrNull(settings.accentHex) ?: AccentPresets.DEFAULT_HEX
            prefs[Keys.CARD_STYLE] = settings.cardStyle.key
            prefs[Keys.SHOW_SEARCH_BAR] = settings.showSearchBar
            prefs[Keys.ANALYTICS_ORDER] = AnalyticsBlock.serializeOrder(settings.analyticsBlockOrder)
            prefs[Keys.ANALYTICS_ENABLED] = AnalyticsBlock.serializeEnabled(settings.enabledAnalyticsBlocks)
            prefs[Keys.SUMMARY_METRICS] = SummaryMetricKey.serializeList(settings.summaryMetrics)
        }
    }

    suspend fun resetAllSettings() {
        applySettings(AppSettings())
    }
}
