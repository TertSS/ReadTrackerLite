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
import com.example.data.model.BookStatus
import com.example.data.model.LibraryTab
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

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
    COZY("cozy", "Обложка", "Книжка с закладкой, статус и счётчик слов"),
    COMPACT("compact", "Компактный", "Плотная строка с вертикальной полоской статуса"),
    MINIMAL("minimal", "Минимальный", "Лаконичная строка в стиле списка чатов");

    companion object {
        fun fromKey(raw: String?): CardStyle =
            entries.firstOrNull {
                it.key.equals(raw?.trim(), ignoreCase = true) ||
                    it.name.equals(raw?.trim(), ignoreCase = true)
            } ?: COZY
    }
}

enum class StatusTabStyle(val key: String, val label: String, val subtitle: String) {
    CHIPS("chips", "Чипы", "Скруглённые капсулы с заливкой"),
    UNDERLINE("underline", "Линия", "Полоска под названием активного статуса");

    companion object {
        fun fromKey(raw: String?): StatusTabStyle =
            entries.firstOrNull {
                it.key.equals(raw?.trim(), ignoreCase = true) ||
                    it.name.equals(raw?.trim(), ignoreCase = true)
            } ?: CHIPS
    }
}

enum class AppFontOption(val key: String, val label: String, val subtitle: String) {
    DEFAULT("golos", "Golos Text", "Шрифт приложения по умолчанию"),
    SYSTEM_SANS("sans", "Системный (Sans)", "Стандартный шрифт Android"),
    SYSTEM_SERIF("serif", "С засечками (Serif)", "Книжный системный шрифт"),
    SYSTEM_MONO("mono", "Моноширинный", "Шрифт фиксированной ширины"),
    SYSTEM_CURSIVE("cursive", "Рукописный", "Декоративный системный шрифт"),
    CUSTOM("custom", "Свой файл", "Загруженный шрифт .ttf / .otf");

