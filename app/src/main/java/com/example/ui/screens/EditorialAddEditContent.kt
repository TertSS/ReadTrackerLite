package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.ChapterEntry
import com.example.ui.components.EditorialHairlineDivider
import com.example.ui.components.EditorialProgressBar
import com.example.ui.components.EditorialSectionLabel
import com.example.ui.components.EditorialSwitch
import com.example.ui.components.fmtNum
import com.example.ui.components.plural
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalSmoothPhysics
import com.example.ui.theme.editorialNumberStyle

@Composable
internal fun EditorialStepHeader(
    step: Int,
) {
    val design = LocalAppDesign.current
    val heading = when (step) {
        0 -> "Название и статус"
        1 -> "Формат"
        else -> "Данные"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(design.backgroundColor)
            .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 6.dp),
    ) {
        Text(
            text = "Шаг ${step + 1} из 3",
            style = editorialNumberStyle().copy(
                fontFamily = design.font,
                fontWeight = FontWeight.Normal,
                fontSize = 12.5.sp,
                letterSpacing = 0.sp,
            ),
            color = design.mutedTextColor,
        )
        Spacer(modifier = Modifier.height(6.dp))
        EditorialProgressBar(
            filled = step + 1,
            total = 3,
            fillColor = design.accent,
            trackColor = design.trackColor,
            height = 3.dp,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = heading,
            style = TextStyle(
                fontFamily = design.font,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.sp,
            ),
            color = design.foregroundColor,
        )
    }
}

@Composable
internal fun EditorialAddEditBottomBar(
    step: Int,
    onBackOrCancel: () -> Unit,
    onNextOrSave: () -> Unit,
) {
    val design = LocalAppDesign.current
    val smoothPhysics = LocalSmoothPhysics.current
    val shape = RoundedCornerShape(design.cardRadius)
    val nextInteraction = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(design.backgroundColor)
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
        ) {
            OutlinedButton(
                onClick = onBackOrCancel,
                shape = shape,
                border = BorderStroke(1.dp, design.dividerColor),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp),
            ) {
                Text(
                    text = if (step == 0) "Отмена" else "Назад",
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = design.foregroundColor,
                )
            }
            Button(
                onClick = onNextOrSave,
                interactionSource = nextInteraction,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = design.accent,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
                    .springPressScale(
                        interactionSource = nextInteraction,
                        enabled = smoothPhysics,
                        pressedScale = 0.96f,
                    )
                    .testTag("step_next_button"),
            ) {
                Text(
                    text = if (step < 2) "Далее" else "Сохранить",
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        letterSpacing = 0.sp,
                    ),
                )
            }
        }
    }
}

