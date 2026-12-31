package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.backup.ImportedLibraryData
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.model.LibraryTab
import com.example.data.model.formatWordCount
import com.example.data.model.pluralRu
import com.example.data.settings.AccentPresets
import com.example.data.settings.AnalyticsBlock
import com.example.data.settings.AppFontOption
import com.example.data.settings.AppSettings
import com.example.data.settings.BookStatusOrder
import com.example.data.settings.CardStyle
import com.example.data.settings.ColorRole
import com.example.data.settings.ColorThemePreset
import com.example.data.settings.DarkThemePresets
import com.example.data.settings.GoalKey
import com.example.data.settings.GoalsState
import com.example.data.settings.StatusTabStyle
import com.example.data.settings.SummaryMetricKey
import com.example.data.settings.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.components.AppIcons
import com.example.ui.components.BookCard
import com.example.ui.components.LibraryBottomSheet
import com.example.ui.components.LibraryDialog
import com.example.ui.components.LibraryListActionItem
import com.example.ui.components.LibraryRadioListItem
import com.example.ui.components.LibrarySegmentedRow
import com.example.ui.components.LibrarySwitchListItem
import com.example.ui.components.LibraryTextField
import com.example.ui.components.SectionDivider
import com.example.ui.components.TelegramCircleBadge
import com.example.ui.components.TelegramGroupCard
import com.example.ui.theme.LocalCustomColors
import com.example.ui.theme.TelegramPalette
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.relativeLuminance
import com.example.ui.theme.rememberStatusColors
import com.example.ui.theme.resolveColorRoleColor
import com.example.ui.theme.tabular
import com.example.ui.theme.toHexString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PreviewBookSample = BookSummary(
    id = "preview_sample",
    name = "Повелитель тайн",
    status = BookStatus.READING,
    format = BookFormat.SERIES,
    countVolumes = true,
    totalVolumes = 8.0,
    totalWords = 485_000,
    readVolumes = 5.0,
    formattedWords = "485 000",
    progressLabel = "5/8 т.",
)

private enum class SettingsSheet {
    APPEARANCE,
    CARDS,
    GOALS,
    ANALYTICS,
    BACKUP,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    goals: GoalsState,
    titlesCount: Int,
    totalWordsCount: Int = 0,
    viewModel: MainViewModel,
    hasFloatingBottomBar: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    var activeSheet by remember { mutableStateOf<SettingsSheet?>(null) }
    var showAllColorsSheet by remember { mutableStateOf(false) }
    var showSaveThemeSheet by remember { mutableStateOf(false) }
    var deletingSavedTheme by remember { mutableStateOf<ColorThemePreset?>(null) }
    var showFontSheet by remember { mutableStateOf(false) }
    var editingColorRole by remember { mutableStateOf<ColorRole?>(null) }
    var editingGoal by remember { mutableStateOf<GoalKey?>(null) }
    var showLibraryTitleDialog by remember { mutableStateOf(false) }
    var pendingLibraryImport by remember { mutableStateOf<ImportedLibraryData?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }

