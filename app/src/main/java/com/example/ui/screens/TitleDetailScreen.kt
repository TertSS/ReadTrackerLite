package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.formatWordCount
import com.example.data.model.pluralRu
import com.example.ui.components.AppBarAction
import com.example.ui.components.AppIcons
import com.example.ui.components.FormatLabelChip
import com.example.ui.components.LibraryDialog
import com.example.ui.components.LibraryLargeTopBar
import com.example.ui.components.LibraryProgressBar
import com.example.ui.components.LibrarySectionHeader
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionDivider
import com.example.ui.components.StatusBadge
import com.example.ui.theme.statusColors
import com.example.ui.theme.tabular
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TitleDetailScreen(
    book: BookItem?,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LibraryLargeTopBar(
                title = book?.name ?: "О тайтле",
                titleMaxLines = 2,
                scrollBehavior = scrollBehavior,
                leadingIcon = AppIcons.ArrowLeft,
                leadingContentDescription = "Назад",
                onLeadingClick = onBack,
                actions = if (book != null) {
                    listOf(
                        AppBarAction(
                            icon = AppIcons.Pencil,
                            contentDescription = "Редактировать",
                            testTag = "detail_edit_action",
                            onClick = { onEdit(book.id) },
                        ),
                        AppBarAction(
                            icon = AppIcons.Trash,
                            contentDescription = "Удалить",
                            tint = MaterialTheme.colorScheme.error,
                            testTag = "detail_delete_action",
                            onClick = { showDeleteDialog = true },
                        ),
                    )
                } else {
                    emptyList()
                },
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
            if (book == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Тайтл не найден",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    SecondaryButton(text = "Вернуться", onClick = onBack)
                }
                return@Box
            }

            val rawFraction = book.progressFraction()
            val progressText = book.progressLabel()
            val statusVisual = statusColors(book.status, MaterialTheme.colorScheme)

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("detail_list"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
            ) {
                item {
                    SectionCard(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FormatLabelChip(label = book.format.label)
                                StatusBadge(status = book.status)
                                if (book.ongoing) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                    ) {
                                        Text(
                                            text = "Онгоинг",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            if (rawFraction != null || progressText.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (rawFraction != null) {
                                        LibraryProgressBar(
                                            fraction = rawFraction,
                                            fillColor = statusVisual.accent,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            height = 6.dp,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = progressText.ifBlank { "Прогресс" },
                                            style = MaterialTheme.typography.bodySmall.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (rawFraction != null) {
                                            Text(
                                                text = "${(rawFraction * 100f).roundToInt()}%",
                                                style = MaterialTheme.typography.labelLarge.tabular(),
                                                color = statusVisual.accent,
                                            )
                                        }
                                    }
                                }
                            }

                            SectionDivider(insetStart = 0.dp, insetEnd = 0.dp)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column {
                                    Text(
                                        text = "Прочитано слов",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatWordCount(book.totalWords),
                                        style = MaterialTheme.typography.displaySmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }

                                val avgInfo: Pair<String, String>? = when (book.format) {
                                    BookFormat.SERIES -> if (book.countVolumes && book.readVolumes > 0) {
                                        "В среднем на том" to formatWordCount(book.totalWords / book.readVolumes)
                                    } else null
                                    BookFormat.WEB -> if (book.readChapters > 0) {
                                        "Глав прочитано" to "${book.readChapters}"
                                    } else null
                                    BookFormat.SINGLE -> null
                                }

                                if (avgInfo != null) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = avgInfo.first,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = avgInfo.second,
                                            style = MaterialTheme.typography.headlineSmall.tabular(),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when (book.format) {
                    BookFormat.SERIES -> {
                        if (book.countVolumes && book.perVolumeMode && book.volumes.isNotEmpty()) {
                            item {
                                LibrarySectionHeader(
                                    title = "Тома",
                                    trailing = "${book.volumes.size}",
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                                SectionCard(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                ) {
                                    book.volumes.forEachIndexed { index, entry ->
                                        DetailEntryListItem(
                                            headline = "Том ${entry.volumeNumber}",
                                            supporting = null,
                                            words = entry.wordCount,
                                            showDivider = index < book.volumes.lastIndex,
                                        )
                                    }
                                }
                            }
                        } else if (!book.countVolumes || !book.perVolumeMode) {
                            item {
                                LibrarySectionHeader(
                                    title = "Детали учёта",
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                                SectionCard(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                ) {
                                    if (book.countVolumes) {
                                        SummaryMetricListItem("Режим", "Ручной ввод по томам")
                                        SectionDivider()
                                        SummaryMetricListItem("Прочитано томов", "${book.manualVolumes}")
                                        if (!book.ongoing && book.totalVolumes != null && book.totalVolumes > 0) {
                                            SectionDivider()
                                            SummaryMetricListItem("Всего томов", "${book.totalVolumes}")
                                        }
                                    } else {
                                        SummaryMetricListItem("Учёт томов", "Отключён")
                                    }
                                }
                            }
                        }
                    }

                    BookFormat.WEB -> {
                        if (book.ranges.isNotEmpty()) {
                            item {
                                LibrarySectionHeader(
                                    title = "Диапазоны глав",
                                    trailing = "${book.ranges.size}",
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                                SectionCard(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                ) {
                                    book.ranges.forEachIndexed { index, range ->
                                        val count = range.chapterCount
                                        val unit = pluralRu(count, "глава", "главы", "глав")
                                        DetailEntryListItem(
                                            headline = range.title(),
                                            supporting = "$count $unit",
                                            words = range.wordCount,
                                            showDivider = index < book.ranges.lastIndex,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    BookFormat.SINGLE -> {
                        if (book.volumes.size > 1) {
                            item {
                                LibrarySectionHeader(
                                    title = "Тома",
                                    trailing = "${book.volumes.size}",
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                                SectionCard(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                ) {
                                    book.volumes.forEachIndexed { index, entry ->
                                        DetailEntryListItem(
                                            headline = "Том ${entry.volumeNumber}",
                                            supporting = null,
                                            words = entry.wordCount,
                                            showDivider = index < book.volumes.lastIndex,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showDeleteDialog && book != null) {
        LibraryDialog(
            title = "Удалить «${book.name}»?",
            body = "Тайтл и весь его прогресс чтения будут удалены. Отменить удаление можно в течение 5 секунд.",
            confirmText = "Удалить",
            isDestructive = true,
            onConfirm = {
                showDeleteDialog = false
                onDelete(book.id)
            },
            onDismissRequest = { showDeleteDialog = false },
        )
    }
}

@Composable
private fun DetailEntryListItem(
    headline: String,
    supporting: String?,
    words: Int,
    showDivider: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        ListItem(
            headlineContent = { Text(text = headline) },
            supportingContent = if (!supporting.isNullOrBlank()) {
                {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                null
            },
            trailingContent = {
                Text(
                    text = "${formatWordCount(words)} слов",
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    color = MaterialTheme.colorScheme.primary,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
        if (showDivider) {
            SectionDivider()
        }
    }
}

@Composable
private fun SummaryMetricListItem(label: String, value: String) {
    ListItem(
        headlineContent = {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}
