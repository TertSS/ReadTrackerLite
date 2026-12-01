package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.model.ChapterEntry
import com.example.data.model.VolumeEntry
import com.example.ui.components.AppHeaderBar
import com.example.ui.components.BoxedIconButton
import com.example.ui.components.EditorialDialog
import com.example.ui.components.PhysicsVerticalOverscrollContainer
import com.example.ui.components.SectionLabel
import com.example.ui.components.StyledCardContainer
import com.example.ui.components.fmtNum
import com.example.ui.components.fmtVolumeNum
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalSmoothPhysics
import com.example.ui.theme.NumberTextStyle
import com.example.ui.theme.editorialMonoStyle
import com.example.ui.theme.noAiWeight
import kotlinx.coroutines.launch
import java.util.UUID

internal data class EditableVolumeRow(
    val key: String = UUID.randomUUID().toString(),
    val volumeText: String,
    val wordsText: String,
)

internal data class EditableChapterRow(
    val key: String = UUID.randomUUID().toString(),
    val startChapter: Int,
    val endChapter: Int,
    val words: Int,
) {
    fun displayLabel(): String = if (endChapter > startChapter) {
        "Главы $startChapter–$endChapter"
    } else {
        "Глава $startChapter"
    }
}

private val stepTitles = listOf("Тайтл и статус", "Данные")
private val EditorEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