@Composable
internal fun EditorialAddEditBody(
    isEdit: Boolean,
    step: Int,
    title: String,
    titleError: Boolean,
    onTitleChange: (String) -> Unit,
    status: BookStatus,
    onStatusChange: (BookStatus) -> Unit,
    format: BookFormat,
    onFormatRequest: (BookFormat) -> Unit,
    countVolumes: Boolean,
    onCountVolumesChange: (Boolean) -> Unit,
    isOngoing: Boolean,
    onOngoingChange: (Boolean) -> Unit,
    manualWordsText: String,
    onManualWordsChange: (String) -> Unit,
    manualVolumesText: String,
    onManualVolumesChange: (String) -> Unit,
    totalVolumesText: String,
    onTotalVolumesChange: (String) -> Unit,
    manualWebChaptersText: String,
    onManualWebChaptersChange: (String) -> Unit,
    totalWebChaptersText: String,
    onTotalWebChaptersChange: (String) -> Unit,
    useDetailedVolumes: Boolean,
    onToggleDetailedVolumes: (Boolean) -> Unit,
    volumeRows: List<EditableVolumeRow>,
    addVolumeNumText: String,
    onAddVolumeNumChange: (String) -> Unit,
    addVolumeWordsText: String,
    onAddVolumeWordsChange: (String) -> Unit,
    addVolumeError: String?,
    onQuickAddVolume: () -> Unit,
    onRemoveVolumeRow: (Int) -> Unit,
    useDetailedChapters: Boolean,
    onToggleDetailedChapters: (Boolean) -> Unit,
    chapterRows: List<EditableChapterRow>,
    rangeFromText: String,
    onRangeFromChange: (String) -> Unit,
    rangeToText: String,
    onRangeToChange: (String) -> Unit,
    rangeWordsText: String,
    onRangeWordsChange: (String) -> Unit,
    addRangeError: String?,
    onAddRange: () -> Unit,
    singleChapterNumText: String,
    onSingleChapterNumChange: (String) -> Unit,
    singleChapterWordsText: String,
    onSingleChapterWordsChange: (String) -> Unit,
    addSingleChapterError: String?,
    onAddSingleChapter: () -> Unit,
    onRemoveChapterRow: (Int) -> Unit,
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 560.dp)
            .verticalScroll(scrollState)
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (isEdit) {
            EditorialStep1TitleAndStatus(
                title = title,
                titleError = titleError,
                onTitleChange = onTitleChange,
                status = status,
                onStatusChange = onStatusChange,
            )
            Column {
                EditorialSectionLabel(text = "Формат", bottomPadding = 6.dp)
                EditorialStep2Format(
                    format = format,
                    onFormatRequest = onFormatRequest,
                    countVolumes = countVolumes,
                    onCountVolumesChange = onCountVolumesChange,
                )
            }
            Column {
                EditorialSectionLabel(text = "Данные", bottomPadding = 6.dp)
                EditorialStep3Data(
                    format = format,
                    countVolumes = countVolumes,
                    isOngoing = isOngoing,
                    onOngoingChange = onOngoingChange,
                    manualWordsText = manualWordsText,
                    onManualWordsChange = onManualWordsChange,
                    manualVolumesText = manualVolumesText,
                    onManualVolumesChange = onManualVolumesChange,
                    totalVolumesText = totalVolumesText,
                    onTotalVolumesChange = onTotalVolumesChange,
                    manualWebChaptersText = manualWebChaptersText,
                    onManualWebChaptersChange = onManualWebChaptersChange,
                    totalWebChaptersText = totalWebChaptersText,
                    onTotalWebChaptersChange = onTotalWebChaptersChange,
                    useDetailedVolumes = useDetailedVolumes,
                    onToggleDetailedVolumes = onToggleDetailedVolumes,
                    volumeRows = volumeRows,
                    addVolumeNumText = addVolumeNumText,
                    onAddVolumeNumChange = onAddVolumeNumChange,
                    addVolumeWordsText = addVolumeWordsText,
                    onAddVolumeWordsChange = onAddVolumeWordsChange,
                    addVolumeError = addVolumeError,
                    onQuickAddVolume = onQuickAddVolume,
                    onRemoveVolumeRow = onRemoveVolumeRow,
                    useDetailedChapters = useDetailedChapters,
                    onToggleDetailedChapters = onToggleDetailedChapters,
                    chapterRows = chapterRows,
                    rangeFromText = rangeFromText,
                    onRangeFromChange = onRangeFromChange,
                    rangeToText = rangeToText,
                    onRangeToChange = onRangeToChange,
                    rangeWordsText = rangeWordsText,
                    onRangeWordsChange = onRangeWordsChange,
                    addRangeError = addRangeError,
                    onAddRange = onAddRange,
                    singleChapterNumText = singleChapterNumText,
                    onSingleChapterNumChange = onSingleChapterNumChange,
                    singleChapterWordsText = singleChapterWordsText,
                    onSingleChapterWordsChange = onSingleChapterWordsChange,
                    addSingleChapterError = addSingleChapterError,
                    onAddSingleChapter = onAddSingleChapter,
                    onRemoveChapterRow = onRemoveChapterRow,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            when (step) {
                0 -> EditorialStep1TitleAndStatus(
                    title = title,
                    titleError = titleError,
                    onTitleChange = onTitleChange,
                    status = status,
                    onStatusChange = onStatusChange,
                )
                1 -> EditorialStep2Format(
                    format = format,
                    onFormatRequest = onFormatRequest,
                    countVolumes = countVolumes,
                    onCountVolumesChange = onCountVolumesChange,
                )
                else -> EditorialStep3Data(
                    format = format,
                    countVolumes = countVolumes,
                    isOngoing = isOngoing,
                    onOngoingChange = onOngoingChange,
                    manualWordsText = manualWordsText,
                    onManualWordsChange = onManualWordsChange,
                    manualVolumesText = manualVolumesText,
                    onManualVolumesChange = onManualVolumesChange,
                    totalVolumesText = totalVolumesText,
                    onTotalVolumesChange = onTotalVolumesChange,
                    manualWebChaptersText = manualWebChaptersText,
                    onManualWebChaptersChange = onManualWebChaptersChange,
                    totalWebChaptersText = totalWebChaptersText,
                    onTotalWebChaptersChange = onTotalWebChaptersChange,
                    useDetailedVolumes = useDetailedVolumes,
                    onToggleDetailedVolumes = onToggleDetailedVolumes,
                    volumeRows = volumeRows,
                    addVolumeNumText = addVolumeNumText,
                    onAddVolumeNumChange = onAddVolumeNumChange,
                    addVolumeWordsText = addVolumeWordsText,
                    onAddVolumeWordsChange = onAddVolumeWordsChange,
                    addVolumeError = addVolumeError,
                    onQuickAddVolume = onQuickAddVolume,
                    onRemoveVolumeRow = onRemoveVolumeRow,
                    useDetailedChapters = useDetailedChapters,
                    onToggleDetailedChapters = onToggleDetailedChapters,
                    chapterRows = chapterRows,
                    rangeFromText = rangeFromText,
                    onRangeFromChange = onRangeFromChange,
                    rangeToText = rangeToText,
                    onRangeToChange = onRangeToChange,
                    rangeWordsText = rangeWordsText,
                    onRangeWordsChange = onRangeWordsChange,
                    addRangeError = addRangeError,
                    onAddRange = onAddRange,
                    singleChapterNumText = singleChapterNumText,
                    onSingleChapterNumChange = onSingleChapterNumChange,
                    singleChapterWordsText = singleChapterWordsText,
                    onSingleChapterWordsChange = onSingleChapterWordsChange,
                    addSingleChapterError = addSingleChapterError,
                    onAddSingleChapter = onAddSingleChapter,
                    onRemoveChapterRow = onRemoveChapterRow,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorialStep1TitleAndStatus(
    title: String,
    titleError: Boolean,
    onTitleChange: (String) -> Unit,
    status: BookStatus,
    onStatusChange: (BookStatus) -> Unit,
) {
    val design = LocalAppDesign.current
    val chipShape = RoundedCornerShape(design.cardRadius)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            EditorialLabeledField(
                label = "Название",
                value = title,
                onValueChange = onTitleChange,
                placeholder = "Например: Re:Zero, Повелитель тайн",
                capitalization = KeyboardCapitalization.Sentences,
                isError = titleError,
                testTag = "input_book_title",
            )
            if (titleError) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Введите название",
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = design.statusColor(BookStatus.DROPPED),
                )
            }
        }

        Column {
            EditorialSectionLabel(text = "Статус", bottomPadding = 6.dp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BookStatus.entries.forEach { s ->
                    val isSelected = status == s
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .testTag("status_chip_${s.name.lowercase()}")
                            .semantics { selected = isSelected }
                            .heightIn(min = 48.dp)
                            .clip(chipShape)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) design.foregroundColor else design.dividerColor,
                                shape = chipShape,
                            )
                            .clickable(
                                role = Role.RadioButton,
                                onClick = { onStatusChange(s) },
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = s.label,
                            style = TextStyle(
                                fontFamily = design.font,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                letterSpacing = 0.sp,
                            ),
                            color = if (isSelected) design.foregroundColor else design.mutedTextColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialStep2Format(
    format: BookFormat,
    onFormatRequest: (BookFormat) -> Unit,
    countVolumes: Boolean,
    onCountVolumesChange: (Boolean) -> Unit,
) {
    val design = LocalAppDesign.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            EditorialHairlineDivider()
            BookFormat.entries.forEach { fmt ->
                val isSelected = format == fmt
                val titleText = when (fmt) {
                    BookFormat.SERIES -> "Серия"
                    BookFormat.WEB -> "Веб"
                    BookFormat.SINGLE -> "Одиночный том"
                }
                val subtitleText = when (fmt) {
                    BookFormat.SERIES -> "Книги по томам"
                    BookFormat.WEB -> "Главы по диапазонам"
                    BookFormat.SINGLE -> "Одна книга"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("format_radio_${fmt.name.lowercase()}")
                        .semantics { selected = isSelected }
                        .clickable(
                            role = Role.RadioButton,
                            onClick = { onFormatRequest(fmt) },
                        )
                        .padding(vertical = 13.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) design.accent else androidx.compose.ui.graphics.Color.Transparent)
                                .border(
                                    width = 1.5.dp,
                                    color = if (isSelected) design.accent else design.mutedTextColor,
                                    shape = CircleShape,
                                ),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = titleText,
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.foregroundColor,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitleText,
                        style = TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.sp,
                        ),
                        color = design.mutedTextColor,
                        modifier = Modifier.padding(start = 20.dp),
                    )
                }
                EditorialHairlineDivider()
            }
        }

        if (format != BookFormat.WEB) {
            EditorialSwitchRow(
                title = "Учитывать тома",
                subtitle = "Показывать количество прочитанных томов",
                checked = countVolumes,
                onCheckedChange = onCountVolumesChange,
            )
        }
    }
}

