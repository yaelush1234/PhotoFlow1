package com.photoflow.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.photoflow.app.feature.gallery.GalleryScreen
import com.photoflow.app.feature.placeholder.PlaceholderScreen
import com.photoflow.app.feature.settings.SettingsScreen
import com.photoflow.app.ui.components.PastelBottomBar
import com.photoflow.app.ui.navigation.MainTab
import com.photoflow.app.ui.navigation.SETTINGS_ROUTE

@Composable
fun PhotoFlowRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selected = MainTab.entries.firstOrNull { it.route == currentRoute } ?: MainTab.Gallery

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            PastelBottomBar(selected = selected, onSelect = { tab ->
                navController.navigate(tab.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            })
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = MainTab.Gallery.route,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(120)) },
            exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = { fadeIn(tween(120)) },
            popExitTransition = { fadeOut(tween(120)) }
        ) {
            composable(MainTab.Gallery.route) {
                GalleryScreen(onOpenSettings = { navController.navigate(SETTINGS_ROUTE) })
            }
            composable(SETTINGS_ROUTE) {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
            MainTab.entries.filter { it != MainTab.Gallery }.forEach { tab ->
                composable(tab.route) { PlaceholderScreen(tab) }
            }
        }
    }
}
