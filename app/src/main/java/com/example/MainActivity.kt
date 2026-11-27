package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
    val allBooks by viewModel.books.collectAsStateWithLifecycle()
    val booksByTab by viewModel.booksByTab.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val analyticsMetrics by viewModel.analyticsMetrics.collectAsStateWithLifecycle()

    ReadTrackerTheme(settings = settings) {
        val navController = rememberNavController()

        NavHost(
            navController = navController,
            startDestination = Routes.LIBRARY,
            enterTransition = {
                if (settings.smoothPhysics) {
                    slideInHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 560f,
                        ),
                        initialOffsetX = { (it * 0.12f).roundToInt() },
                    ) + fadeIn(animationSpec = tween(140))
                } else {
                    fadeIn(animationSpec = tween(90))
                }
            },
            exitTransition = {
                if (settings.smoothPhysics) {
                    slideOutHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 560f,
                        ),
                        targetOffsetX = { -(it * 0.05f).roundToInt() },
                    ) + fadeOut(animationSpec = tween(120))
                } else {
                    fadeOut(animationSpec = tween(70))
                }
            },
            popEnterTransition = {
                if (settings.smoothPhysics) {
                    slideInHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 560f,
                        ),
                        initialOffsetX = { -(it * 0.06f).roundToInt() },
                    ) + fadeIn(animationSpec = tween(140))
                } else {
                    fadeIn(animationSpec = tween(90))
                }
            },
            popExitTransition = {
                if (settings.smoothPhysics) {
                    slideOutHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 560f,
                        ),
                        targetOffsetX = { (it * 0.12f).roundToInt() },
                    ) + fadeOut(animationSpec = tween(120))
                } else {
                    fadeOut(animationSpec = tween(70))
                }
            },
        ) {
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    allBooks = allBooks,
                    booksByTab = booksByTab,
                    selectedTab = selectedTab,
                    settings = settings,
                    onSelectTab = viewModel::selectTab,
                    onOpenAnalytics = { navController.navigate(Routes.ANALYTICS) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onAddBook = { navController.navigate(Routes.ADD) },
                    onOpenBook = { bookId -> navController.navigate(Routes.detail(bookId)) },
                    onDeleteBook = viewModel::deleteBook,
                )
            }

            composable(Routes.ADD) {
                AddEditBookScreen(
                    existingBook = null,
                    centeredTitle = settings.centerAppBarTitle,
                    onCancel = { navController.popBackStack() },
                    onSaveBook = { book ->
                        viewModel.saveBook(book)
                        navController.popBackStack()
                    },
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
            ) { entry ->
                val bookId = entry.arguments?.getString("bookId").orEmpty()
                val cachedBook = remember(bookId, allBooks) {
                    allBooks.firstOrNull { it.id == bookId }
                }
                val book by viewModel.observeBook(bookId)
                    .collectAsStateWithLifecycle(initialValue = cachedBook)
                TitleDetailScreen(
                    book = book,
                    centeredTitle = settings.centerAppBarTitle,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(Routes.edit(id)) },
                    onDelete = { id ->
                        viewModel.deleteBook(id)
                        navController.popBackStack()
                    },
                )
            }

            composable(
                route = Routes.EDIT,
                arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
            ) { entry ->
                val bookId = entry.arguments?.getString("bookId").orEmpty()
                val cachedBook = remember(bookId, allBooks) {
                    allBooks.firstOrNull { it.id == bookId }
                }
                val book by viewModel.observeBook(bookId)
                    .collectAsStateWithLifecycle(initialValue = cachedBook)
                AddEditBookScreen(
                    existingBook = book,
                    centeredTitle = settings.centerAppBarTitle,
                    onCancel = { navController.popBackStack() },
                    onSaveBook = { updated ->
                        viewModel.saveBook(updated)
                        navController.popBackStack()
                    },
                )
            }

            composable(Routes.ANALYTICS) {
                AnalyticsScreen(
                    books = allBooks,
                    metrics = analyticsMetrics,
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onOpenBook = { bookId -> navController.navigate(Routes.detail(bookId)) },
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