@Composable
fun AddEditBookScreen(
    existingBook: BookItem?,
    centeredTitle: Boolean,
    onCancel: () -> Unit,
    onSaveBook: (BookItem) -> Unit,
) {
    val design = LocalAppDesign.current
    val smoothPhysics = LocalSmoothPhysics.current
    val isEdit = existingBook != null
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) }

    var title by remember(existingBook?.id) { mutableStateOf(existingBook?.title ?: "") }
    var titleError by remember { mutableStateOf(false) }
    var status by remember(existingBook?.id, design.isNoAi) {
        mutableStateOf(existingBook?.status ?: if (design.isNoAi) BookStatus.READING else BookStatus.PLANNED)
    }
    var format by remember(existingBook?.id) { mutableStateOf(existingBook?.format ?: BookFormat.SERIES) }
    var countVolumes by remember(existingBook?.id) { mutableStateOf(existingBook?.countVolumes ?: true) }
    var isOngoing by remember(existingBook?.id) { mutableStateOf(existingBook?.isOngoing ?: false) }

    var manualWordsText by remember(existingBook?.id) {
        mutableStateOf((existingBook?.manualWords ?: 0).takeIf { it > 0 }?.toString() ?: "")
    }
    var manualVolumesText by remember(existingBook?.id) {
        mutableStateOf(
            when {
                existingBook != null -> existingBook.manualVolumes.toString()
                format == BookFormat.SINGLE -> "1"
                else -> "0"
            },
        )
    }
    var totalVolumesText by remember(existingBook?.id) {
        mutableStateOf(existingBook?.totalVolumes?.toString() ?: "")
    }
    var manualWebChaptersText by remember(existingBook?.id) {
        mutableStateOf((existingBook?.manualWebChapters ?: 0).toString())
    }
    var totalWebChaptersText by remember(existingBook?.id) {
        mutableStateOf(existingBook?.totalWebChapters?.toString() ?: "")
    }

    var useDetailedVolumes by remember(existingBook?.id, design.isNoAi) {
        mutableStateOf(
            if (existingBook != null) {
                existingBook.useDetailedVolumes && existingBook.format == BookFormat.SERIES
            } else {
                design.isNoAi
            },
        )
    }
    var useDetailedChapters by remember(existingBook?.id, design.isNoAi) {
        mutableStateOf(
            if (existingBook != null) {
                existingBook.useDetailedChapters && existingBook.format == BookFormat.WEB
            } else {
                design.isNoAi
            },
        )
    }

    val volumeRows = remember(existingBook?.id, design.isNoAi) {
        mutableStateListOf<EditableVolumeRow>().apply {
            if (existingBook != null && existingBook.volumeEntries.isNotEmpty()) {
                existingBook.volumeEntries.forEach {
                    add(
                        EditableVolumeRow(
                            volumeText = fmtVolumeNum(it.volumeNumber),
                            wordsText = it.wordCount.takeIf { w -> w > 0 }?.toString() ?: "",
                        ),
                    )
                }
            } else if (!design.isNoAi) {
                add(EditableVolumeRow(volumeText = "1", wordsText = ""))
            }
        }
    }

    val chapterRows = remember(existingBook?.id) {
        mutableStateListOf<EditableChapterRow>().apply {
            if (existingBook != null && existingBook.chapterEntries.isNotEmpty()) {
                existingBook.chapterEntries.forEach {
                    add(
                        EditableChapterRow(
                            startChapter = it.startChapter,
                            endChapter = it.endChapter,
                            words = it.wordCount,
                        ),
                    )
                }
            }
        }
    }

    // Inputs for adding range or single chapter in Web detailed mode, and quick-add volumes in No AI mode
    var addVolumeNumText by remember { mutableStateOf("") }
    var addVolumeWordsText by remember { mutableStateOf("") }
    var addVolumeError by remember { mutableStateOf<String?>(null) }
    var rangeFromText by remember { mutableStateOf("") }
    var rangeToText by remember { mutableStateOf("") }
    var rangeWordsText by remember { mutableStateOf("") }
    var addRangeError by remember { mutableStateOf<String?>(null) }
    var singleChapterNumText by remember { mutableStateOf("") }
    var singleChapterWordsText by remember { mutableStateOf("") }
    var addSingleChapterError by remember { mutableStateOf<String?>(null) }

    var pendingFormatChange by remember { mutableStateOf<BookFormat?>(null) }

    fun hasEnteredProgress(): Boolean {
        val w = manualWordsText.toIntOrNull() ?: 0
        val v = if (format == BookFormat.SINGLE) 0 else (manualVolumesText.toIntOrNull() ?: 0)
        val wc = manualWebChaptersText.toIntOrNull() ?: 0
        val tv = if (design.isNoAi) (totalVolumesText.toIntOrNull() ?: 0) else 0
        val tw = if (design.isNoAi) (totalWebChaptersText.toIntOrNull() ?: 0) else 0
        val volHasWords = volumeRows.any { (it.wordsText.toIntOrNull() ?: 0) > 0 }
        val chHasData = chapterRows.isNotEmpty()
        return w > 0 || v > 0 || wc > 0 || tv > 0 || tw > 0 || volHasWords || chHasData
    }

    fun applyFormat(newFormat: BookFormat, resetEnteredData: Boolean = false) {
        format = newFormat
        if (resetEnteredData) {
            manualWordsText = ""
            manualVolumesText = if (newFormat == BookFormat.SINGLE) "1" else "0"
            totalVolumesText = ""
            manualWebChaptersText = "0"
            totalWebChaptersText = ""
            volumeRows.clear()
            chapterRows.clear()
            isOngoing = false
            addVolumeNumText = ""
            addVolumeWordsText = ""
            addVolumeError = null
            rangeFromText = ""
            rangeToText = ""
            rangeWordsText = ""
            addRangeError = null
            singleChapterNumText = ""
            singleChapterWordsText = ""
            addSingleChapterError = null
        }
        when (newFormat) {
            BookFormat.SERIES -> {
                countVolumes = true
                useDetailedChapters = false
                if (design.isNoAi) useDetailedVolumes = true
            }
            BookFormat.WEB -> {
                countVolumes = false
                useDetailedVolumes = false
                if (design.isNoAi) useDetailedChapters = true
            }
            BookFormat.SINGLE -> {
                countVolumes = true
                useDetailedVolumes = false
                useDetailedChapters = false
                if ((manualVolumesText.toIntOrNull() ?: 0) == 0) {
                    manualVolumesText = "1"
                }
            }
        }
    }

    fun requestFormatChange(target: BookFormat) {
        if (target == format) return
        if (hasEnteredProgress()) {
            pendingFormatChange = target
        } else {
            applyFormat(target)
        }
    }

    fun showError(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun validateAndSave() {
        if (design.isNoAi && title.trim().isEmpty()) {
            titleError = true
            step = 0
            return
        }
        val cleanTitle = title.trim().ifEmpty { "Без названия" }
        if (format == BookFormat.WEB) {
            val readChaps = if (useDetailedChapters) {
                BookItem.countUniqueChapters(
                    chapterRows.map { ChapterEntry(startChapter = it.startChapter, endChapter = it.endChapter, wordCount = it.words) },
                )
            } else {
                manualWebChaptersText.toIntOrNull() ?: 0
            }
            val totalChaps = if (isOngoing) null else totalWebChaptersText.toIntOrNull()?.takeIf { it > 0 }
            if (totalChaps != null && readChaps > totalChaps) {
                showError("Прочитано глав больше, чем указано всего глав")
                return
            }
            val totalWords = if (useDetailedChapters) {
                chapterRows.sumOf { it.words }
            } else {
                manualWordsText.toIntOrNull() ?: 0
            }
            val now = System.currentTimeMillis()
            val book = BookItem(
                id = existingBook?.id ?: now.toString(),
                title = cleanTitle,
                status = status,
                format = BookFormat.WEB,
                countVolumes = false,
                isOngoing = isOngoing,
                manualWords = totalWords,
                manualVolumes = 0,
                totalVolumes = null,
                manualWebChapters = readChaps,
                totalWebChapters = totalChaps,
                useDetailedVolumes = false,
                useDetailedChapters = useDetailedChapters,
                volumeEntries = emptyList(),
                chapterEntries = if (useDetailedChapters) {
                    chapterRows
                        .sortedWith(compareBy<EditableChapterRow> { it.startChapter }.thenBy { it.endChapter })
                        .mapIndexed { idx, row ->
                            ChapterEntry(
                                startChapter = row.startChapter,
                                endChapter = row.endChapter,
                                wordCount = row.words,
                                sortOrder = idx,
                            )
                        }
                } else {
                    emptyList()
                },
                createdAt = existingBook?.createdAt ?: now,
                updatedAt = now,
            )
            onSaveBook(book)
        } else {
            val detailedVols = format == BookFormat.SERIES && useDetailedVolumes
            val currentVols = if (detailedVols) {
                volumeRows.size
            } else {
                manualVolumesText.toIntOrNull() ?: 0
            }
            val totalVols = if (!countVolumes || isOngoing) null else totalVolumesText.toIntOrNull()?.takeIf { it > 0 }
            if (countVolumes && totalVols != null && currentVols > totalVols) {
                showError("Указано томов больше, чем всего томов")
                return
            }
            val parsedVols = if (detailedVols) {
                volumeRows.mapIndexed { idx, row ->
                    VolumeEntry(
                        volumeNumber = row.volumeText.replace(',', '.').toDoubleOrNull() ?: (idx + 1).toDouble(),
                        wordCount = (row.wordsText.toIntOrNull() ?: 0).coerceAtLeast(0),
                    )
                }.sortedBy { it.volumeNumber }
            } else {
                emptyList()
            }
            val totalWords = if (detailedVols) {
                parsedVols.sumOf { it.wordCount }
            } else {
                (manualWordsText.toIntOrNull() ?: 0).coerceAtLeast(0)
            }
            val now = System.currentTimeMillis()
            val book = BookItem(
                id = existingBook?.id ?: now.toString(),
                title = cleanTitle,
                status = status,
                format = format,
                countVolumes = countVolumes,
                isOngoing = isOngoing,
                manualWords = totalWords,
                manualVolumes = currentVols.coerceAtLeast(0),
                totalVolumes = totalVols,
                manualWebChapters = 0,
                totalWebChapters = null,
                useDetailedVolumes = detailedVols,
                useDetailedChapters = false,
                volumeEntries = parsedVols,
                chapterEntries = emptyList(),
                createdAt = existingBook?.createdAt ?: now,
                updatedAt = now,
            )
            onSaveBook(book)
        }
    }

    if ((design.isNoAi || !isEdit) && step > 0) {
        BackHandler { step -= 1 }
    }

    Scaffold(
        containerColor = design.backgroundColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                val useStepper = design.isNoAi || !isEdit
                AppHeaderBar(
                    title = if (design.isNoAi) "" else if (isEdit) "Редактировать" else "Добавить тайтл",
                    centered = centeredTitle,
                    leading = {
                        BoxedIconButton(
                            icon = if (useStepper && step == 0) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (useStepper && step == 0) stringResource(R.string.cd_close) else stringResource(R.string.cd_back),
                            onClick = {
                                if (useStepper && step > 0) {
                                    step -= 1
                                } else {
                                    onCancel()
                                }
                            },
                            testTag = "add_edit_back_button",
                        )
                    },
                    actions = {
                        if (isEdit && !design.isNoAi) {
                            BoxedIconButton(
                                icon = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.cd_save),
                                onClick = ::validateAndSave,
                                testTag = "save_edit_button",
                            )
                        }
                    },
                )
                if (design.isNoAi) {
                    EditorialStepHeader(step = step)
                } else if (!isEdit) {
                    StepIndicatorBar(
                        currentStep = step,
                        smoothPhysics = smoothPhysics,
                        onStepClick = { step = it },
                    )
                }
            }
        },
        bottomBar = {
            if (design.isNoAi || !isEdit) {
                if (design.isNoAi) {
                    EditorialAddEditBottomBar(
                        step = step,
                        onBackOrCancel = {
                            if (step == 0) {
                                onCancel()
                            } else {
                                step -= 1
                            }
                        },
                        onNextOrSave = {
                            when (step) {
                                0 -> {
                                    if (title.trim().isEmpty()) {
                                        titleError = true
                                    } else {
                                        titleError = false
                                        step = 1
                                    }
                                }
                                1 -> step = 2
                                else -> validateAndSave()
                            }
                        },
                    )
                } else {
                    val nextInteraction = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(design.backgroundColor)
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(
                                horizontal = 16.dp,
                                vertical = 12.dp,
                            ),
                    ) {
                        Button(
                            onClick = {
                                if (step < 1) {
                                    step += 1
                                } else {
                                    validateAndSave()
                                }
                            },
                            interactionSource = nextInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = design.accent,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(design.cardRadius),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .height(50.dp)
                                .springPressScale(
                                    interactionSource = nextInteraction,
                                    enabled = smoothPhysics,
                                    pressedScale = 0.97f,
                                )
                                .testTag("step_next_button"),
                        ) {
                            Text(
                                text = if (step < 1) "Далее" else "Добавить",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (step < 1) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        PhysicsVerticalOverscrollContainer(
            enabled = smoothPhysics,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (isEdit && !design.isNoAi) Modifier.imePadding().navigationBarsPadding() else Modifier),
        ) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (design.isNoAi) {
                    EditorialAddEditBody(
                        step = step,
                        title = title,
                        titleError = titleError,
                        onTitleChange = {
                            title = it
                            if (titleError && it.trim().isNotEmpty()) titleError = false
                        },
                        status = status,
                        onStatusChange = { status = it },
                        format = format,
                        onFormatRequest = ::requestFormatChange,
                        countVolumes = countVolumes,
                        onCountVolumesChange = { countVolumes = it },
                        isOngoing = isOngoing,
                        onOngoingChange = { isOngoing = it },
                        manualWordsText = manualWordsText,
                        onManualWordsChange = { manualWordsText = it },
                        manualVolumesText = manualVolumesText,
                        onManualVolumesChange = { manualVolumesText = it },
                        totalVolumesText = totalVolumesText,
                        onTotalVolumesChange = { totalVolumesText = it },
                        manualWebChaptersText = manualWebChaptersText,
                        onManualWebChaptersChange = { manualWebChaptersText = it },
                        totalWebChaptersText = totalWebChaptersText,
                        onTotalWebChaptersChange = { totalWebChaptersText = it },
                        useDetailedVolumes = useDetailedVolumes,
                        onToggleDetailedVolumes = { enabled ->
                            useDetailedVolumes = enabled
                            if (!enabled && volumeRows.isNotEmpty()) {
                                manualWordsText = volumeRows.sumOf { it.wordsText.toIntOrNull() ?: 0 }.toString()
                                manualVolumesText = volumeRows.size.toString()
                            }
                        },
                        volumeRows = volumeRows,
                        addVolumeNumText = addVolumeNumText,
                        onAddVolumeNumChange = {
                            addVolumeNumText = it
                            addVolumeError = null
                        },
                        addVolumeWordsText = addVolumeWordsText,
                        onAddVolumeWordsChange = {
                            addVolumeWordsText = it
                            addVolumeError = null
                        },
                        addVolumeError = addVolumeError,
                        onQuickAddVolume = {
                            val words = addVolumeWordsText.toIntOrNull() ?: 0
                            if (words <= 0) {
                                addVolumeError = "Укажите число слов"
                            } else {
                                val volNum = addVolumeNumText.replace(',', '.').toDoubleOrNull()
                                    ?: (volumeRows.size + 1).toDouble()
                                volumeRows.add(
                                    EditableVolumeRow(
                                        volumeText = fmtVolumeNum(volNum),
                                        wordsText = words.toString(),
                                    ),
                                )
                                volumeRows.sortBy {
                                    it.volumeText.replace(',', '.').toDoubleOrNull() ?: Double.MAX_VALUE
                                }
                                addVolumeNumText = ""
                                addVolumeWordsText = ""
                                addVolumeError = null
                            }
                        },
                        onRemoveVolumeRow = { idx ->
                            if (idx in volumeRows.indices) {
                                volumeRows.removeAt(idx)
                            }
                        },
                        useDetailedChapters = useDetailedChapters,
                        onToggleDetailedChapters = { enabled ->
                            useDetailedChapters = enabled
                            if (!enabled && chapterRows.isNotEmpty()) {
                                manualWordsText = chapterRows.sumOf { it.words }.toString()
                                manualWebChaptersText = BookItem.countUniqueChapters(
                                    chapterRows.map {
                                        ChapterEntry(startChapter = it.startChapter, endChapter = it.endChapter, wordCount = it.words)
                                    },
                                ).toString()
                            }
                        },
                        chapterRows = chapterRows,
                        rangeFromText = rangeFromText,
                        onRangeFromChange = {
                            rangeFromText = it
                            addRangeError = null
                        },
                        rangeToText = rangeToText,
                        onRangeToChange = {
                            rangeToText = it
                            addRangeError = null
                        },
                        rangeWordsText = rangeWordsText,
                        onRangeWordsChange = {
                            rangeWordsText = it
                            addRangeError = null
                        },
                        addRangeError = addRangeError,
                        onAddRange = {
                            val from = rangeFromText.toIntOrNull()
                            val to = rangeToText.toIntOrNull()
                            val words = rangeWordsText.toIntOrNull() ?: 0
                            if (from == null || from < 1 || to == null || to < from || words <= 0) {
                                addRangeError = "Проверьте главы и слова: «с» не больше «по»"
                            } else {
                                chapterRows.add(EditableChapterRow(startChapter = from, endChapter = to, words = words))
                                chapterRows.sortWith(compareBy<EditableChapterRow> { it.startChapter }.thenBy { it.endChapter })
                                rangeFromText = (to + 1).toString()
                                rangeToText = ""
                                rangeWordsText = ""
                                addRangeError = null
                            }
                        },
                        singleChapterNumText = singleChapterNumText,
                        onSingleChapterNumChange = {
                            singleChapterNumText = it
                            addSingleChapterError = null
                        },
                        singleChapterWordsText = singleChapterWordsText,
                        onSingleChapterWordsChange = {
                            singleChapterWordsText = it
                            addSingleChapterError = null
                        },
                        addSingleChapterError = addSingleChapterError,
                        onAddSingleChapter = {
                            val num = singleChapterNumText.toIntOrNull()
                            val words = singleChapterWordsText.toIntOrNull() ?: 0
                            if (num == null || num < 1 || words <= 0) {
                                addSingleChapterError = "Введите номер главы и число слов"
                            } else {
                                chapterRows.add(EditableChapterRow(startChapter = num, endChapter = num, words = words))
                                chapterRows.sortWith(compareBy<EditableChapterRow> { it.startChapter }.thenBy { it.endChapter })
                                singleChapterNumText = (num + 1).toString()
                                singleChapterWordsText = ""
                                addSingleChapterError = null
                            }
                        },
                        onRemoveChapterRow = { idx ->
                            if (idx in chapterRows.indices) {
                                chapterRows.removeAt(idx)
                            }
                        },
                    )
                } else if (isEdit) {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp)
                            .verticalScroll(scrollState)
                            .padding(
                                horizontal = 16.dp,
                                vertical = 14.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        StepTitleSection(
                            title = title,
                            onTitleChange = { title = it },
                        )
                    StepStatusAndFormatSection(
                        status = status,
                        onStatusChange = { status = it },
                        format = format,
                        onFormatRequest = ::requestFormatChange,
                        countVolumes = countVolumes,
                        onCountVolumesChange = { countVolumes = it },
                        smoothPhysics = smoothPhysics,
                    )
                    StepReadingDataSection(
                        format = format,
                        countVolumes = countVolumes,
                        isOngoing = isOngoing,
                        onOngoingChange = { isOngoing = it },
                        manualWordsText = manualWordsText,
                        onManualWordsChange = { manualWordsText = it },
                        manualVolumesText = manualVolumesText,
                        onManualVolumesChange = { manualVolumesText = it },
                        totalVolumesText = totalVolumesText,
                        onTotalVolumesChange = { totalVolumesText = it },
                        manualWebChaptersText = manualWebChaptersText,
                        onManualWebChaptersChange = { manualWebChaptersText = it },
                        totalWebChaptersText = totalWebChaptersText,
                        onTotalWebChaptersChange = { totalWebChaptersText = it },
                        useDetailedVolumes = useDetailedVolumes,
                        onToggleDetailedVolumes = { enabled ->
                            useDetailedVolumes = enabled
                            if (enabled && volumeRows.isEmpty()) {
                                volumeRows.add(EditableVolumeRow(volumeText = "1", wordsText = ""))
                            } else if (!enabled && volumeRows.isNotEmpty()) {
                                manualWordsText = volumeRows.sumOf { it.wordsText.toIntOrNull() ?: 0 }.toString()
                                manualVolumesText = volumeRows.size.toString()
                            }
                        },
                        volumeRows = volumeRows,
                        onAddVolumeRow = {
                            val lastNum = volumeRows.lastOrNull()?.volumeText?.replace(',', '.')?.toDoubleOrNull()
                                ?: volumeRows.size.toDouble()
                            volumeRows.add(
                                EditableVolumeRow(
                                    volumeText = fmtVolumeNum(lastNum + 1.0),
                                    wordsText = "",
                                ),
                            )
                        },
                        onUpdateVolumeRow = { idx, volTxt, wordsTxt ->
                            volumeRows[idx] = volumeRows[idx].copy(volumeText = volTxt, wordsText = wordsTxt)
                        },
                        onRemoveVolumeRow = { idx ->
                            if (volumeRows.size > 1) volumeRows.removeAt(idx)
                        },
                        useDetailedChapters = useDetailedChapters,
                        onToggleDetailedChapters = { enabled ->
                            useDetailedChapters = enabled
                            if (!enabled && chapterRows.isNotEmpty()) {
                                manualWordsText = chapterRows.sumOf { it.words }.toString()
                                manualWebChaptersText = BookItem.countUniqueChapters(
                                    chapterRows.map { ChapterEntry(startChapter = it.startChapter, endChapter = it.endChapter, wordCount = it.words) },
                                ).toString()
                            }
                        },
                        chapterRows = chapterRows,
                        rangeFromText = rangeFromText,
                        onRangeFromChange = { rangeFromText = it },
                        rangeToText = rangeToText,
                        onRangeToChange = { rangeToText = it },
                        rangeWordsText = rangeWordsText,
                        onRangeWordsChange = { rangeWordsText = it },
                        onAddRange = {
                            val from = rangeFromText.toIntOrNull()
                            val to = rangeToText.toIntOrNull()
                            val words = rangeWordsText.toIntOrNull() ?: 0
                            when {
                                from == null || from <= 0 || to == null || to <= 0 ->
                                    showError("Введите корректные номера глав (от и до)")
                                to < from ->
                                    showError("Конечная глава должна быть не меньше начальной")
                                words <= 0 ->
                                    showError("Укажите количество слов в диапазоне")
                                else -> {
                                    chapterRows.add(EditableChapterRow(startChapter = from, endChapter = to, words = words))
                                    rangeFromText = (to + 1).toString()
                                    rangeToText = ""
                                    rangeWordsText = ""
                                }
                            }
                        },
                        singleChapterNumText = singleChapterNumText,
                        onSingleChapterNumChange = { singleChapterNumText = it },
                        singleChapterWordsText = singleChapterWordsText,
                        onSingleChapterWordsChange = { singleChapterWordsText = it },
                        onAddSingleChapter = {
                            val num = singleChapterNumText.toIntOrNull()
                            val words = singleChapterWordsText.toIntOrNull() ?: 0
                            when {
                                num == null || num <= 0 ->
                                    showError("Введите номер главы")
                                words <= 0 ->
                                    showError("Укажите количество слов в главе")
                                else -> {
                                    chapterRows.add(EditableChapterRow(startChapter = num, endChapter = num, words = words))
                                    singleChapterNumText = (num + 1).toString()
                                    singleChapterWordsText = ""
                                }
                            }
                        },
                        onRemoveChapterRow = { idx ->
                            chapterRows.removeAt(idx)
                        },
                        smoothPhysics = smoothPhysics,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    }
                } else {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            if (!smoothPhysics) {
                                ContentTransform(EnterTransition.None, ExitTransition.None)
                            } else {
                                val forward = targetState > initialState
                                (slideInHorizontally(
                                    animationSpec = tween(190, easing = EditorEaseOut),
                                ) { width -> if (forward) (width * 0.18f).toInt() else -(width * 0.18f).toInt() } +
                                    fadeIn(animationSpec = tween(160, easing = EditorEaseOut)))
                                    .togetherWith(
                                        slideOutHorizontally(
                                            animationSpec = tween(145, easing = EditorEaseOut),
                                        ) { width -> if (forward) -(width * 0.12f).toInt() else (width * 0.12f).toInt() } +
                                            fadeOut(animationSpec = tween(120, easing = EditorEaseOut)),
                                    )
                            }
                        },
                        label = "editor_step_transition",
                        modifier = Modifier.fillMaxSize(),
                    ) { currentStep ->
                        val stepScrollState = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 560.dp)
                                .verticalScroll(stepScrollState)
                                .padding(
                                    horizontal = if (design.isNoAi) 20.dp else 16.dp,
                                    vertical = 14.dp,
                                ),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            when (currentStep) {
                                0 -> {
                                    StepTitleSection(
                                        title = title,
                                        onTitleChange = { title = it },
                                    )
                                    StepStatusAndFormatSection(
                                        status = status,
                                        onStatusChange = { status = it },
                                        format = format,
                                        onFormatRequest = ::requestFormatChange,
                                        countVolumes = countVolumes,
                                        onCountVolumesChange = { countVolumes = it },
                                        smoothPhysics = smoothPhysics,
                                    )
                                }
                                else -> StepReadingDataSection(
                                    format = format,
                                    countVolumes = countVolumes,
                                    isOngoing = isOngoing,
                                    onOngoingChange = { isOngoing = it },
                                    manualWordsText = manualWordsText,
                                    onManualWordsChange = { manualWordsText = it },
                                    manualVolumesText = manualVolumesText,
                                    onManualVolumesChange = { manualVolumesText = it },
                                    totalVolumesText = totalVolumesText,
                                    onTotalVolumesChange = { totalVolumesText = it },
                                    manualWebChaptersText = manualWebChaptersText,
                                    onManualWebChaptersChange = { manualWebChaptersText = it },
                                    totalWebChaptersText = totalWebChaptersText,
                                    onTotalWebChaptersChange = { totalWebChaptersText = it },
                                    useDetailedVolumes = useDetailedVolumes,
                                    onToggleDetailedVolumes = { enabled ->
                                        useDetailedVolumes = enabled
                                        if (enabled && volumeRows.isEmpty()) {
                                            volumeRows.add(EditableVolumeRow(volumeText = "1", wordsText = ""))
                                        } else if (!enabled && volumeRows.isNotEmpty()) {
                                            manualWordsText = volumeRows.sumOf { it.wordsText.toIntOrNull() ?: 0 }.toString()
                                            manualVolumesText = volumeRows.size.toString()
                                        }
                                    },
                                    volumeRows = volumeRows,
                                    onAddVolumeRow = {
                                        val lastNum = volumeRows.lastOrNull()?.volumeText?.replace(',', '.')?.toDoubleOrNull()
                                            ?: volumeRows.size.toDouble()
                                        volumeRows.add(
                                            EditableVolumeRow(
                                                volumeText = fmtVolumeNum(lastNum + 1.0),
                                                wordsText = "",
                                            ),
                                        )
                                    },
                                    onUpdateVolumeRow = { idx, volTxt, wordsTxt ->
                                        volumeRows[idx] = volumeRows[idx].copy(volumeText = volTxt, wordsText = wordsTxt)
                                    },
                                    onRemoveVolumeRow = { idx ->
                                        if (volumeRows.size > 1) volumeRows.removeAt(idx)
                                    },
                                    useDetailedChapters = useDetailedChapters,
                                    onToggleDetailedChapters = { enabled ->
                                        useDetailedChapters = enabled
                                        if (!enabled && chapterRows.isNotEmpty()) {
                                            manualWordsText = chapterRows.sumOf { it.words }.toString()
                                            manualWebChaptersText = BookItem.countUniqueChapters(
                                                chapterRows.map { ChapterEntry(startChapter = it.startChapter, endChapter = it.endChapter, wordCount = it.words) },
                                            ).toString()
                                        }
                                    },
                                    chapterRows = chapterRows,
                                    rangeFromText = rangeFromText,
                                    onRangeFromChange = { rangeFromText = it },
                                    rangeToText = rangeToText,
                                    onRangeToChange = { rangeToText = it },
                                    rangeWordsText = rangeWordsText,
                                    onRangeWordsChange = { rangeWordsText = it },
                                    onAddRange = {
                                        val from = rangeFromText.toIntOrNull()
                                        val to = rangeToText.toIntOrNull()
                                        val words = rangeWordsText.toIntOrNull() ?: 0
                                        when {
                                            from == null || from <= 0 || to == null || to <= 0 ->
                                                showError("Введите корректные номера глав (от и до)")
                                            to < from ->
                                                showError("Конечная глава должна быть не меньше начальной")
                                            words <= 0 ->
                                                showError("Укажите количество слов в диапазоне")
                                            else -> {
                                                chapterRows.add(EditableChapterRow(startChapter = from, endChapter = to, words = words))
                                                rangeFromText = (to + 1).toString()
                                                rangeToText = ""
                                                rangeWordsText = ""
                                            }
                                        }
                                    },
                                    singleChapterNumText = singleChapterNumText,
                                    onSingleChapterNumChange = { singleChapterNumText = it },
                                    singleChapterWordsText = singleChapterWordsText,
                                    onSingleChapterWordsChange = { singleChapterWordsText = it },
                                    onAddSingleChapter = {
                                        val num = singleChapterNumText.toIntOrNull()
                                        val words = singleChapterWordsText.toIntOrNull() ?: 0
                                        when {
                                            num == null || num <= 0 ->
                                                showError("Введите номер главы")
                                            words <= 0 ->
                                                showError("Укажите количество слов в главе")
                                            else -> {
                                                chapterRows.add(EditableChapterRow(startChapter = num, endChapter = num, words = words))
                                                singleChapterNumText = (num + 1).toString()
                                                singleChapterWordsText = ""
                                            }
                                        }
                                    },
                                    onRemoveChapterRow = { idx ->
                                        chapterRows.removeAt(idx)
                                    },
                                    smoothPhysics = smoothPhysics,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingFormatChange?.let { targetFormat ->
        if (design.isNoAi) {
            EditorialDialog(
                onDismissRequest = { pendingFormatChange = null },
                title = "Сменить формат издания?",
                text = {
                    Text(
                        text = "Введённые данные по словам, томам или главам относятся к другому формату.",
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
                            applyFormat(targetFormat, resetEnteredData = true)
                            pendingFormatChange = null
                        },
                    ) {
                        Text(
                            text = "Сменить",
                            color = design.accent,
                            fontSize = 15.sp,
                            fontWeight = noAiWeight(FontWeight.Bold),
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingFormatChange = null }) {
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
                onDismissRequest = { pendingFormatChange = null },
                containerColor = design.cardColor,
                shape = RoundedCornerShape(design.cardRadius + 2.dp),
                title = {
                    Text(
                        text = "Сменить формат издания?",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        color = design.foregroundColor,
                    )
                },
                text = {
                    Text(
                        text = "Введённые данные по словам, томам или главам относятся к другому формату.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = design.mutedTextColor,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            applyFormat(targetFormat)
                            pendingFormatChange = null
                        },
                    ) {
                        Text("Сменить", color = design.accent, fontWeight = noAiWeight(FontWeight.Bold))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingFormatChange = null }) {
                        Text("Отмена", color = design.mutedTextColor)
                    }
                },
            )
        }
    }
}

@Composable
private fun StepIndicatorBar(
    currentStep: Int,
    smoothPhysics: Boolean,
    onStepClick: (Int) -> Unit,
) {
    val design = LocalAppDesign.current
    val tabShape = remember(design.smallRadius) { RoundedCornerShape(design.smallRadius) }
    val barShape = remember(design.isNoAi) { RoundedCornerShape(if (design.isNoAi) 0.dp else 2.dp) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(design.backgroundColor)
            .padding(
                horizontal = if (design.isNoAi) 20.dp else 16.dp,
                vertical = 8.dp,
            ),
    ) {
        stepTitles.forEachIndexed { idx, label ->
            val active = idx <= currentStep
            val current = idx == currentStep
            val interactionSource = remember { MutableInteractionSource() }
            val barFill by animateFloatAsState(
                targetValue = if (active) 1f else 0f,
                animationSpec = if (smoothPhysics) spring(dampingRatio = 0.82f, stiffness = 460f) else snap(),
                label = "step_bar_fill",
            )
            val textColor by animateColorAsState(
                targetValue = if (current) design.foregroundColor else design.mutedTextColor,
                animationSpec = if (smoothPhysics) tween(160, easing = EditorEaseOut) else snap(),
                label = "step_label_color",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .springPressScale(
                        interactionSource = interactionSource,
                        enabled = smoothPhysics,
                        pressedScale = 0.96f,
                    )
                    .clip(tabShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = { onStepClick(idx) },
                    )
                    .padding(vertical = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (design.isNoAi) 3.dp else 3.5.dp)
                        .clip(barShape)
                        .background(design.trackColor),
                ) {
                    if (barFill > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(barFill)
                                .height(if (design.isNoAi) 3.dp else 3.5.dp)
                                .background(design.accent),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (design.isNoAi) "0${idx + 1}. ${label.uppercase()}" else "${idx + 1}. $label",
                    style = if (design.isNoAi) {
                        editorialMonoStyle().copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                            fontWeight = if (current) FontWeight.Medium else FontWeight.Normal,
                        )
                    } else {
                        MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    color = textColor,
                )
            }
        }
    }
}

@Composable
private fun StepTitleSection(
    title: String,
    onTitleChange: (String) -> Unit,
) {
    Column {
        SectionLabel("Название тайтла")
        AppTextField(
            value = title,
            onValueChange = onTitleChange,
            placeholder = "Например: Re:Zero, Повелитель тайн...",
            capitalization = KeyboardCapitalization.Sentences,
            testTag = "input_book_title",
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepStatusAndFormatSection(
    status: BookStatus,
    onStatusChange: (BookStatus) -> Unit,
    format: BookFormat,
    onFormatRequest: (BookFormat) -> Unit,
    countVolumes: Boolean,
    onCountVolumesChange: (Boolean) -> Unit,
    smoothPhysics: Boolean,
) {
    val design = LocalAppDesign.current
    val chipShape = remember(design.smallRadius) { RoundedCornerShape(design.smallRadius) }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column {
            SectionLabel("Статус")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BookStatus.entries.forEach { s ->
                    val selected = status == s
                    val sc = design.statusColor(s)
                    val chipInteraction = remember { MutableInteractionSource() }
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) sc.copy(alpha = 0.14f) else design.cardColor,
                        animationSpec = if (smoothPhysics) tween(160, easing = EditorEaseOut) else snap(),
                        label = "status_chip_bg",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) sc else design.dividerColor,
                        animationSpec = if (smoothPhysics) tween(160, easing = EditorEaseOut) else snap(),
                        label = "status_chip_border",
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) sc else design.foregroundColor,
                        animationSpec = if (smoothPhysics) tween(160, easing = EditorEaseOut) else snap(),
                        label = "status_chip_label",
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .testTag("status_chip_${s.name.lowercase()}")
                            .springPressScale(
                                interactionSource = chipInteraction,
                                enabled = smoothPhysics,
                                pressedScale = 0.95f,
                            )
                            .clip(chipShape)
                            .background(bgColor)
                            .border(
                                width = if (selected) 1.5.dp else if (design.isNoAi) 1.dp else 0.8.dp,
                                color = borderColor,
                                shape = chipShape,
                            )
                            .clickable(
                                interactionSource = chipInteraction,
                                indication = androidx.compose.material3.ripple(),
                                onClick = { onStatusChange(s) },
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(sc),
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = if (design.isNoAi) s.label.uppercase() else s.label,
                            style = if (design.isNoAi) {
                                editorialMonoStyle().copy(
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.5.sp,
                                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                )
                            } else {
                                MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            color = labelColor,
                        )
                    }
                }
            }
        }

        Column {
            SectionLabel("Формат издания")
            StyledCardContainer {
                Column {
                    BookFormat.entries.forEachIndexed { idx, fmt ->
                        val selected = format == fmt
                        val subtitle = when (fmt) {
                            BookFormat.SERIES -> "Печатная или электронная серия по томам"
                            BookFormat.WEB -> "Веб-новелла с учётом глав и диапазонов"
                            BookFormat.SINGLE -> "Отдельная книга или ваншот"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("format_radio_${fmt.name.lowercase()}")
                                .clickable { onFormatRequest(fmt) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onFormatRequest(fmt) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = design.tagColor(fmt),
                                    unselectedColor = design.mutedTextColor,
                                ),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fmt.fullLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (design.isNoAi) FontWeight.Medium else FontWeight.Bold,
                                    ),
                                    color = design.foregroundColor,
                                )
                                Text(
                                    text = subtitle,
                                    style = if (design.isNoAi) {
                                        editorialMonoStyle().copy(fontSize = 11.sp)
                                    } else {
                                        MaterialTheme.typography.bodySmall
                                    },
                                    color = design.mutedTextColor,
                                )
                            }
                        }
                        if (idx < BookFormat.entries.lastIndex) {
                            HorizontalDivider(
                                thickness = if (design.isNoAi) 1.dp else 0.7.dp,
                                color = design.dividerColor,
                                modifier = Modifier.padding(horizontal = if (design.isNoAi) 0.dp else 16.dp),
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = format != BookFormat.WEB,
            enter = if (smoothPhysics) {
                expandVertically(spring(dampingRatio = 0.86f, stiffness = 440f)) + fadeIn(tween(150))
            } else {
                EnterTransition.None
            },
            exit = if (smoothPhysics) {
                shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 480f)) + fadeOut(tween(120))
            } else {
                ExitTransition.None
            },
        ) {
            StyledCardContainer {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Учитывать тома",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (design.isNoAi) FontWeight.Medium else FontWeight.SemiBold,
                            ),
                            color = design.foregroundColor,
                        )
                        Text(
                            text = "Показывать количество прочитанных томов",
                            style = if (design.isNoAi) {
                                editorialMonoStyle().copy(fontSize = 11.sp)
                            } else {
                                MaterialTheme.typography.bodySmall
                            },
                            color = design.mutedTextColor,
                        )
                    }
                    Switch(
                        checked = countVolumes,
                        onCheckedChange = onCountVolumesChange,
                        colors = editorialSwitchColors(design),
                    )
                }
            }
        }
    }
}

