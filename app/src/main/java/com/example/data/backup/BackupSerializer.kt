package com.example.data.backup

import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.ChapterRange
import com.example.data.model.VolumeEntry
import com.example.data.model.formatCountNumber
import com.example.data.settings.AccentPresets
import com.example.data.settings.AppSettings
import com.example.data.settings.BookStatusOrder
import com.example.data.settings.CardStyle
import com.example.data.settings.ColorThemePreset
import com.example.data.settings.CustomColors
import com.example.data.settings.GoalKey
import com.example.data.settings.GoalsState
import com.example.data.settings.StatusTabStyle
import com.example.data.settings.ThemeMode
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.round

class UnsupportedVersionException(message: String) : IllegalArgumentException(message)
class InvalidBackupFormatException(message: String) : IllegalArgumentException(message)
class WrongBackupTypeException(message: String) : IllegalArgumentException(message)

data class ImportedLibraryData(
    val titles: List<BookItem>,
    val goals: GoalsState?,
)

object BackupSerializer {

    fun exportLibraryJson(titles: List<BookItem>, goals: GoalsState): String {
        val root = JSONObject()
        root.put("version", 3)
        val titlesArr = JSONArray()
        titles.forEach { t ->
            val obj = JSONObject()
            obj.put("id", t.id)
            obj.put("name", t.name)
            obj.put("status", t.status.key)
            obj.put("format", t.format.key)
            obj.put("countVolumes", t.countVolumes)
            obj.put("ongoing", t.ongoing)
            obj.put("totalVolumes", t.totalVolumes ?: JSONObject.NULL)
            if (t.totalChapters != null) obj.put("totalChapters", t.totalChapters)
            if (!t.perVolumeMode) {
                obj.put("perVolume", false)
                obj.put("manualWords", t.manualWords)
                obj.put("manualVolumes", t.manualVolumes)
            }
            if (!t.perChapterMode) {
                obj.put("perChapter", false)
                obj.put("manualWords", t.manualWords)
                obj.put("manualChapters", t.manualChapters)
            }
            val volArr = JSONArray()
            t.volumes.forEach { v ->
                volArr.put(
                    JSONObject().apply {
                        put("number", v.volumeNumber)
                        put("words", v.wordCount)
                    },
                )
            }
            obj.put("volumes", volArr)

            val rngArr = JSONArray()
            t.ranges.forEach { r ->
                rngArr.put(
                    JSONObject().apply {
                        put("from", r.from)
                        put("to", r.to)
                        put("words", r.wordCount)
                    },
                )
            }
            obj.put("ranges", rngArr)
            obj.put("createdAt", t.createdAt)
            obj.put("updatedAt", t.updatedAt)
            titlesArr.put(obj)
        }
        root.put("titles", titlesArr)

        root.put(
            "goals",
            JSONObject().apply {
                put(GoalKey.WORDS.key, goals.words ?: JSONObject.NULL)
                put(GoalKey.VOLUMES.key, goals.volumes ?: JSONObject.NULL)
                put(GoalKey.SERIES.key, goals.series ?: JSONObject.NULL)
                put(GoalKey.WEB.key, goals.web ?: JSONObject.NULL)
            },
        )
        return root.toString(2)
    }

    fun parseLibraryJson(rawJson: String): ImportedLibraryData {
        val root = try {
            JSONObject(rawJson)
        } catch (_: Exception) {
            throw InvalidBackupFormatException("Неверный формат файла")
        }

        if (root.has("settings") && !root.has("titles") && !root.has("books")) {
            throw WrongBackupTypeException("Это файл настроек — используйте «Импорт настроек»")
        }

        val version = (root.opt("version") as? Number)?.toInt()
            ?: throw InvalidBackupFormatException("Неверный формат файла")
        if (version !in 1..6) {
            throw UnsupportedVersionException("Версия файла ($version) не поддерживается")
        }

        return when {
            root.has("titles") -> parseModernLibrary(root)
            root.has("books") -> parseV1Library(root)
            else -> throw InvalidBackupFormatException("Неверный формат файла")
        }
    }

