package com.boardradar.app.ui.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.boardradar.app.ui.BoardRadarViewModel
import com.boardradar.app.ui.components.ApplyConfirmationDialog
import com.boardradar.app.ui.components.LiquidGlassBackdrop
import com.boardradar.app.ui.components.LiquidGlassBottomBar
import com.boardradar.app.ui.components.TopTab
import com.boardradar.app.ui.components.WinnerCelebrationDialog
import com.boardradar.app.ui.screens.calendar.CalendarScreen
import com.boardradar.app.ui.screens.detail.OpportunityDetailScreen
import com.boardradar.app.ui.screens.discover.DiscoverScreen
import com.boardradar.app.ui.screens.hardware.FreeHardwareScreen
import com.boardradar.app.ui.screens.home.HomeScreen
import com.boardradar.app.ui.screens.settings.SettingsScreen
import com.boardradar.app.ui.screens.tracker.TrackerScreen

@Composable
fun BoardRadarNavRoot(viewModel: BoardRadarViewModel) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsState()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = TopTab.entries.any { it.route == currentRoute }
    val context = LocalContext.current

    fun navigateTop(tab: TopTab) {
        navController.navigate(tab.route) {
            popUpTo(TopTab.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LiquidGlassBackdrop(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = TopTab.HOME.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(TopTab.HOME.route) {
                HomeScreen(
                    state = state,
                    onOpenDetail = { id -> navController.navigate("detail/$id") },
                    onOpenDiscover = { preset ->
                        if (preset != null) viewModel.updateFilter(preset)
                        navigateTop(TopTab.DISCOVER)
                    },
                    onOpenFreeHardware = { navigateTop(TopTab.HARDWARE) },
                    onOpenTracker = { navigateTop(TopTab.TRACKER) },
                    onOpenCalendar = { navigateTop(TopTab.CALENDAR) },
                    onOpenSettings = { navController.navigate("settings") },
                    onToggleBookmark = viewModel::toggleBookmark,
                    onFeedback = { id, ev -> viewModel.giveFeedback(id, ev) },
                    onSync = viewModel::syncNow
                )
            }
            composable(TopTab.DISCOVER.route) {
                DiscoverScreen(
                    state = state,
                    onFilterChange = viewModel::updateFilter,
                    onQueryChange = viewModel::updateSearchQuery,
                    onOpenDetail = { id -> navController.navigate("detail/$id") },
                    onToggleBookmark = viewModel::toggleBookmark,
                    onFeedback = { id, ev -> viewModel.giveFeedback(id, ev) }
                )
            }
            composable(TopTab.HARDWARE.route) {
                FreeHardwareScreen(
                    state = state,
                    onOpenDetail = { id -> navController.navigate("detail/$id") }
                )
            }
            composable(TopTab.TRACKER.route) {
                TrackerScreen(
                    state = state,
                    onOpenDetail = { id -> navController.navigate("detail/$id") }
                )
            }
            composable(TopTab.CALENDAR.route) {
                CalendarScreen(
                    state = state,
                    onOpenDetail = { id -> navController.navigate("detail/$id") }
                )
            }
            composable(
                route = "detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                val id = entry.arguments?.getString("id") ?: return@composable
                OpportunityDetailScreen(
                    opportunityId = id,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("settings") {
                SettingsScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        if (showBottomBar) {
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                LiquidGlassBottomBar(
                    currentRoute = currentRoute,
                    onSelect = ::navigateTop
                )
            }
        }

        // Return-from-browser explicit apply confirmation dialog
        state.pendingApplyPrompt?.let { opp ->
            ApplyConfirmationDialog(
                competitionTitle = opp.title,
                onResponse = viewModel::resolveApplyPrompt,
                onDismiss = viewModel::dismissApplyPrompt
            )
        }

        // Celebratory winner dialog ONLY on verified official match
        state.pendingWinnerCelebration?.let { (opp, ann) ->
            WinnerCelebrationDialog(
                competitionTitle = opp.title,
                evidenceSummary = ann.matchReason ?: ann.summary,
                onOpenOfficialResults = {
                    viewModel.dismissWinnerCelebration()
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ann.sourceUrl))) }
                },
                onDismiss = viewModel::dismissWinnerCelebration
            )
        }
    }
}
