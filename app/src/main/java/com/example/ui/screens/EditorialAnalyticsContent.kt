package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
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
import com.example.ui.components.EditorialHairlineDivider
import com.example.ui.components.EditorialProportionalBar
import com.example.ui.components.EditorialSectionLabel
import com.example.ui.components.EditorialSegmentedBar
import com.example.ui.components.fmtNum
import com.example.ui.theme.EditorialLiterataNumberStyle
import com.example.ui.theme.EditorialMonoTextStyle
import com.example.ui.theme.LiterataFontFamily
import com.example.ui.theme.LocalAppDesign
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
) {
    val design = LocalAppDesign.current
    val isCompact = settings.wordsCardStyle == WordsCardStyle.INLINE
    val showWebStats = settings.statsMode == StatsMode.SERIES_WEB || settings.statsMode == StatsMode.ALL
    val showVolumeStats = (settings.statsMode == StatsMode.SERIES_VOLUMES || settings.statsMode == StatsMode.ALL) &&
        metrics.anyCountVolumes

    var revealed by remember { mutableStateOf(!settings.smoothPhysics) }
    LaunchedEffect(settings.smoothPhysics) { revealed = true }

    Column(
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 14.dp else 18.dp),
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 24.dp)
            .navigationBarsPadding(),
    ) {
        // Hero words section matching the HTML Analytics board
        EditorialHeroWordsBlock(
            metrics = metrics,
            settings = settings,
            isCompact = isCompact,
            revealed = revealed,
        )

        // Summary counters (series / web / volumes / words in compact)
        EditorialSummaryStrip(
            metrics = metrics,
            isCompact = isCompact,
            showWebStats = showWebStats,
            showVolumeStats = showVolumeStats,
        )

        // Configurable & reorderable sections
        settings.analyticsSections.forEach { sectionId ->
            when (sectionId) {
                AnalyticsSectionId.GOALS -> EditorialGoalsSection(
                    metrics = metrics,
                    settings = settings,
                    isCompact = isCompact,
                )
                AnalyticsSectionId.STATUS_BREAKDOWN -> EditorialStatusBreakdownSection(
                    metrics = metrics,
                    smoothPhysics = settings.smoothPhysics,
                    isCompact = isCompact,
                    revealed = revealed,
                )
                AnalyticsSectionId.FORMAT_DETAIL -> EditorialFormatDetailSection(
                    metrics = metrics,
                    settings = settings,
                    isCompact = isCompact,
                    revealed = revealed,
                )
                AnalyticsSectionId.TOP_WORDS -> EditorialTopWordsSection(
                    topBooks = metrics.topByWords,
                    isCompact = isCompact,
                    onOpenBook = onOpenBook,
                )
            }
        }
    }
}

@Composable
private fun EditorialHeroWordsBlock(
    metrics: AnalyticsMetrics,
    settings: AppSettings,
    isCompact: Boolean,
    revealed: Boolean,
) {
    val design = LocalAppDesign.current
    val wordsTarget = settings.goals[GoalKey.WORDS]?.takeIf { it > 0 }
    val wordsRatio = if (wordsTarget != null) {
        (metrics.totalWords.toFloat() / wordsTarget.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedRatio by animateFloatAsState(
        targetValue = if (revealed) wordsRatio else 0f,
        animationSpec = if (settings.smoothPhysics) spring(dampingRatio = 0.84f, stiffness = 240f) else snap(),
        label = "editorial_hero_words_bar",
    )

    val breakdownHint = remember(
        metrics.seriesBreakdown,
        metrics.webBreakdown,
        metrics.singleBreakdown,
        metrics.mergedPrintBreakdown,
        settings.formatCompactMergePrint,
        settings.formatCompactPrintNames,
    ) {
        val printNames = settings.formatCompactPrintNames
        val mergePrint = settings.formatCompactMergePrint || printNames
        buildList {
            if (mergePrint) {
                metrics.mergedPrintBreakdown?.let {
                    val label = if (printNames) "печатное" else "серии/одинок."
                    add("$label ${fmtNum(it.totalWords)}")
                }
            } else {
                metrics.seriesBreakdown?.let { add("серии ${fmtNum(it.totalWords)}") }
            }
            metrics.webBreakdown?.let { add("веб ${fmtNum(it.totalWords)}") }
            if (!mergePrint) {
                metrics.singleBreakdown?.let { add("одиночные ${fmtNum(it.totalWords)}") }
            }
        }.joinToString(" · ")
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        EditorialSectionLabel(
            text = "Прочитано слов",
            bottomPadding = 0.dp,
        )
        Text(
            text = fmtNum(metrics.totalWords),
            style = EditorialLiterataNumberStyle.copy(
                fontSize = if (isCompact) 42.sp else 52.sp,
                lineHeight = if (isCompact) 44.sp else 52.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1.0).sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both,
                ),
            ),
            color = design.foregroundColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val topTrim = (if (isCompact) 6.dp else 8.dp).roundToPx()
                val bottomTrim = 3.dp.roundToPx()
                layout(
                    placeable.width,
                    (placeable.height - topTrim - bottomTrim).coerceAtLeast(0),
                ) {
                    placeable.placeRelative(0, -topTrim)
                }
            },
        )

        if (breakdownHint.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = breakdownHint,
                style = EditorialMonoTextStyle.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                ),
                color = design.mutedTextColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (wordsTarget != null) {
            val pct = ((metrics.totalWords.toFloat() * 100f) / wordsTarget.toFloat()).roundToInt()
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$pct% от цели ${fmtNum(wordsTarget)}",
                style = EditorialMonoTextStyle.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                ),
                color = design.mutedTextColor,
            )
            Spacer(modifier = Modifier.height(6.dp))
            EditorialProportionalBar(
                ratio = animatedRatio,
                fillColor = design.accent,
                trackColor = design.trackColor,
                height = 4.dp,
            )
        }
    }
}

