package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import com.example.ui.components.PhysicsVerticalOverscrollContainer
import com.example.ui.components.SectionLabel
import com.example.ui.components.StyledCardContainer
import com.example.ui.components.fmtNum
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.NumberTextStyle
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
                        .then(
                            if (settings.smoothPhysics) {
                                Modifier.animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = 0.84f,
                                        stiffness = 380f,
                                    ),
                                )
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(design.sectionGap),
                ) {
                // Summary Cards Grid (StatsMode) + Total Words Card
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
                                            .clip(RoundedCornerShape(design.smallRadius + 2.dp))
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
                                        style = NumberTextStyle.copy(
                                            fontSize = 21.sp,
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
                            smoothPhysics = settings.smoothPhysics,
                            onOpenBook = onOpenBook,
                        )
                        AnalyticsSectionId.STATUS_BREAKDOWN -> StatusBreakdownSection(
                            metrics = metrics,
                            smoothPhysics = settings.smoothPhysics,
                        )
                        AnalyticsSectionId.GOALS -> GoalsSection(
                            metrics = metrics,
                            settings = settings,
                        )
                    }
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
                                            .size(28.dp)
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
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = design.foregroundColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${fmtNum(wordsSum)} сл.",
                                style = NumberTextStyle.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = design.mutedTextColor,
                                modifier = Modifier.padding(
                                    end = if (settings.formatCompactHideCount) 0.dp else 8.dp,
                                ),
                            )
                            if (!settings.formatCompactHideCount) {
                                if (settings.formatCompactBoxCount) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .widthIn(min = 28.dp)
                                            .height(28.dp)
                                            .clip(RoundedCornerShape(design.smallRadius))
                                            .background(design.boxButtonColor)
                                            .padding(horizontal = 7.dp),
                                    ) {
                                        Text(
                                            text = totalCount.toString(),
                                            style = NumberTextStyle.copy(
                                                fontSize = 14.5.sp,
                                                lineHeight = 14.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = entry.color,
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
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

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

@Composable
private fun TopWordsSection(
    topBooks: List<BookItem>,
    smoothPhysics: Boolean,
    onOpenBook: (String) -> Unit,
) {
    val design = LocalAppDesign.current
    if (topBooks.isEmpty()) return

    Column {
        SectionLabel("Топ-5 по словам")
        StyledCardContainer {
            Column {
                topBooks.forEachIndexed { idx, book ->
                    val interactionSource = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .springPressScale(
                                interactionSource = interactionSource,
                                enabled = smoothPhysics,
                                pressedScale = 0.982f,
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = androidx.compose.material3.ripple(),
                                onClick = { onOpenBook(book.id) },
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = NumberTextStyle.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = if (idx == 0) design.accent else design.mutedTextColor,
                            modifier = Modifier.width(22.dp),
                        )
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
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
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = design.accent,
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
    smoothPhysics: Boolean,
) {
    val design = LocalAppDesign.current
    val total = metrics.totalBooks.coerceAtLeast(1)
    var revealed by remember { mutableStateOf(!smoothPhysics) }
    LaunchedEffect(smoothPhysics) { revealed = true }

    Column {
        SectionLabel("По статусам")
        StyledCardContainer {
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

@Composable
private fun GoalsSection(
    metrics: AnalyticsMetrics,
    settings: AppSettings,
) {
    val design = LocalAppDesign.current
    val activeGoals = GoalKey.entries.filter { (settings.goals[it] ?: 0) > 0 }
    var revealed by remember { mutableStateOf(!settings.smoothPhysics) }
    LaunchedEffect(settings.smoothPhysics) { revealed = true }

    Column {
        SectionLabel("Цели")
        if (activeGoals.isEmpty()) {
            StyledCardContainer {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = "Цели не заданы — укажите ориентиры в настройках",
                        style = MaterialTheme.typography.bodySmall,
                        color = design.mutedTextColor,
                        modifier = Modifier.weight(1f),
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
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = design.foregroundColor,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${fmtNum(current)} / ${fmtNum(target)}",
                                style = NumberTextStyle.copy(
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
                                    style = NumberTextStyle.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = color,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(7.dp))
                        LinearProgressIndicator(
                            progress = { animatedRatio },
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
