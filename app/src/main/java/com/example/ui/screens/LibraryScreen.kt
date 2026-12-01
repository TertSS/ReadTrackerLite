package com.example.ui.screens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.model.LibraryTab
import com.example.data.settings.AppSettings
import com.example.data.settings.CardStyle
import com.example.data.settings.StatusDividerPosition
import com.example.data.settings.TitleDividerMode
import com.example.ui.components.AppHeaderBar
import com.example.ui.components.BookCardCompact
import com.example.ui.components.BookCardMinimal
import com.example.ui.components.BookCardNumbers
import com.example.ui.components.BoxedIconButton
import com.example.ui.components.EditorialBookRowCompact
import com.example.ui.components.EditorialBookRowMinimal
import com.example.ui.components.EditorialBookRowNumbers
import com.example.ui.components.EditorialDialog
import com.example.ui.components.EditorialHairlineDivider
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialLibraryHeaderBar
import com.example.ui.components.PhysicsVerticalOverscrollContainer
import com.example.ui.components.UnderlineStatusTabs
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.noAiWeight
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import kotlin.math.roundToInt

private val TabSlideEasing = CubicBezierEasing(0.32f, 0.05f, 0.15f, 1f)

@Composable
fun LibraryScreen(
    allBooks: List<BookSummary>,
    booksByTab: Map<LibraryTab, List<BookSummary>>,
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
    var pendingDelete by remember { mutableStateOf<BookSummary?>(null) }
    var initialRenderDone by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        initialRenderDone = true
    }

    val tabs = remember(design.isNoAi) {
        if (design.isNoAi) {
            listOf(
                LibraryTab.ALL,
                LibraryTab.READING,
                LibraryTab.PLANNED,
                LibraryTab.PAUSED,
                LibraryTab.COMPLETED,
                LibraryTab.DROPPED,
            )
        } else {
            LibraryTab.entries
        }
    }
    val initialPage = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { tabs.size },
    )
    val currentTabState by rememberUpdatedState(selectedTab)
    val currentTabsState by rememberUpdatedState(tabs)
    val onSelectTabState by rememberUpdatedState(onSelectTab)

    var programmaticTargetPage by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (page, scrolling) ->
                if (!scrolling && programmaticTargetPage == null) {
                    val tab = currentTabsState.getOrNull(page) ?: return@collect
                    if (tab != currentTabState) {
                        onSelectTabState(tab)
                    }
                }
            }
    }

    LaunchedEffect(selectedTab, tabs) {
        val targetPage = tabs.indexOf(selectedTab).coerceAtLeast(0)
        if (pagerState.currentPage != targetPage ||
            abs(pagerState.currentPageOffsetFraction) > 0.001f
        ) {
            if (!settings.smoothPhysics) {
                pagerState.scrollToPage(targetPage)
            } else {
                programmaticTargetPage = targetPage
                try {
                    val pageSizePx = pagerState.layoutInfo.pageSize + pagerState.layoutInfo.pageSpacing
                    val currentPos = pagerState.currentPage + pagerState.currentPageOffsetFraction
                    val deltaPages = targetPage - currentPos
                    if (abs(deltaPages) <= 1.05f) {
                        pagerState.animateScrollToPage(
                            page = targetPage,
                            animationSpec = tween(
                                durationMillis = 320,
                                easing = TabSlideEasing,
                            ),
                        )
                    } else if (pageSizePx > 0) {
                        val duration = (310 + 32 * abs(deltaPages).roundToInt()).coerceIn(330, 470)
                        pagerState.animateScrollBy(
                            value = deltaPages * pageSizePx,
                            animationSpec = tween(
                                durationMillis = duration,
                                easing = TabSlideEasing,
                            ),
                        )
                        if (pagerState.currentPage != targetPage ||
                            abs(pagerState.currentPageOffsetFraction) > 0.001f
                        ) {
                            pagerState.scrollToPage(targetPage)
                        }
                    } else {
                        pagerState.animateScrollToPage(
                            page = targetPage,
                            animationSpec = tween(
                                durationMillis = 340,
                                easing = TabSlideEasing,
                            ),
                        )
                    }
                } finally {
                    programmaticTargetPage = null
                }
            }
        }
    }

    Scaffold(
        containerColor = design.backgroundColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                if (design.isNoAi) {
                    EditorialLibraryHeaderBar(
                        title = settings.effectiveLibraryTitle,
                        centered = settings.centerAppBarTitle,
                        titleScale = settings.libraryTitleScale,
                        actions = {
                            EditorialIconButton(
                                icon = Icons.Rounded.Insights,
                                contentDescription = stringResource(R.string.cd_analytics),
                                onClick = onOpenAnalytics,
                                testTag = "analytics_button",
                                visualSize = 34.dp,
                            )
                            EditorialIconButton(
                                icon = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                                onClick = onOpenSettings,
                                testTag = "settings_button",
                                visualSize = 34.dp,
                            )
                        },
                    )
                } else {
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
                }
                val effectiveStatusDivider = if (
                    design.isNoAi && settings.titleDividerMode != TitleDividerMode.ALL
                ) {
                    StatusDividerPosition.HIDDEN
                } else {
                    settings.statusDividerPosition
                }
                UnderlineStatusTabs(
                    selectedTab = selectedTab,
                    onSelectTab = onSelectTab,
                    tabs = tabs,
                    dividerPosition = effectiveStatusDivider,
                    smoothPhysics = settings.smoothPhysics,
                    pagerPositionProvider = {
                        pagerState.currentPage + pagerState.currentPageOffsetFraction
                    },
                )
            }
        },
        floatingActionButton = {
            val fabInteractionSource = remember { MutableInteractionSource() }
            FloatingActionButton(
                onClick = onAddBook,
                interactionSource = fabInteractionSource,
                containerColor = design.accent,
                contentColor = if (design.isNoAi) MaterialTheme.colorScheme.onPrimary else Color.White,
                shape = RoundedCornerShape(if (design.isNoAi) design.cardRadius else 14.dp),
                elevation = if (design.isNoAi) {
                    FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
                } else {
                    FloatingActionButtonDefaults.elevation()
                },
                modifier = Modifier
                    .navigationBarsPadding()
                    .then(if (design.isNoAi) Modifier.padding(end = 4.dp, bottom = 8.dp).size(52.dp) else Modifier)
                    .springPressScale(
                        interactionSource = fabInteractionSource,
                        enabled = settings.smoothPhysics,
                        pressedScale = if (design.isNoAi) 0.96f else 0.92f,
                    )
                    .testTag("add_book_fab"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_add_title),
                    modifier = if (design.isNoAi) Modifier.size(24.dp) else Modifier,
                )
            }
        },
    ) { innerPadding ->
        val flingBehavior = if (settings.smoothPhysics) {
            PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(1),
                snapAnimationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 300f,
                ),
            )
        } else {
            PagerDefaults.flingBehavior(state = pagerState)
        }
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            flingBehavior = flingBehavior,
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
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("library_page_${pageTab.name.lowercase()}")
                    .graphicsLayer {
                        alpha = if (settings.smoothPhysics) {
                            val pageOffset = abs(
                                (pagerState.currentPage - pageIndex) +
                                    pagerState.currentPageOffsetFraction,
                            ).coerceIn(0f, 1f)
                            1f - 0.25f * pageOffset
                        } else {
                            1f
                        }
                    },
            ) {
                if (pageBooks.isEmpty()) {
                    if (design.isNoAi) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 400.dp)
                                .navigationBarsPadding()
                                .padding(start = 32.dp, end = 32.dp, bottom = 56.dp),
                        ) {
                            Text(
                                text = if (allBooks.isEmpty()) {
                                    "Здесь пока ничего нет. Добавьте тайтл кнопкой «+»."
                                } else {
                                    "Нет тайтлов со статусом «${pageTab.label}»"
                                },
                                style = TextStyle(
                                    fontFamily = design.font,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    letterSpacing = 0.sp,
                                ),
                                color = design.mutedTextColor,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 400.dp)
                                .navigationBarsPadding()
                                .padding(start = 32.dp, end = 32.dp, bottom = 56.dp),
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
                                text = "Нажмите +, чтобы добавить новую серию, веб-новеллу или отдельный том",
                                style = MaterialTheme.typography.bodySmall,
                                color = design.mutedTextColor,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    val listState = rememberLazyListState()
                    val formatGroups = remember(pageBooks, design.isNoAi) {
                        if (design.isNoAi) {
                            listOf(
                                BookFormat.SERIES to "Серии",
                                BookFormat.WEB to "Веб",
                                BookFormat.SINGLE to "Одиночные тома",
                            ).mapNotNull { (fmt, label) ->
                                val list = pageBooks.filter { it.format == fmt }
                                if (list.isEmpty()) null else Triple(fmt, label, list)
                            }
                        } else {
                            emptyList()
                        }
                    }
                    PhysicsVerticalOverscrollContainer(
                        enabled = settings.smoothPhysics,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(
                                    top = if (design.isNoAi) 0.dp else 6.dp,
                                    bottom = 104.dp,
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 680.dp)
                                    .navigationBarsPadding(),
                            ) {
                                if (design.isNoAi) {
                                    formatGroups.forEachIndexed { groupIdx, (fmt, groupLabel, groupBooks) ->
                                        item(key = "group_header_${pageTab.name}_${fmt.name}") {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        start = 20.dp,
                                                        end = 20.dp,
                                                        top = if (groupIdx == 0) 12.dp else 22.dp,
                                                        bottom = 6.dp,
                                                    ),
                                            ) {
                                                Text(
                                                    text = groupLabel,
                                                    style = TextStyle(
                                                        fontFamily = design.font,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp,
                                                        letterSpacing = 0.sp,
                                                    ),
                                                    color = design.mutedTextColor,
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = groupBooks.size.toString(),
                                                    style = TextStyle(
                                                        fontFamily = design.font,
                                                        fontWeight = FontWeight.Normal,
                                                        fontSize = 13.sp,
                                                        letterSpacing = 0.sp,
                                                    ),
                                                    color = design.mutedTextColor,
                                                )
                                            }
                                        }
                                        itemsIndexed(
                                            items = groupBooks,
                                            key = { _, it -> it.id },
                                            contentType = { _, _ -> settings.cardStyle to true },
                                        ) { idx, book ->
                                            val itemMod = if (settings.smoothPhysics && initialRenderDone) {
                                                Modifier.animateItem(
                                                    fadeInSpec = spring(stiffness = 450f),
                                                    placementSpec = spring(
                                                        dampingRatio = 0.82f,
                                                        stiffness = 420f,
                                                    ),
                                                    fadeOutSpec = spring(stiffness = 450f),
                                                )
                                            } else {
                                                Modifier
                                            }
                                            val onClickBook = remember(book.id, onOpenBook) {
                                                { onOpenBook(book.id) }
                                            }
                                            val onLongClickBook = remember(book) {
                                                { pendingDelete = book }
                                            }
                                            val showRowTopDivider = when (settings.titleDividerMode) {
                                                TitleDividerMode.ALL -> true
                                                TitleDividerMode.WITHOUT_TOP -> idx > 0
                                                TitleDividerMode.NONE -> false
                                            }
                                            Column(modifier = itemMod) {
                                                if (showRowTopDivider) {
                                                    EditorialHairlineDivider(
                                                        modifier = Modifier.padding(horizontal = 20.dp),
                                                    )
                                                }
                                                val showEditorialStatus = settings.showStatusLabel && pageTab == LibraryTab.ALL
                                                when (settings.cardStyle) {
                                                    CardStyle.COMPACT -> EditorialBookRowCompact(
                                                        book = book,
                                                        showStatusLabel = showEditorialStatus,
                                                        showCardArrow = settings.showCardArrow,
                                                        singleLineTitle = settings.singleLineTitle,
                                                        cardScale = settings.cardScale,
                                                        smoothPhysics = settings.smoothPhysics,
                                                        onClick = onClickBook,
                                                        onLongClick = onLongClickBook,
                                                        isFirst = idx == 0,
                                                    )
                                                    CardStyle.MINIMAL -> EditorialBookRowMinimal(
                                                        book = book,
                                                        showStatusLabel = showEditorialStatus,
                                                        showCardArrow = settings.showCardArrow,
                                                        singleLineTitle = settings.singleLineTitle,
                                                        cardScale = settings.cardScale,
                                                        smoothPhysics = settings.smoothPhysics,
                                                        onClick = onClickBook,
                                                        onLongClick = onLongClickBook,
                                                        isFirst = idx == 0,
                                                    )
                                                    CardStyle.NUMBERS -> EditorialBookRowNumbers(
                                                        book = book,
                                                        showStatusLabel = showEditorialStatus,
                                                        showCardArrow = settings.showCardArrow,
                                                        singleLineTitle = settings.singleLineTitle,
                                                        cardScale = settings.cardScale,
                                                        smoothPhysics = settings.smoothPhysics,
                                                        onClick = onClickBook,
                                                        onLongClick = onLongClickBook,
                                                        isFirst = idx == 0,
                                                    )
                                                }
                                                if (idx == groupBooks.lastIndex && settings.titleDividerMode != TitleDividerMode.NONE) {
                                                    EditorialHairlineDivider(
                                                        modifier = Modifier.padding(horizontal = 20.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    itemsIndexed(
                                        items = pageBooks,
                                        key = { _, it -> it.id },
                                        contentType = { _, _ -> settings.cardStyle to false },
                                    ) { _, book ->
                                        val itemMod = if (settings.smoothPhysics && initialRenderDone) {
                                            Modifier.animateItem(
                                                fadeInSpec = spring(stiffness = 450f),
                                                placementSpec = spring(
                                                    dampingRatio = 0.82f,
                                                    stiffness = 420f,
                                                ),
                                                fadeOutSpec = spring(stiffness = 450f),
                                            )
                                        } else {
                                            Modifier
                                        }
                                        val onClickBook = remember(book.id, onOpenBook) {
                                            { onOpenBook(book.id) }
                                        }
                                        val onLongClickBook = remember(book) {
                                            { pendingDelete = book }
                                        }
                                        when (settings.cardStyle) {
                                            CardStyle.COMPACT -> BookCardCompact(
                                                book = book,
                                                showStatusLabel = settings.showStatusLabel,
                                                showCardArrow = settings.showCardArrow,
                                                singleLineTitle = settings.singleLineTitle,
                                                cardScale = settings.cardScale,
                                                smoothPhysics = settings.smoothPhysics,
                                                onClick = onClickBook,
                                                onLongClick = onLongClickBook,
                                                modifier = itemMod,
                                            )
                                            CardStyle.MINIMAL -> BookCardMinimal(
                                                book = book,
                                                showStatusLabel = settings.showStatusLabel,
                                                showCardArrow = settings.showCardArrow,
                                                singleLineTitle = settings.singleLineTitle,
                                                cardScale = settings.cardScale,
                                                smoothPhysics = settings.smoothPhysics,
                                                onClick = onClickBook,
                                                onLongClick = onLongClickBook,
                                                modifier = itemMod,
                                            )
                                            CardStyle.NUMBERS -> BookCardNumbers(
                                                book = book,
                                                showStatusLabel = settings.showStatusLabel,
                                                showCardArrow = settings.showCardArrow,
                                                singleLineTitle = settings.singleLineTitle,
                                                cardScale = settings.cardScale,
                                                smoothPhysics = settings.smoothPhysics,
                                                onClick = onClickBook,
                                                onLongClick = onLongClickBook,
                                                modifier = itemMod,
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
    }

    pendingDelete?.let { target ->
        if (design.isNoAi) {
            EditorialDialog(
                onDismissRequest = { pendingDelete = null },
                title = "Удалить тайтл?",
                text = {
                    Text(
                        text = "«${target.title}» будет удалён без возможности восстановления.",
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
                            onDeleteBook(target.id)
                            pendingDelete = null
                        },
                        modifier = Modifier.testTag("confirm_delete_book"),
                    ) {
                        Text(
                            text = "Удалить",
                            color = design.statusColor(BookStatus.DROPPED),
                            fontSize = 15.sp,
                            fontWeight = noAiWeight(FontWeight.Bold),
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDelete = null }) {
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
                            fontWeight = noAiWeight(FontWeight.Bold),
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
}