@Composable
private fun EditorialStep3Data(
    format: BookFormat,
    countVolumes: Boolean,
    isOngoing: Boolean,
    onOngoingChange: (Boolean) -> Unit,
    manualWordsText: String,
    onManualWordsChange: (String) -> Unit,
    manualVolumesText: String,
    onManualVolumesChange: (String) -> Unit,
    totalVolumesText: String,
    onTotalVolumesChange: (String) -> Unit,
    manualWebChaptersText: String,
    onManualWebChaptersChange: (String) -> Unit,
    totalWebChaptersText: String,
    onTotalWebChaptersChange: (String) -> Unit,
    useDetailedVolumes: Boolean,
    onToggleDetailedVolumes: (Boolean) -> Unit,
    volumeRows: List<EditableVolumeRow>,
    addVolumeNumText: String,
    onAddVolumeNumChange: (String) -> Unit,
    addVolumeWordsText: String,
    onAddVolumeWordsChange: (String) -> Unit,
    addVolumeError: String?,
    onQuickAddVolume: () -> Unit,
    onRemoveVolumeRow: (Int) -> Unit,
    useDetailedChapters: Boolean,
    onToggleDetailedChapters: (Boolean) -> Unit,
    chapterRows: List<EditableChapterRow>,
    rangeFromText: String,
    onRangeFromChange: (String) -> Unit,
    rangeToText: String,
    onRangeToChange: (String) -> Unit,
    rangeWordsText: String,
    onRangeWordsChange: (String) -> Unit,
    addRangeError: String?,
    onAddRange: () -> Unit,
    singleChapterNumText: String,
    onSingleChapterNumChange: (String) -> Unit,
    singleChapterWordsText: String,
    onSingleChapterWordsChange: (String) -> Unit,
    addSingleChapterError: String?,
    onAddSingleChapter: () -> Unit,
    onRemoveChapterRow: (Int) -> Unit,
) {
    val design = LocalAppDesign.current
    val buttonShape = RoundedCornerShape(design.cardRadius)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        when (format) {
            BookFormat.SINGLE -> {
                EditorialLabeledField(
                    label = "Прочитано слов",
                    value = manualWordsText,
                    onValueChange = { raw -> onManualWordsChange(raw.filter { it.isDigit() }) },
                    placeholder = "38627",
                    keyboardType = KeyboardType.Number,
                    isNumber = true,
                    testTag = "input_manual_words",
                )
            }

            BookFormat.SERIES -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    EditorialHairlineDivider()
                    EditorialSwitchRow(
                        title = "Расчёт по томам",
                        subtitle = "Слова по каждому тому",
                        checked = useDetailedVolumes,
                        onCheckedChange = onToggleDetailedVolumes,
                        testTag = "switch_detailed_volumes",
                    )
                    EditorialHairlineDivider()

                    if (useDetailedVolumes && volumeRows.isNotEmpty()) {
                        volumeRows.forEachIndexed { idx, row ->
                            val w = row.wordsText.toIntOrNull() ?: 0
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                            ) {
                                Text(
                                    text = "Том ${row.volumeText}",
                                    style = editorialNumberStyle().copy(
                                        fontFamily = design.font,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 15.sp,
                                        letterSpacing = 0.sp,
                                    ),
                                    color = design.foregroundColor,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${fmtNum(w)} сл.",
                                    style = editorialNumberStyle().copy(
                                        fontFamily = design.font,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 15.sp,
                                        letterSpacing = 0.sp,
                                    ),
                                    color = design.mutedTextColor,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(
                                            role = Role.Button,
                                            onClick = { onRemoveVolumeRow(idx) },
                                        ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Убрать том",
                                        tint = design.mutedTextColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            EditorialHairlineDivider()
                        }
                    }
                }

                if (useDetailedVolumes) {
                    if (volumeRows.isEmpty()) {
                        Text(
                            text = "Томов пока нет",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.5.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        EditorialLabeledField(
                            label = "Том №",
                            value = addVolumeNumText,
                            onValueChange = { raw ->
                                onAddVolumeNumChange(raw.filter { it.isDigit() || it == '.' || it == ',' })
                            },
                            placeholder = (volumeRows.size + 1).toString(),
                            keyboardType = KeyboardType.Decimal,
                            isNumber = true,
                            modifier = Modifier.weight(0.9f),
                        )
                        EditorialLabeledField(
                            label = "Слов",
                            value = addVolumeWordsText,
                            onValueChange = { raw -> onAddVolumeWordsChange(raw.filter { it.isDigit() }) },
                            placeholder = "45000",
                            keyboardType = KeyboardType.Number,
                            isNumber = true,
                            modifier = Modifier.weight(1.4f),
                        )
                    }

                    if (addVolumeError != null) {
                        Text(
                            text = addVolumeError,
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.5.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.statusColor(BookStatus.DROPPED),
                        )
                    }

                    OutlinedButton(
                        onClick = onQuickAddVolume,
                        shape = buttonShape,
                        border = BorderStroke(1.dp, design.dividerColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("button_add_volume"),
                    ) {
                        Text(
                            text = "Добавить",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.accent,
                        )
                    }
                } else {
                    EditorialLabeledField(
                        label = "Прочитано слов",
                        value = manualWordsText,
                        onValueChange = { raw -> onManualWordsChange(raw.filter { it.isDigit() }) },
                        placeholder = "412300",
                        keyboardType = KeyboardType.Number,
                        isNumber = true,
                        testTag = "input_manual_words",
                    )
                    if (countVolumes) {
                        EditorialLabeledField(
                            label = "Прочитано томов",
                            value = manualVolumesText,
                            onValueChange = { raw -> onManualVolumesChange(raw.filter { it.isDigit() }) },
                            placeholder = "13",
                            keyboardType = KeyboardType.Number,
                            isNumber = true,
                            testTag = "input_manual_volumes",
                        )
                    }
                }

                if (countVolumes) {
                    EditorialHairlineDivider()
                    EditorialSwitchRow(
                        title = "Онгоинг",
                        subtitle = "Общее число неизвестно, на карточке будет «?»",
                        checked = isOngoing,
                        onCheckedChange = onOngoingChange,
                    )
                    EditorialHairlineDivider()

                    if (!isOngoing) {
                        EditorialLabeledField(
                            label = "Всего томов (необязательно)",
                            value = totalVolumesText,
                            onValueChange = { raw -> onTotalVolumesChange(raw.filter { it.isDigit() }) },
                            placeholder = "11",
                            keyboardType = KeyboardType.Number,
                            isNumber = true,
                            testTag = "input_total_volumes",
                        )
                    }
                }

                val sumWords = if (useDetailedVolumes) {
                    volumeRows.sumOf { it.wordsText.toIntOrNull() ?: 0 }
                } else {
                    manualWordsText.toIntOrNull() ?: 0
                }
                val sumVols = if (useDetailedVolumes) {
                    volumeRows.size
                } else {
                    manualVolumesText.toIntOrNull() ?: 0
                }
                val seriesSummaryText = if (countVolumes) {
                    "Всего ${fmtNum(sumWords)} слов, $sumVols ${plural(sumVols, "том", "тома", "томов")}"
                } else {
                    "Всего ${fmtNum(sumWords)} слов"
                }
                Text(
                    text = seriesSummaryText,
                    style = editorialNumberStyle().copy(
                        fontFamily = design.font,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = design.mutedTextColor,
                )
            }

            BookFormat.WEB -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    EditorialHairlineDivider()
                    EditorialSwitchRow(
                        title = "Расчёт по главам и диапазонам",
                        subtitle = "Диапазоны глав",
                        checked = useDetailedChapters,
                        onCheckedChange = onToggleDetailedChapters,
                        testTag = "switch_detailed_chapters",
                    )
                    EditorialHairlineDivider()

                    if (useDetailedChapters && chapterRows.isNotEmpty()) {
                        chapterRows.forEachIndexed { idx, row ->
                            val label = if (row.endChapter > row.startChapter) {
                                "${row.startChapter}–${row.endChapter} гл."
                            } else {
                                "${row.startChapter} гл."
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = editorialNumberStyle().copy(
                                        fontFamily = design.font,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 15.sp,
                                        letterSpacing = 0.sp,
                                    ),
                                    color = design.foregroundColor,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${fmtNum(row.words)} сл.",
                                    style = editorialNumberStyle().copy(
                                        fontFamily = design.font,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 15.sp,
                                        letterSpacing = 0.sp,
                                    ),
                                    color = design.mutedTextColor,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(
                                            role = Role.Button,
                                            onClick = { onRemoveChapterRow(idx) },
                                        ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Убрать запись",
                                        tint = design.mutedTextColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            EditorialHairlineDivider()
                        }
                    }
                }

                if (useDetailedChapters) {
                    if (chapterRows.isEmpty()) {
                        Text(
                            text = "Диапазонов пока нет",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.5.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        EditorialLabeledField(
                            label = "С главы",
                            value = rangeFromText,
                            onValueChange = { raw -> onRangeFromChange(raw.filter { it.isDigit() }) },
                            placeholder = "1",
                            keyboardType = KeyboardType.Number,
                            isNumber = true,
                            modifier = Modifier.weight(1f),
                            testTag = "input_range_from",
                        )
                        EditorialLabeledField(
                            label = "По главу",
                            value = rangeToText,
                            onValueChange = { raw -> onRangeToChange(raw.filter { it.isDigit() }) },
                            placeholder = "87",
                            keyboardType = KeyboardType.Number,
                            isNumber = true,
                            modifier = Modifier.weight(1f),
                            testTag = "input_range_to",
                        )
                    }
                    EditorialLabeledField(
                        label = "Слов",
                        value = rangeWordsText,
                        onValueChange = { raw -> onRangeWordsChange(raw.filter { it.isDigit() }) },
                        placeholder = "203971",
                        keyboardType = KeyboardType.Number,
                        isNumber = true,
                        testTag = "input_range_words",
                    )

                    if (addRangeError != null) {
                        Text(
                            text = addRangeError,
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.5.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.statusColor(BookStatus.DROPPED),
                        )
                    }

                    OutlinedButton(
                        onClick = onAddRange,
                        shape = buttonShape,
                        border = BorderStroke(1.dp, design.dividerColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("button_add_range"),
                    ) {
                        Text(
                            text = "Добавить",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.accent,
                        )
                    }

                    EditorialHairlineDivider()

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        EditorialLabeledField(
                            label = "Глава №",
                            value = singleChapterNumText,
                            onValueChange = { raw -> onSingleChapterNumChange(raw.filter { it.isDigit() }) },
                            placeholder = "101",
                            keyboardType = KeyboardType.Number,
                            isNumber = true,
                            modifier = Modifier.weight(1f),
                            testTag = "input_single_chapter_num",
                        )
                        EditorialLabeledField(
                            label = "Слов",
                            value = singleChapterWordsText,
                            onValueChange = { raw -> onSingleChapterWordsChange(raw.filter { it.isDigit() }) },
                            placeholder = "2450",
                            keyboardType = KeyboardType.Number,
                            isNumber = true,
                            modifier = Modifier.weight(1.4f),
                            testTag = "input_single_chapter_words",
                        )
                    }

                    if (addSingleChapterError != null) {
                        Text(
                            text = addSingleChapterError,
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.5.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.statusColor(BookStatus.DROPPED),
                        )
                    }

                    OutlinedButton(
                        onClick = onAddSingleChapter,
                        shape = buttonShape,
                        border = BorderStroke(1.dp, design.dividerColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("button_add_single_chapter"),
                    ) {
                        Text(
                            text = "Добавить главу",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.accent,
                        )
                    }
                } else {
                    EditorialLabeledField(
                        label = "Прочитано слов",
                        value = manualWordsText,
                        onValueChange = { raw -> onManualWordsChange(raw.filter { it.isDigit() }) },
                        placeholder = "203971",
                        keyboardType = KeyboardType.Number,
                        isNumber = true,
                        testTag = "input_manual_words",
                    )
                    EditorialLabeledField(
                        label = "Прочитано глав",
                        value = manualWebChaptersText,
                        onValueChange = { raw -> onManualWebChaptersChange(raw.filter { it.isDigit() }) },
                        placeholder = "296",
                        keyboardType = KeyboardType.Number,
                        isNumber = true,
                        testTag = "input_manual_web_chapters",
                    )
                }

                EditorialHairlineDivider()
                EditorialSwitchRow(
                    title = "Онгоинг",
                    subtitle = "Общее число неизвестно, на карточке будет «?»",
                    checked = isOngoing,
                    onCheckedChange = onOngoingChange,
                )
                EditorialHairlineDivider()

                if (!isOngoing) {
                    EditorialLabeledField(
                        label = "Всего глав (необязательно)",
                        value = totalWebChaptersText,
                        onValueChange = { raw -> onTotalWebChaptersChange(raw.filter { it.isDigit() }) },
                        placeholder = "1432",
                        keyboardType = KeyboardType.Number,
                        isNumber = true,
                        testTag = "input_total_web_chapters",
                    )
                }

                val totalChWords = if (useDetailedChapters) {
                    chapterRows.sumOf { it.words }
                } else {
                    manualWordsText.toIntOrNull() ?: 0
                }
                val uniqueChaps = if (useDetailedChapters) {
                    BookItem.countUniqueChapters(
                        chapterRows.map { ChapterEntry(startChapter = it.startChapter, endChapter = it.endChapter, wordCount = it.words) },
                    )
                } else {
                    manualWebChaptersText.toIntOrNull() ?: 0
                }
                Text(
                    text = "Всего ${fmtNum(totalChWords)} слов, $uniqueChaps ${plural(uniqueChaps, "глава", "главы", "глав")}",
                    style = editorialNumberStyle().copy(
                        fontFamily = design.font,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = design.mutedTextColor,
                )
            }
        }
    }
}

@Composable
private fun EditorialSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    val design = LocalAppDesign.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = design.font,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    letterSpacing = 0.sp,
                ),
                color = design.foregroundColor,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = design.font,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.5.sp,
                    letterSpacing = 0.sp,
                ),
                color = design.mutedTextColor,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        EditorialSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        )
    }
}

