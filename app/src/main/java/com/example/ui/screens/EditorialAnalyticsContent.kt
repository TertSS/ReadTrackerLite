package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookStatus
import com.example.data.settings.AnalyticsSectionId
import com.example.data.settings.AppSettings
import com.example.data.settings.GoalKey
import com.example.data.settings.StatsMode
import com.example.data.settings.WordsCardStyle
import com.example.ui.AnalyticsMetrics
import com.example.ui.FormatBreakdownStats
import com.example.ui.TopWordBook
import com.example.ui.components.EditorialDialog
import com.example.ui.components.EditorialHairlineDivider
import com.example.ui.components.EditorialProgressBar
import com.example.ui.components.EditorialSectionLabel
import com.example.ui.components.fmtNum
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.editorialMonoStyle
import com.example.ui.theme.editorialNumberStyle
import kotlin.math.roundToInt

private data class EditorialFormatEntry(
    val label: String,
    val color: Color,
    val icon: ImageVector,
    val stats: FormatBreakdownStats,
)

@Composable
fun EditorialAnalyticsContent(
    metrics: AnalyticsMetrics,
    settings: AppSettings,
    onOpenBook: (String) -> Unit,
    onUpdateGoal: ((GoalKey, Int) -> Unit)? = null,
) {
    val design = LocalAppDesign.current
    val isCompact = settings.wordsCardStyle == WordsCardStyle.INLINE
    val showWebStats = settings.statsMode == StatsMode.SERIES_WEB || settings.statsMode == StatsMode.ALL
    val showVolumeStats = (settings.statsMode == StatsMode.SERIES_VOLUMES || settings.statsMode == StatsMode.ALL) &&
        metrics.anyCountVolumes

    var editingGoal by remember { mutableStateOf<GoalKey?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(design.sectionGap),
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp)
            .navigationBarsPadding(),
    ) {
        EditorialHeroWordsBlock(
            metrics = metrics,
            settings = settings,
        )

        EditorialSummaryStrip(
            metrics = metrics,
            settings = settings,
            isCompact = isCompact,
            showWebStats = showWebStats,
            showVolumeStats = showVolumeStats,
        )

        settings.analyticsSections.forEach { sectionId ->
            when (sectionId) {
                AnalyticsSectionId.GOALS -> EditorialGoalsSection(
                    metrics = metrics,
                    settings = settings,
                    isCompact = isCompact,
                    onClickGoal = if (onUpdateGoal != null) { goal -> editingGoal = goal } else null,
                )
                AnalyticsSectionId.STATUS_BREAKDOWN -> EditorialStatusBreakdownSection(
                    metrics = metrics,
                    isCompact = isCompact,
                )
                AnalyticsSectionId.FORMAT_DETAIL -> EditorialFormatDetailSection(
                    metrics = metrics,
                    settings = settings,
                    isCompact = isCompact,
                )
                AnalyticsSectionId.TOP_WORDS -> EditorialTopWordsSection(
                    topBooks = metrics.topByWords,
                    onOpenBook = onOpenBook,
                )
            }
        }
    }

    editingGoal?.let { goal ->
        val focusRequester = remember(goal) { FocusRequester() }
        LaunchedEffect(goal) { runCatching { focusRequester.requestFocus() } }
        var text by remember(goal) {
            mutableStateOf((settings.goals[goal] ?: 0).takeIf { it > 0 }?.toString() ?: "")
        }
        val dialogTitle = when (goal) {
            GoalKey.WORDS -> "Цель по словам"
            GoalKey.VOLUMES -> "Цель по томам"
            GoalKey.SERIES -> "Цель по сериям"
            GoalKey.WEB -> "Цель по веб-новеллам"
        }
        EditorialDialog(
            onDismissRequest = { editingGoal = null },
            title = dialogTitle,
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { raw -> text = raw.filter { it.isDigit() } },
                        singleLine = true,
                        textStyle = editorialNumberStyle().copy(
                            fontFamily = design.font,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                        ),
                        shape = RoundedCornerShape(design.cardRadius),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = design.backgroundColor,
                            unfocusedContainerColor = design.backgroundColor,
                            focusedBorderColor = design.accent,
                            unfocusedBorderColor = design.dividerColor,
                            focusedTextColor = design.foregroundColor,
                            unfocusedTextColor = design.foregroundColor,
                            cursorColor = design.accent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                    Text(
                        text = "0, чтобы убрать цель",
                        style = TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.sp,
                        ),
                        color = design.mutedTextColor,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateGoal?.invoke(goal, text.toIntOrNull() ?: 0)
                        editingGoal = null
                    },
                ) {
                    Text(
                        text = "Сохранить",
                        color = design.accent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editingGoal = null }) {
                    Text(
                        text = "Отмена",
                        color = design.mutedTextColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                    )
                }
            },
        )
    }
}