    companion object {
        fun fromKey(raw: String?): AppFontOption =
            entries.firstOrNull {
                it.key.equals(raw?.trim(), ignoreCase = true) ||
                    it.name.equals(raw?.trim(), ignoreCase = true)
            } ?: DEFAULT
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

object BookStatusOrder {
    val DEFAULT_ORDER: List<BookStatus> = listOf(
        BookStatus.PLANNED,
        BookStatus.READING,
        BookStatus.PAUSED,
        BookStatus.DROPPED,
        BookStatus.DONE,
    )

    fun normalizeOrder(raw: List<BookStatus>): List<BookStatus> {
        val distinct = raw.distinct()
        val missing = DEFAULT_ORDER.filter { it !in distinct }
        return distinct + missing
    }

    fun parseOrder(raw: String?): List<BookStatus> {
        if (raw.isNullOrBlank()) return DEFAULT_ORDER
        val parsed = raw.split(",").mapNotNull { BookStatus.fromKeyOrLegacy(it) }
        return normalizeOrder(parsed)
    }

    fun serializeOrder(order: List<BookStatus>): String =
        normalizeOrder(order).joinToString(",") { it.key }
}

@Immutable
data class AccentPreset(val name: String, val hex: String)

object AccentPresets {
    const val DEFAULT_HEX = "#2AABEE"

    val all: List<AccentPreset> = listOf(
        AccentPreset("Телеграм", "#2AABEE"),
        AccentPreset("Индиго", "#5C7CFA"),
        AccentPreset("Изумруд", "#2AB87A"),
        AccentPreset("Янтарь", "#F5A623"),
        AccentPreset("Коралл", "#EE5D52"),
        AccentPreset("Аметист", "#9B6BF2"),
    )

    fun normalizeHexOrNull(raw: String): String? {
        val clean = raw.trim().removePrefix("#").uppercase()
        if (clean.length != 6) return null
        if (!clean.all { it in '0'..'9' || it in 'A'..'F' }) return null
        return "#$clean"
    }
}

enum class ColorRoleGroup(val label: String) {
    UI("Интерфейс"),
    STATUSES("Статусы чтения"),
    FORMATS("Форматы и обложки"),
}

enum class ColorRole(
    val key: String,
    val label: String,
    val subtitle: String,
    val group: ColorRoleGroup,
) {
    ACCENT("accent", "Акцент", "Кнопки, ссылки, индикаторы", ColorRoleGroup.UI),
    ON_ACCENT("onAccent", "Текст на акценте", "Подписи и иконки на кнопках", ColorRoleGroup.UI),
    BACKGROUND("background", "Фон экрана", "Основной фон приложения", ColorRoleGroup.UI),
    CARD("card", "Карточки и панели", "Блоки, поиск, нижнее меню", ColorRoleGroup.UI),
    PILL("pill", "Пилюли и треки", "Второстепенные подложки и шкалы", ColorRoleGroup.UI),
    TEXT("text", "Основной текст", "Заголовки и названия книг", ColorRoleGroup.UI),
    MUTED_TEXT("mutedText", "Вторичный текст", "Подписи и неактивные элементы", ColorRoleGroup.UI),
    DIVIDER("divider", "Разделители и рамки", "Линии между строками и контуры", ColorRoleGroup.UI),
    ERROR("error", "Ошибки и удаление", "Предупреждения и сброс", ColorRoleGroup.UI),
    STATUS_READING("statusReading", "Читаю", "Индикатор и чип статуса", ColorRoleGroup.STATUSES),
    STATUS_DONE("statusDone", "Завершено", "Индикатор и чип статуса", ColorRoleGroup.STATUSES),
    STATUS_PAUSED("statusPaused", "На паузе", "Индикатор и чип статуса", ColorRoleGroup.STATUSES),
    STATUS_PLANNED("statusPlanned", "В планах", "Индикатор и чип статуса", ColorRoleGroup.STATUSES),
    STATUS_DROPPED("statusDropped", "Брошено", "Индикатор и чип статуса", ColorRoleGroup.STATUSES),
    FORMAT_SERIES("formatSeries", "Серия", "Обложка и график форматов", ColorRoleGroup.FORMATS),
    FORMAT_WEB("formatWeb", "Веб-новелла", "Обложка и график форматов", ColorRoleGroup.FORMATS),
    FORMAT_SINGLE("formatSingle", "Один том", "Обложка и график форматов", ColorRoleGroup.FORMATS),
}

@Immutable
data class CustomColors(
    val onAccentHex: String? = null,
    val backgroundHex: String? = null,
    val cardHex: String? = null,
    val pillHex: String? = null,
    val textHex: String? = null,
    val mutedTextHex: String? = null,
    val dividerHex: String? = null,
    val errorHex: String? = null,
    val statusReadingHex: String? = null,
    val statusDoneHex: String? = null,
    val statusPausedHex: String? = null,
    val statusPlannedHex: String? = null,
    val statusDroppedHex: String? = null,
    val formatSeriesHex: String? = null,
    val formatWebHex: String? = null,
    val formatSingleHex: String? = null,
) {
    fun get(role: ColorRole): String? = when (role) {
        ColorRole.ACCENT -> null
        ColorRole.ON_ACCENT -> onAccentHex
        ColorRole.BACKGROUND -> backgroundHex
        ColorRole.CARD -> cardHex
        ColorRole.PILL -> pillHex
        ColorRole.TEXT -> textHex
        ColorRole.MUTED_TEXT -> mutedTextHex
        ColorRole.DIVIDER -> dividerHex
        ColorRole.ERROR -> errorHex
        ColorRole.STATUS_READING -> statusReadingHex
        ColorRole.STATUS_DONE -> statusDoneHex
        ColorRole.STATUS_PAUSED -> statusPausedHex
        ColorRole.STATUS_PLANNED -> statusPlannedHex
        ColorRole.STATUS_DROPPED -> statusDroppedHex
        ColorRole.FORMAT_SERIES -> formatSeriesHex
        ColorRole.FORMAT_WEB -> formatWebHex
        ColorRole.FORMAT_SINGLE -> formatSingleHex
    }

    fun with(role: ColorRole, rawHex: String?): CustomColors {
        val hex = rawHex?.let { AccentPresets.normalizeHexOrNull(it) }
        return when (role) {
            ColorRole.ACCENT -> this
            ColorRole.ON_ACCENT -> copy(onAccentHex = hex)
            ColorRole.BACKGROUND -> copy(backgroundHex = hex)
            ColorRole.CARD -> copy(cardHex = hex)
            ColorRole.PILL -> copy(pillHex = hex)
            ColorRole.TEXT -> copy(textHex = hex)
            ColorRole.MUTED_TEXT -> copy(mutedTextHex = hex)
            ColorRole.DIVIDER -> copy(dividerHex = hex)
            ColorRole.ERROR -> copy(errorHex = hex)
            ColorRole.STATUS_READING -> copy(statusReadingHex = hex)
            ColorRole.STATUS_DONE -> copy(statusDoneHex = hex)
            ColorRole.STATUS_PAUSED -> copy(statusPausedHex = hex)
            ColorRole.STATUS_PLANNED -> copy(statusPlannedHex = hex)
            ColorRole.STATUS_DROPPED -> copy(statusDroppedHex = hex)
            ColorRole.FORMAT_SERIES -> copy(formatSeriesHex = hex)
            ColorRole.FORMAT_WEB -> copy(formatWebHex = hex)
            ColorRole.FORMAT_SINGLE -> copy(formatSingleHex = hex)
        }
    }

    fun overrideCount(): Int = listOf(
        onAccentHex, backgroundHex, cardHex, pillHex, textHex, mutedTextHex, dividerHex, errorHex,
        statusReadingHex, statusDoneHex, statusPausedHex, statusPlannedHex, statusDroppedHex,
        formatSeriesHex, formatWebHex, formatSingleHex,
    ).count { it != null }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        ColorRole.entries.forEach { role ->
            val v = get(role)
            if (v != null) put(role.key, v)
        }
    }

    fun toJsonString(): String = toJsonObject().toString()

    companion object {
        fun fromJsonObject(obj: JSONObject?): CustomColors {
            if (obj == null) return CustomColors()
            var result = CustomColors()
            ColorRole.entries.forEach { role ->
                if (role != ColorRole.ACCENT && obj.has(role.key) && !obj.isNull(role.key)) {
                    val norm = AccentPresets.normalizeHexOrNull(obj.optString(role.key))
                    if (norm != null) result = result.with(role, norm)
                }
            }
            return result
        }

        fun fromJsonString(raw: String?): CustomColors {
            if (raw.isNullOrBlank()) return CustomColors()
            return try {
                fromJsonObject(JSONObject(raw))
            } catch (_: Exception) {
                CustomColors()
            }
        }
    }
}

@Immutable
data class ColorThemePreset(
    val id: String,
    val name: String,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentHex: String = AccentPresets.DEFAULT_HEX,
    val customColors: CustomColors = CustomColors(),
    val isBuiltIn: Boolean = false,
) {
    fun matches(settings: AppSettings): Boolean {
        if (settings.useDynamicColor) return false
        if (settings.theme != themeMode) return false
        if (!settings.accentHex.equals(accentHex, ignoreCase = true)) return false
        if (id == DarkThemePresets.NIGHT_BLUE_ID && settings.customColors == CustomColors()) {
            return true
        }
        return settings.customColors == customColors
    }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("theme", themeMode.key)
        put("accentHex", AccentPresets.normalizeHexOrNull(accentHex) ?: AccentPresets.DEFAULT_HEX)
        put("customColors", customColors.toJsonObject())
    }

