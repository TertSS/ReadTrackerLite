package com.example

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.settings.ThemeMode
import com.example.ui.BookDetailState
import com.example.ui.MainViewModel
import com.example.ui.components.LibrarySnackbarHost
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TitleDetailScreen
import com.example.ui.screens.WizardScreen
import com.example.ui.theme.EaseOutStandard
import com.example.ui.theme.LibraryAppTheme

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

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        val sysNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val initialBg = when (viewModel.getCachedThemeMode()) {
            ThemeMode.AMOLED -> Color(0xFF000000).toArgb()
            ThemeMode.DARK -> Color(0xFF121316).toArgb()
            ThemeMode.LIGHT -> Color(0xFFFBFBFB).toArgb()
            ThemeMode.SYSTEM -> if (sysNight) Color(0xFF121316).toArgb() else Color(0xFFFBFBFB).toArgb()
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

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.surface,
            snackbarHost = {
                LibrarySnackbarHost(
                    message = snackbar,
                    onDismiss = viewModel::dismissSnackbar,
                    modifier = Modifier.navigationBarsPadding(),
                )
            },
        ) { rootPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.LIBRARY,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(rootPadding),
                enterTransition = { fadeIn(animationSpec = tween(180, easing = EaseOutStandard)) },
                exitTransition = { fadeOut(animationSpec = tween(180, easing = EaseOutStandard)) },
                popEnterTransition = { fadeIn(animationSpec = tween(180, easing = EaseOutStandard)) },
                popExitTransition = { fadeOut(animationSpec = tween(180, easing = EaseOutStandard)) },
            ) {
                composable(Routes.LIBRARY) {
                    val allTitles by viewModel.bookSummaries.collectAsStateWithLifecycle()
                    val booksByTab by viewModel.booksByTab.collectAsStateWithLifecycle()
                    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
                    LibraryScreen(
                        allTitlesCount = allTitles.size,
                        booksByTab = booksByTab,
                        selectedTab = selectedTab,
                        settings = settings,
                        onSelectTab = viewModel::selectTab,
                        onOpenAnalytics = { safeNavigate(Routes.ANALYTICS) },
                        onOpenSettings = { safeNavigate(Routes.SETTINGS) },
                        onAddTitle = { safeNavigate(Routes.ADD) },
                        onOpenTitle = { id -> safeNavigate(Routes.detail(id)) },
                        onEditTitle = { id -> safeNavigate(Routes.edit(id)) },
                        onChangeStatus = viewModel::updateBookStatus,
                        onDeleteTitle = viewModel::deleteBookWithUndo,
                    )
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
                                    navController.popBackStack(Routes.LIBRARY, inclusive = false)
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
                        onBack = safePopBackStack,
                        onOpenTitle = { id -> safeNavigate(Routes.detail(id)) },
                    )
                }

                composable(Routes.SETTINGS) {
                    val allTitles by viewModel.bookSummaries.collectAsStateWithLifecycle()
                    SettingsScreen(
                        settings = settings,
                        goals = goals,
                        titlesCount = allTitles.size,
                        viewModel = viewModel,
                        onBack = safePopBackStack,
                    )
                }
            }
        }
    }
}