    private fun parseModernLibrary(root: JSONObject): ImportedLibraryData {
        val arr = root.optJSONArray("titles")
            ?: throw InvalidBackupFormatException("Неверный формат файла")
        val now = System.currentTimeMillis()
        val titles = mutableListOf<BookItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: throw InvalidBackupFormatException("Неверный формат файла")
            val id = obj.optString("id").trim().ifEmpty { UUID.randomUUID().toString() }
            val name = obj.optString("name").trim()
            if (name.isEmpty() || name.length > 120) {
                throw InvalidBackupFormatException("Неверный формат файла")
            }
            val status = BookStatus.fromKeyOrLegacy(obj.optString("status"))
                ?: throw InvalidBackupFormatException("Неверный формат файла")
            val format = BookFormat.fromKeyOrLegacy(obj.optString("format"))
                ?: throw InvalidBackupFormatException("Неверный формат файла")

            val countVolumes = if (obj.has("countVolumes")) {
                (obj.opt("countVolumes") as? Boolean) ?: throw InvalidBackupFormatException("Неверный формат файла")
            } else {
                format != BookFormat.WEB
            }

            val ongoing = if (obj.has("ongoing")) {
                (obj.opt("ongoing") as? Boolean) ?: throw InvalidBackupFormatException("Неверный формат файла")
            } else {
                false
            }

            fun optPositiveDoubleOrNull(key: String): Double? {
                if (!obj.has(key) || obj.isNull(key)) return null
                val num = obj.opt(key) as? Number ?: throw InvalidBackupFormatException("Неверный формат файла")
                val v = round(num.toDouble() * 100.0) / 100.0
                if (!v.isFinite() || v < 0.0) throw InvalidBackupFormatException("Неверный формат файла")
                return v.takeIf { it > 0.0 }
            }

            val totalVolumes = optPositiveDoubleOrNull("totalVolumes")
            val totalChapters = optPositiveDoubleOrNull("totalChapters")
            val perVolume = if (obj.has("perVolume")) {
                (obj.opt("perVolume") as? Boolean) ?: throw InvalidBackupFormatException("Неверный формат файла")
            } else {
                true
            }
            val perChapter = if (obj.has("perChapter")) {
                (obj.opt("perChapter") as? Boolean) ?: throw InvalidBackupFormatException("Неверный формат файла")
            } else {
                true
            }
            val manualWords = if (obj.has("manualWords") && !obj.isNull("manualWords")) {
                val n = obj.opt("manualWords") as? Number ?: throw InvalidBackupFormatException("Неверный формат файла")
                n.toInt().also { if (it < 0) throw InvalidBackupFormatException("Неверный формат файла") }
            } else {
                0
            }
            val manualVolumes = if (obj.has("manualVolumes") && !obj.isNull("manualVolumes")) {
                val n = obj.opt("manualVolumes") as? Number ?: throw InvalidBackupFormatException("Неверный формат файла")
                (round(n.toDouble() * 100.0) / 100.0).also {
                    if (!it.isFinite() || it < 0.0) throw InvalidBackupFormatException("Неверный формат файла")
                }
            } else {
                0.0
            }
            val manualChapters = if (obj.has("manualChapters") && !obj.isNull("manualChapters")) {
                val n = obj.opt("manualChapters") as? Number ?: throw InvalidBackupFormatException("Неверный формат файла")
                (round(n.toDouble() * 100.0) / 100.0).also {
                    if (!it.isFinite() || it < 0.0) throw InvalidBackupFormatException("Неверный формат файла")
                }
            } else {
                0.0
            }

            val volumes = mutableListOf<VolumeEntry>()
            val seenNumbers = mutableSetOf<String>()
            val rawVolumes = obj.optJSONArray("volumes")
            if (rawVolumes != null) {
                for (j in 0 until rawVolumes.length()) {
                    val vObj = rawVolumes.optJSONObject(j) ?: throw InvalidBackupFormatException("Неверный формат файла")
                    val num = (vObj.opt("number") as? Number)?.toDouble()
                        ?.let { round(it * 100.0) / 100.0 }
                        ?: throw InvalidBackupFormatException("Неверный формат файла")
                    val words = (vObj.opt("words") as? Number)?.toInt()
                        ?: throw InvalidBackupFormatException("Неверный формат файла")
                    if (!num.isFinite() || num < 0.0 || words < 0 || !seenNumbers.add(formatCountNumber(num))) {
                        throw InvalidBackupFormatException("Неверный формат файла")
                    }
                    volumes.add(VolumeEntry(bookId = id, volumeNumber = num, wordCount = words))
                }
            }

            val ranges = mutableListOf<ChapterRange>()
            val rawRanges = obj.optJSONArray("ranges")
            if (rawRanges != null) {
                for (j in 0 until rawRanges.length()) {
                    val rObj = rawRanges.optJSONObject(j) ?: throw InvalidBackupFormatException("Неверный формат файла")
                    val from = (rObj.opt("from") as? Number)?.toDouble()
                        ?.let { round(it * 100.0) / 100.0 }
                        ?: throw InvalidBackupFormatException("Неверный формат файла")
                    val to = (rObj.opt("to") as? Number)?.toDouble()
                        ?.let { round(it * 100.0) / 100.0 }
                        ?: throw InvalidBackupFormatException("Неверный формат файла")
                    val words = (rObj.opt("words") as? Number)?.toInt()
                        ?: throw InvalidBackupFormatException("Неверный формат файла")
                    if (!from.isFinite() || !to.isFinite() || from <= 0.0 || to < from || words < 0) {
                        throw InvalidBackupFormatException("Неверный формат файла")
                    }
                    ranges.add(ChapterRange(bookId = id, from = from, to = to, wordCount = words, sortOrder = j))
                }
            }
            if (BookItem.hasOverlappingRanges(ranges.map { it.from to it.to })) {
                throw InvalidBackupFormatException("Неверный формат файла")
            }

            val createdAt = (obj.opt("createdAt") as? Number)?.toLong() ?: now
            val updatedAt = (obj.opt("updatedAt") as? Number)?.toLong() ?: now

            titles.add(
                BookItem(
                    id = id,
                    name = name,
                    status = status,
                    format = format,
                    countVolumes = countVolumes,
                    ongoing = ongoing,
                    totalVolumes = totalVolumes,
                    totalChapters = totalChapters,
                    perVolumeMode = perVolume,
                    perChapterMode = perChapter,
                    manualWords = manualWords,
                    manualVolumes = manualVolumes,
                    manualChapters = manualChapters,
                    volumes = if (format == BookFormat.SINGLE && volumes.isEmpty()) {
                        listOf(VolumeEntry(bookId = id, volumeNumber = 1.0, wordCount = manualWords))
                    } else {
                        volumes
                    },
                    ranges = ranges,
                    createdAt = createdAt,
                    updatedAt = updatedAt,
                ),
            )
        }

