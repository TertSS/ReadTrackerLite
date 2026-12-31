package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.model.formatMetricNumber
import com.example.data.model.formatWordCount
import com.example.data.model.pluralRu
import com.example.data.settings.AnalyticsBlock
import com.example.data.settings.AppSettings
import com.example.data.settings.GoalKey
import com.example.data.settings.GoalsState
import com.example.data.settings.SummaryMetricKey
import com.example.ui.AnalyticsMetrics
import com.example.ui.components.AppIcons
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.LibraryProgressBar
import com.example.ui.components.TelegramCircleBadge
import com.example.ui.components.TelegramGroupCard
import com.example.ui.theme.TelegramPalette
import com.example.ui.theme.rememberFormatBarColor
import com.example.ui.theme.rememberStatusColors
import com.example.ui.theme.tabular
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    metrics: AnalyticsMetrics,
    goals: GoalsState,
    settings: AppSettings = AppSettings(),
    onOpenTitle: (String) -> Unit,
    hasFloatingBottomBar: Boolean = false,
) {
    val orderedVisibleBlocks = remember(settings.analyticsBlockOrder, settings.enabledAnalyticsBlocks) {
        AnalyticsBlock.normalizeOrder(settings.analyticsBlockOrder)
            .filter { it in settings.enabledAnalyticsBlocks }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = "Аналитика",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val subtitle = if (metrics.totalTitles == 0) {
                    "Нет данных"
                } else {
                    val unit = pluralRu(metrics.totalTitles, "тайтл", "тайтла", "тайтлов")
                    "${metrics.totalTitles} $unit в статистике"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (metrics.totalTitles == 0) {
                EmptyAnalyticsMessage(
                    title = "Пока нет статистики",
                    subtitle = "Добавьте первую книгу, чтобы видеть распределение по словам, форматам и целям.",
                )
                return@BoxWithConstraints
            }

            if (orderedVisibleBlocks.isEmpty()) {
                EmptyAnalyticsMessage(
                    title = "Блоки аналитики скрыты",
                    subtitle = "Включите нужные разделы в настройках приложения.",
                )
                return@BoxWithConstraints
            }

            val useTwoColumnGrid = maxWidth >= 700.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (useTwoColumnGrid) 1040.dp else 760.dp)
                    .testTag("analytics_list"),
                contentPadding = PaddingValues(
                    start = if (useTwoColumnGrid) 24.dp else 16.dp,
                    end = if (useTwoColumnGrid) 24.dp else 16.dp,
                    top = 4.dp,
                    bottom = if (hasFloatingBottomBar) 124.dp else 36.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(
                    if (settings.showAnalyticsBlockTitles) 6.dp else 14.dp,
                ),
            ) {
                if (!useTwoColumnGrid) {
                    orderedVisibleBlocks.forEach { block ->
                        if (block == AnalyticsBlock.TOP_WORDS && metrics.topByWords.isEmpty()) {
                            return@forEach
                        }
                        item(key = "block_${block.key}") {
                            AnalyticsBlockSection(
                                block = block,
                                metrics = metrics,
                                goals = goals,
                                enabledSummaryMetrics = settings.summaryMetrics,
                                showTitle = settings.showAnalyticsBlockTitles,
                                onOpenTitle = onOpenTitle,
                            )
                        }
                    }
                } else {
                    val renderable = orderedVisibleBlocks.filterNot {
                        it == AnalyticsBlock.TOP_WORDS && metrics.topByWords.isEmpty()
                    }
                    // Render SUMMARY full-width and pair consecutive detail cards into 2 balanced columns
                    val pendingRow = mutableListOf<AnalyticsBlock>()
                    fun flushRow() {
                        if (pendingRow.isEmpty()) return
                        val rowBlocks = pendingRow.toList()
                        pendingRow.clear()
                        rowBlocks.chunked(2).forEach { pair ->
                            item(key = "row_${pair.joinToString("_") { it.key }}") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    pair.forEach { block ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            AnalyticsBlockSection(
                                                block = block,
                                                metrics = metrics,
                                                goals = goals,
                                                enabledSummaryMetrics = settings.summaryMetrics,
                                                showTitle = settings.showAnalyticsBlockTitles,
                                                onOpenTitle = onOpenTitle,
                                            )
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                    renderable.forEach { block ->
                        if (block == AnalyticsBlock.SUMMARY) {
                            flushRow()
                            item(key = "block_summary") {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(modifier = Modifier.widthIn(max = 640.dp)) {
                                        AnalyticsBlockSection(
                                            block = block,
                                            metrics = metrics,
                                            goals = goals,
                                            enabledSummaryMetrics = settings.summaryMetrics,
                                            showTitle = settings.showAnalyticsBlockTitles,
                                            onOpenTitle = onOpenTitle,
                                        )
                                    }
                                }
                            }
                        } else {
                            pendingRow += block
                        }
                    }
                    flushRow()
                }
            }
        }
    }
}

@Composable
private fun AnalyticsBlockSection(
    block: AnalyticsBlock,
    metrics: AnalyticsMetrics,
    goals: GoalsState,
    enabledSummaryMetrics: List<SummaryMetricKey>,
    showTitle: Boolean,
    onOpenTitle: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        when (block) {
            AnalyticsBlock.SUMMARY -> {
                TelegramSummaryCard(
                    metrics = metrics,
                    enabledMetrics = enabledSummaryMetrics,
                )
            }
            AnalyticsBlock.FORMATS -> {
                if (showTitle) {
                    EditorialSectionHeader(
                        title = "По форматам",
                        modifier = Modifier.padding(horizontal = 0.dp),
                    )
                }
                FormatsStackedCard(metrics = metrics)
            }
            AnalyticsBlock.STATUSES -> {
                if (showTitle) {
                    EditorialSectionHeader(
                        title = "По статусам",
                        modifier = Modifier.padding(horizontal = 0.dp),
                    )
                }
                StatusDistributionCard(metrics = metrics)
            }
            AnalyticsBlock.TOP_WORDS -> {
                if (showTitle) {
                    EditorialSectionHeader(
                        title = "Топ по словам",
                        modifier = Modifier.padding(horizontal = 0.dp),
                    )
                }
                TopWordsCard(
                    metrics = metrics,
                    onOpenTitle = onOpenTitle,
                )
            }
            AnalyticsBlock.GOALS -> {
                if (showTitle) {
                    EditorialSectionHeader(
                        title = "Цели чтения",
                        modifier = Modifier.padding(horizontal = 0.dp),
                    )
                }
                GoalsCard(
                    metrics = metrics,
                    goals = goals,
                )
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
        TelegramCircleBadge(
            icon = AppIcons.AnalyticsFilled,
            color = MaterialTheme.colorScheme.primary,
            size = 64.dp,
            iconSize = 32.dp,
        )
        Spacer(Modifier.height(16.dp))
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

private data class SummaryStatItem(
    val label: String,
    val value: String,
)

@Composable
private fun TelegramSummaryCard(
    metrics: AnalyticsMetrics,
    enabledMetrics: List<SummaryMetricKey>,
) {
    val scheme = MaterialTheme.colorScheme
    val active = SummaryMetricKey.entries.filter { it in enabledMetrics }
        .ifEmpty { SummaryMetricKey.DEFAULT_ENABLED }
    val showWordsHero = SummaryMetricKey.WORDS in active
    val secondaryMetrics = active.filter { it != SummaryMetricKey.WORDS }.map { key ->
        when (key) {
            SummaryMetricKey.WORDS -> SummaryStatItem(
                label = "Прочитано слов",
                value = formatWordCount(metrics.totalWords),
            )
            SummaryMetricKey.SERIES_DONE -> SummaryStatItem(
                label = "Серий завершено",
                value = "${metrics.seriesDone}",
            )
            SummaryMetricKey.VOLUMES_READ -> SummaryStatItem(
                label = "Прочитано томов",
                value = formatMetricNumber(metrics.volumesRead),
            )
            SummaryMetricKey.WEB_DONE -> SummaryStatItem(
                label = "Веб завершено",
                value = "${metrics.webDone}",
            )
            SummaryMetricKey.TOTAL_TITLES -> SummaryStatItem(
                label = "Всего тайтлов",
                value = "${metrics.totalTitles}",
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_summary_block"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showWordsHero) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = if (secondaryMetrics.isNotEmpty()) 14.dp else 10.dp,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = formatWordCount(metrics.totalWords),
                    style = MaterialTheme.typography.displayLarge.tabular().copy(
                        fontSize = 40.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp,
                    ),
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Прочитано слов",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (secondaryMetrics.isNotEmpty()) {
            TelegramGroupCard(
                modifier = if (showWordsHero) Modifier else Modifier.padding(top = 4.dp),
            ) {
                secondaryMetrics.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = item.value,
                            style = MaterialTheme.typography.titleMedium.tabular().copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = scheme.onSurface,
                            maxLines = 1,
                        )
                    }
                    if (idx < secondaryMetrics.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            thickness = 0.5.dp,
                            color = scheme.outlineVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatsStackedCard(metrics: AnalyticsMetrics) {
    val totalWords = metrics.totalWords.coerceAtLeast(1)
    val rows = listOfNotNull(
        metrics.seriesBreakdown?.let { BookFormat.SERIES to it },
        metrics.webBreakdown?.let { BookFormat.WEB to it },
        metrics.singleBreakdown?.let { BookFormat.SINGLE to it },
    )
    val scheme = MaterialTheme.colorScheme
    val segments = rows.map { (format, stats) ->
        (stats.totalWords.toFloat() / totalWords.toFloat()).coerceAtLeast(0f) to rememberFormatBarColor(format)
    }

    TelegramGroupCard {
        StackedProportionBar(
            segments = segments,
            trackColor = scheme.surfaceContainerHigh,
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 10.dp),
        )
        rows.forEachIndexed { idx, (format, stats) ->
            val share = (stats.totalWords.toFloat() / totalWords.toFloat()).coerceIn(0f, 1f)
            val color = rememberFormatBarColor(format)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Text(
                    text = "${format.sectionLabel} (${stats.count})",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${formatWordCount(stats.totalWords)} слов",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = "${(share * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium.tabular().copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = scheme.onSurface,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.widthIn(min = 38.dp),
                )
            }
            if (idx < rows.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 38.dp, end = 18.dp),
                    thickness = 0.5.dp,
                    color = scheme.outlineVariant,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun StatusDistributionCard(metrics: AnalyticsMetrics) {
    val total = metrics.totalTitles.coerceAtLeast(1)
    val scheme = MaterialTheme.colorScheme
    val nonEmptySegments = BookStatus.entries.mapNotNull { status ->
        val count = metrics.countByStatus[status] ?: 0
        if (count > 0) {
            (count.toFloat() / total.toFloat()) to rememberStatusColors(status).accent
        } else null
    }

    TelegramGroupCard {
        StackedProportionBar(
            segments = nonEmptySegments,
            trackColor = scheme.surfaceContainerHigh,
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 10.dp),
        )
        BookStatus.entries.forEachIndexed { idx, status ->
            val count = metrics.countByStatus[status] ?: 0
            val fraction = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            val pct = (fraction * 100f).roundToInt()
            val visual = rememberStatusColors(status)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(visual.accent),
                )
                Text(
                    text = status.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (count > 0) scheme.onSurface else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.bodyMedium.tabular().copy(
                        fontWeight = if (count > 0) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (count > 0) scheme.onSurface else scheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.widthIn(min = 38.dp),
                )
            }
            if (idx < BookStatus.entries.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 38.dp, end = 18.dp),
                    thickness = 0.5.dp,
                    color = scheme.outlineVariant,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun StackedProportionBar(
    segments: List<Pair<Float, Color>>,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        val gap = 3.dp.toPx()
        val positive = segments.filter { it.first > 0f }
        if (positive.isEmpty()) {
            drawRoundRect(color = trackColor, topLeft = Offset.Zero, size = size, cornerRadius = radius)
            return@Canvas
        }
        val totalFraction = positive.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(0.001f)
        val availableWidth = (size.width - gap * (positive.size - 1)).coerceAtLeast(1f)
        var x = 0f
        positive.forEachIndexed { idx, (frac, color) ->
            val w = if (idx == positive.lastIndex) {
                (size.width - x).coerceAtLeast(0f)
            } else {
                (availableWidth * (frac / totalFraction)).coerceAtLeast(6.dp.toPx())
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, 0f),
                size = Size(w, size.height),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            x += w + gap
        }
    }
}

@Composable
private fun TopWordsCard(
    metrics: AnalyticsMetrics,
    onOpenTitle: (String) -> Unit,
) {
    val maxWords = metrics.topByWords.firstOrNull()?.totalWords?.coerceAtLeast(1) ?: 1
    TelegramGroupCard {
        metrics.topByWords.forEachIndexed { idx, item ->
            val fraction = (item.totalWords.toFloat() / maxWords.toFloat()).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onOpenTitle(item.id) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelMedium.tabular().copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (idx == 0) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${item.format.label} · ${item.status.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = formatWordCount(item.totalWords),
                        style = MaterialTheme.typography.labelLarge.tabular().copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                LibraryProgressBar(
                    fraction = fraction,
                    fillColor = if (idx == 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    height = 4.dp,
                    modifier = Modifier.padding(start = 42.dp),
                )
            }
            if (idx < metrics.topByWords.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 58.dp, end = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}

@Composable
private fun GoalsCard(
    metrics: AnalyticsMetrics,
    goals: GoalsState,
) {
    val activeGoals = GoalKey.entries.mapNotNull { key ->
        val target = goals.valueFor(key)?.takeIf { it > 0 } ?: return@mapNotNull null
        key to target
    }

    TelegramGroupCard(modifier = Modifier.testTag("analytics_goals_card")) {
        if (activeGoals.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TelegramCircleBadge(
                    icon = AppIcons.TargetFilled,
                    color = TelegramPalette.BadgeGreen,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Цели не выбраны",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Задайте нужные цели в разделе «Настройки»",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            activeGoals.forEachIndexed { idx, (goalKey, target) ->
                val current = metrics.goalCurrent(goalKey)
                val fraction = (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                val pct = (fraction * 100f).roundToInt()
                val doneColor = rememberStatusColors(BookStatus.DONE).accent
                val barColor = if (fraction >= 1f) doneColor else MaterialTheme.colorScheme.primary

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("analytics_goal_${goalKey.key}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TelegramCircleBadge(
                        icon = AppIcons.TargetFilled,
                        color = if (fraction >= 1f) TelegramPalette.BadgeGreen else TelegramPalette.BadgeBlue,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = goalKey.label,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${formatMetricNumber(current)} / ${formatWordCount(target)} · $pct%",
                                style = MaterialTheme.typography.labelMedium.tabular().copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                ),
                                color = barColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        LibraryProgressBar(
                            fraction = fraction,
                            fillColor = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            height = 5.dp,
                        )
                    }
                }
                if (idx < activeGoals.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 64.dp, end = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }
}