@Composable
internal fun EditorialLabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    keyboardType: KeyboardType = KeyboardType.Text,
    isNumber: Boolean = false,
    isError: Boolean = false,
    showLabel: Boolean = true,
    focusRequester: FocusRequester? = null,
    testTag: String? = null,
) {
    val design = LocalAppDesign.current
    val shape = RoundedCornerShape(design.cardRadius)
    var focused by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showLabel && label.isNotEmpty()) {
            EditorialSectionLabel(text = label, bottomPadding = 6.dp)
        }
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(design.cardColor)
                .border(
                    width = 1.dp,
                    color = when {
                        isError -> design.droppedColor
                        focused -> design.accent
                        else -> design.dividerColor
                    },
                    shape = shape,
                )
                .padding(horizontal = 12.dp, vertical = 11.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = (if (isNumber) editorialNumberStyle() else TextStyle()).copy(
                        fontFamily = design.font,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = design.mutedTextColor,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = (if (isNumber) editorialNumberStyle() else TextStyle()).copy(
                    fontFamily = design.font,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    letterSpacing = 0.sp,
                    color = design.foregroundColor,
                ),
                cursorBrush = SolidColor(design.accent),
                keyboardOptions = KeyboardOptions(
                    capitalization = capitalization,
                    keyboardType = keyboardType,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
                    .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                    .let { if (testTag != null) it.testTag(testTag) else it },
            )
        }
    }
}