        val goals = if (root.has("goals") && !root.isNull("goals")) {
            val gObj = root.optJSONObject("goals") ?: throw InvalidBackupFormatException("Неверный формат файла")
            fun optGoal(k: String): Int? {
                if (!gObj.has(k) || gObj.isNull(k)) return null
                val n = gObj.opt(k) as? Number ?: throw InvalidBackupFormatException("Неверный формат файла")
                val v = n.toInt()
                if (v < 0) throw InvalidBackupFormatException("Неверный формат файла")
                return v.takeIf { it > 0 }
            }
            GoalsState(
                words = optGoal(GoalKey.WORDS.key),
                volumes = optGoal(GoalKey.VOLUMES.key),
                series = optGoal(GoalKey.SERIES.key),
                web = optGoal(GoalKey.WEB.key),
            )
        } else {
            null
        }

        return ImportedLibraryData(titles = titles, goals = goals)
    }

    private fun parseV1Library(root: JSONObject): ImportedLibraryData {
        val arr = root.optJSONArray("books") ?: throw InvalidBackupFormatException("Неверный формат файла")
        val now = System.currentTimeMillis()
        val titles = mutableListOf<BookItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: throw InvalidBackupFormatException("Неверный формат файла")
            val id = obj.optString("id").trim().ifEmpty { UUID.randomUUID().toString() }
            val name = obj.optString("title").trim().ifEmpty { "Без названия" }.take(120)
            val status = when (val st = obj.opt("status")) {
                is Number -> BookStatus.fromLegacyIndex(st.toInt())
                is String -> BookStatus.fromKeyOrLegacy(st) ?: BookStatus.PLANNED
                else -> BookStatus.PLANNED
            }
            val isWeb = obj.optBoolean("isWeb", false)
            val isSingle = obj.optBoolean("isSingle", false)
            val format = when {
                isWeb -> BookFormat.WEB
                isSingle -> BookFormat.SINGLE
                else -> BookFormat.SERIES
            }

            val volList = mutableListOf<VolumeEntry>()
            val seenNums = mutableSetOf<String>()
            val rawVols = obj.optJSONArray("volumeEntries")
            if (rawVols != null) {
                for (j in 0 until rawVols.length()) {
                    val ve = rawVols.optJSONObject(j) ?: continue
                    var num = ve.optDouble("v", (j + 1).toDouble()).let { round(it * 100.0) / 100.0 }
                    if (!num.isFinite() || num < 0.0) num = (j + 1).toDouble()
                    while (!seenNums.add(formatCountNumber(num))) num += 1.0
                    val words = ve.optInt("w", 0).coerceAtLeast(0)
                    volList.add(VolumeEntry(bookId = id, volumeNumber = num, wordCount = words))
                }
            }

            val chList = mutableListOf<ChapterRange>()
            val rawCh = obj.optJSONArray("chapterEntries")
            if (rawCh != null) {
                for (j in 0 until rawCh.length()) {
                    val ce = rawCh.optJSONObject(j) ?: continue
                    val from: Double
                    val to: Double
                    if (ce.has("s") || ce.has("e")) {
                        from = ce.optDouble("s", 1.0).coerceAtLeast(0.01)
                        to = ce.optDouble("e", from).coerceAtLeast(from)
                    } else {
                        val c = ce.optDouble("c", (j + 1).toDouble()).coerceAtLeast(0.01)
                        from = c
                        to = c
                    }
                    val words = ce.optInt("w", 0).coerceAtLeast(0)
                    chList.add(ChapterRange(bookId = id, from = from, to = to, wordCount = words, sortOrder = j))
                }
            }

            val manualWords = obj.optInt("words", 0).coerceAtLeast(0)
            val manualVolumes = obj.optDouble("volumes", if (format == BookFormat.SINGLE) 1.0 else 0.0).coerceAtLeast(0.0)
            val manualChapters = obj.optDouble("webChapters", 0.0).coerceAtLeast(0.0)
            val useDetailedVol = obj.optBoolean("useDetailedVolumes", false)
            val useDetailedCh = obj.optBoolean("useDetailedChapters", false)

            val finalVolumes = when (format) {
                BookFormat.SINGLE -> if (volList.isNotEmpty()) listOf(volList.first().copy(volumeNumber = 1.0)) else listOf(VolumeEntry(bookId = id, volumeNumber = 1.0, wordCount = manualWords))
                BookFormat.SERIES -> volList
                BookFormat.WEB -> emptyList()
            }
            val finalRanges = when (format) {
                BookFormat.WEB -> if (chList.isNotEmpty() && useDetailedCh) chList else emptyList()
                else -> emptyList()
            }

            val totalVols = if (obj.has("totalVolumesInSeries") && !obj.isNull("totalVolumesInSeries")) {
                obj.optDouble("totalVolumesInSeries", 0.0).takeIf { it.isFinite() && it > 0.0 }
            } else null
            val totalChaps = if (obj.has("totalWebChapters") && !obj.isNull("totalWebChapters")) {
                obj.optDouble("totalWebChapters", 0.0).takeIf { it.isFinite() && it > 0.0 }
            } else null

            titles.add(
                BookItem(
                    id = id,
                    name = name,
                    status = status,
                    format = format,
                    countVolumes = obj.optBoolean("countVolumes", format != BookFormat.WEB),
                    ongoing = obj.optBoolean("isOngoing", false),
                    totalVolumes = if (format == BookFormat.SINGLE) (totalVols ?: 1.0) else totalVols,
                    totalChapters = totalChaps,
                    perVolumeMode = if (format == BookFormat.SERIES) useDetailedVol else true,
                    perChapterMode = if (format == BookFormat.WEB) useDetailedCh else true,
                    manualWords = manualWords,
                    manualVolumes = manualVolumes,
                    manualChapters = if (format == BookFormat.WEB && !useDetailedCh) manualChapters else 0.0,
                    volumes = finalVolumes,
                    ranges = finalRanges,
                    createdAt = obj.optLong("createdAt", now),
                    updatedAt = obj.optLong("updatedAt", now),
                ),
            )
        }
        return ImportedLibraryData(titles = titles, goals = null)
    }

    fun exportSettingsJson(s: AppSettings): String {
        val root = JSONObject()
        root.put("version", 4)
        val settingsObj = JSONObject()
        settingsObj.put("theme", s.theme.key)
        settingsObj.put("useDynamicColor", s.useDynamicColor)
        settingsObj.put("accentHex", s.accentHex)
        settingsObj.put("customColors", s.customColors.toJsonObject())
        settingsObj.put(
            "savedColorThemes",
            JSONArray(s.savedColorThemes.map { it.toJsonObject() }),
        )
        settingsObj.put("fontOption", s.fontOption.key)
        settingsObj.put("cardStyle", s.cardStyle.key)
        settingsObj.put("statusTabStyle", s.statusTabStyle.key)
        settingsObj.put("showSearchBar", s.showSearchBar)
        settingsObj.put("showAnalyticsBlockTitles", s.showAnalyticsBlockTitles)
        settingsObj.put("showBlockBorders", s.showBlockBorders)
        settingsObj.put(
            "analyticsBlockOrder",
            JSONArray(com.example.data.settings.AnalyticsBlock.normalizeOrder(s.analyticsBlockOrder).map { it.key }),
        )
        settingsObj.put(
            "enabledAnalyticsBlocks",
            JSONArray(com.example.data.settings.AnalyticsBlock.entries.filter { it in s.enabledAnalyticsBlocks }.map { it.key }),
        )
        settingsObj.put(
            "summaryMetrics",
            JSONArray(com.example.data.settings.SummaryMetricKey.entries.filter { it in s.summaryMetrics }.map { it.key }),
        )
        settingsObj.put(
            "statusSortOrder",
            JSONArray(BookStatusOrder.normalizeOrder(s.statusSortOrder).map { it.key }),
        )
        settingsObj.put("libraryTitle", s.libraryTitle)
        root.put("settings", settingsObj)
        return root.toString(2)
    }

    fun parseSettingsJson(rawJson: String, current: AppSettings): AppSettings {
        val root = try {
            JSONObject(rawJson)
        } catch (_: Exception) {
            throw InvalidBackupFormatException("Неверный формат файла")
        }

        if ((root.has("titles") || root.has("books")) && !root.has("settings")) {
            throw WrongBackupTypeException("Это файл библиотеки — используйте «Импорт библиотеки»")
        }

        val version = (root.opt("version") as? Number)?.toInt()
            ?: throw InvalidBackupFormatException("Неверный формат файла")
        if (version !in 1..6) {
            throw UnsupportedVersionException("Версия файла ($version) не поддерживается")
        }

        val obj = root.optJSONObject("settings") ?: root
        val theme = when {
            obj.has("theme") -> {
                val raw = (obj.opt("theme") as? String) ?: throw InvalidBackupFormatException("Неверный формат файла")
                ThemeMode.fromKey(raw)
            }
            obj.has("themeMode") && obj.opt("themeMode") is Number -> {
                ThemeMode.fromLegacyCode((obj.opt("themeMode") as Number).toInt())
            }
            else -> current.theme
        }

        val useDynamicColor = if (obj.has("useDynamicColor")) {
            (obj.opt("useDynamicColor") as? Boolean) ?: throw InvalidBackupFormatException("Неверный формат файла")
        } else {
            current.useDynamicColor
        }

        val accentHex = if (obj.has("accentHex")) {
            val raw = (obj.opt("accentHex") as? String) ?: throw InvalidBackupFormatException("Неверный формат файла")
            AccentPresets.normalizeHexOrNull(raw) ?: throw InvalidBackupFormatException("Неверный формат файла")
        } else {
            current.accentHex
        }

        val customColors = if (obj.has("customColors")) {
            CustomColors.fromJsonObject(obj.optJSONObject("customColors"))
        } else {
            current.customColors
        }

        val savedColorThemes = if (obj.has("savedColorThemes") && !obj.isNull("savedColorThemes")) {
            val arr = obj.optJSONArray("savedColorThemes")
            if (arr != null) {
                buildList {
                    for (i in 0 until arr.length()) {
                        ColorThemePreset.fromJsonObject(arr.optJSONObject(i))?.let(::add)
                    }
                }
            } else {
                current.savedColorThemes
            }
        } else {
            current.savedColorThemes
        }

        val fontOption = if (obj.has("fontOption")) {
            val raw = obj.opt("fontOption") as? String
            val parsed = if (raw != null) {
                com.example.data.settings.AppFontOption.fromKey(raw)
            } else {
                current.fontOption
            }
            if (parsed == com.example.data.settings.AppFontOption.CUSTOM && current.customFontPath.isNullOrBlank()) {
                com.example.data.settings.AppFontOption.DEFAULT
            } else {
                parsed
            }
        } else {
            current.fontOption
        }

        val cardStyle = if (obj.has("cardStyle")) {
            val raw = (obj.opt("cardStyle") as? String) ?: throw InvalidBackupFormatException("Неверный формат файла")
            CardStyle.fromKey(raw)
        } else {
            current.cardStyle
        }

        val statusTabStyle = if (obj.has("statusTabStyle")) {
            val raw = obj.opt("statusTabStyle") as? String
            if (raw != null) StatusTabStyle.fromKey(raw) else current.statusTabStyle
        } else {
            current.statusTabStyle
        }

        val showSearchBar = if (obj.has("showSearchBar")) {
            (obj.opt("showSearchBar") as? Boolean) ?: current.showSearchBar
        } else {
            current.showSearchBar
        }

        val showAnalyticsBlockTitles = if (obj.has("showAnalyticsBlockTitles")) {
            (obj.opt("showAnalyticsBlockTitles") as? Boolean) ?: current.showAnalyticsBlockTitles
        } else {
            current.showAnalyticsBlockTitles
        }

        val showBlockBorders = if (obj.has("showBlockBorders")) {
            (obj.opt("showBlockBorders") as? Boolean) ?: current.showBlockBorders
        } else {
            current.showBlockBorders
        }

        val blockOrder = obj.optJSONArray("analyticsBlockOrder")?.let { arr ->
            val list = (0 until arr.length()).mapNotNull { idx ->
                com.example.data.settings.AnalyticsBlock.fromKey(arr.optString(idx))
            }
            com.example.data.settings.AnalyticsBlock.normalizeOrder(list)
        } ?: current.analyticsBlockOrder

        val enabledBlocks = obj.optJSONArray("enabledAnalyticsBlocks")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                com.example.data.settings.AnalyticsBlock.fromKey(arr.optString(idx))
            }.toSet()
        } ?: current.enabledAnalyticsBlocks

        val summaryMetrics = obj.optJSONArray("summaryMetrics")?.let { arr ->
            val list = (0 until arr.length()).mapNotNull { idx ->
                com.example.data.settings.SummaryMetricKey.fromKey(arr.optString(idx))
            }.distinct()
            list.ifEmpty { current.summaryMetrics }
        } ?: current.summaryMetrics

        val statusSortOrder = obj.optJSONArray("statusSortOrder")?.let { arr ->
            val list = (0 until arr.length()).mapNotNull { idx ->
                BookStatus.fromKeyOrLegacy(arr.optString(idx))
            }
            BookStatusOrder.normalizeOrder(list)
        } ?: current.statusSortOrder

        val libraryTitle = if (obj.has("libraryTitle") && !obj.isNull("libraryTitle")) {
            val raw = obj.opt("libraryTitle") as? String
            raw?.trim()
                ?.take(AppSettings.MAX_LIBRARY_TITLE_LENGTH)
                ?.ifEmpty { AppSettings.DEFAULT_LIBRARY_TITLE }
                ?: current.libraryTitle
        } else {
            current.libraryTitle
        }

        return AppSettings(
            theme = theme,
            useDynamicColor = useDynamicColor,
            accentHex = accentHex,
            customColors = customColors,
            savedColorThemes = savedColorThemes,
            fontOption = fontOption,
            customFontName = current.customFontName,
            customFontPath = current.customFontPath,
            cardStyle = cardStyle,
            statusTabStyle = statusTabStyle,
            showSearchBar = showSearchBar,
            showAnalyticsBlockTitles = showAnalyticsBlockTitles,
            showBlockBorders = showBlockBorders,
            analyticsBlockOrder = blockOrder,
            enabledAnalyticsBlocks = enabledBlocks,
            summaryMetrics = summaryMetrics,
            statusSortOrder = statusSortOrder,
            libraryTitle = libraryTitle,
        )
    }
}
