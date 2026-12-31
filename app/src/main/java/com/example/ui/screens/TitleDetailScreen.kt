package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.formatCountNumber
import com.example.data.model.formatWordCount
import com.example.data.model.pluralDecimalRu
import com.example.ui.components.AppIcons
import com.example.ui.components.BookCoverPlate
import com.example.ui.components.LibraryBottomSheet
import com.example.ui.components.LibraryDialog
import com.example.ui.components.LibraryProgressBar
import com.example.ui.components.LibrarySegmentedRow
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionDivider
import com.example.ui.components.StatusFilterChips
import com.example.ui.components.TelegramActionTile
import com.example.ui.components.TelegramCircleIconButton
import com.example.ui.components.TelegramGroupCard
import com.example.ui.theme.rememberStatusColors
import com.example.ui.theme.tabular
import kotlin.math.roundToInt

@Composable
fun TitleDetailScreen(
    book: BookItem?,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    onChangeStatus: ((BookStatus) -> Unit)? = null,
    showBottomEditCta: Boolean = true,
    showBackButton: Boolean = true,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showStatusSheet by remember { mutableStateOf(false) }
    var detailTab by remember(book?.id) { mutableIntStateOf(0) }

    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            if (showBackButton) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TelegramCircleIconButton(
                        icon = AppIcons.ArrowLeft,
                        contentDescription = "Назад",
                        onClick = onBack,
                        modifier = Modifier.testTag("app_bar_back"),
                    )
                }
            } else {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(14.dp),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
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
            val statusVisual = rememberStatusColors(book.status)
            val hasBreakdown = when (book.format) {
                BookFormat.SERIES -> book.countVolumes && book.perVolumeMode && book.volumes.isNotEmpty()
                BookFormat.WEB -> book.perChapterMode && book.ranges.isNotEmpty()
                BookFormat.SINGLE -> book.volumes.size > 1
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("detail_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 0.dp,
                    bottom = navBarBottomPadding + 88.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Centered Telegram Profile hero: large book cover, bold title, colored status line
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 0.dp, bottom = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BookCoverPlate(
                            title = book.name,
                            format = book.format,
                            status = book.status,
                            hero = true,
                            modifier = Modifier.size(width = 76.dp, height = 104.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = book.name,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = book.status.label.lowercase(),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = statusVisual.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .let { mod ->
                                        if (onChangeStatus != null) {
                                            mod.clickable(role = Role.Button) { showStatusSheet = true }
                                        } else mod
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                            if (book.ongoing) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = "онгоинг",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Rounded action tiles row (exact Telegram profile rhythm!)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TelegramActionTile(
                            icon = AppIcons.PencilFilled,
                            label = "Изменить",
                            onClick = { onEdit(book.id) },
                            testTag = "detail_edit_action",
                            modifier = Modifier.weight(1f),
                        )
                        if (onChangeStatus != null) {
                            TelegramActionTile(
                                icon = AppIcons.TargetFilled,
                                label = "Статус",
                                iconTint = statusVisual.accent,
                                onClick = { showStatusSheet = true },
                                testTag = "detail_status_action",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        TelegramActionTile(
                            icon = AppIcons.TrashFilled,
                            label = "Удалить",
                            iconTint = MaterialTheme.colorScheme.error,
                            labelColor = MaterialTheme.colorScheme.error,
                            onClick = { showDeleteDialog = true },
                            testTag = "detail_delete_action",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Grouped rounded info card (exact Telegram Phone / Bio / Username card style!)
                item {
                    TelegramGroupCard {
                        ProfileInfoRow(
                            value = formatWordCount(book.totalWords),
                            caption = "Прочитано слов",
                        )
                        SectionDivider(insetStart = 18.dp, insetEnd = 18.dp)
                        ProfileInfoRow(
                            value = book.format.label,
                            caption = "Формат",
                        )
                        if (progressText.isNotBlank() || rawFraction != null) {
                            SectionDivider(insetStart = 18.dp, insetEnd = 18.dp)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = progressText.ifBlank { "В процессе" },
                                            style = MaterialTheme.typography.titleMedium.tabular(),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Прогресс",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (rawFraction != null) {
                                        Text(
                                            text = "${(rawFraction * 100f).roundToInt()}%",
                                            style = MaterialTheme.typography.titleMedium.tabular().copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = statusVisual.accent,
                                        )
                                    }
                                }
                                if (rawFraction != null) {
                                    LibraryProgressBar(
                                        fraction = rawFraction,
                                        fillColor = statusVisual.accent,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        height = 6.dp,
                                    )
                                }
                            }
                        }
                    }
                }

                // Segmented capsule toggle for Состав / Сводка (matches Telegram "Подарки | Общие материалы")
                if (hasBreakdown) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                        ) {
                            LibrarySegmentedRow(
                                options = listOf("Состав", "Сводка"),
                                selectedIndex = detailTab,
                                onSelect = { detailTab = it },
                            )
                        }
                    }
                }

                if (hasBreakdown && detailTab == 0) {
                    item {
                        TelegramGroupCard {
                            when (book.format) {
                                BookFormat.SERIES, BookFormat.SINGLE -> {
                                    val maxWords = book.volumes.maxOf { it.wordCount }.coerceAtLeast(1)
                                    book.volumes.forEachIndexed { index, entry ->
                                        val numLabel = formatCountNumber(entry.volumeNumber)
                                        BreakdownCardRow(
                                            indexLabel = numLabel,
                                            title = "Том $numLabel",
                                            subtitle = null,
                                            words = entry.wordCount,
                                            relativeFraction = entry.wordCount.toFloat() / maxWords.toFloat(),
                                            barColor = statusVisual.accent,
                                            showDivider = index < book.volumes.lastIndex,
                                        )
                                    }
                                }

                                BookFormat.WEB -> {
                                    val maxWords = book.ranges.maxOf { it.wordCount }.coerceAtLeast(1)
                                    book.ranges.forEachIndexed { index, range ->
                                        val count = range.chapterCount
                                        val unit = pluralDecimalRu(count, "глава", "главы", "глав")
                                        BreakdownCardRow(
                                            indexLabel = "${index + 1}",
                                            title = range.title(),
                                            subtitle = "${formatCountNumber(count)} $unit",
                                            words = range.wordCount,
                                            relativeFraction = range.wordCount.toFloat() / maxWords.toFloat(),
                                            barColor = statusVisual.accent,
                                            showDivider = index < book.ranges.lastIndex,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (hasBreakdown && detailTab == 1) {
                    item {
                        TelegramGroupCard {
                            when (book.format) {
                                BookFormat.SERIES, BookFormat.SINGLE -> {
                                    val count = book.volumes.size
                                    val avg = if (count > 0) book.totalWords / count else 0
                                    val maxV = book.volumes.maxOfOrNull { it.wordCount } ?: 0
                                    val minV = book.volumes.minOfOrNull { it.wordCount } ?: 0
                                    ProfileInfoRow(value = formatWordCount(avg), caption = "В среднем на том")
                                    SectionDivider(insetStart = 18.dp, insetEnd = 18.dp)
                                    ProfileInfoRow(value = formatWordCount(maxV), caption = "Самый объёмный том")
                                    SectionDivider(insetStart = 18.dp, insetEnd = 18.dp)
                                    ProfileInfoRow(value = formatWordCount(minV), caption = "Самый короткий том")
                                }
                                BookFormat.WEB -> {
                                    val ch = book.readChapters
                                    val avg = if (ch > 0.0) (book.totalWords.toDouble() / ch).roundToInt() else 0
                                    ProfileInfoRow(value = formatCountNumber(ch), caption = "Глав прочитано")
                                    SectionDivider(insetStart = 18.dp, insetEnd = 18.dp)
                                    ProfileInfoRow(value = formatWordCount(avg), caption = "В среднем на главу")
                                    SectionDivider(insetStart = 18.dp, insetEnd = 18.dp)
                                    ProfileInfoRow(value = "${book.ranges.size}", caption = "Диапазонов записано")
                                }
                            }
                        }
                    }
                } else if (book.format == BookFormat.SERIES && (!book.countVolumes || !book.perVolumeMode)) {
                    item {
                        TelegramGroupCard {
                            if (book.countVolumes) {
                                ProfileInfoRow(value = "Ручной ввод", caption = "Режим учёта")
                                SectionDivider(insetStart = 18.dp, insetEnd = 18.dp)
                                ProfileInfoRow(
                                    value = formatCountNumber(book.manualVolumes),
                                    caption = "Прочитано томов",
                                )
                                if (!book.ongoing && book.totalVolumes != null && book.totalVolumes > 0.0) {
                                    SectionDivider(insetStart = 18.dp, insetEnd = 18.dp)
                                    ProfileInfoRow(
                                        value = formatCountNumber(book.totalVolumes),
                                        caption = "Всего томов",
                                    )
                                }
                            } else {
                                ProfileInfoRow(value = "Отключён", caption = "Учёт томов")
                            }
                        }
                    }
                } else if (book.format == BookFormat.WEB && !book.perChapterMode) {
                    item {
                        TelegramGroupCard {
                            ProfileInfoRow(value = "Ручной ввод", caption = "Режим учёта")
                            SectionDivider(insetStart = 18.dp, insetEnd = 18.dp)
                            ProfileInfoRow(
                                value = formatCountNumber(book.manualChapters),
                                caption = "Глав прочитано",
                            )
                            if (!book.ongoing && book.totalChapters != null && book.totalChapters > 0.0) {
                                SectionDivider(insetStart = 18.dp, insetEnd = 18.dp)
                                ProfileInfoRow(
                                    value = formatCountNumber(book.totalChapters),
                                    caption = "Всего глав",
                                )
                            }
                        }
                    }
                }
            }

            if (showBottomEditCta) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PrimaryButton(
                        text = "Редактировать книгу",
                        icon = AppIcons.PencilFilled,
                        onClick = { onEdit(book.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .testTag("detail_edit_cta"),
                    )
                }
            }
        }
    }

    if (showStatusSheet && book != null && onChangeStatus != null) {
        LibraryBottomSheet(onDismissRequest = { showStatusSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Сменить статус",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StatusFilterChips(
                    selectedStatus = book.status,
                    onSelect = { newStatus ->
                        onChangeStatus(newStatus)
                        showStatusSheet = false
                    },
                )
            }
        }
    }

    if (showDeleteDialog && book != null) {
        LibraryDialog(
            title = "Удалить «${book.name}»?",
            body = "Тайтл и весь его прогресс чтения будут удалены. Отменить удаление можно сразу после.",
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
private fun ProfileInfoRow(
    value: String,
    caption: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.tabular().copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BreakdownCardRow(
    indexLabel: String,
    title: String,
    subtitle: String?,
    words: Int,
    relativeFraction: Float,
    barColor: Color,
    showDivider: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = indexLabel,
                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = barColor,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Text(
                        text = "${formatWordCount(words)} слов",
                        style = MaterialTheme.typography.labelLarge.tabular().copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                LibraryProgressBar(
                    fraction = relativeFraction,
                    fillColor = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    height = 4.dp,
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 58.dp, end = 16.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
    }
}
