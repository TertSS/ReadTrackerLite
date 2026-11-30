package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.ui.components.AppHeaderBar
import com.example.ui.components.BoxedIconButton
import com.example.ui.components.EditorialHairlineDivider
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialProportionalBar
import com.example.ui.components.EditorialScreenTopBar
import com.example.ui.components.EditorialSectionLabel
import com.example.ui.components.EditorialSegmentedBar
import com.example.ui.components.PhysicsVerticalOverscrollContainer
import com.example.ui.components.StyledCardContainer
import com.example.ui.components.fmtNum
import com.example.ui.components.fmtVolumeNum
import com.example.ui.theme.EditorialMonoTextStyle
import com.example.ui.theme.LiterataFontFamily
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalSmoothPhysics
import com.example.ui.theme.NumberTextStyle

private data class BreakdownTileEntry(
    val title: String,
    val words: Int,
)

@Composable
fun TitleDetailScreen(
    book: BookItem?,
    centeredTitle: Boolean,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val design = LocalAppDesign.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = design.backgroundColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (design.isNoAi) {
                EditorialScreenTopBar(
                    title = null,
                    centered = centeredTitle,
                    leading = {
                        EditorialIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onBack,
                            testTag = "detail_back_button",
                        )
                    },
                    actions = {
                        if (book != null) {
                            EditorialIconButton(
                                icon = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_title),
                                onClick = { onEdit(book.id) },
                                testTag = "detail_edit_button",
                            )
                            EditorialIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete),
                                tint = design.statusColor(BookStatus.DROPPED),
                                onClick = { showDeleteConfirm = true },
                                testTag = "detail_delete_button",
                            )
                        }
                    },
                )
            } else {
                AppHeaderBar(
                    title = "Тайтл",
                    centered = centeredTitle,
                    leading = {
                        BoxedIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onBack,
                            testTag = "detail_back_button",
                        )
                    },
                    actions = {
                        if (book != null) {
                            BoxedIconButton(
                                icon = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_title),
                                onClick = { onEdit(book.id) },
                                testTag = "detail_edit_button",
                            )
                            BoxedIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Удалить",
                                tint = design.statusColor(BookStatus.DROPPED),
                                onClick = { showDeleteConfirm = true },
                                testTag = "detail_delete_button",
                            )
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        val smoothPhysics = LocalSmoothPhysics.current
        PhysicsVerticalOverscrollContainer(
            enabled = smoothPhysics,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (book == null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Text(
                            text = "Тайтл не найден",
                            style = MaterialTheme.typography.bodyLarge,
                            color = design.mutedTextColor,
                        )
                    }
                } else {
                    val statusColor = design.statusColor(book.status)
                    val tagColor = design.tagColor(book.format)
                    val breakdownColor = design.tagColor(BookFormat.SERIES)

                    val breakdownData = remember(book) {
                        if (book.format == BookFormat.WEB && book.useDetailedChapters && book.chapterEntries.isNotEmpty()) {
                            Triple(
                                "ПО ГЛАВАМ",
                                "запись",
                                book.chapterEntries.map { ch ->
                                    BreakdownTileEntry(
                                        title = ch.tileTitle(),
                                        words = ch.wordCount,
                                    )
                                },
                            )
                        } else if (book.format != BookFormat.WEB && book.useDetailedVolumes && book.volumeEntries.isNotEmpty()) {
                            Triple(
                                "ПО ТОМАМ",
                                "том",
                                book.volumeEntries.map { v ->
                                    BreakdownTileEntry(
                                        title = "Том ${fmtVolumeNum(v.volumeNumber)}",
                                        words = v.wordCount,
                                    )
                                },
                            )
                        } else {
                            Triple("", "", emptyList())
                        }
                    }
                    val breakdownTitle = breakdownData.first
                    val breakdownPerWord = breakdownData.second
                    val breakdownTiles = breakdownData.third

                    if (design.isNoAi) {
                        EditorialTitleDetailContent(
                            book = book,
                            statusColor = statusColor,
                            breakdownTitle = breakdownTitle,
                            breakdownPerWord = breakdownPerWord,
                            breakdownTiles = breakdownTiles,
                        )
                    } else {
                        Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        // Simple header: colored status dot + bold title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(statusColor),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 20.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = design.foregroundColor,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        // Simple info card
                        StyledCardContainer(
                            modifier = if (smoothPhysics) {
                                Modifier.animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = 0.85f,
                                        stiffness = 420f,
                                    ),
                                )
                            } else {
                                Modifier
                            },
                        ) {
                            Column {
                            SimpleInfoRow(
                                label = "Статус",
                                value = book.status.label,
                                valueColor = statusColor,
                            )
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = design.dividerColor,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            SimpleInfoRow(
                                label = "Формат",
                                value = buildString {
                                    append(book.format.fullLabel)
                                    if (book.isOngoing) append(" · онгоинг")
                                },
                                valueColor = tagColor,
                            )
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = design.dividerColor,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            SimpleInfoRow(
                                label = "Слова",
                                value = fmtNum(book.effectiveWords),
                                valueColor = design.foregroundColor,
                                isNumber = true,
                            )

                            if (book.format == BookFormat.WEB) {
                                HorizontalDivider(
                                    thickness = 0.7.dp,
                                    color = design.dividerColor,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                val chVal = buildString {
                                    append(book.effectiveWebChapters)
                                    if (book.isOngoing) {
                                        append(" / ?")
                                    } else if (book.totalWebChapters != null && book.totalWebChapters > 0) {
                                        append(" / ${book.totalWebChapters}")
                                    }
                                }
                                SimpleInfoRow(
                                    label = "Главы",
                                    value = chVal,
                                    valueColor = design.foregroundColor,
                                    isNumber = true,
                                )
                            } else if (book.countVolumes) {
                                HorizontalDivider(
                                    thickness = 0.7.dp,
                                    color = design.dividerColor,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                val volVal = buildString {
                                    append(book.effectiveVolumes)
                                    if (book.isOngoing) {
                                        append(" / ?")
                                    } else if (book.totalVolumes != null && book.totalVolumes > 0) {
                                        append(" / ${book.totalVolumes}")
                                    }
                                }
                                SimpleInfoRow(
                                    label = "Тома",
                                    value = volVal,
                                    valueColor = design.foregroundColor,
                                    isNumber = true,
                                )
                            }
                        }
                    }

                    // Breakdown Tiles (Плитки)
                    if (breakdownTiles.isNotEmpty()) {
                        TilesBreakdownCard(
                            title = breakdownTitle,
                            perWord = breakdownPerWord,
                            entries = breakdownTiles,
                            color = breakdownColor,
                            smoothPhysics = smoothPhysics,
                        )
                    }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && book != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = design.cardColor,
            shape = RoundedCornerShape(design.cardRadius + 2.dp),
            title = {
                Text(
                    text = "Удалить тайтл?",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = design.foregroundColor,
                )
            },
            text = {
                Text(
                    text = "«${book.title}» будет удалён без возможности восстановления.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = design.mutedTextColor,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(book.id)
                    },
                ) {
                    Text(
                        text = "Удалить",
                        color = design.statusColor(BookStatus.DROPPED),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Отмена", color = design.mutedTextColor)
                }
            },
        )
    }
}

