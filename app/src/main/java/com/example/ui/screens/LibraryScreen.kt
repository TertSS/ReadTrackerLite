package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.model.LibraryTab
import com.example.data.settings.AppSettings
import com.example.ui.components.AppIcons
import com.example.ui.components.BookCard
import com.example.ui.components.LibraryDialog
import com.example.ui.components.LibraryFab
import com.example.ui.components.LibraryTabChips
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    allTitlesCount: Int,
    booksByTab: Map<LibraryTab, List<BookSummary>>,
    selectedTab: LibraryTab,
    settings: AppSettings,
    onSelectTab: (LibraryTab) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddTitle: () -> Unit,
    onOpenTitle: (String) -> Unit,
    onEditTitle: (String) -> Unit,
    onChangeStatus: (String, BookStatus) -> Unit,
    onDeleteTitle: (String) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFormat by remember { mutableStateOf<BookFormat?>(null) }
    var quickActionBook by remember { mutableStateOf<BookSummary?>(null) }
    var deleteConfirmBook by remember { mutableStateOf<BookSummary?>(null) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val fabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 60 }
    }

    LaunchedEffect(settings.showSearchBar) {
        if (!settings.showSearchBar && searchQuery.isNotEmpty()) {
            searchQuery = ""
            focusManager.clearFocus()
        }
    }

    BackHandler(enabled = drawerState.isOpen || searchQuery.isNotEmpty() || selectedFormat != null) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Библиотека",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Всего тайтлов: $allTitlesCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                Text(
                    text = "Разделы",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                )

                NavigationDrawerItem(
                    label = { Text("Библиотека") },
                    selected = true,
                    onClick = { scope.launch { drawerState.close() } },
                    icon = { Icon(AppIcons.LibraryFilled, contentDescription = null) },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_library"),
                )

                NavigationDrawerItem(
                    label = { Text("Аналитика") },
                    selected = false,
                    onClick = {
                        scope.launch {
                            drawerState.close()
                            onOpenAnalytics()
                        }
                    },
                    icon = { Icon(AppIcons.AnalyticsOutlined, contentDescription = null) },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_analytics"),
                )

                NavigationDrawerItem(
                    label = { Text("Настройки") },
                    selected = false,
                    onClick = {
                        scope.launch {
                            drawerState.close()
                            onOpenSettings()
                        }
                    },
                    icon = { Icon(AppIcons.SettingsOutlined, contentDescription = null) },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_settings"),
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                Text(
                    text = "Фильтр по формату",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )

                NavigationDrawerItem(
                    label = { Text("Все форматы") },
                    selected = selectedFormat == null,
                    badge = {
                        Text(text = "${tabBooks.size}")
                    },
                    onClick = {
                        selectedFormat = null
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )

                BookFormat.entries.forEach { format ->
                    NavigationDrawerItem(
                        label = { Text(format.sectionLabel) },
                        selected = selectedFormat == format,
                        badge = {
                            Text(text = "${countsByFormat[format] ?: 0}")
                        },
                        onClick = {
                            selectedFormat = format
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                }
            }
        },
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (settings.showSearchBar) {
                        Column(modifier = Modifier.statusBarsPadding()) {
                            DockedMaterialSearchHeader(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                onOpenMenu = { scope.launch { drawerState.open() } },
                                onClearQuery = {
                                    searchQuery = ""
                                    focusManager.clearFocus()
                                },
                                onSearchSubmit = { focusManager.clearFocus() },
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .height(48.dp)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("drawer_menu_button"),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Menu,
                                    contentDescription = "Открыть меню",
                                )
                            }
                            Text(
                                text = "Библиотека",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }

                    LibraryTabChips(
                        tabs = LibraryTab.entries,
                        countsByTab = countsByTab,
                        selectedTab = selectedTab,
                        onSelectTab = onSelectTab,
                        selectedFormat = selectedFormat,
                        onClearFormat = { selectedFormat = null },
                        topPadding = if (settings.showSearchBar) 4.dp else 0.dp,
                        bottomPadding = if (settings.showSearchBar) 4.dp else 2.dp,
                    )
                }
            },
            floatingActionButton = {
                LibraryFab(
                    onClick = onAddTitle,
                    contentDescription = "Добавить тайтл",
                    expanded = fabExpanded,
                    modifier = Modifier.navigationBarsPadding(),
                )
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
                        onAddTitle = onAddTitle,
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
                            .widthIn(max = 720.dp)
                            .testTag("library_list"),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
                    ) {
                        items(
                            items = filteredBooks,
                            key = { it.id },
                        ) { book ->
                            BookCard(
                                item = book,
                                cardStyle = settings.cardStyle,
                                onClick = { onOpenTitle(book.id) },
                                onLongClick = { quickActionBook = book },
                            )
                        }
                    }
                }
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
            body = "Тайтл и весь его прогресс чтения будут удалены. Отменить удаление можно в течение 5 секунд.",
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
private fun DockedMaterialSearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onClearQuery: () -> Unit,
    onSearchSubmit: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(52.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("drawer_menu_button"),
            ) {
                Icon(
                    imageVector = AppIcons.Menu,
                    contentDescription = "Открыть меню",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Поиск в библиотеке",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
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
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
    onAddTitle: () -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (isCompletelyEmpty) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AppIcons.LibraryOutlined,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Библиотека пуста",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Добавьте первый тайтл — серию книг, веб-новеллу или одиночный том.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = "Добавить тайтл",
                onClick = onAddTitle,
                modifier = Modifier.testTag("empty_add_button"),
            )
        } else {
            Icon(
                imageVector = AppIcons.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = if (hasFilter) "Ничего не найдено" else "В разделе «${selectedTab.label}» пусто",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (hasFilter) {
                    "Попробуйте изменить поисковый запрос или фильтр формата."
                } else {
                    "Смените статус у тайтла или переключитесь на все книги."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            SecondaryButton(
                text = "Показать все",
                onClick = onResetFilters,
            )
        }
    }
}
