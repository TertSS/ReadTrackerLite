package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.backup.ImportedLibraryData
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.model.formatWordCount
import com.example.data.settings.AccentPresets
import com.example.data.settings.AnalyticsBlock
import com.example.data.settings.AppSettings
import com.example.data.settings.CardStyle
import com.example.data.settings.GoalKey
import com.example.data.settings.GoalsState
import com.example.data.settings.SummaryMetricKey
import com.example.data.settings.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.components.AppIcons
import com.example.ui.components.BookCard
import com.example.ui.components.LibraryDialog
import com.example.ui.components.LibraryLargeTopBar
import com.example.ui.components.LibraryListActionItem
import com.example.ui.components.LibraryRadioListItem
import com.example.ui.components.LibrarySectionHeader
import com.example.ui.components.LibrarySegmentedRow
import com.example.ui.components.LibrarySwitchListItem
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionDivider
import com.example.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PreviewBookSample = BookSummary(
    id = "preview_sample",
    name = "Хроники Светлого Края",
    status = BookStatus.READING,
    format = BookFormat.SERIES,
    countVolumes = true,
    totalVolumes = 8,
    totalWords = 485_000,
    readVolumes = 5,
    formattedWords = "485 000",
    progressLabel = "5/8 т.",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    goals: GoalsState,
    titlesCount: Int,
    viewModel: MainViewModel,
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    var showAccentSheet by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalKey?>(null) }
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

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LibraryLargeTopBar(
                title = "Настройки",
                scrollBehavior = scrollBehavior,
                leadingIcon = if (onBack != null) AppIcons.ArrowLeft else null,
                leadingContentDescription = if (onBack != null) "Назад" else null,
                onLeadingClick = onBack,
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("settings_list"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
            ) {
                item {
                    LibrarySectionHeader(
                        title = "Внешний вид",
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    SectionCard(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Тема оформления",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val themes = ThemeMode.entries
                            LibrarySegmentedRow(
                                options = themes.map { it.label },
                                selectedIndex = themes.indexOf(settings.theme).coerceAtLeast(0),
                                onSelect = { idx -> viewModel.setTheme(themes[idx]) },
                                showSelectedIcon = false,
                                modifier = Modifier.testTag("theme_segmented"),
                            )
                        }
                        SectionDivider()
                        LibrarySwitchListItem(
                            headline = "Системные цвета (Material You)",
                            supporting = if (dynamicAvailable) {
                                "Палитра подстраивается под обои Android"
                            } else {
                                "Доступно на Android 12 и выше"
                            },
                            checked = settings.useDynamicColor && dynamicAvailable,
                            enabled = dynamicAvailable,
                            containerColor = Color.Transparent,
                            onCheckedChange = { enabled -> viewModel.setUseDynamicColor(enabled) },
                            modifier = Modifier.testTag("dynamic_color_switch"),
                        )
                        SectionDivider()
                        val accentName = if (settings.useDynamicColor && dynamicAvailable) {
                            "Системный Material You"
                        } else {
                            AccentPresets.all.firstOrNull {
                                it.hex.equals(settings.accentHex, ignoreCase = true)
                            }?.name ?: settings.accentHex
                        }
                        LibraryListActionItem(
                            headline = "Цвет акцента",
                            supporting = accentName,
                            leadingIcon = AppIcons.Palette,
                            leadingTint = MaterialTheme.colorScheme.primary,
                            containerColor = Color.Transparent,
                            onClick = { showAccentSheet = true },
                            modifier = Modifier.testTag("accent_setting_row"),
                            trailing = {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                )
                            },
                        )
                    }
                }

                item {
                    LibrarySectionHeader(
                        title = "Библиотека",
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    SectionCard(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        LibrarySwitchListItem(
                            headline = "Поиск в библиотеке",
                            supporting = "Показывать строку поиска над списком тайтлов",
                            checked = settings.showSearchBar,
                            containerColor = Color.Transparent,
                            onCheckedChange = { enabled -> viewModel.setShowSearchBar(enabled) },
                            modifier = Modifier.testTag("search_bar_switch"),
                        )
                        SectionDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Предпросмотр карточки",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                ),
                            ) {
                                Box(modifier = Modifier.padding(vertical = 8.dp)) {
                                    BookCard(
                                        item = PreviewBookSample,
                                        cardStyle = settings.cardStyle,
                                        onClick = {},
                                        onLongClick = {},
                                    )
                                }
                            }
                        }
                        CardStyle.entries.forEachIndexed { idx, style ->
                            SectionDivider()
                            LibraryRadioListItem(
                                headline = style.label,
                                supporting = style.subtitle,
                                selected = settings.cardStyle == style,
                                containerColor = Color.Transparent,
                                onClick = { viewModel.setCardStyle(style) },
                                modifier = Modifier.testTag("card_style_${style.key}"),
                            )
                        }
                    }
                }

                item {
                    LibrarySectionHeader(
                        title = "Экран аналитики",
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    SectionCard(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Показатели в сводке",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SummaryMetricKey.entries.forEach { metric ->
                                    val selected = metric in settings.summaryMetrics
                                    val canToggleOff = !selected || settings.summaryMetrics.size > 1
                                    FilterChip(
                                        selected = selected,
                                        enabled = canToggleOff,
                                        onClick = { viewModel.toggleSummaryMetric(metric, !selected) },
                                        modifier = Modifier.testTag("summary_metric_${metric.key}"),
                                        label = { Text(metric.label) },
                                        leadingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = AppIcons.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                    )
                                }
                            }
                        }

                        val orderedBlocks = AnalyticsBlock.normalizeOrder(settings.analyticsBlockOrder)
                        orderedBlocks.forEachIndexed { idx, block ->
                            val enabled = block in settings.enabledAnalyticsBlocks
                            SectionDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = block.label,
                                            style = MaterialTheme.typography.bodyLarge,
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
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { viewModel.toggleAnalyticsBlock(block, it) },
                                        modifier = Modifier.testTag("analytics_toggle_${block.key}"),
                                        thumbContent = if (enabled) {
                                            {
                                                Icon(
                                                    imageVector = AppIcons.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Позиция ${idx + 1} из ${orderedBlocks.size}",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    LibrarySectionHeader(
                        title = "Цели чтения",
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    SectionCard(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        GoalKey.entries.forEachIndexed { idx, goalKey ->
                            val target = goals.valueFor(goalKey)
                            LibraryListActionItem(
                                headline = goalKey.label,
                                supporting = if (target != null && target > 0) {
                                    "Отображается в аналитике"
                                } else {
                                    "Скрыта в аналитике"
                                },
                                containerColor = Color.Transparent,
                                onClick = { editingGoal = goalKey },
                                modifier = Modifier.testTag("settings_goal_${goalKey.key}"),
                                trailing = {
                                    Text(
                                        text = if (target != null && target > 0) {
                                            formatWordCount(target)
                                        } else {
                                            "Не задана"
                                        },
                                        style = MaterialTheme.typography.titleSmall.tabular(),
                                        color = if (target != null && target > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                },
                            )
                            if (idx < GoalKey.entries.lastIndex) {
                                SectionDivider()
                            }
                        }
                    }
                }

                item {
                    LibrarySectionHeader(
                        title = "Резервное копирование",
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    SectionCard(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        LibraryListActionItem(
                            headline = "Экспорт библиотеки",
                            supporting = "Сохранить тайтлы ($titlesCount) и цели в JSON",
                            leadingIcon = AppIcons.Download,
                            leadingTint = MaterialTheme.colorScheme.primary,
                            containerColor = Color.Transparent,
                            onClick = {
                                exportLibraryLauncher.launch("library_backup_${todayStamp()}.json")
                            },
                            modifier = Modifier.testTag("export_library_row"),
                            trailing = {
                                Icon(
                                    imageVector = AppIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                        SectionDivider(insetStart = 56.dp)
                        LibraryListActionItem(
                            headline = "Импорт библиотеки",
                            supporting = "Восстановить коллекцию из JSON-файла",
                            leadingIcon = AppIcons.Upload,
                            leadingTint = MaterialTheme.colorScheme.primary,
                            containerColor = Color.Transparent,
                            onClick = {
                                importLibraryLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier.testTag("import_library_row"),
                            trailing = {
                                Icon(
                                    imageVector = AppIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                        SectionDivider(insetStart = 56.dp)
                        LibraryListActionItem(
                            headline = "Экспорт настроек",
                            supporting = "Сохранить тему, палитру и оформление",
                            leadingIcon = AppIcons.Share,
                            leadingTint = MaterialTheme.colorScheme.primary,
                            containerColor = Color.Transparent,
                            onClick = {
                                exportSettingsLauncher.launch("library_settings_${todayStamp()}.json")
                            },
                            modifier = Modifier.testTag("export_settings_row"),
                            trailing = {
                                Icon(
                                    imageVector = AppIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                        SectionDivider(insetStart = 56.dp)
                        LibraryListActionItem(
                            headline = "Импорт настроек",
                            supporting = "Применить профиль оформления из файла",
                            leadingIcon = AppIcons.Upload,
                            leadingTint = MaterialTheme.colorScheme.primary,
                            containerColor = Color.Transparent,
                            onClick = {
                                importSettingsLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier.testTag("import_settings_row"),
                            trailing = {
                                Icon(
                                    imageVector = AppIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                    }
                }

                item {
                    Spacer(Modifier.height(12.dp))
                    SectionCard(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        LibraryListActionItem(
                            headline = "Сбросить настройки",
                            supporting = "Вернуть системные цвета, тему и вид карточек по умолчанию",
                            leadingIcon = AppIcons.RotateCcw,
                            leadingTint = MaterialTheme.colorScheme.error,
                            headlineColor = MaterialTheme.colorScheme.error,
                            containerColor = Color.Transparent,
                            onClick = { showResetDialog = true },
                            modifier = Modifier.testTag("reset_settings_row"),
                        )
                    }
                }
            }
        }
    }

    if (showAccentSheet) {
        AccentColorSheet(
            currentHex = settings.accentHex,
            onDismiss = { showAccentSheet = false },
            onSelectHex = { hex ->
                viewModel.setAccentHex(hex)
                showAccentSheet = false
            },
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
