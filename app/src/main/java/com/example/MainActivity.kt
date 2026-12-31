package com.example

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.settings.ThemeMode
import com.example.ui.BookDetailState
import com.example.ui.MainViewModel
import com.example.ui.components.AppIcons
import com.example.ui.components.LibrarySnackbarHost
import com.example.ui.components.TelegramCircleBadge
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TitleDetailScreen
import com.example.ui.screens.WizardScreen
import com.example.ui.theme.EaseOutStandard
import com.example.ui.theme.LibraryAppTheme
import com.example.ui.theme.LocalShowBlockBorders
import com.example.ui.theme.TelegramPalette
import com.example.ui.theme.relativeLuminance

private object Routes {
    const val LIBRARY = "library"
    const val ADD = "add"
    const val DETAIL = "detail/{bookId}"
    const val EDIT = "edit/{bookId}"
    const val ANALYTICS = "analytics"
    const val SETTINGS = "settings"

    fun detail(bookId: String) = "detail/$bookId"
    fun edit(bookId: String) = "edit/$bookId"
}

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TopDestinations = listOf(
    TopDestination(
        route = Routes.LIBRARY,
        label = "Книги",
        selectedIcon = AppIcons.LibraryFilled,
        unselectedIcon = AppIcons.LibraryOutlined,
        testTag = "nav_library",
    ),
    TopDestination(
        route = Routes.ANALYTICS,
        label = "Аналитика",
        selectedIcon = AppIcons.AnalyticsFilled,
        unselectedIcon = AppIcons.AnalyticsOutlined,
        testTag = "nav_analytics",
    ),
    TopDestination(
        route = Routes.SETTINGS,
        label = "Настройки",
        selectedIcon = AppIcons.SettingsFilled,
        unselectedIcon = AppIcons.SettingsOutlined,
        testTag = "nav_settings",
    ),
)

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        val sysNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val lightBg = Color(0xFFF0F2F5).toArgb()
        val darkBg = TelegramPalette.NightBlueBg.toArgb()
        val initialBg = when (viewModel.getCachedThemeMode()) {
            ThemeMode.AMOLED -> Color(0xFF000000).toArgb()
            ThemeMode.DARK -> darkBg
            ThemeMode.LIGHT -> lightBg
            ThemeMode.SYSTEM -> if (sysNight) darkBg else lightBg
        }
        window.setBackgroundDrawable(ColorDrawable(initialBg))

        splashScreen.setKeepOnScreenCondition { !viewModel.isReady.value }
        enableEdgeToEdge()

        setContent {
            BibliotekaApp(viewModel = viewModel)
        }
    }
}

