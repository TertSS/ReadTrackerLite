package com.example

import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import com.example.ui.screens.AddEditBookScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TitleDetailScreen
import com.example.ui.theme.AmoledBg
import com.example.ui.theme.DarkBg
import com.example.ui.theme.LightBg
import com.example.ui.theme.NoAiAmoledBg
import com.example.ui.theme.NoAiDarkBg
import com.example.ui.theme.NoAiLightBg
import com.example.ui.theme.ReadTrackerTheme
import kotlin.math.roundToInt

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

private val NavEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        val cachedNoAi = viewModel.getCachedNoAiMode()
        val initialBg = when (viewModel.getCachedThemeMode()) {
            ThemeMode.AMOLED -> (if (cachedNoAi) NoAiAmoledBg else AmoledBg).toArgb()
            ThemeMode.DARK -> (if (cachedNoAi) NoAiDarkBg else DarkBg).toArgb()
            ThemeMode.LIGHT -> (if (cachedNoAi) NoAiLightBg else LightBg).toArgb()
        }
        window.setBackgroundDrawable(ColorDrawable(initialBg))

        splashScreen.setKeepOnScreenCondition { !viewModel.isReady.value }
        enableEdgeToEdge()
        setContent {
            ReadTrackerLiteApp(viewModel = viewModel)
        }
    }
}

@Composable
fun ReadTrackerLiteApp(viewModel: MainViewModel = viewModel()) {
    val isReady by viewModel.isReady.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    ReadTrackerTheme(settings = settings) {
        if (!isReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            )
            return@ReadTrackerTheme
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

        NavHost(
            navController = navController,
            startDestination = Routes.LIBRARY,
            enterTransition = {
                if (settings.smoothPhysics) {
                    slideInHorizontally(
                        animationSpec = tween(durationMillis = 180, easing = NavEaseOut),
                        initialOffsetX = { (it * 0.10f).roundToInt() },
                    ) + fadeIn(animationSpec = tween(durationMillis = 140, easing = NavEaseOut))
                } else {
                    EnterTransition.None
                }
            },
            exitTransition = {
                if (settings.smoothPhysics) {
                    slideOutHorizontally(
                        animationSpec = tween(durationMillis = 150, easing = NavEaseOut),
                        targetOffsetX = { -(it * 0.04f).roundToInt() },
                    ) + fadeOut(animationSpec = tween(durationMillis = 110, easing = NavEaseOut))
                } else {
                    ExitTransition.None
                }
            },
            popEnterTransition = {
                if (settings.smoothPhysics) {
                    slideInHorizontally(
                        animationSpec = tween(durationMillis = 170, easing = NavEaseOut),
                        initialOffsetX = { -(it * 0.04f).roundToInt() },
                    ) + fadeIn(animationSpec = tween(durationMillis = 130, easing = NavEaseOut))
                } else {
                    EnterTransition.None
                }
            },
            popExitTransition = {
                if (settings.smoothPhysics) {
                    slideOutHorizontally(
                        animationSpec = tween(durationMillis = 145, easing = NavEaseOut),
                        targetOffsetX = { (it * 0.10f).roundToInt() },
                    ) + fadeOut(animationSpec = tween(durationMillis = 110, easing = NavEaseOut))
                } else {
                    ExitTransition.None
                }
            },
        ) {
            composable(Routes.LIBRARY) {
                val allBooks by viewModel.bookSummaries.collectAsStateWithLifecycle()
                val booksByTab by viewModel.booksByTab.collectAsStateWithLifecycle()
                val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
                LibraryScreen(
                    allBooks = allBooks,
                    booksByTab = booksByTab,
                    selectedTab = selectedTab,
                    settings = settings,
                    onSelectTab = viewModel::selectTab,
                    onOpenAnalytics = { safeNavigate(Routes.ANALYTICS) },
                    onOpenSettings = { safeNavigate(Routes.SETTINGS) },
                    onAddBook = { safeNavigate(Routes.ADD) },
                    onOpenBook = { bookId -> safeNavigate(Routes.detail(bookId)) },
                    onDeleteBook = viewModel::deleteBook,
                )
            }

            composable(Routes.ADD) {
                AddEditBookScreen(
                    existingBook = null,
                    centeredTitle = settings.centerAppBarTitle,
                    onCancel = safePopBackStack,
                    onSaveBook = { book ->
                        viewModel.saveBook(book)
                        if (settings.noAiMode) {
                            val current = navController.currentBackStackEntry
                            if (current == null || current.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                                navController.navigate(Routes.detail(book.id)) {
                                    popUpTo(Routes.ADD) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        } else {
                            safePopBackStack()
                        }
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
                                .background(MaterialTheme.colorScheme.background),
                        )
                    }
                    is BookDetailState.Loaded -> {
                        TitleDetailScreen(
                            book = state.book,
                            centeredTitle = settings.centerAppBarTitle,
                            onBack = safePopBackStack,
                            onEdit = { id -> safeNavigate(Routes.edit(id)) },
                            onDelete = { id ->
                                viewModel.deleteBook(id)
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
                                .background(MaterialTheme.colorScheme.background),
                        )
                    }
                    is BookDetailState.Loaded -> {
                        AddEditBookScreen(
                            existingBook = state.book,
                            centeredTitle = settings.centerAppBarTitle,
                            onCancel = safePopBackStack,
                            onSaveBook = { updated ->
                                viewModel.saveBook(updated)
                                safePopBackStack()
                            },
                        )
                    }
                }
            }

            composable(Routes.ANALYTICS) {
                val analyticsMetrics by viewModel.analyticsMetrics.collectAsStateWithLifecycle()
                AnalyticsScreen(
                    metrics = analyticsMetrics,
                    settings = settings,
                    onBack = safePopBackStack,
                    onOpenBook = { bookId -> safeNavigate(Routes.detail(bookId)) },
                    onUpdateGoal = viewModel::setGoal,
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    viewModel = viewModel,
                    onBack = safePopBackStack,
                )
            }
        }
    }
}
