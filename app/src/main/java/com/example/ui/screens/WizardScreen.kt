package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.ChapterRange
import com.example.data.model.VolumeEntry
import com.example.data.model.formatCountNumber
import com.example.data.model.formatWordCount
import com.example.data.model.parseDecimalOrNull
import com.example.data.model.sanitizeDecimalInput
import com.example.ui.components.AppIcons
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.LibraryDialog
import com.example.ui.components.LibrarySegmentedRow
import com.example.ui.components.LibrarySwitchListItem
import com.example.ui.components.LibraryTextField
import com.example.ui.components.LibraryTopBar
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionDivider
import com.example.ui.components.StatusFilterChips
import com.example.ui.components.TelegramGroupCard
import com.example.ui.components.TonalButton
import com.example.ui.theme.LocalShowBlockBorders
import com.example.ui.theme.tabular
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.floor

private data class DraftVolume(
    val key: String = UUID.randomUUID().toString(),
    val number: String,
    val words: String,
)

private data class DraftRange(
    val key: String = UUID.randomUUID().toString(),
    val from: String,
    val to: String,
    val words: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WizardScreen(
    existingBook: BookItem?,
    onCancel: () -> Unit,
    onSave: (BookItem, isEdit: Boolean) -> Unit,
) {
    val isEdit = existingBook != null
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    val initialName = existingBook?.name ?: ""
    val initialStatus = existingBook?.status ?: BookStatus.READING
    val initialFormat = existingBook?.format ?: BookFormat.SERIES
    val initialCountVolumes = existingBook?.countVolumes ?: true
    val initialPerVolumeMode = existingBook?.perVolumeMode ?: true
    val initialPerChapterMode = existingBook?.perChapterMode ?: true
    val initialOngoing = existingBook?.ongoing ?: false
    val initialTotalVolumesText = existingBook?.totalVolumes?.takeIf { it > 0.0 }?.let(::formatCountNumber) ?: ""
    val initialTotalChaptersText = existingBook?.totalChapters?.takeIf { it > 0.0 }?.let(::formatCountNumber) ?: ""
    val initialManualVolumesText = existingBook?.manualVolumes?.takeIf { it > 0.0 }?.let(::formatCountNumber) ?: ""
    val initialManualChaptersText = existingBook?.manualChapters?.takeIf { it > 0.0 }?.let(::formatCountNumber) ?: ""
    val initialManualWordsText = when (existingBook?.format) {
        BookFormat.SINGLE -> existingBook.volumes.firstOrNull()?.wordCount ?: existingBook.manualWords
        BookFormat.SERIES -> existingBook.manualWords
        BookFormat.WEB -> if (!existingBook.perChapterMode) existingBook.manualWords else 0
        else -> 0
    }.let { if (it > 0) it.toString() else "" }

    val initialVolumesSnapshot = remember(existingBook?.id) {
        val source = existingBook?.volumes.orEmpty()
        if (source.isNotEmpty()) {
            source.mapIndexed { idx, entry ->
                val numText = if (entry.volumeNumber > 0.0) {
                    formatCountNumber(entry.volumeNumber)
                } else {
                    (idx + 1).toString()
                }
                numText to (if (entry.wordCount > 0) entry.wordCount.toString() else "")
            }
        } else {
            listOf("1" to "")
        }
    }

    val initialRangesSnapshot = remember(existingBook?.id) {
        val source = existingBook?.ranges.orEmpty()
        if (source.isNotEmpty()) {
            source.map { range ->
                Triple(
                    formatCountNumber(range.from),
                    formatCountNumber(range.to),
                    if (range.wordCount > 0) range.wordCount.toString() else "",
                )
            }
        } else {
            listOf(Triple("", "", ""))
        }
    }

    var name by remember(existingBook?.id) { mutableStateOf(initialName) }
    var status by remember(existingBook?.id) { mutableStateOf(initialStatus) }
    var format by remember(existingBook?.id) { mutableStateOf(initialFormat) }
    var countVolumes by remember(existingBook?.id) { mutableStateOf(initialCountVolumes) }
    var perVolumeMode by remember(existingBook?.id) { mutableStateOf(initialPerVolumeMode) }
    var perChapterMode by remember(existingBook?.id) { mutableStateOf(initialPerChapterMode) }
    var ongoing by remember(existingBook?.id) { mutableStateOf(initialOngoing) }
    var totalVolumesText by remember(existingBook?.id) { mutableStateOf(initialTotalVolumesText) }
    var totalChaptersText by remember(existingBook?.id) { mutableStateOf(initialTotalChaptersText) }
    var manualVolumesText by remember(existingBook?.id) { mutableStateOf(initialManualVolumesText) }
    var manualChaptersText by remember(existingBook?.id) { mutableStateOf(initialManualChaptersText) }
    var manualWordsText by remember(existingBook?.id) { mutableStateOf(initialManualWordsText) }

    val volumeDrafts = remember(existingBook?.id) {
        mutableStateListOf<DraftVolume>().apply {
            initialVolumesSnapshot.forEach { (num, words) ->
                add(DraftVolume(number = num, words = words))
            }
        }
    }

    val rangeDrafts = remember(existingBook?.id) {
        mutableStateListOf<DraftRange>().apply {
            initialRangesSnapshot.forEach { (from, to, words) ->
                add(DraftRange(from = from, to = to, words = words))
            }
        }
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val hasUnsavedChanges by remember(existingBook?.id) {
        derivedStateOf {
            val currentVolumes = volumeDrafts.map { it.number to it.words }
            val currentRanges = rangeDrafts.map { Triple(it.from, it.to, it.words) }
            name != initialName ||
                status != initialStatus ||
                format != initialFormat ||
                countVolumes != initialCountVolumes ||
                perVolumeMode != initialPerVolumeMode ||
                perChapterMode != initialPerChapterMode ||
                ongoing != initialOngoing ||
                totalVolumesText != initialTotalVolumesText ||
                totalChaptersText != initialTotalChaptersText ||
                manualVolumesText != initialManualVolumesText ||
                manualChaptersText != initialManualChaptersText ||
                manualWordsText != initialManualWordsText ||
                currentVolumes != initialVolumesSnapshot ||
                currentRanges != initialRangesSnapshot
        }
    }

    val handleCancel: () -> Unit = {
        if (hasUnsavedChanges) {
            showDiscardDialog = true
        } else {
            onCancel()
        }
    }

    BackHandler(onBack = handleCancel)

    fun digitsOnly(raw: String): String = raw.filter { it.isDigit() }.take(9)

    fun buildBookOrError(): Pair<BookItem?, String?> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return null to "Введите название тайтла"

        val now = System.currentTimeMillis()
        val id = existingBook?.id ?: UUID.randomUUID().toString()
        val createdAt = existingBook?.createdAt ?: now

        return when (format) {
            BookFormat.SERIES -> {
                val totalVol = parseDecimalOrNull(totalVolumesText)?.takeIf { it > 0.0 }
                if (!countVolumes) {
                    val words = manualWordsText.toIntOrNull() ?: 0
                    BookItem(
                        id = id,
                        name = cleanName,
                        status = status,
                        format = BookFormat.SERIES,
                        countVolumes = false,
                        ongoing = ongoing,
                        totalVolumes = null,
                        perVolumeMode = false,
                        manualWords = words,
                        manualVolumes = 0.0,
                        createdAt = createdAt,
                        updatedAt = now,
                    ) to null
                } else if (perVolumeMode) {
                    val seenNumbers = mutableSetOf<String>()
                    val entries = volumeDrafts.mapIndexedNotNull { idx, d ->
                        val w = d.words.toIntOrNull()
                        if (d.words.isNotBlank() && (w == null || w < 0)) {
                            val label = d.number.ifBlank { "${idx + 1}" }
                            return null to "Проверьте количество слов в томе $label"
                        }
                        if (w != null && w >= 0) {
                            val num = parseDecimalOrNull(d.number)
                            if (num == null || num <= 0.0) {
                                return null to "Укажите корректный номер тома (например, 1 или 4.5)"
                            }
                            val numKey = formatCountNumber(num)
                            if (!seenNumbers.add(numKey)) {
                                return null to "Номера томов не должны повторяться ($numKey)"
                            }
                            VolumeEntry(bookId = id, volumeNumber = num, wordCount = w)
                        } else null
                    }
                    BookItem(
                        id = id,
                        name = cleanName,
                        status = status,
                        format = BookFormat.SERIES,
                        countVolumes = true,
                        ongoing = ongoing,
                        totalVolumes = if (ongoing) null else totalVol,
                        perVolumeMode = true,
                        volumes = entries,
                        createdAt = createdAt,
                        updatedAt = now,
                    ) to null
                } else {
                    val mVol = parseDecimalOrNull(manualVolumesText)?.takeIf { it >= 0.0 } ?: 0.0
                    val mWords = manualWordsText.toIntOrNull() ?: 0
                    BookItem(
                        id = id,
                        name = cleanName,
                        status = status,
                        format = BookFormat.SERIES,
                        countVolumes = true,
                        ongoing = ongoing,
                        totalVolumes = if (ongoing) null else totalVol,
                        perVolumeMode = false,
                        manualWords = mWords,
                        manualVolumes = mVol,
                        createdAt = createdAt,
                        updatedAt = now,
                    ) to null
                }
            }

            BookFormat.WEB -> {
                val totalCh = parseDecimalOrNull(totalChaptersText)?.takeIf { it > 0.0 }
                if (perChapterMode) {
                    val builtRanges = mutableListOf<ChapterRange>()
                    rangeDrafts.forEachIndexed { idx, d ->
                        val allBlank = d.from.isBlank() && d.to.isBlank() && d.words.isBlank()
                        if (!allBlank) {
                            val f = parseDecimalOrNull(d.from)
                            val t = parseDecimalOrNull(d.to)
                            val w = d.words.toIntOrNull() ?: 0
                            if (f == null || t == null || f <= 0.0 || t < f) {
                                return null to "Диапазон ${idx + 1}: укажите корректные главы (От ≤ До)"
                            }
                            builtRanges += ChapterRange(
                                bookId = id,
                                from = f,
                                to = t,
                                wordCount = w,
                                sortOrder = idx,
                            )
                        }
                    }
                    BookItem(
                        id = id,
                        name = cleanName,
                        status = status,
                        format = BookFormat.WEB,
                        countVolumes = false,
                        ongoing = ongoing,
                        totalChapters = if (ongoing) null else totalCh,
                        perChapterMode = true,
                        ranges = builtRanges,
                        createdAt = createdAt,
                        updatedAt = now,
                    ) to null
                } else {
                    val mCh = parseDecimalOrNull(manualChaptersText)?.takeIf { it >= 0.0 } ?: 0.0
                    val mWords = manualWordsText.toIntOrNull() ?: 0
                    BookItem(
                        id = id,
                        name = cleanName,
                        status = status,
                        format = BookFormat.WEB,
                        countVolumes = false,
                        ongoing = ongoing,
                        totalChapters = if (ongoing) null else totalCh,
                        perChapterMode = false,
                        manualWords = mWords,
                        manualChapters = mCh,
                        ranges = emptyList(),
                        createdAt = createdAt,
                        updatedAt = now,
                    ) to null
                }
            }

            BookFormat.SINGLE -> {
                val words = manualWordsText.toIntOrNull() ?: 0
                BookItem(
                    id = id,
                    name = cleanName,
                    status = status,
                    format = BookFormat.SINGLE,
                    countVolumes = true,
                    ongoing = false,
                    totalVolumes = 1.0,
                    perVolumeMode = false,
                    manualWords = words,
                    manualVolumes = 1.0,
                    volumes = listOf(VolumeEntry(bookId = id, volumeNumber = 1.0, wordCount = words)),
                    createdAt = createdAt,
                    updatedAt = now,
                ) to null
            }
        }
    }

    val previewWords = when (format) {
        BookFormat.SERIES -> if (countVolumes && perVolumeMode) {
            volumeDrafts.sumOf { it.words.toIntOrNull() ?: 0 }
        } else {
            manualWordsText.toIntOrNull() ?: 0
        }
        BookFormat.WEB -> if (perChapterMode) {
            rangeDrafts.sumOf { it.words.toIntOrNull() ?: 0 }
        } else {
            manualWordsText.toIntOrNull() ?: 0
        }
        BookFormat.SINGLE -> manualWordsText.toIntOrNull() ?: 0
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LibraryTopBar(
                title = if (isEdit) "Редактирование" else "Новая книга",
                leadingIcon = AppIcons.Close,
                leadingContentDescription = "Закрыть",
                onLeadingClick = handleCancel,
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            ) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 820.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Итого слов",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatWordCount(previewWords),
                                style = MaterialTheme.typography.titleLarge.tabular().copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SecondaryButton(
                                text = "Отмена",
                                onClick = handleCancel,
                                modifier = Modifier.weight(0.9f),
                            )
                            PrimaryButton(
                                text = "Сохранить",
                                onClick = {
                                    if (name.trim().isEmpty()) {
                                        nameError = "Введите название тайтла"
                                        formError = null
                                        scope.launch { scrollState.animateScrollTo(0) }
                                        return@PrimaryButton
                                    }
                                    nameError = null
                                    val (built, err) = buildBookOrError()
                                    if (err != null || built == null) {
                                        formError = err ?: "Проверьте введённые данные"
                                    } else {
                                        formError = null
                                        onSave(built, isEdit)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("wizard_save"),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val useTwoColVolumes = maxWidth >= 680.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                EditorialSectionHeader(
                    title = "Основное",
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                TelegramGroupCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        LibraryTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                if (nameError != null && it.isNotBlank()) nameError = null
                            },
                            label = "Название",
                            placeholder = "Например: Повелитель тайн",
                            error = nameError,
                            imeAction = ImeAction.Done,
                            textFieldModifier = Modifier.testTag("wizard_name_input"),
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Статус",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            StatusFilterChips(
                                selectedStatus = status,
                                onSelect = { status = it },
                            )
                        }
                    }
                }

                EditorialSectionHeader(
                    title = "Формат",
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FormatPickerTile(
                        title = "Серия",
                        subtitle = "Тома",
                        icon = AppIcons.FormatSeries,
                        selected = format == BookFormat.SERIES,
                        onClick = {
                            format = BookFormat.SERIES
                            formError = null
                        },
                        testTag = "format_series",
                        modifier = Modifier.weight(1f),
                    )
                    FormatPickerTile(
                        title = "Веб",
                        subtitle = "Главы",
                        icon = AppIcons.FormatWeb,
                        selected = format == BookFormat.WEB,
                        onClick = {
                            format = BookFormat.WEB
                            formError = null
                        },
                        testTag = "format_web",
                        modifier = Modifier.weight(1f),
                    )
                    FormatPickerTile(
                        title = "Один том",
                        subtitle = "Книга",
                        icon = AppIcons.FormatSingle,
                        selected = format == BookFormat.SINGLE,
                        onClick = {
                            format = BookFormat.SINGLE
                            formError = null
                        },
                        testTag = "format_single",
                        modifier = Modifier.weight(1f),
                    )
                }

                EditorialSectionHeader(
                    title = "Прогресс и слова",
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                TelegramGroupCard {
                    when (format) {
                        BookFormat.SERIES -> {
                            LibrarySwitchListItem(
                                headline = "Учитывать тома",
                                supporting = "Отслеживать прогресс по количеству томов",
                                checked = countVolumes,
                                onCheckedChange = { countVolumes = it },
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (countVolumes) {
                                    LibrarySegmentedRow(
                                        options = listOf("По томам", "Вручную"),
                                        selectedIndex = if (perVolumeMode) 0 else 1,
                                        onSelect = { idx ->
                                            perVolumeMode = (idx == 0)
                                            formError = null
                                        },
                                        containerColor = MaterialTheme.colorScheme.surface,
                                    )

                                    if (perVolumeMode) {
                                        if (useTwoColVolumes && volumeDrafts.size > 1) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                volumeDrafts.indices.chunked(2).forEach { pair ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                    ) {
                                                        pair.forEach { idx ->
                                                            val draft = volumeDrafts[idx]
                                                            Row(
                                                                modifier = Modifier.weight(1f),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            ) {
                                                                LibraryTextField(
                                                                    value = draft.number,
                                                                    onValueChange = { raw ->
                                                                        volumeDrafts[idx] = draft.copy(
                                                                            number = sanitizeDecimalInput(raw, maxLen = 7),
                                                                        )
                                                                        formError = null
                                                                    },
                                                                    label = "Том",
                                                                    placeholder = "${idx + 1}",
                                                                    allowDecimal = true,
                                                                    imeAction = ImeAction.Next,
                                                                    modifier = Modifier.width(84.dp),
                                                                    textFieldModifier = Modifier.testTag("volume_number_$idx"),
                                                                )
                                                                LibraryTextField(
                                                                    value = draft.words,
                                                                    onValueChange = { raw ->
                                                                        volumeDrafts[idx] = draft.copy(words = digitsOnly(raw))
                                                                        formError = null
                                                                    },
                                                                    label = "Слов",
                                                                    numeric = true,
                                                                    imeAction = ImeAction.Next,
                                                                    modifier = Modifier.weight(1f),
                                                                    textFieldModifier = Modifier.testTag("volume_words_$idx"),
                                                                )
                                                                IconButton(
                                                                    onClick = { volumeDrafts.removeAt(idx) },
                                                                ) {
                                                                    Icon(
                                                                        imageVector = AppIcons.Trash,
                                                                        contentDescription = "Удалить том",
                                                                        tint = MaterialTheme.colorScheme.error,
                                                                        modifier = Modifier.size(20.dp),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        if (pair.size == 1) {
                                                            Spacer(Modifier.weight(1f))
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                volumeDrafts.forEachIndexed { idx, draft ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        LibraryTextField(
                                                            value = draft.number,
                                                            onValueChange = { raw ->
                                                                volumeDrafts[idx] = draft.copy(
                                                                    number = sanitizeDecimalInput(raw, maxLen = 7),
                                                                )
                                                                formError = null
                                                            },
                                                            label = "Том",
                                                            placeholder = "${idx + 1}",
                                                            allowDecimal = true,
                                                            imeAction = ImeAction.Next,
                                                            modifier = Modifier.width(88.dp),
                                                            textFieldModifier = Modifier.testTag("volume_number_$idx"),
                                                        )
                                                        LibraryTextField(
                                                            value = draft.words,
                                                            onValueChange = { raw ->
                                                                volumeDrafts[idx] = draft.copy(words = digitsOnly(raw))
                                                                formError = null
                                                            },
                                                            label = "Слов",
                                                            numeric = true,
                                                            imeAction = ImeAction.Next,
                                                            modifier = Modifier.weight(1f),
                                                            textFieldModifier = Modifier.testTag("volume_words_$idx"),
                                                        )
                                                        if (volumeDrafts.size > 1) {
                                                            IconButton(
                                                                onClick = { volumeDrafts.removeAt(idx) },
                                                            ) {
                                                                Icon(
                                                                    imageVector = AppIcons.Trash,
                                                                    contentDescription = "Удалить том",
                                                                    tint = MaterialTheme.colorScheme.error,
                                                                    modifier = Modifier.size(20.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        TonalButton(
                                            text = "Добавить том",
                                            icon = AppIcons.Plus,
                                            onClick = {
                                                val maxNum = volumeDrafts
                                                    .mapNotNull { parseDecimalOrNull(it.number) }
                                                    .maxOrNull() ?: 0.0
                                                val nextNum = (floor(maxNum).toInt() + 1).coerceAtLeast(1)
                                                volumeDrafts.add(
                                                    DraftVolume(number = nextNum.toString(), words = ""),
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            LibraryTextField(
                                                value = manualVolumesText,
                                                onValueChange = {
                                                    manualVolumesText = sanitizeDecimalInput(it)
                                                    formError = null
                                                },
                                                label = "Томов прочитано",
                                                placeholder = "0",
                                                allowDecimal = true,
                                                modifier = Modifier.weight(1f),
                                                textFieldModifier = Modifier.testTag("series_manual_volumes"),
                                            )
                                            LibraryTextField(
                                                value = manualWordsText,
                                                onValueChange = {
                                                    manualWordsText = digitsOnly(it)
                                                    formError = null
                                                },
                                                label = "Всего слов",
                                                placeholder = "0",
                                                numeric = true,
                                                modifier = Modifier.weight(1f),
                                                textFieldModifier = Modifier.testTag("series_manual_words"),
                                            )
                                        }
                                    }
                                } else {
                                    LibraryTextField(
                                        value = manualWordsText,
                                        onValueChange = { manualWordsText = digitsOnly(it) },
                                        label = "Прочитано слов",
                                        placeholder = "0",
                                        numeric = true,
                                    )
                                }
                            }

                            if (countVolumes) {
                                SectionDivider(insetStart = 16.dp, insetEnd = 16.dp)
                                LibrarySwitchListItem(
                                    headline = "Онгоинг",
                                    supporting = "Серия ещё выходит, число томов не задано",
                                    checked = ongoing,
                                    onCheckedChange = { ongoing = it },
                                )
                                if (!ongoing) {
                                    Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                                        LibraryTextField(
                                            value = totalVolumesText,
                                            onValueChange = { totalVolumesText = sanitizeDecimalInput(it) },
                                            label = "Всего томов в серии",
                                            placeholder = "Необязательно",
                                            allowDecimal = true,
                                            imeAction = ImeAction.Done,
                                        )
                                    }
                                }
                            }
                        }

                        BookFormat.WEB -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                LibrarySegmentedRow(
                                    options = listOf("По диапазонам", "Вручную"),
                                    selectedIndex = if (perChapterMode) 0 else 1,
                                    onSelect = { idx ->
                                        perChapterMode = (idx == 0)
                                        formError = null
                                    },
                                    containerColor = MaterialTheme.colorScheme.surface,
                                )

                                if (perChapterMode) {
                                    rangeDrafts.forEachIndexed { idx, draft ->
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "ДИАПАЗОН ${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        letterSpacing = 0.6.sp,
                                                    ),
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                if (rangeDrafts.size > 1) {
                                                    IconButton(
                                                        onClick = { rangeDrafts.removeAt(idx) },
                                                    ) {
                                                        Icon(
                                                            imageVector = AppIcons.Trash,
                                                            contentDescription = "Удалить диапазон",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                LibraryTextField(
                                                    value = draft.from,
                                                    onValueChange = { raw ->
                                                        rangeDrafts[idx] = draft.copy(from = sanitizeDecimalInput(raw))
                                                        formError = null
                                                    },
                                                    label = "От гл.",
                                                    placeholder = "1",
                                                    allowDecimal = true,
                                                    modifier = Modifier.weight(1f),
                                                    textFieldModifier = Modifier.testTag("web_range_from_$idx"),
                                                )
                                                LibraryTextField(
                                                    value = draft.to,
                                                    onValueChange = { raw ->
                                                        rangeDrafts[idx] = draft.copy(to = sanitizeDecimalInput(raw))
                                                        formError = null
                                                    },
                                                    label = "До гл.",
                                                    allowDecimal = true,
                                                    modifier = Modifier.weight(1f),
                                                    textFieldModifier = Modifier.testTag("web_range_to_$idx"),
                                                )
                                            }
                                            LibraryTextField(
                                                value = draft.words,
                                                onValueChange = { raw ->
                                                    rangeDrafts[idx] = draft.copy(words = digitsOnly(raw))
                                                    formError = null
                                                },
                                                label = "Прочитано слов",
                                                placeholder = "0",
                                                numeric = true,
                                                textFieldModifier = Modifier.testTag("web_range_words_$idx"),
                                            )
                                        }
                                        if (idx < rangeDrafts.lastIndex) {
                                            SectionDivider(insetStart = 0.dp, insetEnd = 0.dp)
                                        }
                                    }

                                    TonalButton(
                                        text = "Добавить диапазон",
                                        icon = AppIcons.Plus,
                                        onClick = {
                                            val lastTo = rangeDrafts.lastOrNull()?.to?.let(::parseDecimalOrNull)
                                            val nextFrom = if (lastTo != null && lastTo > 0.0) {
                                                (floor(lastTo).toInt() + 1).toString()
                                            } else ""
                                            rangeDrafts.add(DraftRange(from = nextFrom, to = "", words = ""))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    val pairs = rangeDrafts.mapNotNull {
                                        val f = parseDecimalOrNull(it.from)
                                        val t = parseDecimalOrNull(it.to)
                                        if (f != null && t != null && f > 0.0 && t >= f) f to t else null
                                    }
                                    if (BookItem.hasOverlappingRanges(pairs)) {
                                        Text(
                                            text = "Внимание: некоторые диапазоны глав пересекаются",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        LibraryTextField(
                                            value = manualChaptersText,
                                            onValueChange = {
                                                manualChaptersText = sanitizeDecimalInput(it)
                                                formError = null
                                            },
                                            label = "Глав прочитано",
                                            placeholder = "0",
                                            allowDecimal = true,
                                            modifier = Modifier.weight(1f),
                                            textFieldModifier = Modifier.testTag("web_manual_chapters"),
                                        )
                                        LibraryTextField(
                                            value = manualWordsText,
                                            onValueChange = {
                                                manualWordsText = digitsOnly(it)
                                                formError = null
                                            },
                                            label = "Всего слов",
                                            placeholder = "0",
                                            numeric = true,
                                            modifier = Modifier.weight(1f),
                                            textFieldModifier = Modifier.testTag("web_manual_words"),
                                        )
                                    }
                                }
                            }

                            SectionDivider(insetStart = 16.dp, insetEnd = 16.dp)
                            LibrarySwitchListItem(
                                headline = "Онгоинг",
                                supporting = "Новые главы ещё выходят",
                                checked = ongoing,
                                onCheckedChange = { ongoing = it },
                            )
                            if (!ongoing) {
                                Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                                    LibraryTextField(
                                        value = totalChaptersText,
                                        onValueChange = { totalChaptersText = sanitizeDecimalInput(it) },
                                        label = "Всего глав",
                                        placeholder = "Необязательно",
                                        allowDecimal = true,
                                        imeAction = ImeAction.Done,
                                    )
                                }
                            }
                        }

                        BookFormat.SINGLE -> {
                            Box(modifier = Modifier.padding(16.dp)) {
                                LibraryTextField(
                                    value = manualWordsText,
                                    onValueChange = { manualWordsText = digitsOnly(it) },
                                    label = "Прочитано слов",
                                    placeholder = "Например: 120000",
                                    numeric = true,
                                )
                            }
                        }
                    }
                }

                if (!formError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    ) {
                        Text(
                            text = formError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))
            }
            // Soft fade edge above the pinned bottom bar so content never clips harshly
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(20.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.surface,
                            ),
                        ),
                    ),
            )
        }
    }

    if (showDiscardDialog) {
        LibraryDialog(
            title = "Выйти без сохранения?",
            body = "Несохранённые изменения будут потеряны.",
            confirmText = "Выйти",
            isDestructive = true,
            onConfirm = {
                showDiscardDialog = false
                onCancel()
            },
            onDismissRequest = { showDiscardDialog = false },
        )
    }
}

@Composable
private fun FormatPickerTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        label = "fmtBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        label = "fmtBorder",
    )
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val showBorders = LocalShowBlockBorders.current

    Surface(
        onClick = onClick,
        shape = shape,
        color = bg,
        border = if (showBorders) {
            BorderStroke(width = if (selected) 1.5.dp else 0.75.dp, color = borderColor)
        } else {
            null
        },
        modifier = modifier.testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.74f),
                maxLines = 1,
            )
        }
    }
}