    companion object {
        const val MAX_NAME_LENGTH = 24

        fun fromJsonObject(obj: JSONObject?): ColorThemePreset? {
            if (obj == null) return null
            val id = obj.optString("id").trim().takeIf { it.isNotEmpty() } ?: return null
            val name = obj.optString("name").trim().take(MAX_NAME_LENGTH).takeIf { it.isNotEmpty() } ?: return null
            val themeMode = ThemeMode.fromKey(obj.optString("theme", ThemeMode.DARK.key))
            val accentHex = AccentPresets.normalizeHexOrNull(obj.optString("accentHex"))
                ?: AccentPresets.DEFAULT_HEX
            val customColors = CustomColors.fromJsonObject(obj.optJSONObject("customColors"))
            return ColorThemePreset(
                id = id,
                name = name,
                themeMode = themeMode,
                accentHex = accentHex,
                customColors = customColors,
                isBuiltIn = false,
            )
        }

        fun parseList(raw: String?): List<ColorThemePreset> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        fromJsonObject(arr.optJSONObject(i))?.let(::add)
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun serializeList(list: List<ColorThemePreset>): String = JSONArray().apply {
            list.forEach { put(it.toJsonObject()) }
        }.toString()
    }
}

object DarkThemePresets {
    const val NIGHT_BLUE_ID = "dark_night_blue"
    const val GRAPHITE_ID = "dark_graphite"
    const val CATPPUCCIN_MOCHA_ID = "dark_catppuccin_mocha"
    const val ROSE_PINE_ID = "dark_rose_pine"

