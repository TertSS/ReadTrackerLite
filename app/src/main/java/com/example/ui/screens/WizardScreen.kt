package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.ChapterRange
import com.example.data.model.VolumeEntry
import com.example.data.model.formatWordCount
import com.example.ui.components.AppIcons
import com.example.ui.components.LibraryDialog
import com.example.ui.components.LibrarySegmentedRow
import com.example.ui.components.LibrarySwitchListItem
import com.example.ui.components.LibraryTextField
import com.example.ui.components.LibraryTopBar
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionDivider
import com.example.ui.components.StatusFilterChips
import com.example.ui.components.TonalButton
import com.example.ui.theme.tabular
import java.util.UUID

private data class DraftVolume(
    val key: String = UUID.randomUUID().toString(),
    val number: Int,
    val words: String,
)

private data class DraftRange(
    val key: String = UUID.randomUUID().toString(),
    val from: String,
    val to: String,
    val words: String,
)

@Composable
fun WizardScreen(
    existingBook: BookItem?,
    onCancel: () -> Unit,
    onSave: (BookItem, isEdit: Boolean) -> Unit,
) {
    val isEdit = existingBook != null

    val initialName = existingBook?.name ?: ""
    val initialStatus = existingBook?.status ?: BookStatus.READING
    val initialFormat = existingBook?.format ?: BookFormat.SERIES
    val initialCountVolumes = existingBook?.countVolumes ?: true
    val initialPerVolumeMode = existingBook?.perVolumeMode ?: true
    val initialOngoing = existingBook?.ongoing ?: false
    val initialTotalVolumesText = existingBook?.totalVolumes?.takeIf { it > 0 }?.toString() ?: ""
    val initialTotalChaptersText = existingBook?.totalChapters?.takeIf { it > 0 }?.toString() ?: ""
    val initialManualVolumesText = existingBook?.manualVolumes?.takeIf { it > 0 }?.toString() ?: ""
    val initialManualWordsText = when (existingBook?.format) {
        BookFormat.SINGLE -> existingBook.volumes.firstOrNull()?.wordCount ?: existingBook.manualWords
        BookFormat.SERIES -> existingBook.manualWords
        else -> 0
    }.let { if (it > 0) it.toString() else "" }

    val initialVolumesSnapshot = remember(existingBook?.id) {
        val source = existingBook?.volumes.orEmpty()
        if (source.isNotEmpty()) {
            source.mapIndexed { idx, entry ->
                (entry.volumeNumber.takeIf { it > 0 } ?: (idx + 1)) to
                    (if (entry.wordCount > 0) entry.wordCount.toString() else "")
            }
        } else {
            listOf(1 to "")
        }
    }

    val initialRangesSnapshot = remember(existingBook?.id) {
        val source = existingBook?.ranges.orEmpty()
        if (source.isNotEmpty()) {
            source.map { range ->
                Triple(
                    range.from.toString(),
                    range.to.toString(),
                    if (range.wordCount > 0) range.wordCount.toString() else "",
                )
            }
        } else {
            listOf(Triple("1", "", ""))
        }
    }

    var step by remember(existingBook?.id) { mutableIntStateOf(1) }
    var name by remember(existingBook?.id) { mutableStateOf(initialName) }
    var status by remember(existingBook?.id) { mutableStateOf(initialStatus) }
    var format by remember(existingBook?.id) { mutableStateOf(initialFormat) }
    var countVolumes by remember(existingBook?.id) { mutableStateOf(initialCountVolumes) }
    var perVolumeMode by remember(existingBook?.id) { mutableStateOf(initialPerVolumeMode) }
    var ongoing by remember(existingBook?.id) { mutableStateOf(initialOngoing) }
    var totalVolumesText by remember(existingBook?.id) { mutableStateOf(initialTotalVolumesText) }
    var totalChaptersText by remember(existingBook?.id) { mutableStateOf(initialTotalChaptersText) }
    var manualVolumesText by remember(existingBook?.id) { mutableStateOf(initialManualVolumesText) }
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
    var step3Error by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val hasUnsavedChanges by remember(existingBook?.id) {
        derivedStateOf {
            val currentVolumes = volumeDrafts.mapIndexed { idx, d -> (idx + 1) to d.words }
            val currentRanges = rangeDrafts.map { Triple(it.from, it.to, it.words) }
            name != initialName ||
                status != initialStatus ||
                format != initialFormat ||
                countVolumes != initialCountVolumes ||
                perVolumeMode != initialPerVolumeMode ||
                ongoing != initialOngoing ||
                totalVolumesText != initialTotalVolumesText ||
                totalChaptersText != initialTotalChaptersText ||
                manualVolumesText != initialManualVolumesText ||
                manualWordsText != initialManualWordsText ||
                currentVolumes != initialVolumesSnapshot ||
                currentRanges != initialRangesSnapshot
        }
    }

    val handleBack: () -> Unit = {
        if (step > 1) {
            step -= 1
            step3Error = null
        } else if (hasUnsavedChanges) {
            showDiscardDialog = true
        } else {
            onCancel()
        }
    }

    BackHandler(onBack = handleBack)

    fun digitsOnly(raw: String): String = raw.filter { it.isDigit() }.take(9)

    fun buildBookOrError(): Pair<BookItem?, String?> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return null to "Введите название тайтла"

        val now = System.currentTimeMillis()
        val id = existingBook?.id ?: UUID.randomUUID().toString()
        val createdAt = existingBook?.createdAt ?: now

        return when (format) {
            BookFormat.SERIES -> {
                val totalVol = totalVolumesText.toIntOrNull()?.takeIf { it > 0 }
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
                        manualVolumes = 0,
                        createdAt = createdAt,
                        updatedAt = now,
                    ) to null
                } else if (perVolumeMode) {
                    val entries = volumeDrafts.mapIndexedNotNull { idx, d ->
                        val w = d.words.toIntOrNull()
                        if (d.words.isNotBlank() && (w == null || w < 0)) {
                            return null to "Проверьте количество слов в томе ${idx + 1}"
                        }
                        if (w != null && w >= 0) {
                            VolumeEntry(bookId = id, volumeNumber = idx + 1, wordCount = w)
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
                    val mVol = manualVolumesText.toIntOrNull() ?: 0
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
                val totalCh = totalChaptersText.toIntOrNull()?.takeIf { it > 0 }
                val builtRanges = mutableListOf<ChapterRange>()
                rangeDrafts.forEachIndexed { idx, d ->
                    val allBlank = d.from.isBlank() && d.to.isBlank() && d.words.isBlank()
                    if (!allBlank) {
                        val f = d.from.toIntOrNull()
                        val t = d.to.toIntOrNull()
                        val w = d.words.toIntOrNull() ?: 0
                        if (f == null || t == null || f <= 0 || t < f) {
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
                    ranges = builtRanges,
                    createdAt = createdAt,
                    updatedAt = now,
                ) to null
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
                    totalVolumes = 1,
                    perVolumeMode = false,
                    manualWords = words,
                    manualVolumes = 1,
                    volumes = listOf(VolumeEntry(bookId = id, volumeNumber = 1, wordCount = words)),
                    createdAt = createdAt,
                    updatedAt = now,
                ) to null
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Column {
                LibraryTopBar(
                    title = if (isEdit) "Редактирование" else "Новый тайтл",
                    leadingIcon = if (step > 1) AppIcons.ArrowLeft else AppIcons.Close,
                    leadingContentDescription = if (step > 1) "Предыдущий шаг" else "Закрыть",
                    onLeadingClick = handleBack,
                )
                LinearProgressIndicator(
                    progress = { step / 3f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = when (step) {
                                1 -> "Основная информация"
                                2 -> "Формат тайтла"
                                else -> "Прогресс и слова"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Шаг $step из 3",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp,
            ) {
                Column(modifier = Modifier.navigationBarsPadding().imePadding()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SecondaryButton(
                                text = if (step == 1) "Отмена" else "Назад",
                                onClick = handleBack,
                                modifier = Modifier.weight(1f),
                            )
                            PrimaryButton(
                                text = if (step < 3) "Далее" else "Сохранить",
                                onClick = {
                                    when (step) {
                                        1 -> {
                                            if (name.trim().isEmpty()) {
                                                nameError = "Введите название тайтла"
                                            } else {
                                                nameError = null
                                                step = 2
                                            }
                                        }
                                        2 -> step = 3
                                        else -> {
                                            val (built, err) = buildBookOrError()
                                            if (err != null || built == null) {
                                                step3Error = err ?: "Проверьте введённые данные"
                                            } else {
                                                step3Error = null
                                                onSave(built, isEdit)
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(if (step < 3) "wizard_next" else "wizard_save"),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "wizardStep",
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (currentStep) {
                        1 -> {
                            Text(
                                text = "Укажите название тайтла и текущий статус чтения.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            SectionCard {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    LibraryTextField(
                                        value = name,
                                        onValueChange = {
                                            name = it
                                            if (nameError != null && it.isNotBlank()) nameError = null
                                        },
                                        label = "Название",
                                        placeholder = "Например: Властелин тайн",
                                        error = nameError,
                                        imeAction = ImeAction.Done,
                                        textFieldModifier = Modifier.testTag("wizard_name_input"),
                                    )

                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Статус",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        StatusFilterChips(
                                            selectedStatus = status,
                                            onSelect = { status = it },
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            Text(
                                text = "Выберите, как отслеживать прогресс чтения.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                FormatOptionCard(
                                    title = "Серия книг",
                                    description = "Учёт по томам или общим объёмом слов",
                                    selected = format == BookFormat.SERIES,
                                    onClick = { format = BookFormat.SERIES },
                                    testTag = "format_series",
                                )
                                FormatOptionCard(
                                    title = "Веб-новелла",
                                    description = "Учёт диапазонами прочитанных глав и слов",
                                    selected = format == BookFormat.WEB,
                                    onClick = { format = BookFormat.WEB },
                                    testTag = "format_web",
                                )
                                FormatOptionCard(
                                    title = "Одиночный том",
                                    description = "Одна законченная книга или повесть",
                                    selected = format == BookFormat.SINGLE,
                                    onClick = { format = BookFormat.SINGLE },
                                    testTag = "format_single",
                                )
                            }

                            if (format == BookFormat.SERIES) {
                                SectionCard {
                                    LibrarySwitchListItem(
                                        headline = "Учитывать тома",
                                        supporting = "Отслеживать прогресс по количеству томов",
                                        checked = countVolumes,
                                        containerColor = Color.Transparent,
                                        onCheckedChange = { countVolumes = it },
                                    )
                                }
                            }
                        }

                        3 -> {
                            Text(
                                text = "Добавьте прочитанные тома, главы или количество слов.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            when (format) {
                                BookFormat.SERIES -> {
                                    if (countVolumes) {
                                        LibrarySegmentedRow(
                                            options = listOf("По томам", "Вручную"),
                                            selectedIndex = if (perVolumeMode) 0 else 1,
                                            onSelect = { idx ->
                                                perVolumeMode = (idx == 0)
                                                step3Error = null
                                            },
                                        )

                                        if (perVolumeMode) {
                                            volumeDrafts.forEachIndexed { idx, draft ->
                                                SectionCard {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    ) {
                                                        Text(
                                                            text = "Том ${idx + 1}",
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.width(68.dp),
                                                        )
                                                        LibraryTextField(
                                                            value = draft.words,
                                                            onValueChange = { raw ->
                                                                volumeDrafts[idx] = draft.copy(words = digitsOnly(raw))
                                                                step3Error = null
                                                            },
                                                            label = "Слов",
                                                            numeric = true,
                                                            imeAction = ImeAction.Next,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        if (volumeDrafts.size > 1) {
                                                            IconButton(
                                                                onClick = { volumeDrafts.removeAt(idx) },
                                                            ) {
                                                                Icon(
                                                                    imageVector = AppIcons.Trash,
                                                                    contentDescription = "Удалить том",
                                                                    tint = MaterialTheme.colorScheme.error,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            TonalButton(
                                                text = "Добавить том",
                                                icon = AppIcons.Plus,
                                                onClick = {
                                                    volumeDrafts.add(
                                                        DraftVolume(number = volumeDrafts.size + 1, words = ""),
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        } else {
                                            SectionCard {
                                                Column(
                                                    modifier = Modifier.padding(16.dp),
                                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                                ) {
                                                    LibraryTextField(
                                                        value = manualVolumesText,
                                                        onValueChange = { manualVolumesText = digitsOnly(it) },
                                                        label = "Прочитано томов",
                                                        placeholder = "0",
                                                        numeric = true,
                                                    )
                                                    LibraryTextField(
                                                        value = manualWordsText,
                                                        onValueChange = { manualWordsText = digitsOnly(it) },
                                                        label = "Прочитано слов",
                                                        placeholder = "0",
                                                        numeric = true,
                                                    )
                                                }
                                            }
                                        }

                                        SectionCard {
                                            LibrarySwitchListItem(
                                                headline = "Онгоинг",
                                                supporting = "Серия ещё выходит, общее число томов неизвестно",
                                                checked = ongoing,
                                                containerColor = Color.Transparent,
                                                onCheckedChange = { ongoing = it },
                                            )
                                            if (!ongoing) {
                                                SectionDivider()
                                                Box(modifier = Modifier.padding(16.dp)) {
                                                    LibraryTextField(
                                                        value = totalVolumesText,
                                                        onValueChange = { totalVolumesText = digitsOnly(it) },
                                                        label = "Всего томов в серии",
                                                        placeholder = "Необязательно",
                                                        numeric = true,
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        SectionCard {
                                            Box(modifier = Modifier.padding(16.dp)) {
                                                LibraryTextField(
                                                    value = manualWordsText,
                                                    onValueChange = { manualWordsText = digitsOnly(it) },
                                                    label = "Прочитано слов",
                                                    placeholder = "0",
                                                    numeric = true,
                                                )
                                            }
                                        }
                                    }
                                }

                                BookFormat.WEB -> {
                                    rangeDrafts.forEachIndexed { idx, draft ->
                                        SectionCard {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = "Диапазон ${idx + 1}",
                                                        style = MaterialTheme.typography.titleSmall,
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
                                                            )
                                                        }
                                                    }
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    LibraryTextField(
                                                        value = draft.from,
                                                        onValueChange = { raw ->
                                                            rangeDrafts[idx] = draft.copy(from = digitsOnly(raw))
                                                            step3Error = null
                                                        },
                                                        label = "От гл.",
                                                        numeric = true,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    LibraryTextField(
                                                        value = draft.to,
                                                        onValueChange = { raw ->
                                                            rangeDrafts[idx] = draft.copy(to = digitsOnly(raw))
                                                            step3Error = null
                                                        },
                                                        label = "До гл.",
                                                        numeric = true,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                                LibraryTextField(
                                                    value = draft.words,
                                                    onValueChange = { raw ->
                                                        rangeDrafts[idx] = draft.copy(words = digitsOnly(raw))
                                                        step3Error = null
                                                    },
                                                    label = "Прочитано слов",
                                                    placeholder = "0",
                                                    numeric = true,
                                                )
                                            }
                                        }
                                    }

                                    TonalButton(
                                        text = "Добавить диапазон",
                                        icon = AppIcons.Plus,
                                        onClick = {
                                            val lastTo = rangeDrafts.lastOrNull()?.to?.toIntOrNull()
                                            val nextFrom = if (lastTo != null && lastTo > 0) (lastTo + 1).toString() else ""
                                            rangeDrafts.add(DraftRange(from = nextFrom, to = "", words = ""))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    val pairs = rangeDrafts.mapNotNull {
                                        val f = it.from.toIntOrNull()
                                        val t = it.to.toIntOrNull()
                                        if (f != null && t != null && f > 0 && t >= f) f to t else null
                                    }
                                    if (BookItem.hasOverlappingRanges(pairs)) {
                                        Text(
                                            text = "Некоторые диапазоны глав пересекаются",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                        )
                                    }

                                    SectionCard {
                                        LibrarySwitchListItem(
                                            headline = "Онгоинг",
                                            supporting = "Новые главы ещё выходят",
                                            checked = ongoing,
                                            containerColor = Color.Transparent,
                                            onCheckedChange = { ongoing = it },
                                        )
                                        if (!ongoing) {
                                            SectionDivider()
                                            Box(modifier = Modifier.padding(16.dp)) {
                                                LibraryTextField(
                                                    value = totalChaptersText,
                                                    onValueChange = { totalChaptersText = digitsOnly(it) },
                                                    label = "Всего глав",
                                                    placeholder = "Необязательно",
                                                    numeric = true,
                                                )
                                            }
                                        }
                                    }
                                }

                                BookFormat.SINGLE -> {
                                    SectionCard {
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

                            if (!step3Error.isNullOrBlank()) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = step3Error.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }

                            val previewWords = when (format) {
                                BookFormat.SERIES -> if (countVolumes && perVolumeMode) {
                                    volumeDrafts.sumOf { it.words.toIntOrNull() ?: 0 }
                                } else {
                                    manualWordsText.toIntOrNull() ?: 0
                                }
                                BookFormat.WEB -> rangeDrafts.sumOf { it.words.toIntOrNull() ?: 0 }
                                BookFormat.SINGLE -> manualWordsText.toIntOrNull() ?: 0
                            }
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Итого слов",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = formatWordCount(previewWords),
                                        style = MaterialTheme.typography.headlineSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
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
private fun FormatOptionCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            RadioButton(
                selected = selected,
                onClick = null,
            )
        }
    }

    if (selected) {
        Card(
            onClick = onClick,
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        ) {
            content()
        }
    } else {
        OutlinedCard(
            onClick = onClick,
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        ) {
            content()
        }
    }
}
