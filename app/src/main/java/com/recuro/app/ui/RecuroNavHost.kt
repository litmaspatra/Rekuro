package com.recuro.app.ui
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.recuro.app.RecuroApplication
import com.recuro.app.export.BackupManager
import com.recuro.app.ui.create.TrackerCreationScreen
import com.recuro.app.ui.create.TrackerCreationViewModel
import com.recuro.app.ui.home.HomeScreen
import com.recuro.app.ui.home.HomeViewModel
import com.recuro.app.ui.manage.ArchivedTrackersScreen
import com.recuro.app.ui.manage.ArchivedTrackersViewModel
import com.recuro.app.ui.manage.ManageTrackerScreen
import com.recuro.app.ui.manage.ManageTrackerViewModel
import com.recuro.app.ui.search.SearchScreen
import com.recuro.app.ui.search.SearchViewModel
import com.recuro.app.ui.settings.SettingsScreen
import com.recuro.app.ui.settings.SettingsViewModel
import com.recuro.app.ui.settings.AboutScreen
import com.recuro.app.ui.stats.StatisticsScreen
import com.recuro.app.ui.stats.StatisticsViewModel
import com.recuro.app.domain.YearMonth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import com.recuro.app.ui.theme.RecuroMotion
private object Routes {
    const val HOME = "home"
    const val CREATE_TRACKER = "create_tracker"
    const val STATS = "stats/{trackerId}?year={year}&month={month}"
    const val SEARCH = "search/{trackerId}"
    const val MANAGE = "manage/{trackerId}"
    const val ARCHIVED = "archived"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun stats(trackerId: Long, year: Int, month: Int) = "stats/$trackerId?year=$year&month=$month"
    fun search(trackerId: Long) = "search/$trackerId"
    fun manage(trackerId: Long) = "manage/$trackerId"
}

@Composable
fun RecuroNavHost(app: RecuroApplication) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = {
            slideInHorizontally(tween(RecuroMotion.DURATION_BASE)) { it / 5 } +
                    fadeIn(tween(RecuroMotion.DURATION_BASE))
        },
        exitTransition = {
            slideOutHorizontally(tween(RecuroMotion.DURATION_FAST)) { -it / 8 } +
                    fadeOut(tween(RecuroMotion.DURATION_FAST))
        },
        popEnterTransition = {
            slideInHorizontally(tween(RecuroMotion.DURATION_BASE, easing = RecuroMotion.SNAP)) { -it / 5 } +
                    fadeIn(tween(RecuroMotion.DURATION_BASE))
        },
        popExitTransition = {
            slideOutHorizontally(tween(RecuroMotion.DURATION_BASE, easing = RecuroMotion.SNAP)) { it / 5 } +
                    fadeOut(tween(RecuroMotion.DURATION_BASE))
        }
    ) {
        composable(Routes.HOME) {
            val vm: HomeViewModel = viewModel(
                factory = SimpleViewModelFactory {
                    HomeViewModel(
                        app.trackerRepository,
                        app.entryRepository,
                        app.paymentRepository,
                        app.applicationContext
                    )
                }
            )
            val context = androidx.compose.ui.platform.LocalContext.current
            val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) {
                    CoroutineScope(Dispatchers.IO).launch {
                        BackupManager.import(context, uri, app.trackerRepository, app.entryRepository)
                    }
                }
            }
            HomeScreen(
                viewModel = vm,
                onCreateTracker = { navController.navigate(Routes.CREATE_TRACKER) },
                onImport = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                onOpenStats = { trackerId, ym -> navController.navigate(Routes.stats(trackerId, ym.year, ym.month)) },
                onOpenSearch = { trackerId -> navController.navigate(Routes.search(trackerId)) },
                onOpenManage = { trackerId -> navController.navigate(Routes.manage(trackerId)) },
                onOpenArchived = { navController.navigate(Routes.ARCHIVED) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }
        composable(Routes.CREATE_TRACKER) {
            val vm: TrackerCreationViewModel = viewModel(
                factory = SimpleViewModelFactory { TrackerCreationViewModel(app.trackerRepository, app.applicationContext) }
            )
            TrackerCreationScreen(
                viewModel = vm,
                onDone = { navController.popBackStack() },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(
            Routes.STATS,
            arguments = listOf(
                navArgument("trackerId") { type = NavType.LongType },
                navArgument("year") { type = NavType.IntType; defaultValue = -1 },
                navArgument("month") { type = NavType.IntType; defaultValue = -1 }
            )
        ) { entry ->
            val trackerId = entry.arguments?.getLong("trackerId") ?: return@composable
            val year = entry.arguments?.getInt("year") ?: -1
            val month = entry.arguments?.getInt("month") ?: -1
            val initialYearMonth = if (year != -1 && month != -1) {
                YearMonth(year, month)
            } else {
                YearMonth.current()
            }
            val vm: StatisticsViewModel = viewModel(
                factory = SimpleViewModelFactory {
                    StatisticsViewModel(
                        app.trackerRepository,
                        app.entryRepository,
                        trackerId,
                        initialYearMonth
                    )
                }
            )
            StatisticsScreen(viewModel = vm, onBack = { navController.popBackStack() })
        }
        composable(
            Routes.SEARCH,
            arguments = listOf(navArgument("trackerId") { type = NavType.LongType })
        ) { entry ->
            val trackerId = entry.arguments?.getLong("trackerId") ?: return@composable
            val vm: SearchViewModel = viewModel(
                factory = SimpleViewModelFactory { SearchViewModel(app.trackerRepository, app.entryRepository, trackerId) }
            )
            SearchScreen(viewModel = vm, onBack = { navController.popBackStack() })
        }
        composable(
            Routes.MANAGE,
            arguments = listOf(navArgument("trackerId") { type = NavType.LongType })
        ) { entry ->
            val trackerId = entry.arguments?.getLong("trackerId") ?: return@composable
            val vm: ManageTrackerViewModel = viewModel(
                factory = SimpleViewModelFactory { ManageTrackerViewModel(app.trackerRepository, trackerId) }
            )
            ManageTrackerScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onDeleted = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.ARCHIVED) {
            val vm: ArchivedTrackersViewModel = viewModel(
                factory = SimpleViewModelFactory { ArchivedTrackersViewModel(app.trackerRepository) }
            )
            ArchivedTrackersScreen(viewModel = vm, onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            val vm: SettingsViewModel = viewModel(
                factory = SimpleViewModelFactory {
                    SettingsViewModel(app.settingsRepository, app.trackerRepository, app.entryRepository)
                }
            )
            SettingsScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onOpenAbout = { navController.navigate(Routes.ABOUT) }
            )
        }
        composable(Routes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}
