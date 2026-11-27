package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MainViewModel
import com.example.ui.screens.AddEditBookScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TitleDetailScreen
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReadTrackerLiteApp()
        }
    }
}

@Composable
fun ReadTrackerLiteApp(viewModel: MainViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    ReadTrackerTheme(settings = settings) {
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
                val allBooks by viewModel.books.collectAsStateWithLifecycle()
                val booksByTab by viewModel.booksByTab.collectAsStateWithLifecycle()
                val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
                val resolvedTab = selectedTab
                if (resolvedTab != null) {
                    LibraryScreen(
                        allBooks = allBooks,
                        booksByTab = booksByTab,
                        selectedTab = resolvedTab,
                        settings = settings,
                        onSelectTab = viewModel::selectTab,
                        onOpenAnalytics = { safeNavigate(Routes.ANALYTICS) },
                        onOpenSettings = { safeNavigate(Routes.SETTINGS) },
                        onAddBook = { safeNavigate(Routes.ADD) },
                        onOpenBook = { bookId -> safeNavigate(Routes.detail(bookId)) },
                        onDeleteBook = viewModel::deleteBook,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    )
                }
            }

            composable(Routes.ADD) {
                AddEditBookScreen(
                    existingBook = null,
                    centeredTitle = settings.centerAppBarTitle,
                    onCancel = safePopBackStack,
                    onSaveBook = { book ->
                        viewModel.saveBook(book)
                        safePopBackStack()
                    },
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
            ) { entry ->
                val bookId = entry.arguments?.getString("bookId").orEmpty()
                val allBooks by viewModel.books.collectAsStateWithLifecycle()
                val book = remember(bookId, allBooks) {
                    allBooks.firstOrNull { it.id == bookId }
                }
                TitleDetailScreen(
                    book = book,
                    centeredTitle = settings.centerAppBarTitle,
                    onBack = safePopBackStack,
                    onEdit = { id -> safeNavigate(Routes.edit(id)) },
                    onDelete = { id ->
                        viewModel.deleteBook(id)
                        safePopBackStack()
                    },
                )
            }

            composable(
                route = Routes.EDIT,
                arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
            ) { entry ->
                val bookId = entry.arguments?.getString("bookId").orEmpty()
                val allBooks by viewModel.books.collectAsStateWithLifecycle()
                val book = remember(bookId, allBooks) {
                    allBooks.firstOrNull { it.id == bookId }
                }
                AddEditBookScreen(
                    existingBook = book,
                    centeredTitle = settings.centerAppBarTitle,
                    onCancel = safePopBackStack,
                    onSaveBook = { updated ->
                        viewModel.saveBook(updated)
                        safePopBackStack()
                    },
                )
            }

            composable(Routes.ANALYTICS) {
                val allBooks by viewModel.books.collectAsStateWithLifecycle()
                val analyticsMetrics by viewModel.analyticsMetrics.collectAsStateWithLifecycle()
                AnalyticsScreen(
                    books = allBooks,
                    metrics = analyticsMetrics,
                    settings = settings,
                    onBack = safePopBackStack,
                    onOpenBook = { bookId -> safeNavigate(Routes.detail(bookId)) },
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
