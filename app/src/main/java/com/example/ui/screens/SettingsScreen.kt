package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.data.settings.AnalyticsSectionId
import com.example.data.settings.AppSettings
import com.example.data.settings.CardStyle
import com.example.data.settings.ColorTarget
import com.example.data.settings.GoalKey
import com.example.data.settings.StatsMode
import com.example.data.settings.StatusDividerPosition
import com.example.data.settings.ThemeMode
import com.example.data.settings.TitleDividerMode
import com.example.data.settings.WordsCardStyle
import com.example.ui.MainViewModel
import com.example.ui.components.AppHeaderBar
import com.example.ui.components.BoxedIconButton
import com.example.ui.components.EditorialDialog
import com.example.ui.components.EditorialHairlineDivider
import com.example.ui.components.EditorialSwitch
import com.example.ui.components.PhysicsVerticalOverscrollContainer
import com.example.ui.components.SectionLabel
import com.example.ui.components.StyledCardContainer
import com.example.ui.components.fmtNum
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalSmoothPhysics
import com.example.ui.theme.NumberTextStyle
import com.example.ui.theme.PresetColorSwatches
import com.example.ui.theme.editorialMonoStyle
import com.example.ui.theme.editorialNumberStyle
import com.example.ui.theme.noAiWeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    viewModel: MainViewModel,
    onBack: () -> Unit,
) {
    val design = LocalAppDesign.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showLibraryTitleDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalKey?>(null) }
    var editingColorTarget by remember { mutableStateOf<ColorTarget?>(null) }
    var showColorsDialog by remember { mutableStateOf(false) }
    var showResetColorsConfirm by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }
    var pendingImportedBooks by remember { mutableStateOf<List<BookItem>?>(null) }
    var pendingReplaceAllConfirm by remember { mutableStateOf<List<BookItem>?>(null) }
    var pendingSettingsJson by remember { mutableStateOf<String?>(null) }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val exportLibraryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = viewModel.buildLibraryExportJson()
                writeTextToUri(context, uri, json)
            }.onSuccess {
                showMessage("Библиотека сохранена")
            }.onFailure { e ->
                showMessage("Ошибка экспорта: ${e.message ?: "не удалось сохранить"}")
            }
        }
    }

    val importLibraryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val raw = readTextFromUri(context, uri)
                viewModel.parseLibraryImport(raw).getOrThrow()
            }.onSuccess { parsed ->
                pendingImportedBooks = parsed
            }.onFailure { e ->
                showMessage("Ошибка импорта: ${e.message ?: "неверный JSON"}")
            }
        }
    }

    val exportSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = viewModel.buildSettingsExportJson()
                writeTextToUri(context, uri, json)
            }.onSuccess {
                showMessage("Настройки сохранены")
            }.onFailure { e ->
                showMessage("Ошибка экспорта: ${e.message ?: "не удалось сохранить"}")
            }
        }
    }

    val importSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                readTextFromUri(context, uri)
            }.onSuccess { raw ->
                pendingSettingsJson = raw
            }.onFailure { e ->
                showMessage("Ошибка чтения файла: ${e.message ?: "не удалось открыть"}")
            }
        }
    }

    Scaffold(
        containerColor = design.backgroundColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppHeaderBar(
                title = "Настройки",
                centered = settings.centerAppBarTitle,
                leading = {
                    BoxedIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                        testTag = "settings_back_button",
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
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = if (design.isNoAi) 20.dp else 16.dp,
                        end = if (design.isNoAi) 20.dp else 16.dp,
                        top = if (design.isNoAi) 8.dp else 10.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(design.sectionGap),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                // 0. Interface Mode (no AI) & Appearance
                if (design.isNoAi) {
                    item(key = "appearance_no_ai") {
                        Column {
                            SectionLabel("Внешний вид")
                            SettingsGroupContainer {
                                Column {
                                    SwitchRow(
                                        title = "no AI",
                                        subtitle = "Книжно-журнальный интерфейс включён",
                                        checked = settings.noAiMode,
                                        onCheckedChange = viewModel::setNoAiMode,
                                        testTag = "switch_no_ai_mode",
                                    )
                                    SettingsDivider()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 11.dp),
                                    ) {
                                        Text(
                                            text = "Тема",
                                            style = TextStyle(
                                                fontFamily = design.font,
                                                fontWeight = FontWeight.Normal,
                                                fontSize = 15.sp,
                                                letterSpacing = 0.sp,
                                            ),
                                            color = design.foregroundColor,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f),
                                        )
                                        @OptIn(ExperimentalLayoutApi::class)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            ThemeMode.entries.forEach { mode ->
                                                val isSelected = settings.themeMode == mode
                                                val chipShape = RoundedCornerShape(design.cardRadius)
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .testTag("theme_${mode.name.lowercase()}")
                                                        .semantics { selected = isSelected }
                                                        .clip(chipShape)
                                                        .background(if (isSelected) design.boxButtonColor else Color.Transparent)
                                                        .clickable(
                                                            role = Role.RadioButton,
                                                            onClick = { viewModel.setThemeMode(mode) },
                                                        )
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                ) {
                                                    Text(
                                                        text = mode.label,
                                                        style = TextStyle(
                                                            fontFamily = design.font,
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                            fontSize = 12.5.sp,
                                                            letterSpacing = 0.sp,
                                                        ),
                                                        color = if (isSelected) design.foregroundColor else design.mutedTextColor,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    SettingsDivider()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_colors_row")
                                            .clickable { showColorsDialog = true }
                                            .padding(vertical = 11.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Цвета акцента, статусов и форматов",
                                                style = TextStyle(
                                                    fontFamily = design.font,
                                                    fontWeight = FontWeight.Normal,
                                                    fontSize = 15.sp,
                                                    letterSpacing = 0.sp,
                                                ),
                                                color = design.foregroundColor,
                                            )
                                            Text(
                                                text = "Настроить вручную или сбросить к исходным",
                                                style = TextStyle(
                                                    fontFamily = design.font,
                                                    fontWeight = FontWeight.Normal,
                                                    fontSize = 12.5.sp,
                                                    letterSpacing = 0.sp,
                                                ),
                                                color = design.mutedTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(design.accent)
                                                .border(1.dp, design.dividerColor, RoundedCornerShape(2.dp)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item(key = "interface_mode") {
                        Column {
                            SectionLabel("Интерфейс")
                            StyledCardContainer {
                                SwitchRow(
                                    title = "no AI",
                                    subtitle = "Переключить весь интерфейс в книжно-журнальный стиль",
                                    checked = settings.noAiMode,
                                    onCheckedChange = viewModel::setNoAiMode,
                                    testTag = "switch_no_ai_mode",
                                )
                            }
                        }
                    }

                    // 1. Themes (AMOLED / Dark / Light)
                    item(key = "theme") {
                        Column {
                            SectionLabel("Тема")
                            StyledCardContainer {
                                Column {
                                    ThemeMode.entries.forEachIndexed { idx, mode ->
                                        RadioOptionRow(
                                            title = mode.label,
                                            subtitle = mode.subtitle,
                                            selected = settings.themeMode == mode,
                                            onClick = { viewModel.setThemeMode(mode) },
                                            testTag = "theme_${mode.name.lowercase()}",
                                        )
                                        if (idx < ThemeMode.entries.lastIndex) {
                                            SettingsDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Colors
                    item(key = "colors") {
                        Column {
                            SectionLabel("Цвета")
                            StyledCardContainer {
                                ActionRow(
                                    icon = Icons.Rounded.Palette,
                                    title = "Цвета акцента, статусов и форматов",
                                    subtitle = "Настроить вручную или сбросить к исходным",
                                    onClick = { showColorsDialog = true },
                                    testTag = "settings_colors_row",
                                )
                            }
                        }
                    }
                }

                // 3. Card Style Picker with visual previews
                item(key = "card_style") {
                    Column {
                        SectionLabel("Стиль карточек")
                        SettingsGroupContainer {
                            Column {
                                CardStyle.entries.forEachIndexed { idx, style ->
                                    CardStyleOptionTile(
                                        style = style,
                                        selected = settings.cardStyle == style,
                                        onClick = { viewModel.setCardStyle(style) },
                                        testTag = "card_style_${style.name.lowercase()}",
                                    )
                                    if (idx < CardStyle.entries.lastIndex) {
                                        SettingsDivider()
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Header & Cards
                item(key = "header_and_cards") {
                    Column {
                        SectionLabel("Шапка и карточки")
                        SettingsGroupContainer {
                            Column {
                                SwitchRow(
                                    title = "Заголовки по центру",
                                    subtitle = "Выравнивать названия экранов в шапке по центру",
                                    checked = settings.centerAppBarTitle,
                                    onCheckedChange = viewModel::setCenterAppBarTitle,
                                    testTag = "switch_center_title",
                                )
                                SettingsDivider()
                                ActionRow(
                                    icon = null,
                                    title = if (design.isNoAi) "Название раздела" else "Название раздела «Библиотека»",
                                    subtitle = "Сейчас: ${settings.effectiveLibraryTitle}",
                                    onClick = { showLibraryTitleDialog = true },
                                    testTag = "settings_library_title_row",
                                )
                                SettingsDivider()
                                SwitchRow(
                                    title = if (design.isNoAi) "Статус в строке" else "Статус в карточке",
                                    subtitle = if (settings.showStatusLabel) "Показывать рядом с форматом" else "Скрыто, остаётся цветная метка",
                                    checked = settings.showStatusLabel,
                                    onCheckedChange = viewModel::setShowStatusLabel,
                                    testTag = "switch_show_status_label",
                                )
                                SettingsDivider()
                                SwitchRow(
                                    title = "Стрелка в карточке",
                                    subtitle = if (settings.showCardArrow) "Показывать стрелку > справа" else "Стрелка справа скрыта",
                                    checked = settings.showCardArrow,
                                    onCheckedChange = viewModel::setShowCardArrow,
                                    testTag = "switch_show_card_arrow",
                                )
                                SettingsDivider()
                                SwitchRow(
                                    title = "Название в одну строку",
                                    subtitle = if (settings.singleLineTitle) "Длинное название обрезается с ..." else "Переносится на несколько строк",
                                    checked = settings.singleLineTitle,
                                    onCheckedChange = viewModel::setSingleLineTitle,
                                    testTag = "switch_single_line_title",
                                )
                                SettingsDivider()
                                ScaleSettingRow(
                                    title = "Размер карточек",
                                    subtitle = "Уменьшить или увеличить карточки тайтлов",
                                    value = settings.cardScale,
                                    min = AppSettings.CARD_SCALE_MIN,
                                    max = AppSettings.CARD_SCALE_MAX,
                                    step = 0.05f,
                                    onValueChange = viewModel::setCardScale,
                                    testTagPrefix = "card_scale",
                                )
                                SettingsDivider()
                                ScaleSettingRow(
                                    title = "Размер слова «Библиотека»",
                                    subtitle = "Уменьшить или увеличить заголовок в шапке",
                                    value = settings.libraryTitleScale,
                                    min = AppSettings.LIBRARY_TITLE_SCALE_MIN,
                                    max = AppSettings.LIBRARY_TITLE_SCALE_MAX,
                                    step = 0.05f,
                                    onValueChange = viewModel::setLibraryTitleScale,
                                    testTagPrefix = "library_title_scale",
                                )
                                SettingsDivider()
                                StatusDividerPosition.entries.forEach { pos ->
                                    RadioOptionRow(
                                        title = "Линия у статусов: ${pos.label}",
                                        subtitle = pos.subtitle,
                                        selected = settings.statusDividerPosition == pos,
                                        onClick = { viewModel.setStatusDividerPosition(pos) },
                                        testTag = "status_divider_${pos.name.lowercase()}",
                                    )
                                    SettingsDivider()
                                }
                                TitleDividerMode.entries.forEachIndexed { idx, mode ->
                                    RadioOptionRow(
                                        title = "Разделители тайтлов: ${mode.label}",
                                        subtitle = mode.subtitle,
                                        selected = settings.titleDividerMode == mode,
                                        onClick = { viewModel.setTitleDividerMode(mode) },
                                        testTag = "title_divider_${mode.name.lowercase()}",
                                    )
                                    if (idx < TitleDividerMode.entries.lastIndex) {
                                        SettingsDivider()
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Analytics Mode
                item(key = "stats_mode") {
                    Column {
                        SectionLabel("Режим аналитики")
                        SettingsGroupContainer {
                            Column {
                                StatsMode.entries.forEachIndexed { idx, mode ->
                                    RadioOptionRow(
                                        title = mode.label,
                                        subtitle = mode.subtitle,
                                        selected = settings.statsMode == mode,
                                        onClick = { viewModel.setStatsMode(mode) },
                                        testTag = "stats_mode_${mode.name.lowercase()}",
                                    )
                                    if (idx < StatsMode.entries.lastIndex) {
                                        SettingsDivider()
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Summary & Analytics Style
                item(key = "words_card_style") {
                    Column {
                        SectionLabel("Вид аналитики")
                        SettingsGroupContainer {
                            Column {
                                WordsCardStyle.entries.forEachIndexed { idx, style ->
                                    RadioOptionRow(
                                        title = style.label,
                                        subtitle = style.subtitle,
                                        selected = settings.wordsCardStyle == style,
                                        onClick = { viewModel.setWordsCardStyle(style) },
                                        testTag = "summary_style_${style.name.lowercase()}",
                                    )
                                    if (idx < WordsCardStyle.entries.lastIndex) {
                                        SettingsDivider()
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Analytics Blocks
                item(key = "analytics_blocks") {
                    Column {
                        SectionLabel("Блоки аналитики (порядок и видимость)")
                        val enabled = settings.analyticsSections
                        val disabled = remember(enabled) {
                            AnalyticsSectionId.entries.filter { !enabled.contains(it) }
                        }

                        if (design.isNoAi) {
                            val combined = remember(enabled, disabled) {
                                enabled.mapIndexed { i, s -> Triple(s, true, i) } +
                                    disabled.map { s -> Triple(s, false, -1) }
                            }
                            SettingsGroupContainer {
                                Column {
                                    combined.forEachIndexed { rowIdx, (section, isEnabled, enabledIdx) ->
                                        val hasButtons = isEnabled && (enabledIdx > 0 || enabledIdx < enabled.lastIndex)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .toggleable(
                                                    value = isEnabled,
                                                    role = Role.Checkbox,
                                                    onValueChange = { next ->
                                                        viewModel.toggleAnalyticsSection(section, next)
                                                    },
                                                )
                                                .padding(vertical = if (hasButtons) 2.dp else 11.dp),
                                        ) {
                                            EditorialSquareCheckbox(checked = isEnabled)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = section.label,
                                                style = TextStyle(
                                                    fontFamily = design.font,
                                                    fontWeight = FontWeight.Normal,
                                                    fontSize = 15.sp,
                                                    letterSpacing = 0.sp,
                                                ),
                                                color = if (isEnabled) design.foregroundColor else design.mutedTextColor,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (hasButtons) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy((-8).dp),
                                                ) {
                                                    if (enabledIdx > 0) {
                                                        BoxedIconButton(
                                                            icon = Icons.Rounded.ArrowUpward,
                                                            contentDescription = "Переместить вверх",
                                                            onClick = { viewModel.moveAnalyticsSection(enabledIdx, -1) },
                                                            tint = design.foregroundColor,
                                                            testTag = "move_up_${section.key}",
                                                        )
                                                    }
                                                    if (enabledIdx < enabled.lastIndex) {
                                                        BoxedIconButton(
                                                            icon = Icons.Rounded.ArrowDownward,
                                                            contentDescription = "Переместить вниз",
                                                            onClick = { viewModel.moveAnalyticsSection(enabledIdx, 1) },
                                                            tint = design.foregroundColor,
                                                            testTag = "move_down_${section.key}",
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (rowIdx < combined.lastIndex) {
                                            SettingsDivider()
                                        }
                                    }
                                }
                            }
                        } else {
                            if (enabled.isNotEmpty()) {
                                SettingsGroupContainer {
                                    Column {
                                        enabled.forEachIndexed { idx, section ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                            ) {
                                                Checkbox(
                                                    checked = true,
                                                    onCheckedChange = {
                                                        viewModel.toggleAnalyticsSection(section, false)
                                                    },
                                                    colors = CheckboxDefaults.colors(
                                                        checkedColor = design.accent,
                                                        checkmarkColor = if (design.isDark) Color.Black else Color.White,
                                                    ),
                                                )
                                                Text(
                                                    text = section.label,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = design.foregroundColor,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (idx > 0) {
                                                    BoxedIconButton(
                                                        icon = Icons.Rounded.ArrowUpward,
                                                        contentDescription = "Переместить вверх",
                                                        onClick = { viewModel.moveAnalyticsSection(idx, -1) },
                                                        tint = design.foregroundColor,
                                                        testTag = "move_up_${section.key}",
                                                    )
                                                }
                                                if (idx < enabled.lastIndex) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    BoxedIconButton(
                                                        icon = Icons.Rounded.ArrowDownward,
                                                        contentDescription = "Переместить вниз",
                                                        onClick = { viewModel.moveAnalyticsSection(idx, 1) },
                                                        tint = design.foregroundColor,
                                                        testTag = "move_down_${section.key}",
                                                    )
                                                }
                                            }
                                            if (idx < enabled.lastIndex) {
                                                SettingsDivider()
                                            }
                                        }
                                    }
                                }
                            }

                            if (disabled.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                SettingsGroupContainer {
                                    Column {
                                        disabled.forEachIndexed { idx, section ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { viewModel.toggleAnalyticsSection(section, true) }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                            ) {
                                                Checkbox(
                                                    checked = false,
                                                    onCheckedChange = {
                                                        viewModel.toggleAnalyticsSection(section, true)
                                                    },
                                                    colors = CheckboxDefaults.colors(
                                                        uncheckedColor = design.mutedTextColor,
                                                    ),
                                                )
                                                Text(
                                                    text = section.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = design.mutedTextColor,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                            if (idx < disabled.lastIndex) {
                                                SettingsDivider()
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. Compact Format Detail Settings
                if (settings.analyticsSections.contains(AnalyticsSectionId.FORMAT_DETAIL)) {
                    item(key = "format_compact") {
                        Column(
                            modifier = if (settings.smoothPhysics) {
                                Modifier.animateItem(
                                    fadeInSpec = spring(stiffness = 450f),
                                    placementSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                                    fadeOutSpec = spring(stiffness = 450f),
                                )
                            } else {
                                Modifier
                            },
                        ) {
                            SectionLabel(
                                if (design.isNoAi) {
                                    "Блок «По форматам», компактный вид"
                                } else {
                                    "Настройки блока «По форматам · Компакт»"
                                },
                            )
                            SettingsGroupContainer {
                                Column {
                                    SwitchRow(
                                        title = "Без иконок",
                                        subtitle = "Скрыть иконки слева от названий форматов",
                                        checked = settings.formatCompactHideIcons,
                                        onCheckedChange = viewModel::setFormatCompactHideIcons,
                                    )
                                    SettingsDivider()
                                    SwitchRow(
                                        title = "Иконки в рамке",
                                        subtitle = "Помещать иконку формата в квадратный блок",
                                        checked = settings.formatCompactBoxIcons,
                                        onCheckedChange = viewModel::setFormatCompactBoxIcons,
                                    )
                                    SettingsDivider()
                                    SwitchRow(
                                        title = "Без числа тайтлов",
                                        subtitle = "Скрыть крупное число справа в строке формата",
                                        checked = settings.formatCompactHideCount,
                                        onCheckedChange = viewModel::setFormatCompactHideCount,
                                    )
                                    SettingsDivider()
                                    SwitchRow(
                                        title = "Число в рамке",
                                        subtitle = "Оформлять счётчик тайтлов внутри блока",
                                        checked = settings.formatCompactBoxCount,
                                        onCheckedChange = viewModel::setFormatCompactBoxCount,
                                    )
                                    SettingsDivider()
                                    SwitchRow(
                                        title = "Объединить серии и одиночные тома",
                                        subtitle = "Общая строка «Серии/Одиночные тома»",
                                        checked = settings.formatCompactMergePrint,
                                        onCheckedChange = viewModel::setFormatCompactMergePrint,
                                    )
                                    SettingsDivider()
                                    SwitchRow(
                                        title = "Названия «Печатное» и «Веб»",
                                        subtitle = "Объединить печатные форматы и сократить названия",
                                        checked = settings.formatCompactPrintNames,
                                        onCheckedChange = viewModel::setFormatCompactPrintNames,
                                    )
                                }
                            }
                        }
                    }
                }

                // 9. Goals Configuration
                item(key = "goals") {
                    Column {
                        SectionLabel("Цели")
                        SettingsGroupContainer {
                            Column {
                                GoalKey.entries.forEachIndexed { idx, goal ->
                                    val curTarget = settings.goals[goal] ?: 0
                                    ActionRow(
                                        icon = null,
                                        title = goal.label,
                                        subtitle = if (curTarget > 0) "Цель: ${fmtNum(curTarget)}" else "Не задана",
                                        onClick = { editingGoal = goal },
                                        testTag = "goal_row_${goal.key}",
                                    )
                                    if (idx < GoalKey.entries.lastIndex) {
                                        SettingsDivider()
                                    }
                                }
                            }
                        }
                    }
                }

                // 10. Data Section (JSON Export / Import / Reset)
                item(key = "data") {
                    Column {
                        SectionLabel("Данные")
                        SettingsGroupContainer {
                            Column {
                                ActionRow(
                                    icon = Icons.Rounded.Upload,
                                    title = if (design.isNoAi) "Экспорт библиотеки" else "Экспорт библиотеки (JSON)",
                                    subtitle = if (design.isNoAi) "Тайтлы, тома и главы в виде JSON" else "Сохранить все тайтлы, тома и диапазоны глав в файл",
                                    onClick = {
                                        exportLibraryLauncher.launch("readtracker_lite_library_${currentDateStamp()}.json")
                                    },
                                    testTag = "export_library_button",
                                )
                                SettingsDivider()
                                ActionRow(
                                    icon = Icons.Rounded.Download,
                                    title = if (design.isNoAi) "Импорт библиотеки" else "Импорт библиотеки (JSON)",
                                    subtitle = if (design.isNoAi) "Заменить коллекцию данными из JSON" else "Загрузить коллекцию (дополнить или заменить)",
                                    onClick = {
                                        importLibraryLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    testTag = "import_library_button",
                                )
                                SettingsDivider()
                                ActionRow(
                                    icon = Icons.Rounded.Upload,
                                    title = if (design.isNoAi) "Экспорт настроек" else "Экспорт настроек (JSON)",
                                    subtitle = "Сохранить тему, цвета, карточки и блоки аналитики",
                                    onClick = {
                                        exportSettingsLauncher.launch("readtracker_lite_settings_${currentDateStamp()}.json")
                                    },
                                    testTag = "export_settings_button",
                                )
                                SettingsDivider()
                                ActionRow(
                                    icon = Icons.Rounded.Download,
                                    title = if (design.isNoAi) "Импорт настроек" else "Импорт настроек (JSON)",
                                    subtitle = "Применить сохранённую конфигурацию из файла",
                                    onClick = {
                                        importSettingsLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    testTag = "import_settings_button",
                                )
                                SettingsDivider()
                                ActionRow(
                                    icon = Icons.Rounded.RestartAlt,
                                    title = "Сбросить настройки",
                                    subtitle = "Вернуть параметры к исходным, книги останутся",
                                    tint = design.statusColor(BookStatus.DROPPED),
                                    onClick = { showResetAllConfirm = true },
                                    testTag = "reset_settings_button",
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    // Rename Library Title Dialog
    if (showLibraryTitleDialog) {
        var text by remember { mutableStateOf(settings.customLibraryTitle) }
        if (design.isNoAi) {
            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
            EditorialDialog(
                onDismissRequest = { showLibraryTitleDialog = false },
                title = "Название раздела",
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Оставьте пустым для стандартного названия «Библиотека».",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            singleLine = true,
                            placeholder = { Text("Библиотека") },
                            textStyle = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            shape = RoundedCornerShape(design.cardRadius),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = design.accent,
                                unfocusedBorderColor = design.dividerColor,
                                focusedTextColor = design.foregroundColor,
                                unfocusedTextColor = design.foregroundColor,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("input_custom_library_title"),
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.setCustomLibraryTitle(text)
                            showLibraryTitleDialog = false
                        },
                        modifier = Modifier.testTag("save_custom_library_title"),
                    ) {
                        Text(
                            text = "Сохранить",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.accent,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLibraryTitleDialog = false }) {
                        Text(
                            text = "Отмена",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                },
            )
        } else {
            AlertDialog(
                onDismissRequest = { showLibraryTitleDialog = false },
                containerColor = design.cardColor,
                shape = RoundedCornerShape(design.cardRadius + 2.dp),
                title = {
                    Text(
                        text = "Название заголовка",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        color = design.foregroundColor,
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Оставьте пустым для стандартного названия «Библиотека».",
                            style = MaterialTheme.typography.bodySmall,
                            color = design.mutedTextColor,
                        )
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            singleLine = true,
                            placeholder = { Text("Библиотека") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = design.accent,
                                unfocusedBorderColor = design.dividerColor,
                                focusedTextColor = design.foregroundColor,
                                unfocusedTextColor = design.foregroundColor,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_custom_library_title"),
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.setCustomLibraryTitle(text)
                            showLibraryTitleDialog = false
                        },
                        modifier = Modifier.testTag("save_custom_library_title"),
                    ) {
                        Text("Сохранить", color = design.accent, fontWeight = noAiWeight(FontWeight.Bold))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLibraryTitleDialog = false }) {
                        Text("Отмена", color = design.mutedTextColor)
                    }
                },
            )
        }
    }

    // Goal Editor Dialog
    editingGoal?.let { goal ->
        var text by remember(goal) {
            mutableStateOf((settings.goals[goal] ?: 0).takeIf { it > 0 }?.toString() ?: "")
        }
        if (design.isNoAi) {
            val focusRequester = remember(goal) { FocusRequester() }
            LaunchedEffect(goal) { runCatching { focusRequester.requestFocus() } }
            val goalDialogTitle = when (goal) {
                GoalKey.WORDS -> "Цель по словам"
                GoalKey.VOLUMES -> "Цель по томам"
                GoalKey.SERIES -> "Цель по сериям"
                GoalKey.WEB -> "Цель по веб-новеллам"
            }
            EditorialDialog(
                onDismissRequest = { editingGoal = null },
                title = goalDialogTitle,
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = text,
                            onValueChange = { raw -> text = raw.filter { it.isDigit() } },
                            singleLine = true,
                            placeholder = { Text("0") },
                            textStyle = editorialMonoStyle().copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(design.cardRadius),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = design.accent,
                                unfocusedBorderColor = design.dividerColor,
                                focusedTextColor = design.foregroundColor,
                                unfocusedTextColor = design.foregroundColor,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                        Text(
                            text = "0, чтобы убрать цель",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.5.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.setGoal(goal, text.toIntOrNull() ?: 0)
                            editingGoal = null
                        },
                    ) {
                        Text(
                            text = "Сохранить",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.accent,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingGoal = null }) {
                        Text(
                            text = "Отмена",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                },
            )
        } else {
            AlertDialog(
                onDismissRequest = { editingGoal = null },
                containerColor = design.cardColor,
                shape = RoundedCornerShape(design.cardRadius + 2.dp),
                title = {
                    Text(
                        text = goal.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        color = design.foregroundColor,
                    )
                },
                text = {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { raw -> text = raw.filter { it.isDigit() } },
                        singleLine = true,
                        label = { Text("Целевое значение (0, чтобы убрать)") },
                        textStyle = NumberTextStyle.copy(fontSize = 15.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = design.accent,
                            unfocusedBorderColor = design.dividerColor,
                            focusedTextColor = design.foregroundColor,
                            unfocusedTextColor = design.foregroundColor,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.setGoal(goal, text.toIntOrNull() ?: 0)
                            editingGoal = null
                        },
                    ) {
                        Text("Сохранить", color = design.accent, fontWeight = noAiWeight(FontWeight.Bold))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingGoal = null }) {
                        Text("Отмена", color = design.mutedTextColor)
                    }
                },
            )
        }
    }

    // Colors Overview Dialog
    if (showColorsDialog) {
        if (design.isNoAi) {
            EditorialDialog(
                onDismissRequest = { showColorsDialog = false },
                title = "Настройка цветов",
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    ) {
                        ColorTarget.entries.forEachIndexed { idx, target ->
                            val curColor = Color(settings.colorForTarget(target))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingColorTarget = target }
                                    .padding(vertical = 10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(curColor)
                                        .border(1.dp, design.dividerColor, RoundedCornerShape(2.dp)),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = target.label,
                                    style = TextStyle(
                                        fontFamily = design.font,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 15.sp,
                                        letterSpacing = 0.sp,
                                    ),
                                    color = design.foregroundColor,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (idx < ColorTarget.entries.lastIndex) {
                                EditorialHairlineDivider()
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showColorsDialog = false }) {
                        Text(
                            text = "Готово",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.accent,
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showColorsDialog = false
                            showResetColorsConfirm = true
                        },
                    ) {
                        Text(
                            text = "Сбросить цвета",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.statusColor(BookStatus.DROPPED),
                        )
                    }
                },
            )
        } else {
            AlertDialog(
                onDismissRequest = { showColorsDialog = false },
                containerColor = design.cardColor,
                shape = RoundedCornerShape(design.cardRadius + 2.dp),
                title = {
                    Text(
                        text = "Настройка цветов",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        color = design.foregroundColor,
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    ) {
                        ColorTarget.entries.forEach { target ->
                            val curColor = Color(settings.colorForTarget(target))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(design.smallRadius))
                                    .clickable { editingColorTarget = target }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(curColor)
                                        .border(1.dp, design.dividerColor, CircleShape),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = target.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = design.foregroundColor,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = design.mutedTextColor,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showColorsDialog = false }) {
                        Text("Готово", color = design.accent, fontWeight = noAiWeight(FontWeight.Bold))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showColorsDialog = false
                            showResetColorsConfirm = true
                        },
                    ) {
                        Text("Сбросить цвета", color = design.statusColor(BookStatus.DROPPED))
                    }
                },
            )
        }
    }

    // Individual Swatch Picker Dialog
    editingColorTarget?.let { target ->
        val selectedArgb = settings.colorForTarget(target)
        if (design.isNoAi) {
            EditorialDialog(
                onDismissRequest = { editingColorTarget = null },
                title = target.label,
                text = {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PresetColorSwatches.forEach { argb ->
                            val isSelected = argb == selectedArgb
                            val swatchShape = RoundedCornerShape(design.cardRadius)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(swatchShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) design.foregroundColor else design.dividerColor,
                                        shape = swatchShape,
                                    )
                                    .clickable {
                                        viewModel.setColor(target, argb)
                                        editingColorTarget = null
                                    },
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.setColor(target, target.defaultColor)
                            editingColorTarget = null
                        },
                    ) {
                        Text(
                            text = "По умолчанию",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.accent,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingColorTarget = null }) {
                        Text(
                            text = "Закрыть",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                },
            )
        } else {
            AlertDialog(
                onDismissRequest = { editingColorTarget = null },
                containerColor = design.cardColor,
                shape = RoundedCornerShape(design.cardRadius + 2.dp),
                title = {
                    Text(
                        text = target.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        color = design.foregroundColor,
                    )
                },
                text = {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PresetColorSwatches.forEach { argb ->
                            val isSelected = argb == selectedArgb
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) design.foregroundColor else design.dividerColor,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        viewModel.setColor(target, argb)
                                        editingColorTarget = null
                                    },
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.setColor(target, target.defaultColor)
                            editingColorTarget = null
                        },
                    ) {
                        Text("По умолчанию", color = design.accent)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingColorTarget = null }) {
                        Text("Закрыть", color = design.mutedTextColor)
                    }
                },
            )
        }
    }

    // Reset Colors Confirmation
    if (showResetColorsConfirm) {
        if (design.isNoAi) {
            EditorialDialog(
                onDismissRequest = { showResetColorsConfirm = false },
                title = "Сбросить цвета?",
                text = {
                    Text(
                        text = "Все цвета акцента, статусов и форматов вернутся к стандартным.",
                        style = TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            letterSpacing = 0.sp,
                        ),
                        color = design.mutedTextColor,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.resetColors()
                            showResetColorsConfirm = false
                            showMessage("Цвета сброшены")
                        },
                    ) {
                        Text(
                            text = "Сбросить",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.statusColor(BookStatus.DROPPED),
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetColorsConfirm = false }) {
                        Text(
                            text = "Отмена",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                },
            )
        } else {
            AlertDialog(
                onDismissRequest = { showResetColorsConfirm = false },
                containerColor = design.cardColor,
                shape = RoundedCornerShape(design.cardRadius + 2.dp),
                title = { Text("Сбросить цвета?", color = design.foregroundColor) },
                text = {
                    Text(
                        text = "Все цвета акцента, статусов и форматов вернутся к стандартным.",
                        color = design.mutedTextColor,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.resetColors()
                            showResetColorsConfirm = false
                            showMessage("Цвета сброшены")
                        },
                    ) {
                        Text("Сбросить", color = design.statusColor(BookStatus.DROPPED), fontWeight = noAiWeight(FontWeight.Bold))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetColorsConfirm = false }) {
                        Text("Отмена", color = design.mutedTextColor)
                    }
                },
            )
        }
    }

    // Reset All Settings Confirmation
    if (showResetAllConfirm) {
        if (design.isNoAi) {
            EditorialDialog(
                onDismissRequest = { showResetAllConfirm = false },
                title = "Сбросить настройки?",
                text = {
                    Text(
                        text = "Параметры вернутся к исходным, книги останутся.",
                        style = TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            letterSpacing = 0.sp,
                        ),
                        color = design.mutedTextColor,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.resetAllSettings()
                            showResetAllConfirm = false
                            showMessage("Настройки сброшены")
                        },
                    ) {
                        Text(
                            text = "Сбросить",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.statusColor(BookStatus.DROPPED),
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetAllConfirm = false }) {
                        Text(
                            text = "Отмена",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                },
            )
        } else {
            AlertDialog(
                onDismissRequest = { showResetAllConfirm = false },
                containerColor = design.cardColor,
                shape = RoundedCornerShape(design.cardRadius + 2.dp),
                title = { Text("Сбросить все настройки?", color = design.foregroundColor) },
                text = {
                    Text(
                        text = "Все параметры и цвета вернутся к значениям по умолчанию. Библиотека не изменится.",
                        color = design.mutedTextColor,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.resetAllSettings()
                            showResetAllConfirm = false
                            showMessage("Настройки сброшены")
                        },
                    ) {
                        Text("Сбросить", color = design.statusColor(BookStatus.DROPPED), fontWeight = noAiWeight(FontWeight.Bold))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetAllConfirm = false }) {
                        Text("Отмена", color = design.mutedTextColor)
                    }
                },
            )
        }
    }

    // Import Library Mode Dialog (Merge vs Replace)
    pendingImportedBooks?.let { imported ->
        if (design.isNoAi) {
            EditorialDialog(
                onDismissRequest = { pendingImportedBooks = null },
                title = "Импорт библиотеки (${imported.size})",
                text = {
                    Text(
                        text = "Дополнить текущую библиотеку или полностью заменить её содержимым файла?",
                        style = TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            letterSpacing = 0.sp,
                        ),
                        color = design.mutedTextColor,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingImportedBooks = null
                            scope.launch {
                                viewModel.applyLibraryImport(imported, merge = true)
                                showMessage("Добавлено/обновлено: ${imported.size}")
                            }
                        },
                    ) {
                        Text(
                            text = "Дополнить",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.accent,
                        )
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = { pendingImportedBooks = null }) {
                            Text(
                                text = "Отмена",
                                style = TextStyle(
                                    fontFamily = design.font,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 15.sp,
                                    letterSpacing = 0.sp,
                                ),
                                color = design.mutedTextColor,
                            )
                        }
                        TextButton(
                            onClick = {
                                pendingImportedBooks = null
                                pendingReplaceAllConfirm = imported
                            },
                        ) {
                            Text(
                                text = "Заменить",
                                style = TextStyle(
                                    fontFamily = design.font,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    letterSpacing = 0.sp,
                                ),
                                color = design.statusColor(BookStatus.DROPPED),
                            )
                        }
                    }
                },
            )
        } else {
            AlertDialog(
                onDismissRequest = { pendingImportedBooks = null },
                containerColor = design.cardColor,
                shape = RoundedCornerShape(design.cardRadius + 2.dp),
                title = {
                    Text(
                        text = "Импорт библиотеки (${imported.size})",
                        color = design.foregroundColor,
                    )
                },
                text = {
                    Text(
                        text = "Дополнить текущую библиотеку или полностью заменить её содержимым файла?",
                        color = design.mutedTextColor,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingImportedBooks = null
                            scope.launch {
                                viewModel.applyLibraryImport(imported, merge = true)
                                showMessage("Добавлено/обновлено: ${imported.size}")
                            }
                        },
                    ) {
                        Text("Дополнить", color = design.accent, fontWeight = noAiWeight(FontWeight.Bold))
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = { pendingImportedBooks = null }) {
                            Text("Отмена", color = design.mutedTextColor)
                        }
                        TextButton(
                            onClick = {
                                pendingImportedBooks = null
                                pendingReplaceAllConfirm = imported
                            },
                        ) {
                            Text("Заменить", color = design.statusColor(BookStatus.DROPPED), fontWeight = noAiWeight(FontWeight.Bold))
                        }
                    }
                },
            )
        }
    }

    // Extra Confirmation for Replace All
    pendingReplaceAllConfirm?.let { imported ->
        if (design.isNoAi) {
            EditorialDialog(
                onDismissRequest = { pendingReplaceAllConfirm = null },
                title = "Заменить всю библиотеку?",
                text = {
                    Text(
                        text = "Текущие записи будут удалены и заменены данными из файла (${imported.size} тайтлов).",
                        style = TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            letterSpacing = 0.sp,
                        ),
                        color = design.mutedTextColor,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingReplaceAllConfirm = null
                            scope.launch {
                                viewModel.applyLibraryImport(imported, merge = false)
                                showMessage("Загружено: ${imported.size} тайтлов")
                            }
                        },
                    ) {
                        Text(
                            text = "Заменить",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.statusColor(BookStatus.DROPPED),
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingReplaceAllConfirm = null }) {
                        Text(
                            text = "Отмена",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                },
            )
        } else {
            AlertDialog(
                onDismissRequest = { pendingReplaceAllConfirm = null },
                containerColor = design.cardColor,
                shape = RoundedCornerShape(design.cardRadius + 2.dp),
                title = { Text("Заменить всю библиотеку?", color = design.foregroundColor) },
                text = {
                    Text(
                        text = "Текущие записи будут удалены и заменены данными из файла (${imported.size} тайтлов).",
                        color = design.mutedTextColor,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingReplaceAllConfirm = null
                            scope.launch {
                                viewModel.applyLibraryImport(imported, merge = false)
                                showMessage("Загружено: ${imported.size} тайтлов")
                            }
                        },
                    ) {
                        Text("Заменить", color = design.statusColor(BookStatus.DROPPED), fontWeight = noAiWeight(FontWeight.Bold))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingReplaceAllConfirm = null }) {
                        Text("Отмена", color = design.mutedTextColor)
                    }
                },
            )
        }
    }

    // Import Settings Confirmation
    pendingSettingsJson?.let { raw ->
        if (design.isNoAi) {
            EditorialDialog(
                onDismissRequest = { pendingSettingsJson = null },
                title = "Применить настройки?",
                text = {
                    Text(
                        text = "Текущие параметры и цвета будут заменены значениями из файла. Библиотека не изменится.",
                        style = TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            letterSpacing = 0.sp,
                        ),
                        color = design.mutedTextColor,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingSettingsJson = null
                            scope.launch {
                                val result = viewModel.importSettingsFromJson(raw)
                                result.onSuccess {
                                    showMessage("Настройки применены")
                                }.onFailure { e ->
                                    showMessage("Ошибка импорта: ${e.message ?: "неверный формат"}")
                                }
                            }
                        },
                    ) {
                        Text(
                            text = "Применить",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.accent,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingSettingsJson = null }) {
                        Text(
                            text = "Отмена",
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                },
            )
        } else {
            AlertDialog(
                onDismissRequest = { pendingSettingsJson = null },
                containerColor = design.cardColor,
                shape = RoundedCornerShape(design.cardRadius + 2.dp),
                title = { Text("Применить настройки?", color = design.foregroundColor) },
                text = {
                    Text(
                        text = "Текущие параметры и цвета будут заменены значениями из файла. Библиотека не изменится.",
                        color = design.mutedTextColor,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingSettingsJson = null
                            scope.launch {
                                val result = viewModel.importSettingsFromJson(raw)
                                result.onSuccess {
                                    showMessage("Настройки применены")
                                }.onFailure { e ->
                                    showMessage("Ошибка импорта: ${e.message ?: "неверный формат"}")
                                }
                            }
                        },
                    ) {
                        Text("Применить", color = design.accent, fontWeight = noAiWeight(FontWeight.Bold))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingSettingsJson = null }) {
                        Text("Отмена", color = design.mutedTextColor)
                    }
                },
            )
        }
    }
}

@Composable
private fun EditorialSquareCheckbox(
    checked: Boolean,
) {
    val design = LocalAppDesign.current
    val shape = RoundedCornerShape(3.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(16.dp)
            .clip(shape)
            .background(if (checked) design.accent else Color.Transparent)
            .border(
                width = 1.5.dp,
                color = if (checked) design.accent else design.mutedTextColor,
                shape = shape,
            ),
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun SettingsGroupContainer(
    content: @Composable () -> Unit,
) {
    val design = LocalAppDesign.current
    if (design.isNoAi) {
        Column(modifier = Modifier.fillMaxWidth()) {
            EditorialHairlineDivider()
            content()
            EditorialHairlineDivider()
        }
    } else {
        StyledCardContainer(content = content)
    }
}

@Composable
private fun CardStyleOptionTile(
    style: CardStyle,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val design = LocalAppDesign.current
    val smooth = LocalSmoothPhysics.current
    val lineColor = if (design.isNoAi) {
        design.foregroundColor.copy(alpha = 0.28f)
    } else {
        design.foregroundColor.copy(alpha = if (design.isDark) 0.24f else 0.22f)
    }
    val accentColor = if (selected) design.accent else design.mutedTextColor.copy(alpha = 0.7f)
    val previewBg by animateColorAsState(
        targetValue = when {
            selected -> design.accent.copy(alpha = 0.08f)
            design.isNoAi -> design.backgroundColor
            else -> design.boxButtonColor
        },
        animationSpec = if (smooth) spring(stiffness = 500f) else snap(),
        label = "card_style_bg",
    )
    val previewBorder by animateColorAsState(
        targetValue = when {
            selected -> design.accent.copy(alpha = if (design.isNoAi) 0.85f else 0.7f)
            design.isNoAi -> design.dividerColor
            else -> lineColor
        },
        animationSpec = if (smooth) spring(stiffness = 500f) else snap(),
        label = "card_style_border",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .let { if (design.isNoAi) it.semantics { this.selected = selected } else it }
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (design.isNoAi) 0.dp else 16.dp,
                vertical = if (design.isNoAi) 11.dp else 12.dp,
            ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(50.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(design.smallRadius))
                .background(previewBg)
                .border(
                    width = if (selected) 1.5.dp else if (design.isNoAi) 1.dp else 0.8.dp,
                    color = previewBorder,
                    shape = RoundedCornerShape(design.smallRadius),
                )
                .padding(5.dp),
        ) {
            CardStyleMiniPreview(
                style = style,
                accentColor = accentColor,
                lineColor = lineColor,
                isEditorial = design.isNoAi,
                hairlineColor = design.dividerColor,
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = style.label,
                style = if (design.isNoAi) {
                    TextStyle(
                        fontFamily = design.font,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 15.sp,
                        letterSpacing = 0.sp,
                    )
                } else {
                    MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    )
                },
                color = if (selected) design.accent else design.foregroundColor,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = style.subtitle,
                style = if (design.isNoAi) {
                    TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.sp,
                    )
                } else {
                    MaterialTheme.typography.bodySmall
                },
                color = design.mutedTextColor,
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (design.isNoAi) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (selected) design.accent else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (selected) design.accent else design.mutedTextColor,
                        shape = CircleShape,
                    ),
            )
        } else {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) design.accent else design.mutedTextColor.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CardStyleMiniPreview(
    style: CardStyle,
    accentColor: Color,
    lineColor: Color,
    isEditorial: Boolean = false,
    hairlineColor: Color = lineColor,
) {
    if (isEditorial) {
        when (style) {
            CardStyle.COMPACT -> {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(hairlineColor))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(modifier = Modifier.weight(1f).height(3.5.dp).background(lineColor))
                            Spacer(modifier = Modifier.width(3.dp))
                            Box(modifier = Modifier.width(8.dp).height(3.5.dp).background(accentColor))
                        }
                        Box(modifier = Modifier.width(20.dp).height(2.5.dp).background(lineColor.copy(alpha = 0.65f)))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(hairlineColor),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .fillMaxHeight()
                                    .background(accentColor),
                            )
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(hairlineColor))
                }
            }
            CardStyle.MINIMAL -> {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(hairlineColor))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(modifier = Modifier.weight(1f).height(3.5.dp).background(lineColor))
                            Spacer(modifier = Modifier.width(3.dp))
                            Box(modifier = Modifier.width(8.dp).height(3.5.dp).background(accentColor))
                        }
                        Box(modifier = Modifier.width(24.dp).height(2.5.dp).background(lineColor.copy(alpha = 0.65f)))
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(hairlineColor))
                }
            }
            CardStyle.NUMBERS -> {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(hairlineColor))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(3.5.dp).background(lineColor))
                            Box(modifier = Modifier.width(12.dp).height(2.5.dp).background(lineColor.copy(alpha = 0.65f)))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(modifier = Modifier.width(10.dp).height(4.5.dp).background(accentColor))
                            Box(modifier = Modifier.width(7.dp).height(2.5.dp).background(lineColor.copy(alpha = 0.65f)))
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(hairlineColor))
                }
            }
        }
        return
    }
    when (style) {
        CardStyle.COMPACT -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(accentColor),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(lineColor),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accentColor.copy(alpha = 0.55f)),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(lineColor),
                    )
                }
            }
        }

        CardStyle.MINIMAL -> {
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(lineColor),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accentColor.copy(alpha = 0.55f)),
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                    Spacer(modifier = Modifier.width(3.5.dp))
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(lineColor),
                    )
                }
            }
        }

        CardStyle.NUMBERS -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accentColor),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(lineColor),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(lineColor),
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accentColor),
                    )
                    Spacer(modifier = Modifier.height(2.5.dp))
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(lineColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    val design = LocalAppDesign.current
    if (design.isNoAi) {
        EditorialHairlineDivider()
    } else {
        HorizontalDivider(
            thickness = 0.7.dp,
            color = design.dividerColor,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun RadioOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    val design = LocalAppDesign.current
    if (design.isNoAi) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .let { if (testTag != null) it.testTag(testTag) else it }
                .semantics { this.selected = selected }
                .clickable(role = Role.RadioButton, onClick = onClick)
                .padding(vertical = 11.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (selected) design.accent else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (selected) design.accent else design.mutedTextColor,
                        shape = CircleShape,
                    ),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 15.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = design.foregroundColor,
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = design.mutedTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = design.accent,
                unselectedColor = design.mutedTextColor,
            ),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = design.foregroundColor,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = design.mutedTextColor,
            )
        }
    }
}

@Composable
private fun ScaleSettingRow(
    title: String,
    subtitle: String,
    value: Float,
    min: Float,
    max: Float,
    step: Float,
    onValueChange: (Float) -> Unit,
    testTagPrefix: String,
) {
    val design = LocalAppDesign.current
    val pct = (value * 100f).roundToInt()
    val isDefault = abs(value - 1.0f) < 0.01f
    val stepsCount = (((max - min) / step).roundToInt() - 1).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (design.isNoAi) 0.dp else 16.dp,
                vertical = if (design.isNoAi) 11.dp else 10.dp,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = if (design.isNoAi) {
                        TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            letterSpacing = 0.sp,
                        )
                    } else {
                        MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    },
                    color = design.foregroundColor,
                )
                Text(
                    text = subtitle,
                    style = if (design.isNoAi) {
                        TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.sp,
                        )
                    } else {
                        MaterialTheme.typography.bodySmall
                    },
                    color = design.mutedTextColor,
                    maxLines = if (design.isNoAi) 1 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(design.smallRadius))
                    .background(
                        when {
                            !isDefault -> design.accent.copy(alpha = 0.14f)
                            design.isNoAi -> design.backgroundColor
                            else -> design.boxButtonColor
                        },
                    )
                    .then(
                        if (design.isNoAi) {
                            Modifier.border(
                                1.dp,
                                if (isDefault) design.dividerColor else design.accent.copy(alpha = 0.6f),
                                RoundedCornerShape(design.smallRadius),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (!isDefault) {
                            Modifier.clickable { onValueChange(1.0f) }
                        } else {
                            Modifier
                        },
                    )
                    .testTag("badge_${testTagPrefix}_reset")
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = when {
                        isDefault -> "$pct%"
                        design.isNoAi -> "$pct%, сброс"
                        else -> "$pct% · сброс"
                    },
                    style = (if (design.isNoAi) editorialMonoStyle() else NumberTextStyle).copy(
                        fontSize = if (design.isNoAi) 12.5.sp else 11.5.sp,
                        fontWeight = if (design.isNoAi) {
                            if (isDefault) FontWeight.Normal else FontWeight.SemiBold
                        } else {
                            FontWeight.Bold
                        },
                        letterSpacing = 0.sp,
                    ),
                    color = if (isDefault) design.mutedTextColor else design.accent,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            IconButton(
                onClick = { onValueChange((value - step).coerceIn(min, max)) },
                enabled = value > min + 0.005f,
                modifier = Modifier.testTag("btn_${testTagPrefix}_minus"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Уменьшить: $title",
                    tint = if (value > min + 0.005f) design.foregroundColor else design.mutedTextColor.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp),
                )
            }
            Slider(
                value = value.coerceIn(min, max),
                onValueChange = onValueChange,
                valueRange = min..max,
                steps = stepsCount,
                colors = SliderDefaults.colors(
                    thumbColor = design.accent,
                    activeTrackColor = design.accent,
                    inactiveTrackColor = design.trackColor,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("slider_$testTagPrefix"),
            )
            IconButton(
                onClick = { onValueChange((value + step).coerceIn(min, max)) },
                enabled = value < max - 0.005f,
                modifier = Modifier.testTag("btn_${testTagPrefix}_plus"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Увеличить: $title",
                    tint = if (value < max - 0.005f) design.foregroundColor else design.mutedTextColor.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    val design = LocalAppDesign.current
    if (design.isNoAi) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(vertical = 11.dp),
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
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = design.mutedTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            EditorialSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
            )
        }
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = design.foregroundColor,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = design.mutedTextColor,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = design.accent,
            ),
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color? = null,
    testTag: String? = null,
) {
    val design = LocalAppDesign.current
    if (design.isNoAi) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .let { if (testTag != null) it.testTag(testTag) else it }
                .clickable(onClick = onClick)
                .padding(vertical = 11.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = if (tint != null) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 15.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = tint ?: design.foregroundColor,
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = design.mutedTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint ?: design.accent,
                modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = tint ?: design.foregroundColor,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = design.mutedTextColor,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = design.mutedTextColor,
            modifier = Modifier.size(18.dp),
        )
    }
}

private fun currentDateStamp(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private suspend fun writeTextToUri(context: Context, uri: Uri, content: String) {
    withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
            stream.flush()
        } ?: error("Не удалось открыть файл для записи")
    }
}

private suspend fun readTextFromUri(context: Context, uri: Uri): String =
    withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Не удалось прочитать выбранный файл")
    }
