package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookItem
import com.example.data.model.LibraryTab
import com.example.data.settings.AppSettings
import com.example.data.settings.CardStyle
import com.example.ui.components.AppHeaderBar
import com.example.ui.components.BookCardCompact
import com.example.ui.components.BookCardMinimal
import com.example.ui.components.BookCardNumbers
import com.example.ui.components.BookCardRing
import com.example.ui.components.BoxedIconButton
import com.example.ui.components.UnderlineStatusTabs
import com.example.ui.theme.LocalAppDesign
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(
    allBooks: List<BookItem>,
    booksByTab: Map<LibraryTab, List<BookItem>>,
    selectedTab: LibraryTab,
    settings: AppSettings,
    onSelectTab: (LibraryTab) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddBook: () -> Unit,
    onOpenBook: (String) -> Unit,
    onDeleteBook: (String) -> Unit,
) {
    val design = LocalAppDesign.current
    var pendingDelete by remember { mutableStateOf<BookItem?>(null) }
    val tabs = LibraryTab.entries
    val pagerState = rememberPagerState(
        initialPage = selectedTab.ordinal,
        pageCount = { tabs.size },
    )
    val scope = rememberCoroutineScope()
    val currentTabState by rememberUpdatedState(selectedTab)
    val onSelectTabState by rememberUpdatedState(onSelectTab)

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val tab = tabs[page]
                if (tab != currentTabState) {
                    onSelectTabState(tab)
                }
            }
    }

    LaunchedEffect(selectedTab) {
        if (!pagerState.isScrollInProgress && pagerState.currentPage != selectedTab.ordinal) {
            pagerState.animateScrollToPage(selectedTab.ordinal)
        }
    }

    Scaffold(
        containerColor = design.backgroundColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                AppHeaderBar(
                    title = settings.effectiveLibraryTitle,
                    centered = settings.centerAppBarTitle,
                    isLibraryHeader = true,
                    titleScale = settings.libraryTitleScale,
                    actions = {
                        BoxedIconButton(
                            icon = Icons.Rounded.Insights,
                            contentDescription = stringResource(R.string.cd_analytics),
                            onClick = onOpenAnalytics,
                            testTag = "analytics_button",
                        )
                        BoxedIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            onClick = onOpenSettings,
                            testTag = "settings_button",
                        )
                    },
                )
                UnderlineStatusTabs(
                    selectedTab = selectedTab,
                    onSelectTab = { tab ->
                        onSelectTab(tab)
                        if (pagerState.currentPage != tab.ordinal) {
                            scope.launch { pagerState.animateScrollToPage(tab.ordinal) }
                        }
                    },
                    dividerPosition = settings.statusDividerPosition,
                    pagerPositionProvider = {
                        pagerState.currentPage + pagerState.currentPageOffsetFraction
                    },
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddBook,
                containerColor = design.accent,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    focusedElevation = 0.dp,
                    hoveredElevation = 0.dp,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_book_fab"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_add_title),
                )
            }
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            key = { tabs[it].name },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("library_pager"),
        ) { pageIndex ->
            val pageTab = tabs[pageIndex]
            val pageBooks = booksByTab[pageTab].orEmpty()

            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (pageBooks.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 420.dp)
                            .padding(horizontal = 32.dp)
                            .navigationBarsPadding(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = design.mutedTextColor.copy(alpha = 0.45f),
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (allBooks.isEmpty()) {
                                "Библиотека пока пуста"
                            } else {
                                "Нет тайтлов со статусом «${pageTab.label}»"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = design.foregroundColor,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (allBooks.isEmpty()) {
                                "Нажмите +, чтобы пошагово добавить серию, веб-новеллу или одиночный том"
                            } else {
                                "Свайпните влево или вправо либо нажмите +, чтобы добавить тайтл"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = design.mutedTextColor,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    val listState = rememberLazyListState()
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .navigationBarsPadding(),
                    ) {
                        items(
                            items = pageBooks,
                            key = { it.id },
                            contentType = { settings.cardStyle },
                        ) { book ->
                            when (settings.cardStyle) {
                                CardStyle.COMPACT -> BookCardCompact(
                                    book = book,
                                    showStatusLabel = settings.showStatusLabel,
                                    showCardArrow = settings.showCardArrow,
                                    singleLineTitle = settings.singleLineTitle,
                                    cardScale = settings.cardScale,
                                    onClick = { onOpenBook(book.id) },
                                    onLongClick = { pendingDelete = book },
                                )
                                CardStyle.MINIMAL -> BookCardMinimal(
                                    book = book,
                                    showStatusLabel = settings.showStatusLabel,
                                    showCardArrow = settings.showCardArrow,
                                    singleLineTitle = settings.singleLineTitle,
                                    cardScale = settings.cardScale,
                                    onClick = { onOpenBook(book.id) },
                                    onLongClick = { pendingDelete = book },
                                )
                                CardStyle.RING -> BookCardRing(
                                    book = book,
                                    showStatusLabel = settings.showStatusLabel,
                                    showCardArrow = settings.showCardArrow,
                                    singleLineTitle = settings.singleLineTitle,
                                    cardScale = settings.cardScale,
                                    onClick = { onOpenBook(book.id) },
                                    onLongClick = { pendingDelete = book },
                                )
                                CardStyle.NUMBERS -> BookCardNumbers(
                                    book = book,
                                    showStatusLabel = settings.showStatusLabel,
                                    showCardArrow = settings.showCardArrow,
                                    singleLineTitle = settings.singleLineTitle,
                                    cardScale = settings.cardScale,
                                    onClick = { onOpenBook(book.id) },
                                    onLongClick = { pendingDelete = book },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = design.cardColor,
            shape = RoundedCornerShape(design.cardRadius + 2.dp),
            title = {
                Text(
                    text = "Удалить тайтл?",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = design.foregroundColor,
                )
            },
            text = {
                Text(
                    text = "«${target.title}» будет удалён из библиотеки без возможности восстановления.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = design.mutedTextColor,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBook(target.id)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_book"),
                ) {
                    Text(
                        text = "Удалить",
                        color = Color(settings.droppedColor),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(
                        text = "Отмена",
                        color = design.mutedTextColor,
                    )
                }
            },
        )
    }
}