@Composable
private fun StepReadingDataSection(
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
    onAddVolumeRow: () -> Unit,
    onUpdateVolumeRow: (Int, String, String) -> Unit,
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
    onAddRange: () -> Unit,
    singleChapterNumText: String,
    onSingleChapterNumChange: (String) -> Unit,
    singleChapterWordsText: String,
    onSingleChapterWordsChange: (String) -> Unit,
    onAddSingleChapter: () -> Unit,
    onRemoveChapterRow: (Int) -> Unit,
    smoothPhysics: Boolean,
) {
    val design = LocalAppDesign.current
    val smallShape = remember(design.smallRadius) { RoundedCornerShape(design.smallRadius) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (format == BookFormat.WEB) {
            StyledCardContainer {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Расчёт по главам и диапазонам",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (design.isNoAi) FontWeight.Medium else FontWeight.Bold,
                            ),
                            color = design.foregroundColor,
                        )
                        Text(
                            text = "Добавляйте диапазоны (например, 1–100) или отдельные главы",
                            style = if (design.isNoAi) {
                                editorialMonoStyle().copy(fontSize = 11.sp)
                            } else {
                                MaterialTheme.typography.bodySmall
                            },
                            color = design.mutedTextColor,
                        )
                    }
                    Switch(
                        checked = useDetailedChapters,
                        onCheckedChange = onToggleDetailedChapters,
                        modifier = Modifier.testTag("switch_detailed_chapters"),
                        colors = editorialSwitchColors(design),
                    )
                }
            }

            AnimatedContent(
                targetState = useDetailedChapters,
                transitionSpec = {
                    if (!smoothPhysics) {
                        ContentTransform(EnterTransition.None, ExitTransition.None)
                    } else {
                        (expandVertically(spring(dampingRatio = 0.86f, stiffness = 420f)) + fadeIn(tween(150)))
                            .togetherWith(shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 460f)) + fadeOut(tween(120)))
                    }
                },
                label = "detailed_chapters_switch",
            ) { isDetailedChapters ->
                if (isDetailedChapters) {
                    val totalChWords by remember(chapterRows) {
                        derivedStateOf { chapterRows.sumOf { it.words } }
                    }
                    val uniqueChaps by remember(chapterRows) {
                        derivedStateOf {
                            BookItem.countUniqueChapters(
                                chapterRows.map { ChapterEntry(startChapter = it.startChapter, endChapter = it.endChapter, wordCount = it.words) },
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        StyledCardContainer {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Всего прочитано",
                                style = if (design.isNoAi) {
                                    editorialMonoStyle().copy(fontSize = 11.sp)
                                } else {
                                    MaterialTheme.typography.bodySmall
                                },
                                color = design.mutedTextColor,
                            )
                            Text(
                                text = "${fmtNum(totalChWords)} сл. · $uniqueChaps гл.",
                                style = (if (design.isNoAi) editorialMonoStyle() else NumberTextStyle).copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = design.tagColor(BookFormat.WEB),
                            )
                        }
                        Text(
                            text = "${chapterRows.size} зап.",
                            style = (if (design.isNoAi) editorialMonoStyle() else NumberTextStyle).copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                }

                // Add Chapter Range Card
                StyledCardContainer {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Добавить диапазон глав",
                            style = MaterialTheme.typography.titleSmall,
                            color = design.foregroundColor,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            AppNumberField(
                                value = rangeFromText,
                                onValueChange = onRangeFromChange,
                                label = "От",
                                modifier = Modifier.weight(1f),
                                testTag = "input_range_from",
                            )
                            AppNumberField(
                                value = rangeToText,
                                onValueChange = onRangeToChange,
                                label = "До",
                                modifier = Modifier.weight(1f),
                                testTag = "input_range_to",
                            )
                            AppNumberField(
                                value = rangeWordsText,
                                onValueChange = onRangeWordsChange,
                                label = "Слов",
                                modifier = Modifier.weight(1.5f),
                                testTag = "input_range_words",
                            )
                        }
                        val addRangeInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = onAddRange,
                            interactionSource = addRangeInteraction,
                            shape = smallShape,
                            border = if (design.isNoAi) BorderStroke(1.dp, design.dividerColor) else ButtonDefaults.outlinedButtonBorder(enabled = true),
                            modifier = Modifier
                                .fillMaxWidth()
                                .springPressScale(
                                    interactionSource = addRangeInteraction,
                                    enabled = smoothPhysics,
                                    pressedScale = 0.97f,
                                )
                                .testTag("button_add_range"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = design.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Добавить диапазон",
                                color = design.accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Add Single Chapter Card
                StyledCardContainer {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Добавить одну главу",
                            style = MaterialTheme.typography.titleSmall,
                            color = design.foregroundColor,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            AppNumberField(
                                value = singleChapterNumText,
                                onValueChange = onSingleChapterNumChange,
                                label = "Глава №",
                                modifier = Modifier.weight(1f),
                                testTag = "input_single_chapter_num",
                            )
                            AppNumberField(
                                value = singleChapterWordsText,
                                onValueChange = onSingleChapterWordsChange,
                                label = "Слов",
                                modifier = Modifier.weight(1.5f),
                                testTag = "input_single_chapter_words",
                            )
                        }
                        val addSingleInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = onAddSingleChapter,
                            interactionSource = addSingleInteraction,
                            shape = smallShape,
                            border = if (design.isNoAi) BorderStroke(1.dp, design.dividerColor) else ButtonDefaults.outlinedButtonBorder(enabled = true),
                            modifier = Modifier
                                .fillMaxWidth()
                                .springPressScale(
                                    interactionSource = addSingleInteraction,
                                    enabled = smoothPhysics,
                                    pressedScale = 0.97f,
                                )
                                .testTag("button_add_single_chapter"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = design.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Добавить главу",
                                color = design.accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Existing ranges & chapters list
                AnimatedVisibility(
                    visible = chapterRows.isNotEmpty(),
                    enter = if (smoothPhysics) {
                        expandVertically(spring(dampingRatio = 0.86f, stiffness = 420f)) + fadeIn(tween(150))
                    } else {
                        EnterTransition.None
                    },
                    exit = if (smoothPhysics) {
                        shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 460f)) + fadeOut(tween(120))
                    } else {
                        ExitTransition.None
                    },
                ) {
                    StyledCardContainer(
                        modifier = if (smoothPhysics) {
                            Modifier.animateContentSize(spring(dampingRatio = 0.86f, stiffness = 420f))
                        } else {
                            Modifier
                        },
                    ) {
                        Column {
                            chapterRows.forEachIndexed { idx, row ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                ) {
                                    Text(
                                        text = row.displayLabel(),
                                        style = (if (design.isNoAi) editorialMonoStyle() else NumberTextStyle).copy(
                                            fontSize = 14.sp,
                                            fontWeight = if (design.isNoAi) FontWeight.Medium else FontWeight.Bold,
                                        ),
                                        color = design.foregroundColor,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${fmtNum(row.words)} сл.",
                                        style = (if (design.isNoAi) editorialMonoStyle() else NumberTextStyle).copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = if (design.isNoAi) FontWeight.Medium else FontWeight.SemiBold,
                                        ),
                                        color = design.tagColor(BookFormat.WEB),
                                    )
                                    IconButton(onClick = { onRemoveChapterRow(idx) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Удалить запись",
                                            tint = design.mutedTextColor,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                if (idx < chapterRows.lastIndex) {
                                    HorizontalDivider(
                                        thickness = if (design.isNoAi) 1.dp else 0.7.dp,
                                        color = design.dividerColor,
                                        modifier = Modifier.padding(horizontal = if (design.isNoAi) 0.dp else 16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionLabel("Слова и главы")
                        AppNumberField(
                            value = manualWordsText,
                            onValueChange = onManualWordsChange,
                            label = "Прочитано слов",
                            testTag = "input_manual_words",
                        )
                        AppNumberField(
                            value = manualWebChaptersText,
                            onValueChange = onManualWebChaptersChange,
                            label = "Прочитано глав",
                            testTag = "input_manual_web_chapters",
                        )
                    }
                }
            }

            // Ongoing & Total Web Chapters
            StyledCardContainer {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Онгоинг",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (design.isNoAi) FontWeight.Medium else FontWeight.SemiBold,
                                ),
                                color = design.foregroundColor,
                            )
                            Text(
                                text = "Общее число глав неизвестно (показывается ? гл.)",
                                style = if (design.isNoAi) {
                                    editorialMonoStyle().copy(fontSize = 11.sp)
                                } else {
                                    MaterialTheme.typography.bodySmall
                                },
                                color = design.mutedTextColor,
                            )
                        }
                        Switch(
                            checked = isOngoing,
                            onCheckedChange = onOngoingChange,
                            colors = editorialSwitchColors(design),
                        )
                    }
                    AnimatedVisibility(
                        visible = !isOngoing,
                        enter = if (smoothPhysics) {
                            expandVertically(spring(dampingRatio = 0.86f, stiffness = 440f)) + fadeIn(tween(150))
                        } else {
                            EnterTransition.None
                        },
                        exit = if (smoothPhysics) {
                            shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 480f)) + fadeOut(tween(120))
                        } else {
                            ExitTransition.None
                        },
                    ) {
                        Column {
                            HorizontalDivider(
                                thickness = if (design.isNoAi) 1.dp else 0.7.dp,
                                color = design.dividerColor,
                                modifier = Modifier.padding(horizontal = if (design.isNoAi) 0.dp else 16.dp),
                            )
                            Box(modifier = Modifier.padding(14.dp)) {
                                AppNumberField(
                                    value = totalWebChaptersText,
                                    onValueChange = onTotalWebChaptersChange,
                                    label = "Всего глав в новелле (необязательно)",
                                    testTag = "input_total_web_chapters",
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // SERIES or SINGLE
            if (format == BookFormat.SERIES) {
                StyledCardContainer {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Расчёт по томам",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (design.isNoAi) FontWeight.Medium else FontWeight.Bold,
                                ),
                                color = design.foregroundColor,
                            )
                            Text(
                                text = "Указывайте слова для каждого тома — сумма считается сама",
                                style = if (design.isNoAi) {
                                    editorialMonoStyle().copy(fontSize = 11.sp)
                                } else {
                                    MaterialTheme.typography.bodySmall
                                },
                                color = design.mutedTextColor,
                            )
                        }
                        Switch(
                            checked = useDetailedVolumes,
                            onCheckedChange = onToggleDetailedVolumes,
                            modifier = Modifier.testTag("switch_detailed_volumes"),
                            colors = editorialSwitchColors(design),
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = format == BookFormat.SERIES && useDetailedVolumes,
                transitionSpec = {
                    if (!smoothPhysics) {
                        ContentTransform(EnterTransition.None, ExitTransition.None)
                    } else {
                        (expandVertically(spring(dampingRatio = 0.86f, stiffness = 420f)) + fadeIn(tween(150)))
                            .togetherWith(shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 460f)) + fadeOut(tween(120)))
                    }
                },
                label = "detailed_volumes_switch",
            ) { isDetailedVolumes ->
                if (isDetailedVolumes) {
                    val sumWords by remember(volumeRows) {
                        derivedStateOf { volumeRows.sumOf { it.wordsText.toIntOrNull() ?: 0 } }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        StyledCardContainer {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Всего прочитано",
                                        style = if (design.isNoAi) {
                                            editorialMonoStyle().copy(fontSize = 11.sp)
                                        } else {
                                            MaterialTheme.typography.bodySmall
                                        },
                                        color = design.mutedTextColor,
                                    )
                                    Text(
                                        text = "${fmtNum(sumWords)} сл. · ${volumeRows.size} т.",
                                        style = (if (design.isNoAi) editorialMonoStyle() else NumberTextStyle).copy(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = design.tagColor(format),
                                    )
                                }
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = if (smoothPhysics) {
                                Modifier.animateContentSize(spring(dampingRatio = 0.86f, stiffness = 420f))
                            } else {
                                Modifier
                            },
                        ) {
                            volumeRows.forEachIndexed { idx, row ->
                                StyledCardContainer {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        AppDecimalField(
                                            value = row.volumeText,
                                            onValueChange = { onUpdateVolumeRow(idx, it, row.wordsText) },
                                            label = "Том",
                                            modifier = Modifier.weight(0.9f),
                                        )
                                        AppNumberField(
                                            value = row.wordsText,
                                            onValueChange = { onUpdateVolumeRow(idx, row.volumeText, it) },
                                            label = "Слов",
                                            modifier = Modifier.weight(1.7f),
                                        )
                                        if (volumeRows.size > 1) {
                                            IconButton(onClick = { onRemoveVolumeRow(idx) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Удалить том",
                                                    tint = design.mutedTextColor,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val addVolumeInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = onAddVolumeRow,
                                interactionSource = addVolumeInteraction,
                                shape = smallShape,
                                border = if (design.isNoAi) BorderStroke(1.dp, design.dividerColor) else ButtonDefaults.outlinedButtonBorder(enabled = true),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .springPressScale(
                                        interactionSource = addVolumeInteraction,
                                        enabled = smoothPhysics,
                                        pressedScale = 0.97f,
                                    )
                                    .testTag("button_add_volume"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = design.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Добавить том",
                                    color = design.accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionLabel("Слова и тома")
                        AppNumberField(
                            value = manualWordsText,
                            onValueChange = onManualWordsChange,
                            label = "Прочитано слов",
                            testTag = "input_manual_words",
                        )
                        AnimatedVisibility(
                            visible = countVolumes,
                            enter = if (smoothPhysics) {
                                expandVertically(spring(dampingRatio = 0.86f, stiffness = 440f)) + fadeIn(tween(150))
                            } else {
                                EnterTransition.None
                            },
                            exit = if (smoothPhysics) {
                                shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 480f)) + fadeOut(tween(120))
                            } else {
                                ExitTransition.None
                            },
                        ) {
                            AppNumberField(
                                value = manualVolumesText,
                                onValueChange = onManualVolumesChange,
                                label = "Прочитано томов",
                                testTag = "input_manual_volumes",
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = countVolumes,
                enter = if (smoothPhysics) {
                    expandVertically(spring(dampingRatio = 0.86f, stiffness = 440f)) + fadeIn(tween(150))
                } else {
                    EnterTransition.None
                },
                exit = if (smoothPhysics) {
                    shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 480f)) + fadeOut(tween(120))
                } else {
                    ExitTransition.None
                },
            ) {
                StyledCardContainer {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Онгоинг",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (design.isNoAi) FontWeight.Medium else FontWeight.SemiBold,
                                    ),
                                    color = design.foregroundColor,
                                )
                                Text(
                                    text = "Общее число томов неизвестно (показывается ? т.)",
                                    style = if (design.isNoAi) {
                                        editorialMonoStyle().copy(fontSize = 11.sp)
                                    } else {
                                        MaterialTheme.typography.bodySmall
                                    },
                                    color = design.mutedTextColor,
                                )
                            }
                            Switch(
                                checked = isOngoing,
                                onCheckedChange = onOngoingChange,
                                colors = editorialSwitchColors(design),
                            )
                        }
                        AnimatedVisibility(
                            visible = !isOngoing,
                            enter = if (smoothPhysics) {
                                expandVertically(spring(dampingRatio = 0.86f, stiffness = 440f)) + fadeIn(tween(150))
                            } else {
                                EnterTransition.None
                            },
                            exit = if (smoothPhysics) {
                                shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 480f)) + fadeOut(tween(120))
                            } else {
                                ExitTransition.None
                            },
                        ) {
                            Column {
                                HorizontalDivider(
                                    thickness = if (design.isNoAi) 1.dp else 0.7.dp,
                                    color = design.dividerColor,
                                    modifier = Modifier.padding(horizontal = if (design.isNoAi) 0.dp else 16.dp),
                                )
                                Box(modifier = Modifier.padding(14.dp)) {
                                    AppNumberField(
                                        value = totalVolumesText,
                                        onValueChange = onTotalVolumesChange,
                                        label = "Всего томов (необязательно)",
                                        testTag = "input_total_volumes",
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

@Composable
private fun editorialSwitchColors(design: com.example.ui.theme.AppDesignTokens) =
    if (design.isNoAi) {
        SwitchDefaults.colors(
            checkedThumbColor = design.backgroundColor,
            checkedTrackColor = design.accent,
            uncheckedThumbColor = design.mutedTextColor,
            uncheckedTrackColor = design.trackColor,
            uncheckedBorderColor = design.dividerColor,
        )
    } else {
        SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = design.accent,
        )
    }

@Composable
private fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    testTag: String? = null,
) {
    val design = LocalAppDesign.current
    val shape = RoundedCornerShape(design.cardRadius)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = design.mutedTextColor.copy(alpha = 0.7f)) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = design.font,
            fontSize = 16.sp,
        ),
        keyboardOptions = KeyboardOptions(capitalization = capitalization),
        shape = shape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = design.cardColor,
            unfocusedContainerColor = design.cardColor,
            focusedBorderColor = design.accent,
            unfocusedBorderColor = design.dividerColor,
            focusedTextColor = design.foregroundColor,
            unfocusedTextColor = design.foregroundColor,
            cursorColor = design.accent,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it },
    )
}

@Composable
private fun AppNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    val design = LocalAppDesign.current
    val shape = RoundedCornerShape(design.smallRadius)
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            onValueChange(raw.filter { it.isDigit() })
        },
        label = { Text(label) },
        singleLine = true,
        textStyle = (if (design.isNoAi) editorialMonoStyle() else NumberTextStyle).copy(
            fontSize = 15.sp,
            fontWeight = if (design.isNoAi) FontWeight.Medium else FontWeight.SemiBold,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = shape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = design.cardColor,
            unfocusedContainerColor = design.cardColor,
            focusedBorderColor = design.accent,
            unfocusedBorderColor = design.dividerColor,
            focusedTextColor = design.foregroundColor,
            unfocusedTextColor = design.foregroundColor,
            focusedLabelColor = design.accent,
            unfocusedLabelColor = design.mutedTextColor,
            cursorColor = design.accent,
        ),
        modifier = modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it },
    )
}

@Composable
private fun AppDecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val shape = RoundedCornerShape(design.smallRadius)
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
            onValueChange(filtered)
        },
        label = { Text(label) },
        singleLine = true,
        textStyle = (if (design.isNoAi) editorialMonoStyle() else NumberTextStyle).copy(
            fontSize = 15.sp,
            fontWeight = if (design.isNoAi) FontWeight.Medium else FontWeight.SemiBold,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = shape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = design.cardColor,
            unfocusedContainerColor = design.cardColor,
            focusedBorderColor = design.accent,
            unfocusedBorderColor = design.dividerColor,
            focusedTextColor = design.foregroundColor,
            unfocusedTextColor = design.foregroundColor,
            focusedLabelColor = design.accent,
            unfocusedLabelColor = design.mutedTextColor,
            cursorColor = design.accent,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}
