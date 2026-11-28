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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookStatus
import com.example.data.settings.AnalyticsSectionId
import com.example.data.settings.AppSettings
import com.example.data.settings.GoalKey
import com.example.data.settings.StatsMode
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

private data class SummaryRowItem(
    val title: String,
    val value: String,
    val isPrimaryAccent: Boolean,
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
) {
    val design = LocalAppDesign.current
    val compact = settings.wordsCardStyle.isCompact
    val sectionGap = if (compact) 11.dp else design.sectionGap
    val labelBottomGap = if (compact) 4.dp else 8.dp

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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = 16.dp,
                            vertical = if (compact) 10.dp else 14.dp,
                        )
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(sectionGap),
                ) {
                    val showWebStats = settings.statsMode == StatsMode.SERIES_WEB || settings.statsMode == StatsMode.ALL
                    val showVolumeStats = (settings.statsMode == StatsMode.SERIES_VOLUMES || settings.statsMode == StatsMode.ALL) &&
                        metrics.anyCountVolumes

                    if (compact) {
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
                                    title = "Завершено серий",
                                    value = metrics.completedSeries.toString(),
                                    isPrimaryAccent = false,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                if (showWebStats) {
                                    SummaryMetricCard(
                                        icon = Icons.Rounded.Language,
                                        title = "Завершено веб",
                                        value = metrics.completedWeb.toString(),
                                        isPrimaryAccent = false,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                }
                                if (showVolumeStats) {
                                    SummaryMetricCard(
                                        icon = Icons.Rounded.Layers,
                                        title = "Прочитано томов",
                                        value = fmtNum(metrics.totalVolumes),
                                        isPrimaryAccent = false,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                }
                            }

                            SummaryMetricCard(
                                icon = Icons.Rounded.TextFields,
                                title = "Прочитано слов",
                                value = fmtNum(metrics.totalWords),
                                isPrimaryAccent = true,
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
                                compact = compact,
                                labelBottomGap = labelBottomGap,
                            )
                            AnalyticsSectionId.TOP_WORDS -> TopWordsSection(
                                topBooks = metrics.topByWords,
                                onOpenBook = onOpenBook,
                                compact = compact,
                                labelBottomGap = labelBottomGap,
                            )
                            AnalyticsSectionId.STATUS_BREAKDOWN -> StatusBreakdownSection(
                                metrics = metrics,
                                compact = compact,
                                labelBottomGap = labelBottomGap,
                            )
                            AnalyticsSectionId.GOALS -> GoalsSection(
                                metrics = metrics,
                                settings = settings,
                                compact = compact,
                                labelBottomGap = labelBottomGap,
                            )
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
    ) {
        buildList {
            add(
                SummaryRowItem(
                    title = "Завершено серий",
                    value = metrics.completedSeries.toString(),
                    isPrimaryAccent = false,
                    testTag = "summary_row_series",
                ),
            )
            if (showWebStats) {
                add(
                    SummaryRowItem(
                        title = "Завершено веб",
                        value = metrics.completedWeb.toString(),
                        isPrimaryAccent = false,
                        testTag = "summary_row_web",
                    ),
                )
            }
            if (showVolumeStats) {
                add(
                    SummaryRowItem(
                        title = "Прочитано томов",
                        value = fmtNum(metrics.totalVolumes),
                        isPrimaryAccent = false,
                        testTag = "summary_row_volumes",
                    ),
                )
            }
            add(
                SummaryRowItem(
                    title = "Прочитано слов",
                    value = fmtNum(metrics.totalWords),
                    isPrimaryAccent = true,
                    testTag = "summary_row_words",
                ),
            )
        }
    }

    StyledCardContainer(modifier = modifier) {
        Column {
            rows.forEachIndexed { idx, row ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 36.dp)
                        .testTag(row.testTag)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = row.title,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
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
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = if (row.isPrimaryAccent) design.accent else design.foregroundColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.7.dp,
                        color = design.dividerColor,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    icon: ImageVector,
    title: String,
    value: String,
    isPrimaryAccent: Boolean,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    StyledCardContainer(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Text(
                text = value,
                style = NumberTextStyle.copy(
                    fontSize = 28.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                ),
                color = if (isPrimaryAccent) design.accent else design.foregroundColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = design.mutedTextColor,
                    modifier = Modifier.size(14.dp),
                )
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormatCompactDetailSection(
    metrics: AnalyticsMetrics,
    settings: AppSettings,
    compact: Boolean,
    labelBottomGap: Dp,
) {
    val design = LocalAppDesign.current
    val printNames = settings.formatCompactPrintNames
    val mergePrint = settings.formatCompactMergePrint || printNames
    val innerRadius = (design.smallRadius - 2.dp).coerceAtLeast(4.dp)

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

    Column(
        modifier = Modifier.testTag(
            if (compact) "analytics_formats_compact" else "analytics_formats_normal",
        ),
    ) {
        SectionLabel("Подробно по форматам", bottomPadding = labelBottomGap)

        if (entries.isEmpty()) {
            StyledCardContainer {
                Text(
                    text = "Тайтлов пока нет — добавьте первый в библиотеке",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = design.mutedTextColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
            return
        }

        if (compact) {
            StyledCardContainer {
                Column {
                    entries.forEachIndexed { idx, entry ->
                        val totalCount = entry.stats.count
                        val wordsSum = entry.stats.totalWords
                        val byStatus = entry.stats.countByStatus
                        val statusSummary = remember(byStatus) {
                            statusOrder.mapNotNull { st ->
                                val cnt = byStatus[st] ?: 0
                                if (cnt > 0) "$cnt ${st.label.lowercase()}" else null
                            }.joinToString(" · ")
                        }

                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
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
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(innerRadius))
                                                .background(design.boxButtonColor),
                                        ) {
                                            Icon(
                                                imageVector = entry.icon,
                                                contentDescription = null,
                                                tint = entry.color,
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = entry.icon,
                                            contentDescription = null,
                                            tint = entry.color,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = design.foregroundColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${fmtNum(wordsSum)} сл.",
                                    style = NumberTextStyle.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = design.mutedTextColor,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                if (!settings.formatCompactHideCount) {
                                    Text(
                                        text = " · ",
                                        style = NumberTextStyle.copy(fontSize = 12.sp),
                                        color = design.mutedTextColor,
                                    )
                                    if (settings.formatCompactBoxCount) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .widthIn(min = 22.dp)
                                                .height(22.dp)
                                                .clip(RoundedCornerShape(innerRadius))
                                                .background(design.boxButtonColor)
                                                .padding(horizontal = 5.dp),
                                        ) {
                                            Text(
                                                text = totalCount.toString(),
                                                style = NumberTextStyle.copy(
                                                    fontSize = 12.5.sp,
                                                    lineHeight = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = entry.color,
                                                softWrap = false,
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = totalCount.toString(),
                                            style = NumberTextStyle.copy(
                                                fontSize = 13.sp,
                                                lineHeight = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = entry.color,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                            if (statusSummary.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = statusSummary,
                                    style = NumberTextStyle.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    color = design.mutedTextColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (idx < entries.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = design.dividerColor,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                                .clip(RoundedCornerShape(innerRadius))
                                                .background(design.boxButtonColor),
                                        ) {
                                            Icon(
                                                imageVector = entry.icon,
                                                contentDescription = null,
                                                tint = entry.color,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                    } else {
                                        Icon(
                                            imageVector = entry.icon,
                                            contentDescription = null,
                                            tint = entry.color,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                }
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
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
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = design.mutedTextColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(
                                        end = if (settings.formatCompactHideCount) 0.dp else 8.dp,
                                    ),
                                )
                                if (!settings.formatCompactHideCount) {
                                    if (settings.formatCompactBoxCount) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .widthIn(min = 26.dp)
                                                .height(26.dp)
                                                .clip(RoundedCornerShape(innerRadius))
                                                .background(design.boxButtonColor)
                                                .padding(horizontal = 7.dp),
                                        ) {
                                            Text(
                                                text = totalCount.toString(),
                                                style = NumberTextStyle.copy(
                                                    fontSize = 14.sp,
                                                    lineHeight = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                ),
                                                color = entry.color,
                                                softWrap = false,
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = totalCount.toString(),
                                            style = NumberTextStyle.copy(
                                                fontSize = 16.sp,
                                                lineHeight = 16.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = entry.color,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp),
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
                                            style = NumberTextStyle.copy(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = design.statusColor(st),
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

@Composable
private fun TopWordsSection(
    topBooks: List<TopWordBook>,
    onOpenBook: (String) -> Unit,
    compact: Boolean,
    labelBottomGap: Dp,
) {
    val design = LocalAppDesign.current

    Column(
        modifier = Modifier.testTag(
            if (compact) "analytics_top_words_compact" else "analytics_top_words_normal",
        ),
    ) {
        SectionLabel("Топ-5 по словам", bottomPadding = labelBottomGap)

        if (topBooks.isEmpty()) {
            StyledCardContainer {
                Text(
                    text = "Нет тайтлов с подсчитанными словами",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = design.mutedTextColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
            return
        }

        val verticalPad = if (compact) 7.dp else 12.dp
        val titleSize = if (compact) 13.sp else 13.5.sp

        StyledCardContainer {
            Column {
                topBooks.forEachIndexed { idx, book ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBook(book.id) }
                            .padding(horizontal = 16.dp, vertical = verticalPad),
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = NumberTextStyle.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = design.mutedTextColor,
                            modifier = Modifier.width(22.dp),
                        )
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = titleSize,
                                fontWeight = FontWeight.Medium,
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
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = design.foregroundColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    if (idx < topBooks.lastIndex) {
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

@Composable
private fun StatusBreakdownSection(
    metrics: AnalyticsMetrics,
    compact: Boolean,
    labelBottomGap: Dp,
) {
    val design = LocalAppDesign.current

    Column(
        modifier = Modifier.testTag(
            if (compact) "analytics_status_compact" else "analytics_status_normal",
        ),
    ) {
        SectionLabel("По статусам", bottomPadding = labelBottomGap)

        if (metrics.totalBooks == 0) {
            StyledCardContainer {
                Text(
                    text = "Нет данных по статусам — библиотека пуста",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = design.mutedTextColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
            return
        }

        val total = metrics.totalBooks.coerceAtLeast(1)

        StyledCardContainer {
            Column {
                BookStatus.entries.forEachIndexed { idx, status ->
                    val count = metrics.countByStatus[status] ?: 0
                    val ratio = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    val sc = design.statusColor(status)

                    if (compact) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 34.dp)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = sc,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = fmtNum(count),
                                style = NumberTextStyle.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (count > 0) design.foregroundColor else design.mutedTextColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = status.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = sc,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = fmtNum(count),
                                    style = NumberTextStyle.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (count > 0) design.foregroundColor else design.mutedTextColor,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Spacer(modifier = Modifier.height(7.dp))
                            FlatProgressBar(
                                progress = ratio,
                                fillColor = sc,
                                trackColor = design.dividerColor,
                                height = 4.dp,
                            )
                        }
                    }

                    if (idx < BookStatus.entries.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.7.dp,
                            color = design.dividerColor,
                            modifier = Modifier.padding(horizontal = if (compact) 14.dp else 16.dp),
                        )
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
    compact: Boolean,
    labelBottomGap: Dp,
) {
    val design = LocalAppDesign.current
    val activeGoals = remember(settings.goals) {
        GoalKey.entries.filter { (settings.goals[it] ?: 0) > 0 }
    }
    val completedColor = design.statusColor(BookStatus.COMPLETED)

    Column(
        modifier = Modifier.testTag(
            if (compact) "analytics_goals_compact" else "analytics_goals_normal",
        ),
    ) {
        SectionLabel("Цели", bottomPadding = labelBottomGap)

        if (activeGoals.isEmpty()) {
            StyledCardContainer(modifier = Modifier.testTag("goals_empty_card")) {
                Text(
                    text = "Цели не заданы. Укажите их в настройках",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = design.mutedTextColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
            return
        }

        StyledCardContainer {
            Column(
                verticalArrangement = if (compact) Arrangement.Top else Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 14.dp else 16.dp,
                        vertical = if (compact) 6.dp else 16.dp,
                    ),
            ) {
                activeGoals.forEach { goal ->
                    val target = settings.goals[goal] ?: 0
                    val current = metrics.goalCurrent(goal)
                    val ratio = if (target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    val animatedRatio by animateFloatAsState(
                        targetValue = ratio,
                        animationSpec = if (settings.smoothPhysics) {
                            spring(dampingRatio = 0.84f, stiffness = 240f)
                        } else {
                            snap()
                        },
                        label = "goal_progress_${goal.key}",
                    )
                    val done = current >= target
                    val barColor = if (done) completedColor else design.accent

                    if (compact) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .padding(vertical = 6.dp)
                                .testTag("goal_card_${goal.key}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = goal.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = design.foregroundColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                if (done) {
                                    Text(
                                        text = "выполнено",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = completedColor,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                } else {
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(
                                                SpanStyle(
                                                    color = design.foregroundColor,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                            ) {
                                                append(fmtNum(current))
                                            }
                                            withStyle(
                                                SpanStyle(
                                                    color = design.mutedTextColor,
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                            ) {
                                                append(" / ${fmtNum(target)}")
                                            }
                                        },
                                        style = NumberTextStyle.copy(fontSize = 12.5.sp),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            FlatProgressBar(
                                progress = animatedRatio,
                                fillColor = barColor,
                                trackColor = design.dividerColor,
                                height = 2.dp,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("goal_card_${goal.key}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = goal.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        lineHeight = 18.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = design.foregroundColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .align(Alignment.CenterVertically),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = fmtNum(current),
                                    style = NumberTextStyle.copy(
                                        fontSize = 20.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.3).sp,
                                    ),
                                    color = if (done) completedColor else design.foregroundColor,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (done) "выполнено" else "из ${fmtNum(target)}",
                                    style = NumberTextStyle.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = if (done) completedColor else design.mutedTextColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(bottom = 1.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            FlatProgressBar(
                                progress = animatedRatio,
                                fillColor = barColor,
                                trackColor = design.dividerColor,
                                height = 6.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlatProgressBar(
    progress: Float,
    fillColor: Color,
    trackColor: Color,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(trackColor),
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .background(fillColor),
            )
        }
    }
}