@Composable
private fun EditorialHeroWordsBlock(
    metrics: AnalyticsMetrics,
    settings: AppSettings,
) {
    val design = LocalAppDesign.current
    val wordsTarget = settings.goals[GoalKey.WORDS]?.takeIf { it > 0 }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = fmtNum(metrics.totalWords),
                style = editorialNumberStyle().copy(
                    fontFamily = design.font,
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                ),
                color = design.foregroundColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                text = " слов",
                style = TextStyle(
                    fontFamily = design.font,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                ),
                color = design.mutedTextColor,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
        }

        if (wordsTarget != null) {
            val pct = ((metrics.totalWords.toFloat() * 100f) / wordsTarget.toFloat()).roundToInt()
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$pct% от цели ${fmtNum(wordsTarget)}",
                style = editorialMonoStyle().copy(
                    fontFamily = design.font,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                ),
                color = design.mutedTextColor,
            )
        }
    }
}

@Composable
private fun EditorialSummaryStrip(
    metrics: AnalyticsMetrics,
    settings: AppSettings,
    isCompact: Boolean,
    showWebStats: Boolean,
    showVolumeStats: Boolean,
) {
    val design = LocalAppDesign.current
    val printNames = settings.formatCompactPrintNames
    val mergePrint = settings.formatCompactMergePrint || printNames

    val rows = remember(
        metrics,
        printNames,
        mergePrint,
        showWebStats,
        showVolumeStats,
    ) {
        buildList {
            if (mergePrint) {
                metrics.mergedPrintBreakdown?.takeIf { it.totalWords > 0 }?.let {
                    val label = if (printNames) "Печатное" else "Серии/Одиночные тома"
                    add(Triple(label, fmtNum(it.totalWords), "summary_row_print_words"))
                }
            } else {
                metrics.seriesBreakdown?.takeIf { it.totalWords > 0 }?.let {
                    add(Triple("Серии", fmtNum(it.totalWords), "summary_row_series_words"))
                }
            }
            metrics.webBreakdown?.takeIf { it.totalWords > 0 }?.let {
                add(Triple("Веб", fmtNum(it.totalWords), "summary_row_web_words"))
            }
            if (!mergePrint) {
                metrics.singleBreakdown?.takeIf { it.totalWords > 0 }?.let {
                    add(Triple("Одиночные тома", fmtNum(it.totalWords), "summary_row_single_words"))
                }
            }
            add(Triple("Завершено серий", fmtNum(metrics.completedSeries), "summary_row_series"))
            if (showWebStats) {
                add(Triple("Завершено веб", fmtNum(metrics.completedWeb), "summary_row_web"))
            }
            if (showVolumeStats) {
                add(Triple("Прочитано томов", fmtNum(metrics.totalVolumes), "summary_row_volumes"))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isCompact) "summary_cards_compact" else "summary_cards_large"),
    ) {
        EditorialSectionLabel("Итоги", bottomPadding = 8.dp)
        EditorialHairlineDivider()
        rows.forEach { (label, value, tag) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(tag)
                    .padding(vertical = 11.dp),
            ) {
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                    ),
                    color = design.mutedTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = value,
                    style = editorialNumberStyle().copy(
                        fontFamily = design.font,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                    ),
                    color = design.foregroundColor,
                )
            }
            EditorialHairlineDivider()
        }
    }
}

