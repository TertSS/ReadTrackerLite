package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.model.formatWordCount
import com.example.data.settings.AnalyticsBlock
import com.example.data.settings.AppSettings
import com.example.data.settings.GoalKey
import com.example.data.settings.GoalsState
import com.example.data.settings.SummaryMetricKey
import com.example.ui.AnalyticsMetrics
import com.example.ui.components.AppIcons
import com.example.ui.components.LibraryMediumTopBar
import com.example.ui.components.LibraryProgressBar
import com.example.ui.components.LibrarySectionHeader
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionDivider
import com.example.ui.theme.statusColors
import com.example.ui.theme.tabular
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    metrics: AnalyticsMetrics,
    goals: GoalsState,
    settings: AppSettings = AppSettings(),
    onBack: (() -> Unit)? = null,
    onOpenTitle: (String) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    val orderedVisibleBlocks = remember(settings.analyticsBlockOrder, settings.enabledAnalyticsBlocks) {
        AnalyticsBlock.normalizeOrder(settings.analyticsBlockOrder)
            .filter { it in settings.enabledAnalyticsBlocks }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LibraryMediumTopBar(
                title = "Аналитика",
                scrollBehavior = scrollBehavior,
                leadingIcon = if (onBack != null) AppIcons.ArrowLeft else null,
                leadingContentDescription = if (onBack != null) "Назад" else null,
                onLeadingClick = onBack,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (metrics.totalTitles == 0) {
                EmptyAnalyticsMessage(
                    title = "Пока нет статистики",
                    subtitle = "Добавьте первый тайтл, чтобы видеть прогресс по словам, форматам и целям.",
                )
                return@Box
            }

            if (orderedVisibleBlocks.isEmpty()) {
                EmptyAnalyticsMessage(
                    title = "Блоки аналитики скрыты",
                    subtitle = "Включите нужные разделы в настройках приложения.",
                )
                return@Box
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("analytics_list"),
                contentPadding = PaddingValues(top = 0.dp, bottom = 32.dp),
            ) {
                orderedVisibleBlocks.forEachIndexed { idx, block ->
                    val headerTopPadding = if (idx == 0) 0.dp else 10.dp
                    when (block) {
                        AnalyticsBlock.SUMMARY -> {
                            item(key = "block_summary") {
                                LibrarySectionHeader(
                                    title = "Сводка",
                                    modifier = Modifier.padding(top = headerTopPadding),
                                )
                                SummaryBlockCard(
                                    metrics = metrics,
                                    enabledMetrics = settings.summaryMetrics,
                                )
                            }
                        }

                        AnalyticsBlock.FORMATS -> {
                            item(key = "block_formats") {
                                LibrarySectionHeader(
                                    title = "По форматам",
                                    modifier = Modifier.padding(top = headerTopPadding),
                                )
                                FormatsBreakdownSection(metrics = metrics)
                            }
                        }

                        AnalyticsBlock.STATUSES -> {
                            item(key = "block_statuses") {
                                LibrarySectionHeader(
                                    title = "По статусам",
                                    modifier = Modifier.padding(top = headerTopPadding),
                                )
                                StatusDistributionSection(metrics = metrics)
                            }
                        }

                        AnalyticsBlock.TOP_WORDS -> {
                            if (metrics.topByWords.isNotEmpty()) {
                                item(key = "block_top_words") {
                                    LibrarySectionHeader(
                                        title = "Топ по словам",
                                        modifier = Modifier.padding(top = headerTopPadding),
                                    )
                                    TopWordsSection(
                                        metrics = metrics,
                                        onOpenTitle = onOpenTitle,
                                    )
                                }
                            }
                        }

                        AnalyticsBlock.GOALS -> {
                            item(key = "block_goals") {
                                LibrarySectionHeader(
                                    title = "Цели чтения",
                                    modifier = Modifier.padding(top = headerTopPadding),
                                )
                                GoalsSection(
                                    metrics = metrics,
                                    goals = goals,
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
private fun EmptyAnalyticsMessage(
    title: String,
    subtitle: String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 520.dp)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = AppIcons.AnalyticsOutlined,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SummaryBlockCard(
    metrics: AnalyticsMetrics,
    enabledMetrics: List<SummaryMetricKey>,
) {
    val active = SummaryMetricKey.entries.filter { it in enabledMetrics }
        .ifEmpty { SummaryMetricKey.DEFAULT_ENABLED }
    val showWordsHero = SummaryMetricKey.WORDS in active
    val secondaryMetrics = active.filter { it != SummaryMetricKey.WORDS }

    fun metricPair(key: SummaryMetricKey): Pair<String, String> = when (key) {
        SummaryMetricKey.WORDS -> "Прочитано слов" to formatWordCount(metrics.totalWords)
        SummaryMetricKey.SERIES_DONE -> "Серий завершено" to "${metrics.seriesDone}"
        SummaryMetricKey.VOLUMES_READ -> "Прочитано томов" to "${metrics.volumesRead}"
        SummaryMetricKey.WEB_DONE -> "Веб завершено" to "${metrics.webDone}"
        SummaryMetricKey.TOTAL_TITLES -> "Всего тайтлов" to "${metrics.totalTitles}"
    }

    SectionCard(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("analytics_summary_block"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showWordsHero) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Прочитано слов",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatWordCount(metrics.totalWords),
                        style = MaterialTheme.typography.displaySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (showWordsHero && secondaryMetrics.isNotEmpty()) {
                SectionDivider(insetStart = 0.dp, insetEnd = 0.dp)
            }

            if (secondaryMetrics.isNotEmpty()) {
                val rows = secondaryMetrics.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        if (rowItems.size == 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowItems.forEach { key ->
                                    val (label, value) = metricPair(key)
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface,
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.headlineSmall.tabular(),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            val (label, value) = metricPair(rowItems.first())
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.headlineSmall.tabular(),
                                        color = MaterialTheme.colorScheme.primary,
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

@Composable
private fun FormatsBreakdownSection(metrics: AnalyticsMetrics) {
    val totalWords = metrics.totalWords.coerceAtLeast(1)
    val rows = listOfNotNull(
        metrics.seriesBreakdown?.let { BookFormat.SERIES to it },
        metrics.webBreakdown?.let { BookFormat.WEB to it },
        metrics.singleBreakdown?.let { BookFormat.SINGLE to it },
    )
    SectionCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { idx, (format, stats) ->
                val share = (stats.totalWords.toFloat() / totalWords.toFloat()).coerceIn(0f, 1f)
                val barColor: Color = when (format) {
                    BookFormat.SERIES -> MaterialTheme.colorScheme.primary
                    BookFormat.WEB -> MaterialTheme.colorScheme.tertiary
                    BookFormat.SINGLE -> MaterialTheme.colorScheme.secondary
                }
                ListItem(
                    headlineContent = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${format.sectionLabel} (${stats.count})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${formatWordCount(stats.totalWords)} слов · ${(share * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    },
                    supportingContent = {
                        LibraryProgressBar(
                            fraction = share,
                            fillColor = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            height = 6.dp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                if (idx < rows.lastIndex) {
                    SectionDivider()
                }
            }
        }
    }
}

@Composable
private fun StatusDistributionSection(metrics: AnalyticsMetrics) {
    val total = metrics.totalTitles.coerceAtLeast(1)
    SectionCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BookStatus.entries.forEach { status ->
                val count = metrics.countByStatus[status] ?: 0
                val fraction = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                val pct = (fraction * 100f).roundToInt()
                val visual = statusColors(status, MaterialTheme.colorScheme)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(visual.accent),
                            )
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = if (count > 0) "$count · $pct%" else "0",
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LibraryProgressBar(
                        fraction = fraction,
                        fillColor = visual.accent,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        height = 6.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopWordsSection(
    metrics: AnalyticsMetrics,
    onOpenTitle: (String) -> Unit,
) {
    SectionCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            metrics.topByWords.forEachIndexed { idx, item ->
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onOpenTitle(item.id) },
                    leadingContent = {
                        Surface(
                            shape = CircleShape,
                            color = if (idx == 0) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    color = if (idx == 0) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    },
                    headlineContent = {
                        Text(
                            text = item.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = "${item.format.label} · ${item.status.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingContent = {
                        Text(
                            text = "${formatWordCount(item.totalWords)} слов",
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                if (idx < metrics.topByWords.lastIndex) {
                    SectionDivider(insetStart = 64.dp)
                }
            }
        }
    }
}

@Composable
private fun GoalsSection(
    metrics: AnalyticsMetrics,
    goals: GoalsState,
) {
    val activeGoals = GoalKey.entries.mapNotNull { key ->
        val target = goals.valueFor(key)?.takeIf { it > 0 } ?: return@mapNotNull null
        key to target
    }

    SectionCard(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("analytics_goals_card"),
    ) {
        if (activeGoals.isEmpty()) {
            ListItem(
                headlineContent = {
                    Text(
                        text = "Цели не выбраны",
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                supportingContent = {
                    Text(
                        text = "Задайте нужные цели в разделе «Настройки»",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                activeGoals.forEachIndexed { idx, (goalKey, target) ->
                    val current = metrics.goalCurrent(goalKey)
                    val fraction = (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    val pct = (fraction * 100f).roundToInt()

                    ListItem(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("analytics_goal_${goalKey.key}"),
                        headlineContent = {
                            Text(text = goalKey.label)
                        },
                        supportingContent = {
                            Column(
                                modifier = Modifier.padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                LibraryProgressBar(
                                    fraction = fraction,
                                    fillColor = if (fraction >= 1f) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    height = 6.dp,
                                )
                                Text(
                                    text = "${formatWordCount(current)} / ${formatWordCount(target)} · $pct%",
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                    if (idx < activeGoals.lastIndex) {
                        SectionDivider()
                    }
                }
            }
        }
    }
}
