package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookStatus
import com.example.data.settings.AnalyticsSectionId
import com.example.data.settings.AppSettings
import com.example.data.settings.GoalKey
import com.example.data.settings.StatsMode
import com.example.data.settings.WordsCardStyle
import com.example.ui.AnalyticsMetrics
import com.example.ui.FormatBreakdownStats
import com.example.ui.TopWordBook
import com.example.ui.components.AppHeaderBar
import com.example.ui.components.BoxedIconButton
import com.example.ui.components.PhysicsVerticalOverscrollContainer
import com.example.ui.components.SectionLabel
import com.example.ui.components.StyledCardContainer
import com.example.ui.components.fmtNum
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.NumberTextStyle
import kotlin.math.roundToInt

private data class SummaryRowItem(
    val icon: ImageVector,
    val color: Color,
    val title: String,
    val value: String,
    val testTag: String,
)

private data class CompactFormatEntry(
    val label: String,
    val color: Color,
    val icon: ImageVector,
    val stats: FormatBreakdownStats,
)

@Composable
fun AnalyticsScreen(
    metrics: AnalyticsMetrics,
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenBook: (String) -> Unit,
    onUpdateGoal: ((GoalKey, Int) -> Unit)? = null,
) {
    val design = LocalAppDesign.current
    val isCompact = settings.wordsCardStyle == WordsCardStyle.INLINE

    Scaffold(
        containerColor = design.backgroundColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AppHeaderBar(
                title = "Аналитика",
                centered = settings.centerAppBarTitle,
                leading = {
                    BoxedIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                        testTag = "analytics_back_button",
                    )
                },
            )
        },
    ) { innerPadding ->
        PhysicsVerticalOverscrollContainer(
            enabled = settings.smoothPhysics,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (design.isNoAi) {
                    EditorialAnalyticsContent(
                        metrics = metrics,
                        settings = settings,
                        onOpenBook = onOpenBook,
                        onUpdateGoal = onUpdateGoal,
                    )
                } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = 16.dp,
                            vertical = if (isCompact) 10.dp else 14.dp,
                        )
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(
                        if (isCompact) 14.dp else design.sectionGap,
                    ),
                ) {
                    val showWebStats = settings.statsMode == StatsMode.SERIES_WEB || settings.statsMode == StatsMode.ALL
                    val showVolumeStats = (settings.statsMode == StatsMode.SERIES_VOLUMES || settings.statsMode == StatsMode.ALL) &&
                        metrics.anyCountVolumes

                    if (isCompact) {
                        SummaryCompactCard(
                            metrics = metrics,
                            showWebStats = showWebStats,
                            showVolumeStats = showVolumeStats,
                            modifier = Modifier.testTag("summary_cards_compact"),
                        )
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("summary_cards_large"),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                            ) {
                                SummaryMetricCard(
                                    icon = Icons.Rounded.EmojiEvents,
                                    color = design.statusColor(BookStatus.READING),
                                    title = "Завершено серий",
                                    value = metrics.completedSeries.toString(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                if (showWebStats) {
                                    SummaryMetricCard(
                                        icon = Icons.Rounded.Language,
                                        color = design.statusColor(BookStatus.COMPLETED),
                                        title = "Завершено веб",
                                        value = metrics.completedWeb.toString(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                }
                                if (showVolumeStats) {
                                    SummaryMetricCard(
                                        icon = Icons.Rounded.Layers,
                                        color = design.statusColor(BookStatus.PLANNED),
                                        title = "Прочитано томов",
                                        value = fmtNum(metrics.totalVolumes),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                }
                            }

                            SummaryMetricCard(
                                icon = Icons.Rounded.TextFields,
                                color = design.accent,
                                title = "Прочитано слов",
                                value = fmtNum(metrics.totalWords),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Dynamic configurable & reorderable sections
                    settings.analyticsSections.forEach { sectionId ->
                        when (sectionId) {
                            AnalyticsSectionId.FORMAT_DETAIL -> FormatCompactDetailSection(
                                metrics = metrics,
                                settings = settings,
                                isCompact = isCompact,
                            )
                            AnalyticsSectionId.TOP_WORDS -> TopWordsSection(
                                topBooks = metrics.topByWords,
                                isCompact = isCompact,
                                onOpenBook = onOpenBook,
                            )
                            AnalyticsSectionId.STATUS_BREAKDOWN -> StatusBreakdownSection(
                                metrics = metrics,
                                smoothPhysics = settings.smoothPhysics,
                                isCompact = isCompact,
                            )
                            AnalyticsSectionId.GOALS -> GoalsSection(
                                metrics = metrics,
                                settings = settings,
                                isCompact = isCompact,
                            )
                        }
                    }
                }
                }
            }
        }
    }
}


@Composable
private fun SummaryCompactCard(
    metrics: AnalyticsMetrics,
    showWebStats: Boolean,
    showVolumeStats: Boolean,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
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
            add(
                SummaryRowItem(
                    icon = Icons.Rounded.EmojiEvents,
                    color = design.statusColor(BookStatus.READING),
                    title = "Завершено серий",
                    value = metrics.completedSeries.toString(),
                    testTag = "summary_row_series",
                ),
            )
            if (showWebStats) {
                add(
                    SummaryRowItem(
                        icon = Icons.Rounded.Language,
                        color = design.statusColor(BookStatus.COMPLETED),
                        title = "Завершено веб",
                        value = metrics.completedWeb.toString(),
                        testTag = "summary_row_web",
                    ),
                )
            }
            if (showVolumeStats) {
                add(
                    SummaryRowItem(
                        icon = Icons.Rounded.Layers,
                        color = design.statusColor(BookStatus.PLANNED),
                        title = "Прочитано томов",
                        value = fmtNum(metrics.totalVolumes),
                        testTag = "summary_row_volumes",
                    ),
                )
            }
            add(
                SummaryRowItem(
                    icon = Icons.Rounded.TextFields,
                    color = design.accent,
                    title = "Прочитано слов",
                    value = fmtNum(metrics.totalWords),
                    testTag = "summary_row_words",
                ),
            )
        }
    }
    val iconShape = remember(design.smallRadius) { RoundedCornerShape(design.smallRadius) }

    StyledCardContainer(modifier = modifier) {
        Column {
            rows.forEachIndexed { idx, row ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(row.testTag)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(iconShape)
                            .background(row.color.copy(alpha = 0.12f)),
                    ) {
                        Icon(
                            imageVector = row.icon,
                            contentDescription = null,
                            tint = row.color,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = row.title,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = design.mutedTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = row.value,
                        style = NumberTextStyle.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = design.foregroundColor,
                    )
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.7.dp,
                        color = design.dividerColor,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    icon: ImageVector,
    color: Color,
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    StyledCardContainer(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(design.smallRadius + 2.dp))
                    .background(color.copy(alpha = 0.12f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = NumberTextStyle.copy(
                    fontSize = 28.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                ),
                color = design.foregroundColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = design.mutedTextColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormatCompactDetailSection(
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
                        CompactFormatEntry(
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
                        CompactFormatEntry(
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
                    CompactFormatEntry(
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
                        CompactFormatEntry(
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

    var barRevealed by remember { mutableStateOf(!settings.smoothPhysics) }
    LaunchedEffect(settings.smoothPhysics) { barRevealed = true }
    val barScale by animateFloatAsState(
        targetValue = if (barRevealed) 1f else 0.05f,
        animationSpec = if (settings.smoothPhysics) {
            spring(dampingRatio = 0.84f, stiffness = 240f)
        } else {
            snap()
        },
        label = "format_bar_scale",
    )

    Column {
        SectionLabel("Подробно по форматам")
        if (isCompact) {
            StyledCardContainer(modifier = Modifier.testTag("formats_section_compact")) {
                Column {
                    entries.forEachIndexed { idx, entry ->
                        val totalCount = entry.stats.count
                        val wordsSum = entry.stats.totalWords
                        val byStatus = entry.stats.countByStatus

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            FormatEntryHeaderRow(
                                entry = entry,
                                totalCount = totalCount,
                                wordsSum = wordsSum,
                                settings = settings,
                                isCompact = true,
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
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
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(design.statusColor(st)),
                                        )
                                    }
                                }
                            }
                        }
                        if (idx < entries.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = design.dividerColor,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("formats_section_large"),
            ) {
                entries.forEach { entry ->
                    val totalCount = entry.stats.count
                    val wordsSum = entry.stats.totalWords
                    val byStatus = entry.stats.countByStatus

                    StyledCardContainer {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            FormatEntryHeaderRow(
                                entry = entry,
                                totalCount = totalCount,
                                wordsSum = wordsSum,
                                settings = settings,
                                isCompact = false,
                            )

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
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(design.statusColor(st)),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                statusOrder.forEach { st ->
                                    val cnt = byStatus[st] ?: 0
                                    if (cnt > 0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(design.statusColor(st)),
                                            )
                                            Text(
                                                text = "$cnt ${st.label.lowercase()}",
                                                style = NumberTextStyle.copy(
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = design.mutedTextColor,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatEntryHeaderRow(
    entry: CompactFormatEntry,
    totalCount: Int,
    wordsSum: Int,
    settings: AppSettings,
    isCompact: Boolean,
) {
    val design = LocalAppDesign.current
    val iconBoxSize = if (isCompact) 26.dp else 28.dp
    val iconSize = if (isCompact) 15.dp else 17.dp
    val countBoxSize = if (isCompact) 24.dp else 28.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (!settings.formatCompactHideIcons) {
            if (settings.formatCompactBoxIcons) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(iconBoxSize)
                        .clip(RoundedCornerShape(design.smallRadius))
                        .background(design.boxButtonColor),
                ) {
                    Icon(
                        imageVector = entry.icon,
                        contentDescription = null,
                        tint = entry.color,
                        modifier = Modifier.size(if (isCompact) 14.dp else 16.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    tint = entry.color,
                    modifier = Modifier.size(iconSize),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
        Text(
            text = entry.label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = if (isCompact) 13.5.sp else 14.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = design.foregroundColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${fmtNum(wordsSum)} сл.",
            style = NumberTextStyle.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = design.mutedTextColor,
            maxLines = 1,
            modifier = Modifier.padding(
                end = if (settings.formatCompactHideCount) 0.dp else 8.dp,
            ),
        )
        if (!settings.formatCompactHideCount) {
            if (settings.formatCompactBoxCount) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .widthIn(min = countBoxSize)
                        .height(countBoxSize)
                        .clip(RoundedCornerShape(design.smallRadius))
                        .background(design.boxButtonColor)
                        .padding(horizontal = 7.dp),
                ) {
                    Text(
                        text = totalCount.toString(),
                        style = NumberTextStyle.copy(
                            fontSize = if (isCompact) 13.5.sp else 14.5.sp,
                            lineHeight = if (isCompact) 13.5.sp else 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = entry.color,
                    )
                }
            } else {
                Text(
                    text = totalCount.toString(),
                    style = NumberTextStyle.copy(
                        fontSize = if (isCompact) 15.sp else 16.sp,
                        lineHeight = if (isCompact) 15.sp else 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = entry.color,
                )
            }
        }
    }
}

@Composable
private fun TopWordsSection(
    topBooks: List<TopWordBook>,
    isCompact: Boolean,
    onOpenBook: (String) -> Unit,
) {
    val design = LocalAppDesign.current
    if (topBooks.isEmpty()) return

    val hPad = if (isCompact) 12.dp else 16.dp
    val vPad = if (isCompact) 8.dp else 12.dp

    Column {
        SectionLabel("Топ-5 по словам")
        StyledCardContainer(modifier = Modifier.testTag("top_words_card")) {
            Column {
                topBooks.forEachIndexed { idx, book ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBook(book.id) }
                            .padding(horizontal = hPad, vertical = vPad),
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = NumberTextStyle.copy(
                                fontSize = if (isCompact) 12.sp else 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = if (idx == 0) design.accent else design.mutedTextColor,
                            modifier = Modifier.width(if (isCompact) 20.dp else 22.dp),
                        )
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = if (isCompact) 13.sp else 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = design.foregroundColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${fmtNum(book.effectiveWords)} сл.",
                            style = NumberTextStyle.copy(
                                fontSize = if (isCompact) 11.5.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = design.accent,
                        )
                    }
                    if (idx < topBooks.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.7.dp,
                            color = design.dividerColor,
                            modifier = Modifier.padding(horizontal = hPad),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBreakdownSection(
    metrics: AnalyticsMetrics,
    smoothPhysics: Boolean,
    isCompact: Boolean,
) {
    val design = LocalAppDesign.current
    val total = metrics.totalBooks.coerceAtLeast(1)
    var revealed by remember { mutableStateOf(!smoothPhysics) }
    LaunchedEffect(smoothPhysics) { revealed = true }

    Column {
        SectionLabel("По статусам")
        StyledCardContainer(
            modifier = Modifier.testTag(
                if (isCompact) "status_breakdown_compact" else "status_breakdown_large",
            ),
        ) {
            Column {
                BookStatus.entries.forEachIndexed { idx, status ->
                    val count = metrics.countByStatus[status] ?: 0
                    val ratio = if (metrics.totalBooks == 0) 0f else count.toFloat() / total.toFloat()
                    val animatedRatio by animateFloatAsState(
                        targetValue = if (revealed) ratio else 0f,
                        animationSpec = if (smoothPhysics) {
                            spring(dampingRatio = 0.84f, stiffness = 240f)
                        } else {
                            snap()
                        },
                        label = "status_progress_${status.name}",
                    )
                    val sc = design.statusColor(status)

                    if (isCompact) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1.25f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(sc),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = status.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = design.foregroundColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            LinearProgressIndicator(
                                progress = { animatedRatio },
                                color = sc,
                                trackColor = sc.copy(alpha = 0.12f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .weight(0.75f)
                                    .height(3.5.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = fmtNum(count),
                                style = NumberTextStyle.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = sc,
                                textAlign = TextAlign.End,
                                modifier = Modifier.widthIn(min = 24.dp),
                            )
                        }
                        if (idx < BookStatus.entries.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = design.dividerColor,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(sc),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = status.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = design.foregroundColor,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(sc.copy(alpha = 0.14f))
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = fmtNum(count),
                                        style = NumberTextStyle.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = sc,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(7.dp))
                            LinearProgressIndicator(
                                progress = { animatedRatio },
                                color = sc,
                                trackColor = sc.copy(alpha = 0.12f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp),
                            )
                        }
                        if (idx < BookStatus.entries.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = design.dividerColor,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsSection(
    metrics: AnalyticsMetrics,
    settings: AppSettings,
    isCompact: Boolean,
) {
    val design = LocalAppDesign.current
    val activeGoals = remember(settings.goals) {
        GoalKey.entries.filter { (settings.goals[it] ?: 0) > 0 }
    }
    var revealed by remember { mutableStateOf(!settings.smoothPhysics) }
    LaunchedEffect(settings.smoothPhysics) { revealed = true }

    Column {
        SectionLabel("Цели")
        if (activeGoals.isEmpty()) {
            StyledCardContainer(modifier = Modifier.testTag("goals_empty_card")) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 12.dp,
                            vertical = if (isCompact) 10.dp else 13.dp,
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .width(if (isCompact) 3.dp else 4.dp)
                            .height(if (isCompact) 18.dp else 24.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(design.dividerColor),
                    )
                    Spacer(modifier = Modifier.width(if (isCompact) 10.dp else 12.dp))
                    Text(
                        text = "Цели не заданы. Добавить их можно в настройках",
                        style = MaterialTheme.typography.bodySmall,
                        color = design.mutedTextColor,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            return
        }

        if (isCompact) {
            StyledCardContainer(modifier = Modifier.testTag("goals_section_compact")) {
                Column {
                    activeGoals.forEachIndexed { idx, goal ->
                        val target = settings.goals[goal] ?: 0
                        val current = metrics.goalCurrent(goal)
                        val ratio = if (target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                        val animatedRatio by animateFloatAsState(
                            targetValue = if (revealed) ratio else 0f,
                            animationSpec = if (settings.smoothPhysics) {
                                spring(dampingRatio = 0.84f, stiffness = 240f)
                            } else {
                                snap()
                            },
                            label = "goal_progress_${goal.key}",
                        )
                        val done = current >= target
                        val color = if (done) design.statusColor(BookStatus.COMPLETED) else design.accent
                        val pct = if (target <= 0) 0 else ((current.toFloat() * 100f) / target.toFloat()).roundToInt()

                        GoalCompactRow(
                            title = goal.label,
                            currentFormatted = fmtNum(current),
                            targetFormatted = fmtNum(target),
                            percent = pct,
                            done = done,
                            progress = animatedRatio,
                            accentColor = color,
                            modifier = Modifier.testTag("goal_card_${goal.key}"),
                        )
                        if (idx < activeGoals.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = design.dividerColor,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("goals_section_large"),
            ) {
                activeGoals.forEach { goal ->
                    val target = settings.goals[goal] ?: 0
                    val current = metrics.goalCurrent(goal)
                    val ratio = if (target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    val animatedRatio by animateFloatAsState(
                        targetValue = if (revealed) ratio else 0f,
                        animationSpec = if (settings.smoothPhysics) {
                            spring(dampingRatio = 0.84f, stiffness = 240f)
                        } else {
                            snap()
                        },
                        label = "goal_progress_${goal.key}",
                    )
                    val done = current >= target
                    val color = if (done) design.statusColor(BookStatus.COMPLETED) else design.accent
                    val pct = if (target <= 0) 0 else ((current.toFloat() * 100f) / target.toFloat()).roundToInt()

                    GoalProgressCard(
                        title = goal.label,
                        currentFormatted = fmtNum(current),
                        targetFormatted = fmtNum(target),
                        percent = pct,
                        done = done,
                        progress = animatedRatio,
                        accentColor = color,
                        modifier = Modifier.testTag("goal_card_${goal.key}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalCompactRow(
    title: String,
    currentFormatted: String,
    targetFormatted: String,
    percent: Int,
    done: Boolean,
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = design.foregroundColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = currentFormatted,
                    style = NumberTextStyle.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = if (done) accentColor else design.foregroundColor,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "из $targetFormatted",
                    style = NumberTextStyle.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = design.mutedTextColor,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(5.dp))
                if (done) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Цель выполнена",
                        tint = accentColor,
                        modifier = Modifier.size(13.dp),
                    )
                } else {
                    Text(
                        text = "$percent%",
                        style = NumberTextStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = design.mutedTextColor,
                        maxLines = 1,
                    )
                }
            }
            Spacer(modifier = Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.12f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
            )
        }
    }
}

@Composable
private fun GoalProgressCard(
    title: String,
    currentFormatted: String,
    targetFormatted: String,
    percent: Int,
    done: Boolean,
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current

    StyledCardContainer(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = design.foregroundColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = currentFormatted,
                            style = NumberTextStyle.copy(
                                fontSize = 17.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = if (done) accentColor else design.foregroundColor,
                            maxLines = 1,
                            textAlign = TextAlign.End,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "из $targetFormatted",
                                style = NumberTextStyle.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = design.mutedTextColor,
                                maxLines = 1,
                            )
                            if (done) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Цель выполнена",
                                    tint = accentColor,
                                    modifier = Modifier.size(13.dp),
                                )
                            } else {
                                Text(
                                    text = "· $percent%",
                                    style = NumberTextStyle.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = design.mutedTextColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.12f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                )
            }
        }
    }
}