@Composable
fun BibliotekaApp(
    viewModel: MainViewModel = viewModel(),
) {
    val isReady by viewModel.isReady.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val snackbar by viewModel.snackbar.collectAsStateWithLifecycle()

    LibraryAppTheme(settings = settings) {
        if (!isReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            )
            return@LibraryAppTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val isTopLevel = currentRoute == Routes.LIBRARY ||
            currentRoute == Routes.ANALYTICS ||
            currentRoute == Routes.SETTINGS

        val navigateTopLevel: (String) -> Unit = remember(navController) {
            { route ->
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }

        val safeNavigate: (String) -> Unit = remember(navController) {
            { route ->
                val current = navController.currentBackStackEntry
                if (current == null || current.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    navController.navigate(route) {
                        launchSingleTop = true
                    }
                }
            }
        }

        val safePopBackStack: () -> Unit = remember(navController) {
            {
                val current = navController.currentBackStackEntry
                if (current == null || current.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    navController.popBackStack()
                }
            }
        }

        var selectedBookId by rememberSaveable { mutableStateOf<String?>(null) }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 640.dp
            val useSplitDetail = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && isTopLevel) {
                    AppNavigationRail(
                        currentRoute = currentRoute,
                        onNavigate = navigateTopLevel,
                    )
                    VerticalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        containerColor = MaterialTheme.colorScheme.surface,
                        snackbarHost = {
                            LibrarySnackbarHost(
                                message = snackbar,
                                onDismiss = viewModel::dismissSnackbar,
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .padding(
                                        bottom = if (!useRail && isTopLevel) 84.dp else 8.dp,
                                    ),
                            )
                        },
                    ) { rootPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = Routes.LIBRARY,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(rootPadding),
                            enterTransition = { fadeIn(animationSpec = tween(160, easing = EaseOutStandard)) },
                            exitTransition = { fadeOut(animationSpec = tween(140, easing = EaseOutStandard)) },
                            popEnterTransition = { fadeIn(animationSpec = tween(160, easing = EaseOutStandard)) },
                            popExitTransition = { fadeOut(animationSpec = tween(140, easing = EaseOutStandard)) },
                        ) {
                            composable(Routes.LIBRARY) {
                                val allTitles by viewModel.bookSummaries.collectAsStateWithLifecycle()
                                val booksByTab by viewModel.booksByTab.collectAsStateWithLifecycle()
                                val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
                                val totalWords = remember(allTitles) { allTitles.sumOf { it.totalWords } }

                                if (useSplitDetail) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        Box(
                                            modifier = Modifier
                                                .weight(0.42f)
                                                .widthIn(min = 340.dp, max = 440.dp)
                                                .fillMaxHeight(),
                                        ) {
                                            LibraryScreen(
                                                allTitlesCount = allTitles.size,
                                                totalWordsCount = totalWords,
                                                booksByTab = booksByTab,
                                                selectedTab = selectedTab,
                                                settings = settings,
                                                onSelectTab = viewModel::selectTab,
                                                onAddTitle = { safeNavigate(Routes.ADD) },
                                                onOpenTitle = { id -> selectedBookId = id },
                                                onEditTitle = { id -> safeNavigate(Routes.edit(id)) },
                                                onChangeStatus = viewModel::updateBookStatus,
                                                onDeleteTitle = { id ->
                                                    if (selectedBookId == id) selectedBookId = null
                                                    viewModel.deleteBookWithUndo(id)
                                                },
                                                hasFloatingBottomBar = false,
                                                selectedBookId = selectedBookId,
                                            )
                                        }
                                        VerticalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(0.58f)
                                                .fillMaxHeight(),
                                        ) {
                                            val activeId = selectedBookId
                                            if (activeId == null) {
                                                TabletEmptyDetailPlaceholder()
                                            } else {
                                                val detailState by remember(activeId) {
                                                    viewModel.observeBookState(activeId)
                                                }.collectAsStateWithLifecycle(initialValue = BookDetailState.Loading)

                                                when (val state = detailState) {
                                                    BookDetailState.Loading -> {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(MaterialTheme.colorScheme.surface),
                                                        )
                                                    }
                                                    is BookDetailState.Loaded -> {
                                                        if (state.book == null) {
                                                            TabletEmptyDetailPlaceholder()
                                                        } else {
                                                            TitleDetailScreen(
                                                                book = state.book,
                                                                onBack = { selectedBookId = null },
                                                                onEdit = { id -> safeNavigate(Routes.edit(id)) },
                                                                onDelete = { id ->
                                                                    selectedBookId = null
                                                                    viewModel.deleteBookWithUndo(id)
                                                                },
                                                                onChangeStatus = { status ->
                                                                    viewModel.updateBookStatus(state.book.id, status)
                                                                },
                                                                showBottomEditCta = currentRoute == Routes.LIBRARY,
                                                                showBackButton = false,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    LibraryScreen(
                                        allTitlesCount = allTitles.size,
                                        totalWordsCount = totalWords,
                                        booksByTab = booksByTab,
                                        selectedTab = selectedTab,
                                        settings = settings,
                                        onSelectTab = viewModel::selectTab,
                                        onAddTitle = { safeNavigate(Routes.ADD) },
                                        onOpenTitle = { id ->
                                            selectedBookId = id
                                            safeNavigate(Routes.detail(id))
                                        },
                                        onEditTitle = { id -> safeNavigate(Routes.edit(id)) },
                                        onChangeStatus = viewModel::updateBookStatus,
                                        onDeleteTitle = { id ->
                                            if (selectedBookId == id) selectedBookId = null
                                            viewModel.deleteBookWithUndo(id)
                                        },
                                        hasFloatingBottomBar = !useRail,
                                    )
                                }
                            }

                            composable(Routes.ADD) {
                                WizardScreen(
                                    existingBook = null,
                                    onCancel = safePopBackStack,
                                    onSave = { book, isEdit ->
                                        viewModel.saveBook(book, isEdit = isEdit)
                                        safePopBackStack()
                                    },
                                )
                            }

                            composable(
                                route = Routes.DETAIL,
                                arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
                                popExitTransition = { fadeOut(animationSpec = tween(100, easing = EaseOutStandard)) },
                            ) { entry ->
                                val bookId = entry.arguments?.getString("bookId").orEmpty()
                                val detailState by remember(bookId) {
                                    viewModel.observeBookState(bookId)
                                }.collectAsStateWithLifecycle(initialValue = BookDetailState.Loading)

                                when (val state = detailState) {
                                    BookDetailState.Loading -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.surface),
                                        )
                                    }
                                    is BookDetailState.Loaded -> {
                                        TitleDetailScreen(
                                            book = state.book,
                                            onBack = safePopBackStack,
                                            onEdit = { id -> safeNavigate(Routes.edit(id)) },
                                            onDelete = { id ->
                                                viewModel.deleteBookWithUndo(id)
                                                safePopBackStack()
                                            },
                                            onChangeStatus = { status ->
                                                state.book?.let { viewModel.updateBookStatus(it.id, status) }
                                            },
                                            showBottomEditCta = currentRoute == Routes.DETAIL,
                                        )
                                    }
                                }
                            }

                            composable(
                                route = Routes.EDIT,
                                arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
                            ) { entry ->
                                val bookId = entry.arguments?.getString("bookId").orEmpty()
                                val detailState by remember(bookId) {
                                    viewModel.observeBookState(bookId)
                                }.collectAsStateWithLifecycle(initialValue = BookDetailState.Loading)

                                when (val state = detailState) {
                                    BookDetailState.Loading -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.surface),
                                        )
                                    }
                                    is BookDetailState.Loaded -> {
                                        WizardScreen(
                                            existingBook = state.book,
                                            onCancel = safePopBackStack,
                                            onSave = { updated, isEdit ->
                                                viewModel.saveBook(updated, isEdit = isEdit)
                                                safePopBackStack()
                                            },
                                        )
                                    }
                                }
                            }

                            composable(Routes.ANALYTICS) {
                                val metrics by viewModel.analyticsMetrics.collectAsStateWithLifecycle()
                                AnalyticsScreen(
                                    metrics = metrics,
                                    goals = goals,
                                    settings = settings,
                                    onOpenTitle = { id -> safeNavigate(Routes.detail(id)) },
                                    hasFloatingBottomBar = !useRail,
                                )
                            }

                            composable(Routes.SETTINGS) {
                                val allTitles by viewModel.bookSummaries.collectAsStateWithLifecycle()
                                val totalWords = remember(allTitles) { allTitles.sumOf { it.totalWords } }
                                SettingsScreen(
                                    settings = settings,
                                    goals = goals,
                                    titlesCount = allTitles.size,
                                    totalWordsCount = totalWords,
                                    viewModel = viewModel,
                                    hasFloatingBottomBar = !useRail,
                                )
                            }
                        }
                    }

                    // Iconic modern Telegram floating bottom capsule navigation bar
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !useRail && isTopLevel,
                        enter = fadeIn(animationSpec = tween(140, delayMillis = 50, easing = EaseOutStandard)),
                        exit = fadeOut(animationSpec = tween(80, easing = EaseOutStandard)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                    ) {
                        TelegramFloatingBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = navigateTopLevel,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelegramFloatingBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = relativeLuminance(scheme.surface) < 0.35
    val capsuleColor = if (isDark) {
        scheme.surfaceContainerLowest.copy(alpha = 0.94f)
    } else {
        scheme.surfaceContainerLowest.copy(alpha = 0.96f)
    }
    val showBorders = LocalShowBlockBorders.current
    val border = if (!showBorders) {
        null
    } else if (isDark) {
        BorderStroke(0.75.dp, Color.White.copy(alpha = 0.11f))
    } else {
        BorderStroke(0.75.dp, Color.Black.copy(alpha = 0.06f))
    }

    Surface(
        modifier = modifier.widthIn(max = 360.dp),
        shape = RoundedCornerShape(50),
        color = capsuleColor,
        border = border,
        shadowElevation = if (isDark) 8.dp else 6.dp,
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TopDestinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val pillColor by animateColorAsState(
                    targetValue = if (selected) {
                        scheme.primaryContainer
                    } else {
                        Color.Transparent
                    },
                    label = "tgNavPill",
                )
                val tintColor by animateColorAsState(
                    targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    label = "tgNavTint",
                )
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag(dest.testTag)
                        .clip(RoundedCornerShape(50))
                        .background(pillColor)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true),
                            role = Role.Tab,
                            onClick = { onNavigate(dest.route) },
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = tintColor,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = 0.sp,
                            ),
                            color = tintColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppNavigationRail(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    NavigationRail(
        containerColor = scheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxHeight()
            .width(86.dp),
    ) {
        Spacer(Modifier.weight(1f))
        TopDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(dest.route) },
                modifier = Modifier.testTag(dest.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label,
                    )
                },
                label = {
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        maxLines = 1,
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = scheme.onPrimaryContainer,
                    selectedTextColor = scheme.onPrimaryContainer,
                    indicatorColor = scheme.primaryContainer,
                    unselectedIconColor = scheme.onSurfaceVariant,
                    unselectedTextColor = scheme.onSurfaceVariant,
                ),
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun TabletEmptyDetailPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TelegramCircleBadge(
                icon = AppIcons.LibraryOutlined,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                size = 64.dp,
                iconSize = 30.dp,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Выберите книгу",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Откройте тайтл из списка слева, чтобы посмотреть детали и прогресс.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
