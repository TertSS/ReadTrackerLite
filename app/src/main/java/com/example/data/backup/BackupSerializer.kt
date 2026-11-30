package com.example.data.backup

import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.ChapterEntry
import com.example.data.model.VolumeEntry
import com.example.data.settings.AnalyticsSectionId
import com.example.data.settings.AppSettings
import com.example.data.settings.CardStyle
import com.example.data.settings.DefaultColors
import com.example.data.settings.GoalKey
import com.example.data.settings.StatsMode
import com.example.data.settings.StatusDividerPosition
import com.example.data.settings.ThemeMode
import com.example.data.settings.TitleDividerMode
import com.example.data.settings.WordsCardStyle
import org.json.JSONArray
import org.json.JSONObject

object BackupSerializer {

    fun exportLibraryJson(books: List<BookItem>): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("app", "ReadTrackerLite")
        val booksArr = JSONArray()
        books.forEach { b ->
            val obj = JSONObject()
            obj.put("id", b.id)
            obj.put("title", b.title)
            obj.put("status", b.status.flutterIndex)
            obj.put("isSeries", b.format == BookFormat.SERIES)
            obj.put("isWeb", b.format == BookFormat.WEB)
            obj.put("isSingle", b.format == BookFormat.SINGLE)
            obj.put("countVolumes", b.countVolumes)
            obj.put("isOngoing", b.isOngoing)
            obj.put("words", b.manualWords)
            obj.put("volumes", b.manualVolumes)
            if (b.totalVolumes != null) obj.put("totalVolumesInSeries", b.totalVolumes)
            obj.put("webChapters", b.manualWebChapters)
            if (b.totalWebChapters != null) obj.put("totalWebChapters", b.totalWebChapters)
            obj.put("useDetailedVolumes", b.useDetailedVolumes)
            obj.put("useDetailedChapters", b.useDetailedChapters)
            obj.put("createdAt", b.createdAt)
            obj.put("updatedAt", b.updatedAt)

            val volArr = JSONArray()
            b.volumeEntries.forEach { v ->
                volArr.put(
                    JSONObject().apply {
                        put("v", v.volumeNumber)
                        put("w", v.wordCount)
                    },
                )
            }
            obj.put("volumeEntries", volArr)

            val chArr = JSONArray()
            b.chapterEntries.forEach { c ->
                chArr.put(
                    JSONObject().apply {
                        put("s", c.startChapter)
                        put("e", c.endChapter)
                        put("w", c.wordCount)
                    },
                )
            }
            obj.put("chapterEntries", chArr)

            booksArr.put(obj)
        }
        root.put("books", booksArr)
        return root.toString(2)
    }

    fun parseLibraryJson(rawJson: String): List<BookItem> {
        val root = JSONObject(rawJson)
        if (!root.has("books")) {
            throw IllegalArgumentException("В файле отсутствует список книг (books)")
        }
        val arr = root.getJSONArray("books")
        val now = System.currentTimeMillis()
        val result = mutableListOf<BookItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.optString("id").ifBlank { "${now}_$i" }
            val title = obj.optString("title").trim().ifEmpty { "Без названия" }
            val statusVal = obj.opt("status")
            val status = when (statusVal) {
                is Number -> BookStatus.fromFlutterIndex(statusVal.toInt())
                is String -> BookStatus.fromNameOrNull(statusVal) ?: BookStatus.PLANNED
                else -> BookStatus.PLANNED
            }
            val isWeb = obj.optBoolean("isWeb", false)
            val isSingle = obj.optBoolean("isSingle", false)
            val isSeries = obj.optBoolean("isSeries", !isWeb && !isSingle)
            val format = when {
                isWeb -> BookFormat.WEB
                isSingle -> BookFormat.SINGLE
                isSeries -> BookFormat.SERIES
                else -> BookFormat.SERIES
            }

            val volList = mutableListOf<VolumeEntry>()
            val rawVols = obj.optJSONArray("volumeEntries")
            if (rawVols != null) {
                for (j in 0 until rawVols.length()) {
                    val ve = rawVols.optJSONObject(j) ?: continue
                    val vNum = ve.optDouble("v", (j + 1).toDouble())
                    val words = ve.optInt("w", 0).coerceAtLeast(0)
                    volList.add(VolumeEntry(bookId = id, volumeNumber = vNum, wordCount = words))
                }
            }

            val chList = mutableListOf<ChapterEntry>()
            val rawCh = obj.optJSONArray("chapterEntries")
            if (rawCh != null) {
                for (j in 0 until rawCh.length()) {
                    val ce = rawCh.optJSONObject(j) ?: continue
                    val start: Int
                    val end: Int
                    if (ce.has("s") || ce.has("e")) {
                        val s = ce.optInt("s", 1).coerceAtLeast(1)
                        val e = ce.optInt("e", s).coerceAtLeast(s)
                        start = s
                        end = e
                    } else {
                        val c = ce.optDouble("c", (j + 1).toDouble()).toInt().coerceAtLeast(1)
                        start = c
                        end = c
                    }
                    val words = ce.optInt("w", 0).coerceAtLeast(0)
                    chList.add(
                        ChapterEntry(
                            bookId = id,
                            startChapter = start,
                            endChapter = end,
                            wordCount = words,
                            sortOrder = j,
                        ),
                    )
                }
            }

            val totalVols = if (obj.has("totalVolumesInSeries") && !obj.isNull("totalVolumesInSeries")) {
                obj.optInt("totalVolumesInSeries", 0).takeIf { it > 0 }
            } else {
                null
            }
            val totalChaps = if (obj.has("totalWebChapters") && !obj.isNull("totalWebChapters")) {
                obj.optInt("totalWebChapters", 0).takeIf { it > 0 }
            } else {
                null
            }

            result.add(
                BookItem(
                    id = id,
                    title = title,
                    status = status,
                    format = format,
                    countVolumes = obj.optBoolean("countVolumes", format != BookFormat.WEB),
                    isOngoing = obj.optBoolean("isOngoing", false),
                    manualWords = obj.optInt("words", 0).coerceAtLeast(0),
                    manualVolumes = obj.optInt("volumes", if (format == BookFormat.SINGLE) 1 else 0).coerceAtLeast(0),
                    totalVolumes = totalVols,
                    manualWebChapters = obj.optInt("webChapters", 0).coerceAtLeast(0),
                    totalWebChapters = totalChaps,
                    useDetailedVolumes = obj.optBoolean("useDetailedVolumes", false) && format != BookFormat.WEB,
                    useDetailedChapters = obj.optBoolean("useDetailedChapters", false) && format == BookFormat.WEB,
                    volumeEntries = volList,
                    chapterEntries = chList,
                    createdAt = obj.optLong("createdAt", now),
                    updatedAt = obj.optLong("updatedAt", now),
                ),
            )
        }
        return result
    }

    fun exportSettingsJson(s: AppSettings): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("app", "ReadTrackerLite")
        root.put("themeMode", s.themeMode.code)
        root.put("statsMode", s.statsMode.code)
        root.put("wordsCardStyle", s.wordsCardStyle.name)
        root.put("cardStyle", s.cardStyle.name)
        root.put("showStatusLabel", s.showStatusLabel)
        root.put("showCardArrow", s.showCardArrow)
        root.put("singleLineTitle", s.singleLineTitle)
        root.put("cardScale", s.cardScale.toDouble())
        root.put("libraryTitleScale", s.libraryTitleScale.toDouble())
        root.put("statusDividerPosition", s.statusDividerPosition.name)
        root.put("titleDividerMode", s.titleDividerMode.name)
        root.put("centerAppBarTitle", s.centerAppBarTitle)
        root.put("smoothPhysics", s.smoothPhysics)
        root.put("noAiMode", s.noAiMode)
        root.put("noAiSolidProgressBar", s.noAiSolidProgressBar)
        root.put("libTitleBook", s.customLibraryTitle)
        root.put(
            "statsSections",
            JSONArray().apply {
                s.analyticsSections.forEach { put(it.key) }
            },
        )
        root.put("formatCompactHideIcons", s.formatCompactHideIcons)
        root.put("formatCompactBoxIcons", s.formatCompactBoxIcons)
        root.put("formatCompactHideCount", s.formatCompactHideCount)
        root.put("formatCompactBoxCount", s.formatCompactBoxCount)
        root.put("formatCompactMergePrint", s.formatCompactMergePrint)
        root.put("formatCompactPrintNames", s.formatCompactPrintNames)
        root.put(
            "goals",
            JSONObject().apply {
                s.goals.forEach { (k, v) -> if (v > 0) put(k.key, v) }
            },
        )
        root.put("accentValue", s.accentColor)
        root.put("cPlannedValue", s.plannedColor)
        root.put("cReadingValue", s.readingColor)
        root.put("cPausedValue", s.pausedColor)
        root.put("cCompletedValue", s.completedColor)
        root.put("cDroppedValue", s.droppedColor)
        root.put("tagSeriesValue", s.tagSeriesColor)
        root.put("tagWebValue", s.tagWebColor)
        root.put("tagSingleValue", s.tagSingleColor)
        root.put("formatSeriesValue", s.formatSeriesColor)
        root.put("formatWebValue", s.formatWebColor)
        root.put("formatSingleValue", s.formatSingleColor)
        return root.toString(2)
    }

    fun parseSettingsJson(rawJson: String, current: AppSettings): AppSettings {
        val obj = JSONObject(rawJson)

        val themeMode = if (obj.has("themeMode")) {
            val tm = obj.opt("themeMode")
            if (tm !is Number) throw IllegalArgumentException("Некорректное значение themeMode")
            ThemeMode.fromCode(tm.toInt())
        } else {
            current.themeMode
        }

        val statsMode = if (obj.has("statsMode")) {
            val sm = obj.opt("statsMode")
            if (sm !is Number) throw IllegalArgumentException("Некорректное значение statsMode")
            StatsMode.fromCode(sm.toInt())
        } else {
            current.statsMode
        }

        val wordsCardStyle = if (obj.has("wordsCardStyle")) {
            WordsCardStyle.fromName(obj.optString("wordsCardStyle"))
        } else {
            current.wordsCardStyle
        }

        val cardStyle = when {
            obj.has("cardStyle") -> {
                val raw = obj.opt("cardStyle")
                when (raw) {
                    is String -> CardStyle.fromName(raw)
                    is Number -> when (raw.toInt()) {
                        4, 24 -> CardStyle.MINIMAL
                        8, 15, 16 -> CardStyle.NUMBERS
                        else -> CardStyle.COMPACT
                    }
                    else -> current.cardStyle
                }
            }
            else -> current.cardStyle
        }

        val sections = if (obj.has("statsSections")) {
            val arr = obj.optJSONArray("statsSections")
                ?: throw IllegalArgumentException("Некорректный список statsSections")
            val parsed = mutableListOf<AnalyticsSectionId>()
            for (i in 0 until arr.length()) {
                AnalyticsSectionId.fromKey(arr.optString(i))?.let {
                    if (!parsed.contains(it)) parsed.add(it)
                }
            }
            parsed
        } else {
            current.analyticsSections
        }

        val goals = if (obj.has("goals")) {
            val gObj = obj.optJSONObject("goals")
                ?: throw IllegalArgumentException("Некорректный формат goals")
            val map = mutableMapOf<GoalKey, Int>()
            gObj.keys().forEach { k ->
                val gk = GoalKey.fromKey(k)
                val v = gObj.optInt(k, 0)
                if (gk != null && v > 0) map[gk] = v
            }
            map
        } else {
            current.goals
        }

        fun optColor(key: String, fallback: Long): Long {
            if (!obj.has(key)) return fallback
            val v = obj.opt(key) as? Number
                ?: throw IllegalArgumentException("Некорректное значение цвета $key")
            return v.toLong()
        }

        val printNames = obj.optBoolean("formatCompactPrintNames", current.formatCompactPrintNames)
        val mergePrint = if (printNames) false else obj.optBoolean("formatCompactMergePrint", current.formatCompactMergePrint)

        val cardScale = if (obj.has("cardScale") && obj.opt("cardScale") is Number) {
            AppSettings.clampCardScale((obj.opt("cardScale") as Number).toFloat())
        } else {
            current.cardScale
        }
        val libraryTitleScale = if (obj.has("libraryTitleScale") && obj.opt("libraryTitleScale") is Number) {
            AppSettings.clampLibraryTitleScale((obj.opt("libraryTitleScale") as Number).toFloat())
        } else {
            current.libraryTitleScale
        }

        val statusDividerPosition = if (obj.has("statusDividerPosition")) {
            StatusDividerPosition.fromName(obj.optString("statusDividerPosition"))
        } else {
            current.statusDividerPosition
        }

        val titleDividerMode = if (obj.has("titleDividerMode")) {
            TitleDividerMode.fromName(obj.optString("titleDividerMode"))
        } else {
            current.titleDividerMode
        }

        return AppSettings(
            themeMode = themeMode,
            statsMode = statsMode,
            wordsCardStyle = wordsCardStyle,
            cardStyle = cardStyle,
            showStatusLabel = obj.optBoolean("showStatusLabel", current.showStatusLabel),
            showCardArrow = obj.optBoolean("showCardArrow", current.showCardArrow),
            singleLineTitle = obj.optBoolean("singleLineTitle", current.singleLineTitle),
            cardScale = cardScale,
            libraryTitleScale = libraryTitleScale,
            statusDividerPosition = statusDividerPosition,
            titleDividerMode = titleDividerMode,
            centerAppBarTitle = obj.optBoolean("centerAppBarTitle", current.centerAppBarTitle),
            smoothPhysics = obj.optBoolean("smoothPhysics", current.smoothPhysics),
            noAiMode = obj.optBoolean("noAiMode", current.noAiMode),
            noAiSolidProgressBar = obj.optBoolean("noAiSolidProgressBar", current.noAiSolidProgressBar),
            customLibraryTitle = obj.optString("libTitleBook", current.customLibraryTitle).trim(),
            analyticsSections = sections,
            formatCompactHideIcons = obj.optBoolean("formatCompactHideIcons", current.formatCompactHideIcons),
            formatCompactBoxIcons = obj.optBoolean("formatCompactBoxIcons", current.formatCompactBoxIcons),
            formatCompactHideCount = obj.optBoolean("formatCompactHideCount", current.formatCompactHideCount),
            formatCompactBoxCount = obj.optBoolean("formatCompactBoxCount", current.formatCompactBoxCount),
            formatCompactMergePrint = mergePrint,
            formatCompactPrintNames = printNames,
            goals = goals,
            accentColor = optColor("accentValue", DefaultColors.ACCENT),
            plannedColor = optColor("cPlannedValue", DefaultColors.PLANNED),
            readingColor = optColor("cReadingValue", DefaultColors.READING),
            pausedColor = optColor("cPausedValue", DefaultColors.PAUSED),
            completedColor = optColor("cCompletedValue", DefaultColors.COMPLETED),
            droppedColor = optColor("cDroppedValue", DefaultColors.DROPPED),
            tagSeriesColor = optColor("tagSeriesValue", DefaultColors.TAG_SERIES),
            tagWebColor = optColor("tagWebValue", DefaultColors.TAG_WEB),
            tagSingleColor = optColor("tagSingleValue", DefaultColors.TAG_SINGLE),
            formatSeriesColor = optColor("formatSeriesValue", DefaultColors.FORMAT_SERIES),
            formatWebColor = optColor("formatWebValue", DefaultColors.FORMAT_WEB),
            formatSingleColor = optColor("formatSingleValue", DefaultColors.FORMAT_SINGLE),
        )
    }
}