@Composable
private fun EditorialGoalsSection(
    metrics: AnalyticsMetrics,
    settings: AppSettings,
    isCompact: Boolean,
    onClickGoal: ((GoalKey) -> Unit)? = null,
) {
    val design = LocalAppDesign.current
    val goalsToShow = remember(settings.goals) {
        buildList {
            add(GoalKey.WORDS)
            add(GoalKey.VOLUMES)
            add(GoalKey.SERIES)
            if ((settings.goals[GoalKey.WEB] ?: 0) > 0) {
                add(GoalKey.WEB)
            }
        }
    }

    Column {
        EditorialSectionLabel("Цели", bottomPadding = 8.dp)
        Column(
            modifier = Modifier.testTag(
                if (isCompact) "goals_section_compact" else "goals_section_large",
            ),
        ) {
            EditorialHairlineDivider()
            goalsToShow.forEach { goal ->
                val target = settings.goals[goal] ?: 0
                val current = metrics.goalCurrent(goal)
                val hasTarget = target > 0

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_card_${goal.key}")
                        .then(
                            if (onClickGoal != null) {
                                Modifier.clickable { onClickGoal(goal) }
                            } else {
                                Modifier
                            },
                        )
                        .padding(vertical = 11.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = goal.label,
                            style = TextStyle(
                                fontFamily = design.font,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                            ),
                            color = design.foregroundColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (hasTarget) "${fmtNum(current)} / ${fmtNum(target)}" else "не задана",
                            style = editorialNumberStyle().copy(
                                fontFamily = design.font,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                    if (hasTarget) {
                        Spacer(modifier = Modifier.height(8.dp))
                        EditorialProgressBar(
                            filled = current.coerceAtMost(target),
                            total = target.coerceAtLeast(1),
                            fillColor = design.accent,
                            trackColor = design.trackColor,
                            height = 3.dp,
                        )
                    }
                }
                EditorialHairlineDivider()
            }
        }
    }
}

@Composable
private fun EditorialStatusBreakdownSection(
    metrics: AnalyticsMetrics,
    isCompact: Boolean,
) {
    val design = LocalAppDesign.current
    val total = metrics.totalBooks

    Column {
        EditorialSectionLabel("По статусам", bottomPadding = 8.dp)
        Column(
            modifier = Modifier.testTag(
                if (isCompact) "status_breakdown_compact" else "status_breakdown_large",
            ),
        ) {
            EditorialHairlineDivider()
            BookStatus.entries.forEach { status ->
                val count = metrics.countByStatus[status] ?: 0
                val sc = design.statusColor(status)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 11.dp),
                ) {
                    Text(
                        text = status.label,
                        style = TextStyle(
                            fontFamily = design.font,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                        ),
                        color = sc,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${fmtNum(count)} из ${fmtNum(total)}",
                        style = editorialNumberStyle().copy(
                            fontFamily = design.font,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                        ),
                        color = design.mutedTextColor,
                    )
                }
                EditorialHairlineDivider()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorialFormatDetailSection(
    metrics: AnalyticsMetrics,
    settings: AppSettings,
    isCompact: Boolean,
) {
    val design = LocalAppDesign.current
    val printNames = settings.formatCompactPrintNames
    val mergePrint = settings.formatCompactMergePrint || printNames

    val statusOrder = remember {
        listOf(
            BookStatus.READING,
            BookStatus.COMPLETED,
            BookStatus.PAUSED,
            BookStatus.DROPPED,
            BookStatus.PLANNED,
        )
    }

    val entries = remember(
        metrics.seriesBreakdown,
        metrics.webBreakdown,
        metrics.singleBreakdown,
        metrics.mergedPrintBreakdown,
        printNames,
        mergePrint,
        design.formatSeriesColor,
        design.formatWebColor,
        design.formatSingleColor,
    ) {
        buildList {
            if (mergePrint) {
                metrics.mergedPrintBreakdown?.let { stats ->
                    add(
                        EditorialFormatEntry(
                            label = if (printNames) "Печатное" else "Серии/Одиночные тома",
                            color = design.formatSeriesColor,
                            icon = Icons.Rounded.CollectionsBookmark,
                            stats = stats,
                        ),
                    )
                }
            } else {
                metrics.seriesBreakdown?.let { stats ->
                    add(
                        EditorialFormatEntry(
                            label = "Серии",
                            color = design.formatSeriesColor,
                            icon = Icons.Rounded.CollectionsBookmark,
                            stats = stats,
                        ),
                    )
                }
            }
            metrics.webBreakdown?.let { stats ->
                add(
                    EditorialFormatEntry(
                        label = if (printNames) "Веб" else "Веб-новеллы",
                        color = design.formatWebColor,
                        icon = Icons.Rounded.Language,
                        stats = stats,
                    ),
                )
            }
            if (!mergePrint) {
                metrics.singleBreakdown?.let { stats ->
                    add(
                        EditorialFormatEntry(
                            label = "Одиночные тома",
                            color = design.formatSingleColor,
                            icon = Icons.Rounded.AutoStories,
                            stats = stats,
                        ),
                    )
                }
            }
        }
    }
    if (entries.isEmpty()) return

    Column {
        EditorialSectionLabel("Подробно по форматам", bottomPadding = 8.dp)
        Column(
            modifier = Modifier.testTag(
                if (isCompact) "formats_section_compact" else "formats_section_large",
            ),
        ) {
            EditorialHairlineDivider()
            entries.forEach { entry ->
                val totalCount = entry.stats.count
                val wordsSum = entry.stats.totalWords
                val byStatus = entry.stats.countByStatus

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 11.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (!settings.formatCompactHideIcons) {
                            if (settings.formatCompactBoxIcons) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(design.smallRadius))
                                        .border(1.dp, design.dividerColor, RoundedCornerShape(design.smallRadius)),
                                ) {
                                    Icon(
                                        imageVector = entry.icon,
                                        contentDescription = null,
                                        tint = entry.color,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = entry.icon,
                                    contentDescription = null,
                                    tint = entry.color,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Text(
                            text = entry.label,
                            style = TextStyle(
                                fontFamily = design.font,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                            ),
                            color = design.foregroundColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${fmtNum(wordsSum)} сл.",
                            style = editorialMonoStyle().copy(
                                fontFamily = design.font,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                            modifier = Modifier.padding(end = if (settings.formatCompactHideCount) 0.dp else 10.dp),
                        )

                        if (!settings.formatCompactHideCount) {
                            if (settings.formatCompactBoxCount) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .widthIn(min = 26.dp)
                                        .clip(RoundedCornerShape(design.smallRadius))
                                        .border(1.dp, design.dividerColor, RoundedCornerShape(design.smallRadius))
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = totalCount.toString(),
                                        style = editorialNumberStyle().copy(
                                            fontFamily = design.font,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.sp,
                                        ),
                                        color = entry.color,
                                    )
                                }
                            } else {
                                Text(
                                    text = totalCount.toString(),
                                    style = editorialNumberStyle().copy(
                                        fontFamily = design.font,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Normal,
                                        letterSpacing = 0.sp,
                                    ),
                                    color = entry.color,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(design.trackColor),
                    ) {
                        statusOrder.forEach { st ->
                            val cnt = byStatus[st] ?: 0
                            if (cnt > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(cnt.toFloat())
                                        .fillMaxHeight()
                                        .background(design.statusColor(st)),
                                )
                            }
                        }
                    }

                    if (!isCompact) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            statusOrder.forEach { st ->
                                val cnt = byStatus[st] ?: 0
                                if (cnt > 0) {
                                    Text(
                                        text = "$cnt ${st.label.lowercase()}",
                                        style = editorialMonoStyle().copy(
                                            fontFamily = design.font,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                        ),
                                        color = design.statusColor(st),
                                    )
                                }
                            }
                        }
                    }
                }
                EditorialHairlineDivider()
            }
        }
    }
}

