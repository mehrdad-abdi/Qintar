package io.github.mehrdad_abdi.qintar.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import io.github.mehrdad_abdi.qintar.ui.designsystem.ScreenFrame
import io.github.mehrdad_abdi.qintar.feature.bookmarks.BookmarkEditorScreen
import io.github.mehrdad_abdi.qintar.feature.bookmarks.BookmarksScreen
import io.github.mehrdad_abdi.qintar.feature.bookmarks.GroupEditorScreen
import io.github.mehrdad_abdi.qintar.feature.insights.DayDetailScreen
import io.github.mehrdad_abdi.qintar.feature.insights.InsightsScreen
import io.github.mehrdad_abdi.qintar.feature.khatm.KhatmDetailScreen
import io.github.mehrdad_abdi.qintar.feature.khatm.KhatmListScreen
import io.github.mehrdad_abdi.qintar.feature.khatm.NewKhatmScreen
import io.github.mehrdad_abdi.qintar.feature.onboarding.OnboardingScreen
import io.github.mehrdad_abdi.qintar.feature.player.PlayerBarViewModel
import io.github.mehrdad_abdi.qintar.feature.read.ReadScreen
import io.github.mehrdad_abdi.qintar.feature.reader.ReaderScreen
import io.github.mehrdad_abdi.qintar.feature.settings.LicencesScreen
import io.github.mehrdad_abdi.qintar.feature.settings.SettingsScreen
import io.github.mehrdad_abdi.qintar.feature.today.TodayScreen

/**
 * The whole navigation graph of the app, in one place.
 *
 * **Where features plug in:** every destination below calls exactly one screen composable that
 * lives in its feature package (`feature/<name>/`). A feature replaces the body of that
 * composable and leaves this file alone. A new destination needs a route in `Routes.kt` and
 * one `composable<…>` line here.
 *
 * Screens navigate by passing a route object to `onNavigate` and leave with `onBack`.
 */
@Composable
fun QintarNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: Any = TodayRoute,
    player: (@Composable () -> PlayerBarViewModel)? = null,
) {
    val onBack: () -> Unit = { navController.popBackStack() }
    // A tab route switches tab (one copy of each tab); anything else is pushed.
    val onNavigate: (Any) -> Unit = { route ->
        if (TopLevelDestination.entries.any { it.route == route }) navController.navigateToTab(route) else navController.navigate(route)
    }

    NavHost(navController = navController, startDestination = startDestination, modifier = modifier) {
        // ---- Bottom navigation tabs -------------------------------------------------------
        // Today, Read, Insights and Settings lay themselves out in two panes on a wide window; every
        // other screen keeps one column (§5.12).
        composable<TodayRoute> { ScreenFrame(wide = true) { TodayScreen(onNavigate, migrationNotice = { hiltViewModel() }) } } // feature/today
        composable<ReadRoute> { ScreenFrame(wide = true) { ReadScreen(onNavigate) } }                 // feature/read
        composable<BookmarksRoute> { ScreenFrame(wide = false) { BookmarksScreen(onNavigate) } }      // feature/bookmarks
        composable<InsightsRoute> { ScreenFrame(wide = true) { InsightsScreen(onNavigate) } }         // feature/insights

        // ---- Full-screen destinations (no bottom bar) ---------------------------------------
        composable<ReaderRoute> { entry ->                               // feature/reader
            ScreenFrame(wide = false) { ReaderScreen(entry.toRoute<ReaderRoute>(), onBack, onNavigate, player = player) }
        }
        composable<KhatmDetailRoute> { entry ->                          // feature/khatm
            ScreenFrame(wide = false) { KhatmDetailScreen(entry.toRoute<KhatmDetailRoute>(), onBack, onNavigate) }
        }
        composable<KhatmListRoute> { ScreenFrame(wide = false) { KhatmListScreen(onBack, onNavigate) } }   // feature/khatm
        composable<NewKhatmRoute> { ScreenFrame(wide = false) { NewKhatmScreen(onBack, onNavigate) } }     // feature/khatm
        composable<BookmarkEditorRoute> { entry ->                       // feature/bookmarks
            ScreenFrame(wide = false) { BookmarkEditorScreen(entry.toRoute<BookmarkEditorRoute>(), onBack, onNavigate) }
        }
        composable<ArrangeRoute> { entry ->                              // feature/bookmarks
            ScreenFrame(wide = false) {
                io.github.mehrdad_abdi.qintar.feature.bookmarks.ArrangeScreen(entry.toRoute<ArrangeRoute>(), onBack, onNavigate)
            }
        }
        composable<GroupEditorRoute> { entry ->                          // feature/bookmarks
            ScreenFrame(wide = false) { GroupEditorScreen(entry.toRoute<GroupEditorRoute>(), onBack, onNavigate) }
        }
        composable<DayDetailRoute> { entry ->                            // feature/insights
            ScreenFrame(wide = false) { DayDetailScreen(entry.toRoute<DayDetailRoute>(), onBack, onNavigate) }
        }
        composable<SettingsRoute> { ScreenFrame(wide = true) { SettingsScreen(onBack, onNavigate) } } // feature/settings
        composable<LicencesRoute> { ScreenFrame(wide = false) { LicencesScreen(onBack) } }             // feature/settings
        composable<DiagnosticsRoute> {                                   // feature/settings
            ScreenFrame(wide = false) { io.github.mehrdad_abdi.qintar.feature.settings.DiagnosticsScreen(onBack) }
        }
        composable<OnboardingRoute> {                                    // feature/onboarding
            ScreenFrame(wide = false) {
                OnboardingScreen(
                    onFinished = {
                        navController.navigate(TodayRoute) { popUpTo<OnboardingRoute> { inclusive = true } }
                    },
                )
            }
        }
    }
}

/** Switches to a bottom-navigation tab, keeping one copy of each tab and restoring its state. */
fun NavHostController.navigateToTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
