package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.ui.components.AppHeaderBar
import com.example.ui.components.BoxedIconButton
import com.example.ui.components.StyledCardContainer
import com.example.ui.components.fmtNum
import com.example.ui.components.fmtVolumeNum
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.TabularNumberStyle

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
                            tint = design.statusColor(com.example.data.model.BookStatus.DROPPED),
                            onClick = { showDeleteConfirm = true },
                            testTag = "detail_delete_button",
                        )
                    }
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
                val volumeBreakdownColor = Color(design.settings.tagSeriesColor)
                val chapterBreakdownColor = Color(design.settings.tagWebColor)

                val breakdownTiles: List<BreakdownTileEntry>
                val breakdownTitle: String
                val breakdownPerWord: String
                val breakdownColor: Color

                if (book.format == BookFormat.WEB && book.useDetailedChapters && book.chapterEntries.isNotEmpty()) {
                    breakdownTitle = "ПО ГЛАВАМ"
                    breakdownPerWord = "запись"
                    breakdownColor = chapterBreakdownColor
                    breakdownTiles = book.chapterEntries.map { ch ->
                        BreakdownTileEntry(
                            title = ch.tileTitle(),
                            words = ch.wordCount,
                        )
                    }
                } else if (book.format != BookFormat.WEB && book.useDetailedVolumes && book.volumeEntries.isNotEmpty()) {
                    breakdownTitle = "ПО ТОМАМ"
                    breakdownPerWord = "том"
                    breakdownColor = volumeBreakdownColor
                    breakdownTiles = book.volumeEntries.map { v ->
                        BreakdownTileEntry(
                            title = "Том ${fmtVolumeNum(v.volumeNumber)}",
                            words = v.wordCount,
                        )
                    }
                } else {
                    breakdownTitle = ""
                    breakdownPerWord = ""
                    breakdownColor = volumeBreakdownColor
                    breakdownTiles = emptyList()
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Header title block (Simple style)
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
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = design.foregroundColor,
                        )
                    }

                    // Simple metadata card
                    StyledCardContainer {
                        Column {
                            SimpleInfoRow(
                                icon = Icons.Rounded.Flag,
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
                                icon = Icons.Rounded.AutoStories,
                                label = "Формат",
                                value = book.format.fullLabel + if (book.isOngoing) " · онгоинг" else "",
                                valueColor = tagColor,
                            )
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = design.dividerColor,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            SimpleInfoRow(
                                icon = Icons.Rounded.TextFields,
                                label = "Слова",
                                value = fmtNum(book.effectiveWords),
                            )
                            if (book.format != BookFormat.WEB && book.countVolumes) {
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
                                    icon = Icons.Rounded.Layers,
                                    label = "Тома",
                                    value = volVal,
                                )
                            }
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
                                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                    label = "Главы",
                                    value = chVal,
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
                        )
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
                        color = design.statusColor(com.example.data.model.BookStatus.DROPPED),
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
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color? = null,
) {
    val design = LocalAppDesign.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = design.mutedTextColor,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = design.mutedTextColor,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = TabularNumberStyle.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = valueColor ?: design.foregroundColor,
            textAlign = TextAlign.End,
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
) {
    val design = LocalAppDesign.current
    val total = entries.sumOf { it.words }
    val maxW = entries.maxOfOrNull { it.words } ?: 0
    val avg = if (entries.isEmpty()) 0 else (total / entries.size)
    val tileShape = RoundedCornerShape(design.smallRadius)

    StyledCardContainer {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = design.mutedTextColor,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(color.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = entries.size.toString(),
                        style = TabularNumberStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = color,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Всего ${fmtNum(total)} слов · в среднем ${fmtNum(avg)} на $perWord",
                style = TabularNumberStyle.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = design.mutedTextColor,
            )
            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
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
                            style = TabularNumberStyle.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = design.foregroundColor,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (entry.words > 0) fmtNum(entry.words) else "—",
                            style = TabularNumberStyle.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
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