    val all: List<ColorThemePreset> = listOf(
        ColorThemePreset(
            id = NIGHT_BLUE_ID,
            name = "Ночной синий",
            themeMode = ThemeMode.DARK,
            accentHex = "#2AABEE",
            customColors = CustomColors(
                onAccentHex = "#081722",
                backgroundHex = "#131A21",
                cardHex = "#1D2733",
                pillHex = "#2A3B4C",
                textHex = "#F2F6FA",
                mutedTextHex = "#8FA1B2",
                dividerHex = "#344556",
                errorHex = "#FF6B63",
            ),
            isBuiltIn = true,
        ),
        ColorThemePreset(
            id = GRAPHITE_ID,
            name = "Графит",
            themeMode = ThemeMode.DARK,
            accentHex = "#7C9BFF",
            customColors = CustomColors(
                onAccentHex = "#0B1228",
                backgroundHex = "#16171A",
                cardHex = "#212327",
                pillHex = "#2E3137",
                textHex = "#F3F4F6",
                mutedTextHex = "#9BA1AB",
                dividerHex = "#33373E",
                errorHex = "#FF6B6B",
                statusDoneHex = "#4AD295",
                statusPausedHex = "#F0B24C",
                statusPlannedHex = "#9BA5B4",
                statusDroppedHex = "#FF6B6B",
            ),
            isBuiltIn = true,
        ),
        ColorThemePreset(
            id = CATPPUCCIN_MOCHA_ID,
            name = "Catppuccin Mocha",
            themeMode = ThemeMode.DARK,
            accentHex = "#CBA6F7",
            customColors = CustomColors(
                onAccentHex = "#1E1E2E",
                backgroundHex = "#181825",
                cardHex = "#1E1E2E",
                pillHex = "#313244",
                textHex = "#CDD6F4",
                mutedTextHex = "#A6ADC8",
                dividerHex = "#45475A",
                errorHex = "#F38BA8",
                statusDoneHex = "#A6E3A1",
                statusPausedHex = "#F9E2AF",
                statusPlannedHex = "#A6ADC8",
                statusDroppedHex = "#F38BA8",
                formatSeriesHex = "#89B4FA",
                formatWebHex = "#CBA6F7",
                formatSingleHex = "#94E2D5",
            ),
            isBuiltIn = true,
        ),
        ColorThemePreset(
            id = ROSE_PINE_ID,
            name = "Rosé Pine",
            themeMode = ThemeMode.DARK,
            accentHex = "#EBBCBA",
            customColors = CustomColors(
                onAccentHex = "#191724",
                backgroundHex = "#191724",
                cardHex = "#1F1D2E",
                pillHex = "#26233A",
                textHex = "#E0DEF4",
                mutedTextHex = "#908CAA",
                dividerHex = "#403D52",
                errorHex = "#EB6F92",
                statusDoneHex = "#9CCFD8",
                statusPausedHex = "#F6C177",
                statusPlannedHex = "#908CAA",
                statusDroppedHex = "#EB6F92",
                formatSeriesHex = "#31748F",
                formatWebHex = "#C4A7E7",
                formatSingleHex = "#F6C177",
            ),
            isBuiltIn = true,
        ),
    )
}