@Composable
private fun EditorialSummaryStrip(
    metrics: AnalyticsMetrics,
    isCompact: Boolean,
    showWebStats: Boolean,
    showVolumeStats: Boolean,
) {
    val design = LocalAppDesign.current

    if (isCompact) {
        val rows = remember(
            metrics.completedSeries,
            metrics.completedWeb,
            metrics.totalVolumes,
            metrics.totalWords,
            showWebStats,
            showVolumeStats,
            design,
        ) {
            buildList {
                add(Triple("Завершено серий", metrics.completedSeries.toString(), "summary_row_series"))
                if (showWebStats) {
                    add(Triple("Завершено веб", metrics.completedWeb.toString(), "summary_row_web"))
                }
                if (showVolumeStats) {
                    add(Triple("Прочитано томов", fmtNum(metrics.totalVolumes), "summary_row_volumes"))
                }
                add(Triple("Прочитано слов", fmtNum(metrics.totalWords), "summary_row_words"))
            }
        }
        Column(modifier = Modifier.testTag("summary_cards_compact")) {
            EditorialHairlineDivider()
            rows.forEach { (label, value, tag) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(tag)
                        .padding(vertical = 10.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = LiterataFontFamily,
                            fontSize = 15.sp,
                        ),
                        color = design.mutedTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = value,
                        style = EditorialMonoTextStyle.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = design.foregroundColor,
                    )
                }
                EditorialHairlineDivider()
            }
        }
    } else {
        val cells = remember(
            metrics.completedSeries,
            metrics.completedWeb,
            metrics.totalVolumes,
            showWebStats,
            showVolumeStats,
        ) {
            buildList {
                add("Завершено серий" to metrics.completedSeries.toString())
                if (showWebStats) add("Завершено веб" to metrics.completedWeb.toString())
                if (showVolumeStats) add("Прочитано томов" to fmtNum(metrics.totalVolumes))
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("summary_cards_large"),
        ) {
            EditorialHairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
            ) {
                cells.forEachIndexed { idx, (label, value) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(
                                start = if (idx == 0) 0.dp else 14.dp,
                                end = if (idx == cells.lastIndex) 0.dp else 14.dp,
                                top = 11.dp,
                                bottom = 11.dp,
                            ),
                    ) {
                        Text(
                            text = value,
                            style = EditorialLiterataNumberStyle.copy(
                                fontSize = 26.sp,
                                lineHeight = 30.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = design.foregroundColor,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label.uppercase(),
                            style = EditorialMonoTextStyle.copy(
                                fontSize = 10.5.sp,
                                letterSpacing = 0.6.sp,
                            ),
                            color = design.mutedTextColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (idx < cells.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(design.dividerColor),
                        )
                    }
                }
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
) {
    val design = LocalAppDesign.current
    val activeGoals = remember(settings.goals) {
        GoalKey.entries.filter { (settings.goals[it] ?: 0) > 0 }
    }

    Column {
        EditorialSectionLabel("Цели", bottomPadding = 7.dp)
        if (activeGoals.isEmpty()) {
            Column(modifier = Modifier.testTag("goals_empty_card")) {
                EditorialHairlineDivider()
                Text(
                    text = "Цели не заданы — укажите ориентиры в настройках",
                    style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = LiterataFontFamily,
                        fontSize = 14.sp,
                    ),
                    color = design.mutedTextColor,
                    modifier = Modifier.padding(vertical = 14.dp),
                )
                EditorialHairlineDivider()
            }
            return
        }

        Column(
            modifier = Modifier.testTag(
                if (isCompact) "goals_section_compact" else "goals_section_large",
            ),
        ) {
            EditorialHairlineDivider()
            activeGoals.forEach { goal ->
                val target = settings.goals[goal] ?: 0
                val current = metrics.goalCurrent(goal)
                val done = current >= target
                val fillColor = if (done) design.statusColor(BookStatus.COMPLETED) else design.accent

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_card_${goal.key}")
                        .padding(vertical = if (isCompact) 9.dp else 11.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = goal.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = LiterataFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = design.foregroundColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "${fmtNum(current)} / ${fmtNum(target)}",
                            style = EditorialMonoTextStyle.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = if (done) fillColor else design.mutedTextColor,
                        )
                        if (done) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Цель выполнена",
                                tint = fillColor,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    EditorialSegmentedBar(
                        filled = current.coerceAtMost(target),
                        total = target.coerceAtLeast(1),
                        fillColor = fillColor,
                        trackColor = design.trackColor,
                        height = 6.dp,
                        gap = 3.dp,
                        maxVisualSegments = 24,
                    )
                }
                EditorialHairlineDivider()
            }
        }
    }
}

@Composable
private fun EditorialStatusBreakdownSection(
    metrics: AnalyticsMetrics,
    smoothPhysics: Boolean,
    isCompact: Boolean,
    revealed: Boolean,
) {
    val design = LocalAppDesign.current
    val total = metrics.totalBooks
    val barScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.05f,
        animationSpec = if (smoothPhysics) spring(dampingRatio = 0.84f, stiffness = 240f) else snap(),
        label = "editorial_status_bar_scale",
    )

    Column {
        EditorialSectionLabel("По статусам", bottomPadding = 7.dp)
        Column(
            modifier = Modifier.testTag(
                if (isCompact) "status_breakdown_compact" else "status_breakdown_large",
            ),
        ) {
            // Multi-color stacked bar matching HTML Board 3
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .graphicsLayer {
                        scaleX = barScale
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    },
            ) {
                if (total <= 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(design.trackColor),
                    )
                } else {
                    BookStatus.entries.forEach { st ->
                        val cnt = metrics.countByStatus[st] ?: 0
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
            }

            Spacer(modifier = Modifier.height(10.dp))
            EditorialHairlineDivider()
            BookStatus.entries.forEach { status ->
                val count = metrics.countByStatus[status] ?: 0
                val sc = design.statusColor(status)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (isCompact) 9.dp else 11.dp),
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = LiterataFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = sc,
                        modifier = Modifier.weight(1f),
                    )
                    if (!isCompact && total > 0 && count > 0) {
                        val pct = ((count.toFloat() * 100f) / total.toFloat()).roundToInt()
                        Text(
                            text = "$pct% · ",
                            style = EditorialMonoTextStyle.copy(fontSize = 12.sp),
                            color = design.mutedTextColor,
                        )
                    }
                    Text(
                        text = fmtNum(count),
                        style = EditorialMonoTextStyle.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = design.foregroundColor,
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
    revealed: Boolean,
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

    val barScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.05f,
        animationSpec = if (settings.smoothPhysics) spring(dampingRatio = 0.84f, stiffness = 240f) else snap(),
        label = "editorial_format_bar_scale",
    )

    Column {
        EditorialSectionLabel("Подробно по форматам", bottomPadding = 7.dp)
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
                        .padding(vertical = if (isCompact) 9.dp else 11.dp),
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
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = LiterataFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = design.foregroundColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${fmtNum(wordsSum)} сл.",
                            style = EditorialMonoTextStyle.copy(fontSize = 12.sp),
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
                                        style = EditorialMonoTextStyle.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = entry.color,
                                    )
                                }
                            } else {
                                Text(
                                    text = totalCount.toString(),
                                    style = EditorialMonoTextStyle.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = entry.color,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .graphicsLayer {
                                scaleX = barScale
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            },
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
                                        style = EditorialMonoTextStyle.copy(fontSize = 11.sp),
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
    isCompact: Boolean,
    onOpenBook: (String) -> Unit,
) {
    val design = LocalAppDesign.current
    if (topBooks.isEmpty()) return

    Column {
        EditorialSectionLabel("Топ-5 по словам", bottomPadding = 7.dp)
        Column(modifier = Modifier.testTag("top_words_card")) {
            EditorialHairlineDivider()
            topBooks.forEachIndexed { idx, book ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenBook(book.id) }
                        .padding(vertical = if (isCompact) 9.dp else 11.dp),
                ) {
                    Text(
                        text = "${idx + 1}".padStart(2, '0'),
                        style = EditorialMonoTextStyle.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = if (idx == 0) design.accent else design.mutedTextColor,
                        modifier = Modifier.width(28.dp),
                    )
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = LiterataFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = design.foregroundColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${fmtNum(book.effectiveWords)} сл.",
                        style = EditorialMonoTextStyle.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = design.mutedTextColor,
                    )
                }
                EditorialHairlineDivider()
            }
        }
    }
}
