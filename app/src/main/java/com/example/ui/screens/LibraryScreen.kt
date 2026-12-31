package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.model.LibraryTab
import com.example.data.settings.AppSettings
import com.example.data.settings.StatusTabStyle
import com.example.ui.components.AppIcons
import com.example.ui.components.BookCard
import com.example.ui.components.LibraryBottomSheet
import com.example.ui.components.LibraryDialog
import com.example.ui.components.LibraryFab
import com.example.ui.components.LibraryRadioListItem
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionDivider
import com.example.ui.components.TelegramCircleBadge
import com.example.ui.components.TelegramCircleIconButton
import com.example.ui.theme.LocalShowBlockBorders
import com.example.ui.theme.relativeLuminance
import com.example.ui.theme.tabular

@Composable
fun LibraryScreen(
    allTitlesCount: Int,
    totalWordsCount: Int = 0,
    booksByTab: Map<LibraryTab, List<BookSummary>>,
    selectedTab: LibraryTab,
    settings: AppSettings,
    onSelectTab: (LibraryTab) -> Unit,
    onAddTitle: () -> Unit,
    onOpenTitle: (String) -> Unit,
    onEditTitle: (String) -> Unit,
    onChangeStatus: (String, BookStatus) -> Unit,
    onDeleteTitle: (String) -> Unit,
    hasFloatingBottomBar: Boolean = false,
    selectedBookId: String? = null,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFormat by remember { mutableStateOf<BookFormat?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var quickActionBook by remember { mutableStateOf<BookSummary?>(null) }
    var deleteConfirmBook by remember { mutableStateOf<BookSummary?>(null) }

    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(settings.showSearchBar) {
        if (!settings.showSearchBar && searchQuery.isNotEmpty()) {
            searchQuery = ""
            focusManager.clearFocus()
        }
    }

    BackHandler(enabled = searchQuery.isNotEmpty() || selectedFormat != null) {
        when {
            searchQuery.isNotEmpty() -> {
                searchQuery = ""
                focusManager.clearFocus()
            }
            selectedFormat != null -> selectedFormat = null
        }
    }

    val countsByTab = remember(booksByTab) {
        LibraryTab.entries.associateWith { tab -> booksByTab[tab]?.size ?: 0 }
    }

    val tabBooks = booksByTab[selectedTab].orEmpty()
    val countsByFormat = remember(tabBooks) {
        BookFormat.entries.associateWith { fmt -> tabBooks.count { it.format == fmt } }
    }
    val filteredBooks = remember(tabBooks, searchQuery, selectedFormat, settings.showSearchBar) {
        val q = if (settings.showSearchBar) searchQuery.trim() else ""
        tabBooks.filter { book ->
            val matchesFormat = selectedFormat == null || book.format == selectedFormat
            val matchesQuery = q.isEmpty() || book.name.contains(q, ignoreCase = true)
            matchesFormat && matchesQuery
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding(),
            ) {
                // Modern Telegram Chats-style header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = 12.dp,
                            bottom = when {
                                settings.showSearchBar -> 6.dp
                                settings.statusTabStyle == StatusTabStyle.UNDERLINE -> 4.dp
                                else -> 8.dp
                            },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start,
                ) {
                    Text(
                        text = settings.libraryTitle.ifBlank { AppSettings.DEFAULT_LIBRARY_TITLE },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }

                // Rounded Telegram search capsule
                if (settings.showSearchBar) {
                    TelegramSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onClearQuery = {
                            searchQuery = ""
                            focusManager.clearFocus()
                        },
                        onSearchSubmit = { focusManager.clearFocus() },
                        modifier = Modifier.padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 0.dp,
                            bottom = if (settings.statusTabStyle == StatusTabStyle.CHIPS) 5.dp else 2.dp,
                        ),
                    )
                }

                // Status folder tabs: rounded chips or clean underline indicator
                TelegramFolderTabs(
                    selectedTab = selectedTab,
                    countsByTab = countsByTab,
                    style = settings.statusTabStyle,
                    onSelectTab = onSelectTab,
                    modifier = Modifier.padding(top = 0.dp, bottom = 4.dp),
                )

                // Active format filter chip strip
                if (selectedFormat != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 2.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Формат: ${selectedFormat?.sectionLabel.orEmpty()}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            TextButton(onClick = { selectedFormat = null }) {
                                Text(
                                    text = "Сбросить",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            // Iconic Telegram stacked FABs: secondary circular filter button over main blue + button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = if (hasFloatingBottomBar) 68.dp else 0.dp),
            ) {
                TelegramCircleIconButton(
                    icon = if (selectedFormat != null) AppIcons.FilterFilled else AppIcons.Filter,
                    contentDescription = "Фильтр по формату",
                    onClick = { showFilterSheet = true },
                    tint = if (selectedFormat != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    badgeVisible = selectedFormat != null,
                    modifier = Modifier.testTag("format_filter_button"),
                )
                LibraryFab(
                    onClick = onAddTitle,
                    contentDescription = "Добавить тайтл",
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (filteredBooks.isEmpty()) {
                LibraryEmptyView(
                    isCompletelyEmpty = allTitlesCount == 0,
                    hasFilter = (settings.showSearchBar && searchQuery.isNotBlank()) || selectedFormat != null,
                    selectedTab = selectedTab,
                    onResetFilters = {
                        searchQuery = ""
                        selectedFormat = null
                        onSelectTab(LibraryTab.ALL)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .testTag("library_list"),
                    contentPadding = PaddingValues(
                        top = 0.dp,
                        bottom = if (hasFloatingBottomBar) 124.dp else 96.dp,
                    ),
                ) {
                    items(
                        items = filteredBooks,
                        key = { it.id },
                    ) { book ->
                        BookCard(
                            item = book,
                            cardStyle = settings.cardStyle,
                            selected = selectedBookId != null && book.id == selectedBookId,
                            onClick = { onOpenTitle(book.id) },
                            onLongClick = { quickActionBook = book },
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        LibraryBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Text(
                text = "Фильтр по формату",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
            SectionDivider(insetStart = 20.dp, insetEnd = 20.dp)
            LibraryRadioListItem(
                headline = "Все форматы",
                supporting = "Показано: ${tabBooks.size}",
                selected = selectedFormat == null,
                onClick = {
                    selectedFormat = null
                    showFilterSheet = false
                },
            )
            BookFormat.entries.forEach { format ->
                LibraryRadioListItem(
                    headline = format.sectionLabel,
                    supporting = "В этой вкладке: ${countsByFormat[format] ?: 0}",
                    selected = selectedFormat == format,
                    onClick = {
                        selectedFormat = format
                        showFilterSheet = false
                    },
                )
            }
        }
    }

    val targetQuick = quickActionBook
    if (targetQuick != null) {
        QuickActionsSheet(
            book = targetQuick,
            onDismiss = { quickActionBook = null },
            onSelectStatus = { status ->
                onChangeStatus(targetQuick.id, status)
                quickActionBook = null
            },
            onEdit = {
                quickActionBook = null
                onEditTitle(targetQuick.id)
            },
            onDelete = {
                quickActionBook = null
                deleteConfirmBook = targetQuick
            },
        )
    }

    val targetDelete = deleteConfirmBook
    if (targetDelete != null) {
        LibraryDialog(
            title = "Удалить «${targetDelete.name}»?",
            body = "Тайтл и весь его прогресс чтения будут удалены. Отменить удаление можно сразу после.",
            confirmText = "Удалить",
            isDestructive = true,
            onConfirm = {
                onDeleteTitle(targetDelete.id)
                deleteConfirmBook = null
            },
            onDismissRequest = { deleteConfirmBook = null },
        )
    }
}

@Composable
private fun TelegramSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSearchSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = relativeLuminance(scheme.surface) < 0.35
    val showBorders = LocalShowBlockBorders.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            shape = RoundedCornerShape(50),
            color = scheme.surfaceContainerLowest,
            border = if (showBorders && isDark) {
                BorderStroke(0.5.dp, Color.White.copy(alpha = 0.06f))
            } else {
                null
            },
        ) {}
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.SearchFilled,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = if (query.isNotEmpty()) 0.dp else 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Поиск книг…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = scheme.onSurface,
                    ),
                    cursorBrush = SolidColor(scheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = onClearQuery) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "Очистить поиск",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun TelegramFolderTabs(
    selectedTab: LibraryTab,
    countsByTab: Map<LibraryTab, Int>,
    onSelectTab: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier,
    style: StatusTabStyle = StatusTabStyle.CHIPS,
    tabs: List<LibraryTab> = LibraryTab.entries,
) {
    val scheme = MaterialTheme.colorScheme
    val rowState = rememberLazyListState()
    val showStartFade by remember { derivedStateOf { rowState.canScrollBackward } }
    val showEndFade by remember { derivedStateOf { rowState.canScrollForward } }

    val fontScale = LocalDensity.current.fontScale

    Box(modifier = modifier.fillMaxWidth()) {
        LazyRow(
            state = rowState,
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val visualFloor = (
                        20f * fontScale + if (style == StatusTabStyle.CHIPS) 14f else 12f
                    ).dp.roundToPx()
                    val slack = (placeable.height - visualFloor).coerceAtLeast(0)
                    val desiredTop = if (style == StatusTabStyle.CHIPS) 4.dp.roundToPx() else 8.dp.roundToPx()
                    val desiredBottom = if (style == StatusTabStyle.CHIPS) 5.dp.roundToPx() else 6.dp.roundToPx()
                    val trimTop = desiredTop.coerceAtMost(slack / 2)
                    val trimBottom = desiredBottom.coerceAtMost((slack - trimTop).coerceAtLeast(0))
                    val reportedHeight = (placeable.height - trimTop - trimBottom).coerceAtLeast(0)
                    layout(placeable.width, reportedHeight) {
                        placeable.placeRelative(0, -trimTop)
                    }
                }
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    val fadeWidth = 36.dp.toPx()
                    if (showStartFade) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color.Black),
                                startX = 0f,
                                endX = fadeWidth,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    if (showEndFade) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Black, Color.Transparent),
                                startX = size.width - fadeWidth,
                                endX = size.width,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                },
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(
                if (style == StatusTabStyle.CHIPS) 6.dp else 18.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(tabs) { tab ->
                val selected = tab == selectedTab
                val count = countsByTab[tab] ?: 0

                if (style == StatusTabStyle.CHIPS) {
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) scheme.primaryContainer else scheme.surfaceContainerLowest,
                        label = "folderPillBg",
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        label = "folderPillFg",
                    )

                    Box(
                        modifier = Modifier
                            .testTag("tab_${tab.name.lowercase()}")
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(50))
                            .background(pillBg)
                            .clickable(role = Role.Tab) { onSelectTab(tab) }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = textColor,
                                maxLines = 1,
                            )
                            if (count > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (selected) scheme.primary else scheme.surfaceContainerHigh,
                                        )
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                        ),
                                        color = if (selected) scheme.onPrimary else scheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val textColor by animateColorAsState(
                        targetValue = if (selected) scheme.primary else scheme.onSurfaceVariant,
                        label = "folderUnderlineFg",
                    )
                    val indicatorColor by animateColorAsState(
                        targetValue = if (selected) scheme.primary else Color.Transparent,
                        label = "folderUnderlineBar",
                    )

                    Column(
                        modifier = Modifier
                            .testTag("tab_${tab.name.lowercase()}")
                            .width(IntrinsicSize.Max)
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Tab) { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(start = 2.dp, end = 2.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = textColor,
                                maxLines = 1,
                            )
                            if (count > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (selected) scheme.primary else scheme.surfaceContainerHigh,
                                        )
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                        ),
                                        color = if (selected) scheme.onPrimary else scheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(indicatorColor),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryEmptyView(
    isCompletelyEmpty: Boolean,
    hasFilter: Boolean,
    selectedTab: LibraryTab,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (isCompletelyEmpty) {
            TelegramCircleBadge(
                icon = AppIcons.LibraryFilled,
                color = MaterialTheme.colorScheme.primary,
                size = 64.dp,
                iconSize = 32.dp,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Книг пока нет",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Нажмите +, чтобы добавить первую книгу, серию или веб-новеллу.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            TelegramCircleBadge(
                icon = AppIcons.SearchFilled,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                size = 56.dp,
                iconSize = 26.dp,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (hasFilter) "Ничего не найдено" else "В папке «${selectedTab.label}» пусто",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (hasFilter) {
                    "Попробуйте другой запрос или сбросьте фильтр формата."
                } else {
                    "Выберите другую папку или смените статус у одной из книг."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            SecondaryButton(
                text = "Показать все",
                onClick = onResetFilters,
            )
        }
    }
}