@Immutable
data class AppSettings(
    val theme: ThemeMode = ThemeMode.DARK,
    val useDynamicColor: Boolean = false,
    val accentHex: String = AccentPresets.DEFAULT_HEX,
    val customColors: CustomColors = CustomColors(),
    val savedColorThemes: List<ColorThemePreset> = emptyList(),
    val fontOption: AppFontOption = AppFontOption.DEFAULT,
    val customFontName: String? = null,
    val customFontPath: String? = null,
    val cardStyle: CardStyle = CardStyle.COZY,
    val statusTabStyle: StatusTabStyle = StatusTabStyle.CHIPS,
    val showSearchBar: Boolean = true,
    val showAnalyticsBlockTitles: Boolean = true,
    val showBlockBorders: Boolean = true,
    val analyticsBlockOrder: List<AnalyticsBlock> = AnalyticsBlock.DEFAULT_ORDER,
    val enabledAnalyticsBlocks: Set<AnalyticsBlock> = AnalyticsBlock.DEFAULT_ENABLED,
    val summaryMetrics: List<SummaryMetricKey> = SummaryMetricKey.DEFAULT_ENABLED,
    val statusSortOrder: List<BookStatus> = BookStatusOrder.DEFAULT_ORDER,
    val libraryTitle: String = DEFAULT_LIBRARY_TITLE,
) {
    companion object {
        const val DEFAULT_LIBRARY_TITLE = "Книги"
        const val MAX_LIBRARY_TITLE_LENGTH = 30
    }
}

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

    private companion object {
        const val CURRENT_SCHEMA_VERSION = 6
    }

    private object Keys {
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
        val THEME = stringPreferencesKey("v4_theme")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("v4_dynamic_color")
        val ACCENT_HEX = stringPreferencesKey("v4_accent_hex")
        val CUSTOM_COLORS = stringPreferencesKey("v4_custom_colors_json")
        val SAVED_COLOR_THEMES = stringPreferencesKey("v4_saved_color_themes_json")
        val FONT_OPTION = stringPreferencesKey("v4_font_option")
        val CUSTOM_FONT_NAME = stringPreferencesKey("v4_custom_font_name")
        val CUSTOM_FONT_PATH = stringPreferencesKey("v4_custom_font_path")
        val CARD_STYLE = stringPreferencesKey("v4_card_style")
        val STATUS_TAB_STYLE = stringPreferencesKey("v4_status_tab_style")
        val SHOW_SEARCH_BAR = booleanPreferencesKey("v4_show_search_bar")
        val SHOW_ANALYTICS_TITLES = booleanPreferencesKey("v4_show_analytics_titles")
        val SHOW_BLOCK_BORDERS = booleanPreferencesKey("v4_show_block_borders")
        val ANALYTICS_ORDER = stringPreferencesKey("v4_analytics_order")
        val ANALYTICS_ENABLED = stringPreferencesKey("v4_analytics_enabled")
        val SUMMARY_METRICS = stringPreferencesKey("v4_summary_metrics")
        val STATUS_SORT_ORDER = stringPreferencesKey("v4_status_sort_order")
        val LIBRARY_TITLE = stringPreferencesKey("v4_library_title")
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
        ThemeMode.fromKey(themeCachePrefs.getString("v4_theme_key", ThemeMode.DARK.key))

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
            ThemeMode.DARK
        }
        val useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false
        val accentHex = AccentPresets.normalizeHexOrNull(prefs[Keys.ACCENT_HEX] ?: "")
            ?: AccentPresets.DEFAULT_HEX
        val customColors = CustomColors.fromJsonString(prefs[Keys.CUSTOM_COLORS])
        val savedColorThemes = ColorThemePreset.parseList(prefs[Keys.SAVED_COLOR_THEMES])
        val customFontName = prefs[Keys.CUSTOM_FONT_NAME]?.takeIf { it.isNotBlank() }
        val customFontPath = prefs[Keys.CUSTOM_FONT_PATH]?.takeIf { it.isNotBlank() }
        val rawFontOption = AppFontOption.fromKey(prefs[Keys.FONT_OPTION])
        val fontOption = if (rawFontOption == AppFontOption.CUSTOM && customFontPath == null) {
            AppFontOption.DEFAULT
        } else {
            rawFontOption
        }
        val cardStyle = when {
            prefs.contains(Keys.CARD_STYLE) -> CardStyle.fromKey(prefs[Keys.CARD_STYLE])
            prefs.contains(Keys.V3_CARD_STYLE) -> CardStyle.fromKey(prefs[Keys.V3_CARD_STYLE])
            else -> CardStyle.COZY
        }
        val statusTabStyle = StatusTabStyle.fromKey(prefs[Keys.STATUS_TAB_STYLE])
        val showSearchBar = prefs[Keys.SHOW_SEARCH_BAR] ?: true
        val showAnalyticsBlockTitles = prefs[Keys.SHOW_ANALYTICS_TITLES] ?: true
        val showBlockBorders = prefs[Keys.SHOW_BLOCK_BORDERS] ?: true
        val order = AnalyticsBlock.parseOrder(prefs[Keys.ANALYTICS_ORDER])
        val enabled = AnalyticsBlock.parseEnabled(prefs[Keys.ANALYTICS_ENABLED])
        val summaryMetrics = SummaryMetricKey.parseList(prefs[Keys.SUMMARY_METRICS])
        val statusSortOrder = BookStatusOrder.parseOrder(prefs[Keys.STATUS_SORT_ORDER])
        val libraryTitle = prefs[Keys.LIBRARY_TITLE]
            ?.trim()
            ?.take(AppSettings.MAX_LIBRARY_TITLE_LENGTH)
            ?.ifEmpty { null }
            ?: AppSettings.DEFAULT_LIBRARY_TITLE
        return AppSettings(
            theme = theme,
            useDynamicColor = useDynamicColor,
            accentHex = accentHex,
            customColors = customColors,
            savedColorThemes = savedColorThemes,
            fontOption = fontOption,
            customFontName = customFontName,
            customFontPath = customFontPath,
            cardStyle = cardStyle,
            statusTabStyle = statusTabStyle,
            showSearchBar = showSearchBar,
            showAnalyticsBlockTitles = showAnalyticsBlockTitles,
            showBlockBorders = showBlockBorders,
            analyticsBlockOrder = order,
            enabledAnalyticsBlocks = enabled,
            summaryMetrics = summaryMetrics,
            statusSortOrder = statusSortOrder,
            libraryTitle = libraryTitle,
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
        var settings = mapPrefsToSettings(prefs)
        val currentSchema = prefs[Keys.SCHEMA_VERSION] ?: 1
        if (currentSchema < CURRENT_SCHEMA_VERSION) {
            settings = settings.copy(
                theme = ThemeMode.DARK,
                useDynamicColor = false,
                accentHex = AccentPresets.DEFAULT_HEX,
            )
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
            it[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            it[Keys.THEME] = mode.key
        }
    }

    suspend fun updateUseDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            it[Keys.USE_DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun updateAccentHex(hex: String) {
        val norm = AccentPresets.normalizeHexOrNull(hex) ?: AccentPresets.DEFAULT_HEX
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            it[Keys.ACCENT_HEX] = norm
            it[Keys.USE_DYNAMIC_COLOR] = false
        }
    }

    suspend fun updateCustomColor(role: ColorRole, hex: String?) {
        if (role == ColorRole.ACCENT) {
            updateAccentHex(hex ?: AccentPresets.DEFAULT_HEX)
            return
        }
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            val current = CustomColors.fromJsonString(prefs[Keys.CUSTOM_COLORS])
            prefs[Keys.CUSTOM_COLORS] = current.with(role, hex).toJsonString()
        }
    }

    suspend fun resetCustomColors() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            prefs[Keys.ACCENT_HEX] = AccentPresets.DEFAULT_HEX
            prefs[Keys.CUSTOM_COLORS] = CustomColors().toJsonString()
        }
    }

    suspend fun applyColorThemePreset(preset: ColorThemePreset) {
        cacheTheme(preset.themeMode)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            prefs[Keys.THEME] = preset.themeMode.key
            prefs[Keys.USE_DYNAMIC_COLOR] = false
            prefs[Keys.ACCENT_HEX] = AccentPresets.normalizeHexOrNull(preset.accentHex)
                ?: AccentPresets.DEFAULT_HEX
            prefs[Keys.CUSTOM_COLORS] = preset.customColors.toJsonString()
        }
    }

    suspend fun saveCustomColorTheme(
        name: String,
        themeMode: ThemeMode,
        accentHex: String,
        customColors: CustomColors,
    ): ColorThemePreset {
        val cleanName = name.trim().take(ColorThemePreset.MAX_NAME_LENGTH).ifEmpty { "Моя тема" }
        val preset = ColorThemePreset(
            id = "custom_${UUID.randomUUID()}",
            name = cleanName,
            themeMode = themeMode,
            accentHex = AccentPresets.normalizeHexOrNull(accentHex) ?: AccentPresets.DEFAULT_HEX,
            customColors = customColors,
            isBuiltIn = false,
        )
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            val current = ColorThemePreset.parseList(prefs[Keys.SAVED_COLOR_THEMES])
            prefs[Keys.SAVED_COLOR_THEMES] = ColorThemePreset.serializeList(listOf(preset) + current)
        }
        return preset
    }

    suspend fun deleteSavedColorTheme(id: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            val next = ColorThemePreset.parseList(prefs[Keys.SAVED_COLOR_THEMES]).filterNot { it.id == id }
            prefs[Keys.SAVED_COLOR_THEMES] = ColorThemePreset.serializeList(next)
        }
    }

    suspend fun updateFontOption(option: AppFontOption) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            val hasCustom = !prefs[Keys.CUSTOM_FONT_PATH].isNullOrBlank()
            prefs[Keys.FONT_OPTION] = if (option == AppFontOption.CUSTOM && !hasCustom) {
                AppFontOption.DEFAULT.key
            } else {
                option.key
            }
        }
    }

    suspend fun saveCustomFont(name: String, path: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            prefs[Keys.FONT_OPTION] = AppFontOption.CUSTOM.key
            prefs[Keys.CUSTOM_FONT_NAME] = name
            prefs[Keys.CUSTOM_FONT_PATH] = path
        }
    }

    suspend fun clearCustomFont() {
        runCatching {
            val dir = java.io.File(context.filesDir, "custom_fonts")
            if (dir.exists()) dir.deleteRecursively()
        }
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            prefs.remove(Keys.CUSTOM_FONT_NAME)
            prefs.remove(Keys.CUSTOM_FONT_PATH)
            if (AppFontOption.fromKey(prefs[Keys.FONT_OPTION]) == AppFontOption.CUSTOM) {
                prefs[Keys.FONT_OPTION] = AppFontOption.DEFAULT.key
            }
        }
    }

    suspend fun updateCardStyle(style: CardStyle) {
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            it[Keys.CARD_STYLE] = style.key
        }
    }

    suspend fun updateStatusTabStyle(style: StatusTabStyle) {
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            it[Keys.STATUS_TAB_STYLE] = style.key
        }
    }

    suspend fun updateShowSearchBar(enabled: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            it[Keys.SHOW_SEARCH_BAR] = enabled
        }
    }

    suspend fun updateShowAnalyticsBlockTitles(enabled: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            it[Keys.SHOW_ANALYTICS_TITLES] = enabled
        }
    }

    suspend fun updateShowBlockBorders(enabled: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            it[Keys.SHOW_BLOCK_BORDERS] = enabled
        }
    }

    suspend fun toggleAnalyticsBlock(block: AnalyticsBlock, enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            val cur = AnalyticsBlock.parseEnabled(prefs[Keys.ANALYTICS_ENABLED]).toMutableSet()
            if (enabled) cur.add(block) else cur.remove(block)
            prefs[Keys.ANALYTICS_ENABLED] = AnalyticsBlock.serializeEnabled(cur)
        }
    }

    suspend fun moveAnalyticsBlock(block: AnalyticsBlock, delta: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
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
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            val cur = SummaryMetricKey.parseList(prefs[Keys.SUMMARY_METRICS]).toMutableList()
            if (enabled) {
                if (metric !in cur) cur.add(metric)
            } else if (cur.size > 1) {
                cur.remove(metric)
            }
            prefs[Keys.SUMMARY_METRICS] = SummaryMetricKey.serializeList(cur)
        }
    }

    suspend fun moveStatusOrder(status: BookStatus, delta: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            val list = BookStatusOrder.parseOrder(prefs[Keys.STATUS_SORT_ORDER]).toMutableList()
            val index = list.indexOf(status)
            val targetIndex = index + delta
            if (index != -1 && targetIndex in list.indices) {
                list.removeAt(index)
                list.add(targetIndex, status)
                prefs[Keys.STATUS_SORT_ORDER] = BookStatusOrder.serializeOrder(list)
            }
        }
    }

    suspend fun resetStatusOrder() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            prefs[Keys.STATUS_SORT_ORDER] = BookStatusOrder.serializeOrder(BookStatusOrder.DEFAULT_ORDER)
        }
    }

    suspend fun updateLibraryTitle(raw: String) {
        val clean = raw.trim()
            .take(AppSettings.MAX_LIBRARY_TITLE_LENGTH)
            .ifEmpty { AppSettings.DEFAULT_LIBRARY_TITLE }
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            prefs[Keys.LIBRARY_TITLE] = clean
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
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            prefs[Keys.THEME] = settings.theme.key
            prefs[Keys.USE_DYNAMIC_COLOR] = settings.useDynamicColor
            prefs[Keys.ACCENT_HEX] = AccentPresets.normalizeHexOrNull(settings.accentHex) ?: AccentPresets.DEFAULT_HEX
            prefs[Keys.CUSTOM_COLORS] = settings.customColors.toJsonString()
            prefs[Keys.SAVED_COLOR_THEMES] = ColorThemePreset.serializeList(settings.savedColorThemes)
            prefs[Keys.FONT_OPTION] = settings.fontOption.key
            if (!settings.customFontName.isNullOrBlank()) {
                prefs[Keys.CUSTOM_FONT_NAME] = settings.customFontName
            } else {
                prefs.remove(Keys.CUSTOM_FONT_NAME)
            }
            if (!settings.customFontPath.isNullOrBlank()) {
                prefs[Keys.CUSTOM_FONT_PATH] = settings.customFontPath
            } else {
                prefs.remove(Keys.CUSTOM_FONT_PATH)
            }
            prefs[Keys.CARD_STYLE] = settings.cardStyle.key
            prefs[Keys.STATUS_TAB_STYLE] = settings.statusTabStyle.key
            prefs[Keys.SHOW_SEARCH_BAR] = settings.showSearchBar
            prefs[Keys.SHOW_ANALYTICS_TITLES] = settings.showAnalyticsBlockTitles
            prefs[Keys.SHOW_BLOCK_BORDERS] = settings.showBlockBorders
            prefs[Keys.ANALYTICS_ORDER] = AnalyticsBlock.serializeOrder(settings.analyticsBlockOrder)
            prefs[Keys.ANALYTICS_ENABLED] = AnalyticsBlock.serializeEnabled(settings.enabledAnalyticsBlocks)
            prefs[Keys.SUMMARY_METRICS] = SummaryMetricKey.serializeList(settings.summaryMetrics)
            prefs[Keys.STATUS_SORT_ORDER] = BookStatusOrder.serializeOrder(settings.statusSortOrder)
            prefs[Keys.LIBRARY_TITLE] = settings.libraryTitle
                .trim()
                .take(AppSettings.MAX_LIBRARY_TITLE_LENGTH)
                .ifEmpty { AppSettings.DEFAULT_LIBRARY_TITLE }
        }
    }

    suspend fun resetAllSettings() {
        runCatching {
            val dir = java.io.File(context.filesDir, "custom_fonts")
            if (dir.exists()) dir.deleteRecursively()
        }
        applySettings(AppSettings())
    }
}
