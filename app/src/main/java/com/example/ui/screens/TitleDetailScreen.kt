package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.ui.components.AppHeaderBar
import com.example.ui.components.BoxedIconButton
import com.example.ui.components.EditorialDialog
import com.example.ui.components.EditorialHairlineDivider
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialProportionalBar
import com.example.ui.components.EditorialScreenTopBar
import com.example.ui.components.EditorialSectionLabel
import com.example.ui.components.PhysicsVerticalOverscrollContainer
import com.example.ui.components.StyledCardContainer
import com.example.ui.components.fmtNum
import com.example.ui.components.fmtVolumeNum
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalSmoothPhysics
import com.example.ui.theme.NumberTextStyle
import com.example.ui.theme.editorialNumberStyle
import com.example.ui.theme.noAiWeight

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
                            style = if (design.isNoAi) {
                                TextStyle(
                                    fontFamily = design.font,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 15.sp,
                                    letterSpacing = 0.sp,
                                )
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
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
                                "диапазон",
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
                            breakdownTiles = breakdownTiles,
                        )
                    } else {
                        Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp)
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
        if (design.isNoAi) {
            EditorialDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = "Удалить тайтл?",
                text = {
                    Text(
                        text = "«${book.title}» будет удалён без возможности восстановления.",
                        style = TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            letterSpacing = 0.sp,
                        ),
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
                            fontSize = 15.sp,
                            fontWeight = noAiWeight(FontWeight.Bold),
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text(
                            text = "Отмена",
                            color = design.mutedTextColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                        )
                    }
                },
            )
        } else {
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
                            fontWeight = noAiWeight(FontWeight.Bold),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorialTitleDetailContent(
    book: BookItem,
    statusColor: Color,
    breakdownTiles: List<BreakdownTileEntry>,
) {
    val design = LocalAppDesign.current
    val formatLabel = when (book.format) {
        BookFormat.SERIES -> "серия"
        BookFormat.WEB -> "веб"
        BookFormat.SINGLE -> "одиночный том"
    }
    val progressText = when (book.format) {
        BookFormat.SINGLE -> "1 т."
        BookFormat.WEB -> {
            val tot = if (book.isOngoing || (book.totalWebChapters ?: 0) <= 0) "?" else book.totalWebChapters.toString()
            "${book.effectiveWebChapters}/$tot гл."
        }
        BookFormat.SERIES -> {
            val tot = if (book.isOngoing || (book.totalVolumes ?: 0) <= 0) "?" else book.totalVolumes.toString()
            "${book.effectiveVolumes}/$tot т."
        }
    }
    val wordsText = if (book.effectiveWords > 0) fmtNum(book.effectiveWords) else "нет"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp)
            .navigationBarsPadding(),
    ) {
        Text(
            text = book.title,
            style = TextStyle(
                fontFamily = design.font,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.sp,
            ),
            color = design.foregroundColor,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(14.dp))
        EditorialHairlineDivider()
        EditorialDetailRow(
            label = "Формат",
            value = formatLabel,
            valueColor = design.mutedTextColor,
        )
        EditorialHairlineDivider()
        EditorialDetailRow(
            label = "Статус",
            value = book.status.label,
            valueColor = statusColor,
        )
        EditorialHairlineDivider()
        EditorialDetailRow(
            label = "Прочитано",
            value = progressText,
            valueColor = design.mutedTextColor,
        )
        EditorialHairlineDivider()
        EditorialDetailRow(
            label = "Слов",
            value = wordsText,
            valueColor = design.mutedTextColor,
        )
        EditorialHairlineDivider()

        if (breakdownTiles.isNotEmpty()) {
            val sectionTitle = if (book.format == BookFormat.WEB) "Главы" else "Тома"
            val perWord = if (book.format == BookFormat.WEB) "диапазон" else "том"
            val totalWords = remember(breakdownTiles) { breakdownTiles.sumOf { it.words } }
            val avgWords = remember(breakdownTiles, totalWords) {
                if (breakdownTiles.isEmpty()) 0 else totalWords / breakdownTiles.size
            }

            Spacer(modifier = Modifier.height(24.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                EditorialSectionLabel(
                    text = sectionTitle,
                    bottomPadding = 0.dp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = breakdownTiles.size.toString(),
                    style = editorialNumberStyle().copy(
                        fontFamily = design.font,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                    ),
                    color = design.mutedTextColor,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Всего ${fmtNum(totalWords)} слов, в среднем ${fmtNum(avgWords)} на $perWord",
                style = editorialNumberStyle().copy(
                    fontFamily = design.font,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                ),
                color = design.mutedTextColor,
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (book.format == BookFormat.WEB && book.chapterEntries.isNotEmpty()) {
                EditorialHairlineDivider()
                book.chapterEntries.forEach { ch ->
                    val rangeLabel = if (ch.isRange) {
                        "${ch.startChapter}–${ch.endChapter} гл."
                    } else {
                        "${ch.startChapter} гл."
                    }
                    EditorialDetailRow(
                        label = rangeLabel,
                        value = if (ch.wordCount > 0) "${fmtNum(ch.wordCount)} сл." else "нет",
                        labelColor = design.foregroundColor,
                        valueColor = design.mutedTextColor,
                    )
                    EditorialHairlineDivider()
                }
            } else {
                val maxW = remember(breakdownTiles) { breakdownTiles.maxOfOrNull { it.words } ?: 0 }
                val tileShape = remember(design.cardRadius) { RoundedCornerShape(design.cardRadius) }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    breakdownTiles.forEach { entry ->
                        val ratio = if (maxW > 0) entry.words.toFloat() / maxW.toFloat() else 0f
                        Column(
                            modifier = Modifier
                                .width(IntrinsicSize.Max)
                                .widthIn(min = 84.dp)
                                .clip(tileShape)
                                .border(1.dp, design.dividerColor, tileShape)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = entry.title,
                                style = editorialNumberStyle().copy(
                                    fontFamily = design.font,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                ),
                                color = design.mutedTextColor,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (entry.words > 0) fmtNum(entry.words) else "нет",
                                style = editorialNumberStyle().copy(
                                    fontFamily = design.font,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                ),
                                color = if (entry.words > 0) design.foregroundColor else design.mutedTextColor,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            EditorialProportionalBar(
                                ratio = ratio,
                                fillColor = design.mutedTextColor,
                                trackColor = design.trackColor,
                                height = 3.dp,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun EditorialDetailRow(
    label: String,
    value: String,
    labelColor: Color? = null,
    valueColor: Color? = null,
) {
    val design = LocalAppDesign.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = design.font,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                letterSpacing = 0.sp,
            ),
            color = labelColor ?: design.foregroundColor,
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
            color = valueColor ?: design.mutedTextColor,
        )
    }
}