@Composable
private fun EditorialTopWordsSection(
    topBooks: List<TopWordBook>,
    onOpenBook: (String) -> Unit,
) {
    val design = LocalAppDesign.current

    Column {
        EditorialSectionLabel("Больше всего слов", bottomPadding = 8.dp)
        Column(modifier = Modifier.testTag("top_words_card")) {
            EditorialHairlineDivider()
            if (topBooks.isEmpty()) {
                Text(
                    text = "Пока нет данных",
                    style = TextStyle(
                        fontFamily = design.font,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                    ),
                    color = design.mutedTextColor,
                    modifier = Modifier.padding(vertical = 11.dp),
                )
                EditorialHairlineDivider()
            } else {
                topBooks.forEachIndexed { idx, book ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBook(book.id) }
                            .padding(vertical = 11.dp),
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = editorialNumberStyle().copy(
                                fontFamily = design.font,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                            modifier = Modifier.width(24.dp),
                        )
                        Text(
                            text = book.title,
                            style = TextStyle(
                                fontFamily = design.font,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                            ),
                            color = design.foregroundColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${fmtNum(book.effectiveWords)} сл.",
                            style = editorialNumberStyle().copy(
                                fontFamily = design.font,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                    EditorialHairlineDivider()
                }
            }
        }
    }
}
