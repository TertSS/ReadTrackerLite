package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.settings.AnalyticsSectionId
import com.example.data.settings.AppSettings
import com.example.data.settings.GoalKey
import com.example.data.settings.StatsMode
import com.example.data.settings.WordsCardStyle
import com.example.ui.AnalyticsMetrics
import com.example.ui.components.AppHeaderBar
import com.example.ui.components.BoxedIconButton
import com.example.ui.components.SectionLabel
import com.example.ui.components.StyledCardContainer
import com.example.ui.components.fmtNum
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.TabularNumberStyle
import kotlin.math.roundToInt

private data class CompactFormatEntry(
    val label: String,
    val color: Color,
    val icon: ImageVector,
    val books: List<BookItem>,
)

@Composable
fun AnalyticsScreen(
    books: List<BookItem>,
    metrics: AnalyticsMetrics,
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBook: (String) -> Unit,
) {
    val design = LocalAppDesign.current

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
                actions = {
                    BoxedIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        onClick = onOpenSettings,
                        testTag = "analytics_settings_button",
                    )
                },
            )
        },
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(design.sectionGap),
            ) {
                // Summary metrics row + words card
                val showWebStats = settings.statsMode == StatsMode.SERIES_WEB || settings.statsMode == StatsMode.ALL
                val showVolumeStats = (settings.statsMode == StatsMode.SERIES_VOLUMES || settings.statsMode == StatsMode.ALL) &&
                    metrics.anyCountVolumes

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

                    when (settings.wordsCardStyle) {
                        WordsCardStyle.ORIGINAL -> {
                            SummaryMetricCard(
                                icon = Icons.Rounded.TextFields,
                                color = design.accent,
                                title = "Прочитано слов",
                                value = fmtNum(metrics.totalWords),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("words_stat_card_original"),
                            )
                        }
                        WordsCardStyle.INLINE -> {
                            StyledCardContainer(
                                modifier = Modifier.testTag("words_stat_card_inline"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(design.smallRadius))
                                            .background(design.accent.copy(alpha = 0.12f)),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.TextFields,
                                            contentDescription = null,
                                            tint = design.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Прочитано слов",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = design.mutedTextColor,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = fmtNum(metrics.totalWords),
                                        style = TabularNumberStyle.copy(
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        ),
                                        color = design.foregroundColor,
                                    )
                                }
                            }
                        }
                    }
                }

                // Dynamic configurable & reorderable sections
                settings.analyticsSections.forEach { sectionId ->
                    when (sectionId) {
                        AnalyticsSectionId.FORMAT_DETAIL -> FormatCompactDetailSection(
                            books = books,
                            settings = settings,
                        )
                        AnalyticsSectionId.TOP_WORDS -> TopWordsSection(
                            topBooks = metrics.topByWords,
                            onOpenBook = onOpenBook,
                        )
                        AnalyticsSectionId.STATUS_BREAKDOWN -> StatusBreakdownSection(
                            metrics = metrics,
                        )
                        AnalyticsSectionId.GOALS -> GoalsSection(
                            metrics = metrics,
                            settings = settings,
                            onOpenSettings = onOpenSettings,
                        )
                    }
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
                .padding(16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(design.smallRadius))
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
                style = TabularNumberStyle.copy(
                    fontSize = 28.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = design.foregroundColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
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
    books: List<BookItem>,
    settings: AppSettings,
) {
    val design = LocalAppDesign.current
    val printNames = settings.formatCompactPrintNames
    val mergePrint = settings.formatCompactMergePrint || printNames

    val entries = buildList {
        if (mergePrint) {
            val printBooks = books.filter { it.format == BookFormat.SERIES || it.format == BookFormat.SINGLE }
            if (printBooks.isNotEmpty()) {
                add(
                    CompactFormatEntry(
                        label = if (printNames) "Печатное" else "Серии/Синглы",
                        color = design.formatColor(BookFormat.SERIES),
                        icon = Icons.Rounded.CollectionsBookmark,
                        books = printBooks,
                    ),
                )
            }
        } else {
            val seriesBooks = books.filter { it.format == BookFormat.SERIES }
            if (seriesBooks.isNotEmpty()) {
                add(
                    CompactFormatEntry(
                        label = "Серии",
                        color = design.formatColor(BookFormat.SERIES),
                        icon = Icons.Rounded.CollectionsBookmark,
                        books = seriesBooks,
                    ),
                )
            }
        }

        val webBooks = books.filter { it.format == BookFormat.WEB }
        if (webBooks.isNotEmpty()) {
            add(
                CompactFormatEntry(
                    label = if (printNames) "Веб" else "Веб-новеллы",
                    color = design.formatColor(BookFormat.WEB),
                    icon = Icons.Rounded.Language,
                    books = webBooks,
                ),
            )
        }

        if (!mergePrint) {
            val singleBooks = books.filter { it.format == BookFormat.SINGLE }
            if (singleBooks.isNotEmpty()) {
                add(
                    CompactFormatEntry(
                        label = "Синглы",
                        color = design.formatColor(BookFormat.SINGLE),
                        icon = Icons.Rounded.AutoStories,
                        books = singleBooks,
                    ),
                )
            }
        }
    }

    if (entries.isEmpty()) return

    val statusOrder = listOf(
        BookStatus.READING,
        BookStatus.COMPLETED,
        BookStatus.PAUSED,
        BookStatus.DROPPED,
        BookStatus.PLANNED,
    )

    Column {
        SectionLabel("Подробно по форматам")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            entries.forEach { entry ->
                val totalCount = entry.books.size
                val wordsSum = entry.books.sumOf { it.effectiveWords }
                val byStatus = statusOrder.associateWith { st ->
                    entry.books.count { it.status == st }
                }

                StyledCardContainer {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(design.smallRadius))
                                            .background(design.boxButtonColor),
                                    ) {
                                        Icon(
                                            imageVector = entry.icon,
                                            contentDescription = null,
                                            tint = entry.color,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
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
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = design.foregroundColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${fmtNum(wordsSum)} сл.",
                                style = TabularNumberStyle.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = design.mutedTextColor,
                                modifier = Modifier.padding(
                                    end = if (settings.formatCompactHideCount) 0.dp else 10.dp,
                                ),
                            )
                            if (!settings.formatCompactHideCount) {
                                if (settings.formatCompactBoxCount) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .widthIn(min = 30.dp)
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(design.smallRadius))
                                            .background(design.boxButtonColor)
                                            .padding(horizontal = 8.dp),
                                    ) {
                                        Text(
                                            text = totalCount.toString(),
                                            style = TabularNumberStyle.copy(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = entry.color,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = totalCount.toString(),
                                        style = TabularNumberStyle.copy(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        ),
                                        color = entry.color,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Segmented horizontal status bar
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
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(design.statusColor(st)),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Non-zero status legend
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                                            style = TabularNumberStyle.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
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

@Composable
private fun TopWordsSection(
    topBooks: List<BookItem>,
    onOpenBook: (String) -> Unit,
) {
    val design = LocalAppDesign.current
    if (topBooks.isEmpty()) return

    Column {
        SectionLabel("Топ-5 по словам")
        StyledCardContainer {
            Column {
                topBooks.forEachIndexed { idx, book ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBook(book.id) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = TabularNumberStyle.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = if (idx == 0) design.accent else design.mutedTextColor,
                            modifier = Modifier.width(24.dp),
                        )
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = design.foregroundColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${fmtNum(book.effectiveWords)} сл.",
                            style = TabularNumberStyle.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = design.mutedTextColor,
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
) {
    val design = LocalAppDesign.current
    val total = metrics.totalBooks.coerceAtLeast(1)

    Column {
        SectionLabel("По статусам")
        StyledCardContainer {
            Column {
                BookStatus.entries.forEachIndexed { idx, status ->
                    val count = metrics.countByStatus[status] ?: 0
                    val ratio = if (metrics.totalBooks == 0) 0f else count.toFloat() / total.toFloat()
                    val sc = design.statusColor(status)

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
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = design.foregroundColor,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = fmtNum(count),
                                style = TabularNumberStyle.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = sc,
                            )
                        }
                        Spacer(modifier = Modifier.height(7.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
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

@Composable
private fun GoalsSection(
    metrics: AnalyticsMetrics,
    settings: AppSettings,
    onOpenSettings: () -> Unit,
) {
    val design = LocalAppDesign.current
    val activeGoals = GoalKey.entries.filter { (settings.goals[it] ?: 0) > 0 }

    Column {
        SectionLabel("Цели")
        if (activeGoals.isEmpty()) {
            StyledCardContainer(
                modifier = Modifier.clickable(onClick = onOpenSettings),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                ) {
                    Text(
                        text = "Цели не заданы — нажмите, чтобы указать ориентиры",
                        style = MaterialTheme.typography.bodySmall,
                        color = design.mutedTextColor,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = design.mutedTextColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            return
        }

        StyledCardContainer {
            Column {
                activeGoals.forEachIndexed { idx, goal ->
                    val target = settings.goals[goal] ?: 0
                    val current = metrics.goalCurrent(goal)
                    val ratio = if (target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    val done = current >= target
                    val color = if (done) design.statusColor(BookStatus.COMPLETED) else design.accent
                    val pct = if (target <= 0) 0 else ((current * 100f) / target).roundToInt()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = goal.label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = design.foregroundColor,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${fmtNum(current)} / ${fmtNum(target)}",
                                style = TabularNumberStyle.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = design.mutedTextColor,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(color.copy(alpha = 0.14f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = if (done) "100%" else "$pct%",
                                    style = TabularNumberStyle.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = color,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(7.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            color = color,
                            trackColor = color.copy(alpha = 0.12f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp),
                        )
                    }
                    if (idx < activeGoals.lastIndex) {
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