@Composable
private fun SimpleInfoRow(
    label: String,
    value: String,
    valueColor: Color,
    isNumber: Boolean = false,
) {
    val design = LocalAppDesign.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = design.mutedTextColor,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = if (isNumber) {
                NumberTextStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
            },
            color = valueColor,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TilesBreakdownCard(
    title: String,
    perWord: String,
    entries: List<BreakdownTileEntry>,
    color: Color,
    smoothPhysics: Boolean,
) {
    val design = LocalAppDesign.current
    val total = remember(entries) { entries.sumOf { it.words } }
    val maxW = remember(entries) { entries.maxOfOrNull { it.words } ?: 0 }
    val avg = remember(entries, total) { if (entries.isEmpty()) 0 else (total / entries.size) }
    val tileShape = remember(design.smallRadius) { RoundedCornerShape(design.smallRadius + 2.dp) }

    var revealed by remember { mutableStateOf(!smoothPhysics) }
    LaunchedEffect(smoothPhysics) { revealed = true }
    val tilesScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.95f,
        animationSpec = if (smoothPhysics) spring(dampingRatio = 0.84f, stiffness = 360f) else snap(),
        label = "breakdown_tiles_scale",
    )
    val tilesAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = if (smoothPhysics) spring(stiffness = 400f) else snap(),
        label = "breakdown_tiles_alpha",
    )

    StyledCardContainer(
        modifier = if (smoothPhysics) {
            Modifier.animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = 420f,
                ),
            )
        } else {
            Modifier
        },
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.5.sp,
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = design.mutedTextColor,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = entries.size.toString(),
                    style = NumberTextStyle.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = color,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Всего ${fmtNum(total)} слов · в среднем ${fmtNum(avg)} на $perWord",
                style = NumberTextStyle.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = design.mutedTextColor,
            )
            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = tilesScale
                        scaleY = tilesScale
                        alpha = tilesAlpha
                    },
            ) {
                entries.forEach { entry ->
                    val ratio = if (maxW > 0) entry.words.toFloat() / maxW.toFloat() else 0f
                    val tileBg = if (entry.words > 0) {
                        color.copy(alpha = 0.06f + 0.34f * ratio)
                    } else {
                        design.dividerColor.copy(alpha = 0.12f)
                    }
                    Column(
                        modifier = Modifier
                            .widthIn(min = 84.dp)
                            .clip(tileShape)
                            .background(tileBg)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = entry.title,
                            style = NumberTextStyle.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = design.mutedTextColor,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = if (entry.words > 0) fmtNum(entry.words) else "—",
                            style = NumberTextStyle.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (entry.words > 0) design.foregroundColor else design.mutedTextColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialTitleDetailContent(
    book: BookItem,
    statusColor: Color,
    breakdownTitle: String,
    breakdownPerWord: String,
    breakdownTiles: List<BreakdownTileEntry>,
) {
    val design = LocalAppDesign.current
    val unitCount = when {
        book.format == BookFormat.WEB -> book.effectiveWebChapters
        book.countVolumes -> book.effectiveVolumes
        else -> 0
    }
    val avgWords = when {
        breakdownTiles.isNotEmpty() -> book.effectiveWords / breakdownTiles.size
        unitCount > 0 -> book.effectiveWords / unitCount
        else -> 0
    }
    val avgLabel = when {
        book.format == BookFormat.WEB && book.useDetailedChapters && breakdownTiles.isNotEmpty() -> "В среднем на запись"
        book.format == BookFormat.WEB -> "В среднем на главу"
        else -> "В среднем на том"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 0.dp, bottom = 20.dp)
            .navigationBarsPadding(),
    ) {
        Text(
            text = book.title,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontFamily = design.font,
                fontWeight = FontWeight.SemiBold,
                fontSize = 33.sp,
                lineHeight = 37.sp,
                letterSpacing = (-0.3).sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.FirstLineTop,
                ),
            ),
            color = design.foregroundColor,
            modifier = Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val topTrim = 4.dp.roundToPx()
                layout(placeable.width, (placeable.height - topTrim).coerceAtLeast(0)) {
                    placeable.placeRelative(0, -topTrim)
                }
            },
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = book.status.label.uppercase(),
                style = EditorialMonoTextStyle.copy(
                    fontFamily = design.font,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.7.sp,
                ),
                color = statusColor,
            )
            Text(
                text = buildString {
                    append(" · ")
                    append(book.format.fullLabel.uppercase())
                    if (book.isOngoing) append(" · ОНГОИНГ")
                },
                style = EditorialMonoTextStyle.copy(
                    fontFamily = design.font,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.7.sp,
                ),
                color = design.mutedTextColor,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Editorial spec rows
        EditorialHairlineDivider()
        EditorialDetailRow(
            label = "Слов прочитано",
            value = fmtNum(book.effectiveWords),
        )

        if (book.format == BookFormat.WEB) {
            EditorialHairlineDivider()
            val chVal = when {
                book.isOngoing -> "${book.effectiveWebChapters} из ?"
                book.totalWebChapters != null && book.totalWebChapters > 0 ->
                    "${book.effectiveWebChapters} из ${book.totalWebChapters}"
                else -> book.effectiveWebChapters.toString()
            }
            EditorialDetailRow(label = "Глав", value = chVal)
            val totalCh = book.totalWebChapters
            if (book.isOngoing || (totalCh != null && totalCh > 0)) {
                val (filled, total) = if (book.isOngoing) {
                    (if (book.effectiveWebChapters > 0) 5 else 0) to 10
                } else {
                    book.effectiveWebChapters.coerceIn(0, totalCh!!) to totalCh
                }
                EditorialSegmentedBar(
                    filled = filled,
                    total = total,
                    fillColor = statusColor,
                    trackColor = design.trackColor,
                    height = 6.dp,
                    gap = 3.dp,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
        } else if (book.countVolumes) {
            EditorialHairlineDivider()
            val volVal = when {
                book.isOngoing -> "${book.effectiveVolumes} из ?"
                book.totalVolumes != null && book.totalVolumes > 0 ->
                    "${book.effectiveVolumes} из ${book.totalVolumes}"
                else -> book.effectiveVolumes.toString()
            }
            EditorialDetailRow(label = "Томов", value = volVal)
            val totalVol = book.totalVolumes
            if (book.isOngoing || (totalVol != null && totalVol > 0)) {
                val (filled, total) = if (book.isOngoing) {
                    (if (book.effectiveVolumes > 0) 5 else 0) to 10
                } else {
                    book.effectiveVolumes.coerceIn(0, totalVol!!) to totalVol
                }
                EditorialSegmentedBar(
                    filled = filled,
                    total = total,
                    fillColor = statusColor,
                    trackColor = design.trackColor,
                    height = 6.dp,
                    gap = 3.dp,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
        }

        if (unitCount > 0 || breakdownTiles.isNotEmpty()) {
            EditorialHairlineDivider()
            EditorialDetailRow(
                label = avgLabel,
                value = fmtNum(avgWords),
            )
        }
        EditorialHairlineDivider()

        // Breakdown section (По томам / По главам)
        if (breakdownTiles.isNotEmpty()) {
            val maxW = remember(breakdownTiles) { breakdownTiles.maxOfOrNull { it.words } ?: 0 }
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                EditorialSectionLabel(
                    text = breakdownTitle,
                    bottomPadding = 0.dp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${breakdownTiles.size} · $breakdownPerWord",
                    style = EditorialMonoTextStyle.copy(
                        fontFamily = design.font,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = design.mutedTextColor,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            breakdownTiles.forEach { entry ->
                EditorialHairlineDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                ) {
                    EditorialDetailRow(
                        label = entry.title,
                        value = if (entry.words > 0) fmtNum(entry.words) else "—",
                        labelColor = design.foregroundColor,
                    )
                    val ratio = if (maxW > 0) entry.words.toFloat() / maxW.toFloat() else 0f
                    EditorialProportionalBar(
                        ratio = ratio,
                        fillColor = design.mutedTextColor,
                        trackColor = design.trackColor,
                        height = 4.dp,
                    )
                }
            }
            EditorialHairlineDivider()
        }

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun EditorialDetailRow(
    label: String,
    value: String,
    labelColor: Color? = null,
) {
    val design = LocalAppDesign.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = design.font,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
            ),
            color = labelColor ?: design.mutedTextColor,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = EditorialMonoTextStyle.copy(
                fontFamily = design.font,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = design.foregroundColor,
        )
    }
}