    val exportLibraryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.Default) { viewModel.buildLibraryExportJson() }
                val ok = writeTextToUri(context, uri, json)
                if (ok) {
                    viewModel.showSnackbar("Резервная копия сохранена")
                } else {
                    viewModel.showSnackbar("Не удалось сохранить файл", isError = true)
                }
            }
        }
    }

    val importLibraryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = readTextFromUri(context, uri)
                if (raw == null) {
                    viewModel.showSnackbar("Не удалось прочитать файл", isError = true)
                } else {
                    val result = withContext(Dispatchers.Default) { viewModel.parseLibraryImport(raw) }
                    result.fold(
                        onSuccess = { data -> pendingLibraryImport = data },
                        onFailure = { err ->
                            viewModel.showSnackbar(viewModel.mapImportErrorMessage(err), isError = true)
                        },
                    )
                }
            }
        }
    }

    val exportSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.Default) { viewModel.buildSettingsExportJson() }
                val ok = writeTextToUri(context, uri, json)
                if (ok) {
                    viewModel.showSnackbar("Настройки экспортированы")
                } else {
                    viewModel.showSnackbar("Не удалось сохранить файл", isError = true)
                }
            }
        }
    }

    val importSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = readTextFromUri(context, uri)
                if (raw == null) {
                    viewModel.showSnackbar("Не удалось прочитать файл", isError = true)
                } else {
                    val result = withContext(Dispatchers.Default) { viewModel.parseSettingsImport(raw) }
                    result.fold(
                        onSuccess = { imported -> viewModel.applySettingsImport(imported) },
                        onFailure = { err ->
                            viewModel.showSnackbar(viewModel.mapImportErrorMessage(err), isError = true)
                        },
                    )
                }
            }
        }
    }

    val customColors = LocalCustomColors.current
    val customOverridesCount = customColors.overrideCount()
    val accentName = if (settings.useDynamicColor && dynamicAvailable) {
        "Material You"
    } else {
        AccentPresets.all.firstOrNull {
            it.hex.equals(settings.accentHex, ignoreCase = true)
        }?.name ?: settings.accentHex
    }
    val activeColorPresetName = remember(settings) {
        (settings.savedColorThemes + DarkThemePresets.all)
            .firstOrNull { it.matches(settings) }
            ?.name
    }
    val appearanceSubtitle = when {
        activeColorPresetName != null -> "${settings.theme.label} · $activeColorPresetName"
        customOverridesCount > 0 -> "${settings.theme.label} · Своя палитра ($customOverridesCount)"
        else -> "${settings.theme.label} · $accentName"
    }
    val activeGoalsCount = GoalKey.entries.count { (goals.valueFor(it) ?: 0) > 0 }
    val enabledBlocksCount = settings.enabledAnalyticsBlocks.size

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val useTwoColumnSettings = maxWidth >= 840.dp
            val titleWord = pluralRu(titlesCount, "тайтл", "тайтла", "тайтлов")
            val statsLine = if (totalWordsCount > 0) {
                "$titlesCount $titleWord · ${formatWordCount(totalWordsCount)} слов"
            } else {
                "$titlesCount $titleWord в библиотеке"
            }

            if (useTwoColumnSettings) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 980.dp)
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.36f)
                            .padding(top = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TelegramCircleBadge(
                            icon = AppIcons.LibraryFilled,
                            color = MaterialTheme.colorScheme.primary,
                            iconTint = MaterialTheme.colorScheme.onPrimary,
                            size = 92.dp,
                            iconSize = 44.dp,
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "ReadTracker",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = statsLine,
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(0.64f)
                            .testTag("settings_list"),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            TelegramGroupCard {
                                LibraryListActionItem(
                                    headline = "Внешний вид и тема",
                                    supporting = appearanceSubtitle,
                                    leadingIcon = AppIcons.PaletteFilled,
                                    leadingBadgeColor = TelegramPalette.BadgeBlue,
                                    onClick = { activeSheet = SettingsSheet.APPEARANCE },
                                    modifier = Modifier.testTag("settings_open_appearance"),
                                    trailing = {
                                        Icon(
                                            imageVector = AppIcons.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.offset(x = 6.dp),
                                        )
                                    },
                                )
                                SectionDivider(insetStart = 68.dp)
                                LibraryListActionItem(
                                    headline = "Отображение книг",
                                    supporting = "${settings.cardStyle.label} · ${settings.statusTabStyle.label}",
                                    leadingIcon = AppIcons.BadgeLayers,
                                    leadingBadgeColor = TelegramPalette.BadgeOrange,
                                    onClick = { activeSheet = SettingsSheet.CARDS },
                                    modifier = Modifier.testTag("settings_open_cards"),
                                    trailing = {
                                        Icon(
                                            imageVector = AppIcons.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.offset(x = 6.dp),
                                        )
                                    },
                                )
                                SectionDivider(insetStart = 68.dp)
                                LibraryListActionItem(
                                    headline = "Цели чтения",
                                    supporting = if (activeGoalsCount > 0) {
                                        "Активных целей: $activeGoalsCount"
                                    } else {
                                        "Не заданы"
                                    },
                                    leadingIcon = AppIcons.TargetFilled,
                                    leadingBadgeColor = TelegramPalette.BadgeGreen,
                                    onClick = { activeSheet = SettingsSheet.GOALS },
                                    modifier = Modifier.testTag("settings_open_goals"),
                                    trailing = {
                                        Icon(
                                            imageVector = AppIcons.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.offset(x = 6.dp),
                                        )
                                    },
                                )
                                SectionDivider(insetStart = 68.dp)
                                LibraryListActionItem(
                                    headline = "Аналитика и блоки",
                                    supporting = "Показано блоков: $enabledBlocksCount из ${AnalyticsBlock.entries.size}",
                                    leadingIcon = AppIcons.BadgePie,
                                    leadingBadgeColor = TelegramPalette.BadgeRed,
                                    onClick = { activeSheet = SettingsSheet.ANALYTICS },
                                    modifier = Modifier.testTag("settings_open_analytics"),
                                    trailing = {
                                        Icon(
                                            imageVector = AppIcons.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.offset(x = 6.dp),
                                        )
                                    },
                                )
                                SectionDivider(insetStart = 68.dp)
                                LibrarySwitchListItem(
                                    headline = "Поиск в списке",
                                    supporting = "Строка поиска над папками",
                                    leadingIcon = AppIcons.SearchFilled,
                                    leadingBadgeColor = TelegramPalette.BadgePurple,
                                    checked = settings.showSearchBar,
                                    onCheckedChange = { enabled -> viewModel.setShowSearchBar(enabled) },
                                    modifier = Modifier.testTag("search_bar_switch"),
                                )
                                SectionDivider(insetStart = 68.dp)
                                LibraryListActionItem(
                                    headline = "Резервная копия",
                                    supporting = "Экспорт и импорт JSON",
                                    leadingIcon = AppIcons.BadgeBackup,
                                    leadingBadgeColor = TelegramPalette.BadgeCobalt,
                                    onClick = { activeSheet = SettingsSheet.BACKUP },
                                    modifier = Modifier.testTag("settings_open_backup"),
                                    trailing = {
                                        Icon(
                                            imageVector = AppIcons.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.offset(x = 6.dp),
                                        )
                                    },
                                )
                            }
                        }
                        item {
                            TelegramGroupCard {
                                LibraryListActionItem(
                                    headline = "Сбросить настройки",
                                    supporting = "Книги, слова и цели не удаляются",
                                    leadingIcon = AppIcons.RotateCcwFilled,
                                    leadingBadgeColor = TelegramPalette.BadgeRed,
                                    headlineColor = MaterialTheme.colorScheme.error,
                                    onClick = { showResetDialog = true },
                                    modifier = Modifier.testTag("reset_settings_row"),
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .testTag("settings_list"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = if (hasFloatingBottomBar) 136.dp else 36.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Centered Telegram Settings header with circular emblem, title, and library stats
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            TelegramCircleBadge(
                                icon = AppIcons.LibraryFilled,
                                color = MaterialTheme.colorScheme.primary,
                                iconTint = MaterialTheme.colorScheme.onPrimary,
                                size = 82.dp,
                                iconSize = 40.dp,
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "ReadTracker",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = statsLine,
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Single cohesive rounded Telegram Settings card with colorful circular icon badges
                    item {
                        TelegramGroupCard {
                            LibraryListActionItem(
                                headline = "Внешний вид и тема",
                                supporting = appearanceSubtitle,
                                leadingIcon = AppIcons.PaletteFilled,
                                leadingBadgeColor = TelegramPalette.BadgeBlue,
                                onClick = { activeSheet = SettingsSheet.APPEARANCE },
                                modifier = Modifier.testTag("settings_open_appearance"),
                                trailing = {
                                    Icon(
                                        imageVector = AppIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.offset(x = 6.dp),
                                    )
                                },
                            )
                            SectionDivider(insetStart = 68.dp)
                            LibraryListActionItem(
                                headline = "Отображение книг",
                                supporting = "${settings.cardStyle.label} · ${settings.statusTabStyle.label}",
                                leadingIcon = AppIcons.BadgeLayers,
                                leadingBadgeColor = TelegramPalette.BadgeOrange,
                                onClick = { activeSheet = SettingsSheet.CARDS },
                                modifier = Modifier.testTag("settings_open_cards"),
                                trailing = {
                                    Icon(
                                        imageVector = AppIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.offset(x = 6.dp),
                                    )
                                },
                            )
                            SectionDivider(insetStart = 68.dp)
                            LibraryListActionItem(
                                headline = "Цели чтения",
                                supporting = if (activeGoalsCount > 0) {
                                    "Активных целей: $activeGoalsCount"
                                } else {
                                    "Не заданы"
                                },
                                leadingIcon = AppIcons.TargetFilled,
                                leadingBadgeColor = TelegramPalette.BadgeGreen,
                                onClick = { activeSheet = SettingsSheet.GOALS },
                                modifier = Modifier.testTag("settings_open_goals"),
                                trailing = {
                                    Icon(
                                        imageVector = AppIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.offset(x = 6.dp),
                                    )
                                },
                            )
                            SectionDivider(insetStart = 68.dp)
                            LibraryListActionItem(
                                headline = "Аналитика и блоки",
                                supporting = "Показано блоков: $enabledBlocksCount из ${AnalyticsBlock.entries.size}",
                                leadingIcon = AppIcons.BadgePie,
                                leadingBadgeColor = TelegramPalette.BadgeRed,
                                onClick = { activeSheet = SettingsSheet.ANALYTICS },
                                modifier = Modifier.testTag("settings_open_analytics"),
                                trailing = {
                                    Icon(
                                        imageVector = AppIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.offset(x = 6.dp),
                                    )
                                },
                            )
                            SectionDivider(insetStart = 68.dp)
                            LibrarySwitchListItem(
                                headline = "Поиск в списке",
                                supporting = "Строка поиска над папками",
                                leadingIcon = AppIcons.SearchFilled,
                                leadingBadgeColor = TelegramPalette.BadgePurple,
                                checked = settings.showSearchBar,
                                onCheckedChange = { enabled -> viewModel.setShowSearchBar(enabled) },
                                modifier = Modifier.testTag("search_bar_switch"),
                            )
                            SectionDivider(insetStart = 68.dp)
                            LibraryListActionItem(
                                headline = "Резервная копия",
                                supporting = "Экспорт и импорт JSON",
                                leadingIcon = AppIcons.BadgeBackup,
                                leadingBadgeColor = TelegramPalette.BadgeCobalt,
                                onClick = { activeSheet = SettingsSheet.BACKUP },
                                modifier = Modifier.testTag("settings_open_backup"),
                                trailing = {
                                    Icon(
                                        imageVector = AppIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.offset(x = 6.dp),
                                    )
                                },
                            )
                        }
                    }

                    // Separate compact reset card (classic Telegram danger action group)
                    item {
                        TelegramGroupCard {
                            LibraryListActionItem(
                                headline = "Сбросить настройки",
                                supporting = "Книги, слова и цели не удаляются",
                                leadingIcon = AppIcons.RotateCcwFilled,
                                leadingBadgeColor = TelegramPalette.BadgeRed,
                                headlineColor = MaterialTheme.colorScheme.error,
                                onClick = { showResetDialog = true },
                                modifier = Modifier.testTag("reset_settings_row"),
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom sheet: Appearance & Theme
    if (activeSheet == SettingsSheet.APPEARANCE) {
        LibraryBottomSheet(onDismissRequest = { activeSheet = null }) {
            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Внешний вид и тема",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                val themes = ThemeMode.entries
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    LibrarySegmentedRow(
                        options = themes.map { it.label },
                        selectedIndex = themes.indexOf(settings.theme).coerceAtLeast(0),
                        onSelect = { idx -> viewModel.setTheme(themes[idx]) },
                        modifier = Modifier.testTag("theme_segmented"),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Цвет акцента",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AccentPresets.all.forEach { preset ->
                        val presetColor = parseHexColorOrNull(preset.hex) ?: MaterialTheme.colorScheme.primary
                        val isSelected = !settings.useDynamicColor &&
                            settings.accentHex.equals(preset.hex, ignoreCase = true)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .testTag("accent_inline_${preset.name}")
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.RadioButton) {
                                    viewModel.setAccentHex(preset.hex)
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(presetColor)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            Color.Transparent
                                        },
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = AppIcons.Check,
                                        contentDescription = null,
                                        tint = if (relativeLuminance(presetColor) > 0.4) Color(0xFF0A1620) else Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
                SectionDivider(insetStart = 20.dp, insetEnd = 20.dp)
                LibraryListActionItem(
                    headline = "Настроить все цвета",
                    supporting = if (customOverridesCount > 0) {
                        "Изменено цветов: $customOverridesCount"
                    } else {
                        "Фон, карточки, тексты, статусы и обложки"
                    },
                    leadingIcon = AppIcons.Palette,
                    leadingTint = MaterialTheme.colorScheme.primary,
                    onClick = { showAllColorsSheet = true },
                    modifier = Modifier.testTag("all_colors_setting_row"),
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                    .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                )
                SectionDivider(insetStart = 56.dp, insetEnd = 20.dp)
                LibraryListActionItem(
                    headline = "Шрифт",
                    supporting = if (settings.fontOption == AppFontOption.CUSTOM) {
                        settings.customFontName ?: "Свой файл"
                    } else {
                        settings.fontOption.label
                    },
                    leadingIcon = AppIcons.Font,
                    leadingTint = MaterialTheme.colorScheme.primary,
                    onClick = { showFontSheet = true },
                    modifier = Modifier.testTag("font_setting_row"),
                    trailing = {
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
                SectionDivider(insetStart = 56.dp, insetEnd = 20.dp)
                LibrarySwitchListItem(
                    headline = "Рамки блоков",
                    supporting = "Тонкие контуры у карточек и панелей",
                    leadingIcon = AppIcons.Border,
                    leadingTint = MaterialTheme.colorScheme.primary,
                    checked = settings.showBlockBorders,
                    onCheckedChange = { enabled -> viewModel.setShowBlockBorders(enabled) },
                    modifier = Modifier.testTag("block_borders_switch"),
                )
                SectionDivider(insetStart = 56.dp, insetEnd = 20.dp)
                LibrarySwitchListItem(
                    headline = "Material You (обои)",
                    supporting = if (dynamicAvailable) {
                        "Брать палитру из обоев Android"
                    } else {
                        "Доступно с Android 12"
                    },
                    leadingIcon = AppIcons.Wallpaper,
                    leadingTint = MaterialTheme.colorScheme.primary,
                    checked = settings.useDynamicColor && dynamicAvailable,
                    enabled = dynamicAvailable,
                    onCheckedChange = { enabled -> viewModel.setUseDynamicColor(enabled) },
                    modifier = Modifier.testTag("dynamic_color_switch"),
                )
            }
        }
    }

    // Bottom sheet: Card styles & status tab style with live preview
    if (activeSheet == SettingsSheet.CARDS) {
        val tabStyles = StatusTabStyle.entries
        val orderedStatuses = BookStatusOrder.normalizeOrder(settings.statusSortOrder)
        val isDefaultOrder = orderedStatuses == BookStatusOrder.DEFAULT_ORDER
        LibraryBottomSheet(onDismissRequest = { activeSheet = null }) {
            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Отображение книг",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    TelegramFolderTabs(
                        selectedTab = LibraryTab.ALL,
                        countsByTab = mapOf(
                            LibraryTab.ALL to 3,
                            LibraryTab.READING to 1,
                            LibraryTab.PLANNED to 2,
                        ),
                        style = settings.statusTabStyle,
                        tabs = listOf(LibraryTab.ALL, LibraryTab.READING, LibraryTab.PLANNED),
                        onSelectTab = {},
                        modifier = Modifier.padding(
                            top = 8.dp,
                            bottom = 6.dp,
                        ),
                    )
                    BookCard(
                        item = PreviewBookSample,
                        cardStyle = settings.cardStyle,
                        onClick = {},
                        onLongClick = {},
                    )
                }
                LibraryListActionItem(
                    headline = "Заголовок списка",
                    supporting = settings.libraryTitle.ifBlank { AppSettings.DEFAULT_LIBRARY_TITLE },
                    onClick = { showLibraryTitleDialog = true },
                    modifier = Modifier.testTag("settings_library_title_row"),
                    trailing = {
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
                SectionDivider(insetStart = 20.dp, insetEnd = 20.dp)
                Text(
                    text = "Вкладки статусов",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
                )
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                    LibrarySegmentedRow(
                        options = tabStyles.map { it.label },
                        selectedIndex = tabStyles.indexOf(settings.statusTabStyle).coerceAtLeast(0),
                        onSelect = { idx -> viewModel.setStatusTabStyle(tabStyles[idx]) },
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.testTag("status_tab_style_segmented"),
                    )
                }
                Spacer(Modifier.height(10.dp))
                SectionDivider(insetStart = 20.dp, insetEnd = 20.dp)
                Text(
                    text = "Стиль карточек",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
                )
                CardStyle.entries.forEachIndexed { idx, style ->
                    LibraryRadioListItem(
                        headline = style.label,
                        supporting = style.subtitle,
                        selected = settings.cardStyle == style,
                        onClick = { viewModel.setCardStyle(style) },
                        modifier = Modifier.testTag("card_style_${style.key}"),
                    )
                    if (idx < CardStyle.entries.lastIndex) {
                        SectionDivider(insetStart = 20.dp, insetEnd = 20.dp)
                    }
                }
                SectionDivider(insetStart = 20.dp, insetEnd = 20.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Порядок статусов в списке",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!isDefaultOrder) {
                        TextButton(
                            onClick = { viewModel.resetStatusOrder() },
                            modifier = Modifier.testTag("status_order_reset"),
                        ) {
                            Text(
                                text = "Сбросить",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                orderedStatuses.forEachIndexed { idx, status ->
                    val statusColor = rememberStatusColors(status).accent
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusColor),
                        )
                        Text(
                            text = "${idx + 1}. ${status.label}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        )
                        IconButton(
                            onClick = { viewModel.moveStatusOrder(status, -1) },
                            enabled = idx > 0,
                            modifier = Modifier.testTag("status_order_up_${status.key}"),
                        ) {
                            Icon(
                                imageVector = AppIcons.ArrowUp,
                                contentDescription = "Переместить вверх",
                            )
                        }
                        IconButton(
                            onClick = { viewModel.moveStatusOrder(status, +1) },
                            enabled = idx < orderedStatuses.lastIndex,
                            modifier = Modifier.testTag("status_order_down_${status.key}"),
                        ) {
                            Icon(
                                imageVector = AppIcons.ArrowDown,
                                contentDescription = "Переместить вниз",
                            )
                        }
                    }
                    if (idx < orderedStatuses.lastIndex) {
                        SectionDivider(insetStart = 20.dp, insetEnd = 20.dp)
                    }
                }
            }
        }
    }

    // Bottom sheet: Goals
    if (activeSheet == SettingsSheet.GOALS) {
        LibraryBottomSheet(onDismissRequest = { activeSheet = null }) {
            Text(
                text = "Цели чтения",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
            GoalKey.entries.forEachIndexed { idx, goalKey ->
                val target = goals.valueFor(goalKey)
                LibraryListActionItem(
                    headline = goalKey.label,
                    supporting = if (target != null && target > 0) "Показана в аналитике" else "Не задана",
                    onClick = { editingGoal = goalKey },
                    modifier = Modifier.testTag("settings_goal_${goalKey.key}"),
                    trailing = {
                        Text(
                            text = if (target != null && target > 0) formatWordCount(target) else "—",
                            style = MaterialTheme.typography.titleSmall.tabular().copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (target != null && target > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                )
                if (idx < GoalKey.entries.lastIndex) {
                    SectionDivider(insetStart = 20.dp, insetEnd = 20.dp)
                }
            }
        }
    }

    // Bottom sheet: Analytics blocks & summary metrics
    if (activeSheet == SettingsSheet.ANALYTICS) {
        LibraryBottomSheet(onDismissRequest = { activeSheet = null }) {
            Text(
                text = "Аналитика и блоки",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Показатели в сводке",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val visualFloor = 34.dp.roundToPx()
                            val slack = (placeable.height - visualFloor).coerceAtLeast(0)
                            val trim = 7.dp.roundToPx().coerceAtMost(slack / 2)
                            layout(placeable.width, (placeable.height - trim * 2).coerceAtLeast(0)) {
                                placeable.placeRelative(0, -trim)
                            }
                        },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy((-8).dp),
                ) {
                    SummaryMetricKey.entries.forEach { metric ->
                        val selected = metric in settings.summaryMetrics
                        val canToggleOff = !selected || settings.summaryMetrics.size > 1
                        Box(
                            modifier = Modifier
                                .testTag("summary_metric_${metric.key}")
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = RoundedCornerShape(50),
                                )
                                .clickable(enabled = canToggleOff, role = Role.Checkbox) {
                                    viewModel.toggleSummaryMetric(metric, !selected)
                                }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = metric.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
            SectionDivider(insetStart = 20.dp, insetEnd = 20.dp)
            LibrarySwitchListItem(
                headline = "Названия блоков",
                supporting = "Заголовки блоков",
                checked = settings.showAnalyticsBlockTitles,
                onCheckedChange = { viewModel.setShowAnalyticsBlockTitles(it) },
                modifier = Modifier.testTag("analytics_titles_switch"),
            )
            SectionDivider(insetStart = 20.dp, insetEnd = 20.dp)
            val orderedBlocks = AnalyticsBlock.normalizeOrder(settings.analyticsBlockOrder)
            orderedBlocks.forEachIndexed { idx, block ->
                val enabled = block in settings.enabledAnalyticsBlocks
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "${idx + 1}. ${block.label}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = if (enabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = block.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = { viewModel.moveAnalyticsBlock(block, -1) },
                        enabled = idx > 0,
                        modifier = Modifier.testTag("analytics_up_${block.key}"),
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowUp,
                            contentDescription = "Переместить вверх",
                        )
                    }
                    IconButton(
                        onClick = { viewModel.moveAnalyticsBlock(block, +1) },
                        enabled = idx < orderedBlocks.lastIndex,
                        modifier = Modifier.testTag("analytics_down_${block.key}"),
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowDown,
                            contentDescription = "Переместить вниз",
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { viewModel.toggleAnalyticsBlock(block, it) },
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .testTag("analytics_toggle_${block.key}"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                        ),
                    )
                }
                if (idx < orderedBlocks.lastIndex) {
                    SectionDivider(insetStart = 20.dp, insetEnd = 20.dp)
                }
            }
        }
    }

    // Bottom sheet: Backup & Restore
    if (activeSheet == SettingsSheet.BACKUP) {
        LibraryBottomSheet(onDismissRequest = { activeSheet = null }) {
            Text(
                text = "Резервная копия",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
            LibraryListActionItem(
                headline = "Экспорт библиотеки",
                supporting = "Тайтлы ($titlesCount) и цели в JSON",
                leadingIcon = AppIcons.Download,
                leadingTint = MaterialTheme.colorScheme.primary,
                onClick = {
                    activeSheet = null
                    exportLibraryLauncher.launch("library_backup_${todayStamp()}.json")
                },
                modifier = Modifier.testTag("export_library_row"),
            )
            SectionDivider(insetStart = 56.dp, insetEnd = 20.dp)
            LibraryListActionItem(
                headline = "Импорт библиотеки",
                supporting = "Восстановить из JSON-файла",
                leadingIcon = AppIcons.Upload,
                leadingTint = MaterialTheme.colorScheme.primary,
                onClick = {
                    activeSheet = null
                    importLibraryLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                modifier = Modifier.testTag("import_library_row"),
            )
            SectionDivider(insetStart = 56.dp, insetEnd = 20.dp)
            LibraryListActionItem(
                headline = "Экспорт настроек",
                supporting = "Сохранить тему и оформление",
                leadingIcon = AppIcons.Share,
                leadingTint = MaterialTheme.colorScheme.primary,
                onClick = {
                    activeSheet = null
                    exportSettingsLauncher.launch("library_settings_${todayStamp()}.json")
                },
                modifier = Modifier.testTag("export_settings_row"),
            )
            SectionDivider(insetStart = 56.dp, insetEnd = 20.dp)
            LibraryListActionItem(
                headline = "Импорт настроек",
                supporting = "Применить профиль из файла",
                leadingIcon = AppIcons.Upload,
                leadingTint = MaterialTheme.colorScheme.primary,
                onClick = {
                    activeSheet = null
                    importSettingsLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                modifier = Modifier.testTag("import_settings_row"),
            )
        }
    }

    if (showAllColorsSheet) {
        AllColorsSheet(
            settings = settings,
            onDismiss = { showAllColorsSheet = false },
            onPickRole = { role -> editingColorRole = role },
            onResetAllColors = { viewModel.resetCustomColors() },
            onApplyPreset = { preset -> viewModel.applyColorThemePreset(preset) },
            onRequestSaveCurrentTheme = { showSaveThemeSheet = true },
            onRequestDeleteSavedTheme = { preset -> deletingSavedTheme = preset },
        )
    }

    if (showSaveThemeSheet) {
        SaveColorThemeSheet(
            settings = settings,
            onDismiss = { showSaveThemeSheet = false },
            onSave = { name ->
                viewModel.saveCurrentColorTheme(name)
                showSaveThemeSheet = false
            },
        )
    }

    val pendingDeleteTheme = deletingSavedTheme
    if (pendingDeleteTheme != null) {
        LibraryDialog(
            title = "Удалить тему «${pendingDeleteTheme.name}»?",
            body = "Сохранённая тема будет удалена из списка. Текущие цвета приложения не изменятся.",
            confirmText = "Удалить",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteSavedColorTheme(pendingDeleteTheme)
                deletingSavedTheme = null
            },
            onDismissRequest = { deletingSavedTheme = null },
        )
    }

    if (showLibraryTitleDialog) {
        var draftTitle by remember(showLibraryTitleDialog) {
            mutableStateOf(settings.libraryTitle.ifBlank { AppSettings.DEFAULT_LIBRARY_TITLE })
        }
        LibraryDialog(
            title = "Заголовок списка",
            content = {
                LibraryTextField(
                    value = draftTitle,
                    onValueChange = { raw ->
                        draftTitle = raw.take(AppSettings.MAX_LIBRARY_TITLE_LENGTH)
                    },
                    label = "Название",
                    placeholder = AppSettings.DEFAULT_LIBRARY_TITLE,
                    helper = "Пустое поле вернёт «${AppSettings.DEFAULT_LIBRARY_TITLE}»",
                    imeAction = ImeAction.Done,
                    onImeAction = {
                        viewModel.setLibraryTitle(draftTitle)
                        showLibraryTitleDialog = false
                    },
                    textFieldModifier = Modifier.testTag("library_title_input"),
                )
            },
            confirmText = "Сохранить",
            onConfirm = {
                viewModel.setLibraryTitle(draftTitle)
                showLibraryTitleDialog = false
            },
            onDismissRequest = { showLibraryTitleDialog = false },
        )
    }

    val activeColorRole = editingColorRole
    if (activeColorRole != null) {
        val currentRoleColor = resolveColorRoleColor(activeColorRole, MaterialTheme.colorScheme, customColors)
        val isRoleOverridden = if (activeColorRole == ColorRole.ACCENT) {
            !settings.accentHex.equals(AccentPresets.DEFAULT_HEX, ignoreCase = true)
        } else {
            customColors.get(activeColorRole) != null
        }
        val initialHex = if (activeColorRole == ColorRole.ACCENT) {
            settings.accentHex
        } else {
            customColors.get(activeColorRole) ?: currentRoleColor.toHexString()
        }
        ColorPickerSheet(
            role = activeColorRole,
            currentHex = initialHex,
            isOverridden = isRoleOverridden,
            onDismiss = { editingColorRole = null },
            onResetRole = {
                viewModel.setCustomColor(activeColorRole, null)
                editingColorRole = null
            },
            onApplyHex = { hex ->
                viewModel.setCustomColor(activeColorRole, hex)
                editingColorRole = null
            },
        )
    }

    if (showFontSheet) {
        FontPickerSheet(
            settings = settings,
            onDismiss = { showFontSheet = false },
            onSelectOption = { option -> viewModel.setFontOption(option) },
            onCustomFontImported = { name, path -> viewModel.setCustomFont(name, path) },
            onRemoveCustomFont = { viewModel.clearCustomFont() },
            onImportError = { msg -> viewModel.showSnackbar(msg, isError = true) },
        )
    }

    val activeGoal = editingGoal
    if (activeGoal != null) {
        GoalDialog(
            goalKey = activeGoal,
            currentValue = goals.valueFor(activeGoal),
            onDismiss = { editingGoal = null },
            onSave = { target -> viewModel.setGoal(activeGoal, target) },
        )
    }

    val importData = pendingLibraryImport
    if (importData != null) {
        LibraryDialog(
            title = "Заменить библиотеку?",
            body = "В файле найдено тайтлов: ${importData.titles.size}. Текущая коллекция будет заменена.",
            confirmText = "Импортировать",
            isDestructive = true,
            onConfirm = {
                val toApply = importData
                pendingLibraryImport = null
                scope.launch { viewModel.applyLibraryImport(toApply) }
            },
            onDismissRequest = { pendingLibraryImport = null },
        )
    }

    if (showResetDialog) {
        LibraryDialog(
            title = "Сбросить настройки?",
            body = "Все тайтлы, слова и цели останутся нетронутыми.",
            confirmText = "Сбросить",
            isDestructive = true,
            onConfirm = {
                showResetDialog = false
                viewModel.resetAllSettings()
            },
            onDismissRequest = { showResetDialog = false },
        )
    }
}

private fun todayStamp(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private suspend fun writeTextToUri(context: Context, uri: Uri, content: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(content)
                }
            } != null
        }.getOrDefault(false)
    }

private suspend fun readTextFromUri(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
        }.getOrNull()
    }
