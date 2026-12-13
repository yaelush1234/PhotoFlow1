package com.photoflow.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.photoflow.app.feature.collage.CollageScreen
import com.photoflow.app.feature.create.CreateScreen
import com.photoflow.app.feature.missions.MissionsScreen
import com.photoflow.app.feature.discover.DiscoverScreen
import com.photoflow.app.feature.editor.EditorScreen
import com.photoflow.app.feature.editor.PhotoPickerScreen
import com.photoflow.app.feature.gallery.GalleryScreen
import com.photoflow.app.feature.placeholder.PlaceholderScreen
import com.photoflow.app.feature.settings.SettingsScreen
import com.photoflow.app.feature.timetravel.TimeTravelScreen
import com.photoflow.app.feature.vault.VaultScreen
import com.photoflow.app.feature.vault.VaultViewModel
import com.photoflow.app.ui.components.PastelBottomBar
import com.photoflow.app.ui.navigation.COLLAGE_ROUTE
import com.photoflow.app.ui.navigation.EDITOR_ROUTE
import com.photoflow.app.ui.navigation.MISSIONS_ROUTE
import com.photoflow.app.ui.navigation.MainTab
import com.photoflow.app.ui.navigation.PICKER_ROUTE
import com.photoflow.app.ui.navigation.SETTINGS_ROUTE
import com.photoflow.app.ui.navigation.TIMETRAVEL_ROUTE
import com.photoflow.app.ui.navigation.editorRoute

@Composable
fun PhotoFlowRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route

    val selected = when {
        route == null -> MainTab.Gallery
        MainTab.entries.any { it.route == route } -> MainTab.entries.first { it.route == route }
        route == PICKER_ROUTE || route == EDITOR_ROUTE || route == COLLAGE_ROUTE -> MainTab.Create
        route == TIMETRAVEL_ROUTE || route == MISSIONS_ROUTE -> MainTab.Discover
        else -> MainTab.Gallery
    }
    val hideBar = route == EDITOR_ROUTE

    // האלבום הפרטי ננעל מחדש ברגע שעוזבים את הלשונית שלו
    val vaultGate: VaultViewModel = hiltViewModel()
    LaunchedEffect(route) {
        if (route != null && route != MainTab.Vault.route) vaultGate.lockNow()
    }

    val cs = MaterialTheme.colorScheme
    val background = remember(cs.primaryContainer, cs.background, cs.secondary) {
        Brush.verticalGradient(
            listOf(cs.primaryContainer, cs.background, lerp(cs.background, cs.secondary, 0.22f))
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(background)) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!hideBar) {
                    PastelBottomBar(selected = selected, onSelect = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    })
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = MainTab.Gallery.route,
                modifier = Modifier.padding(padding),
                enterTransition = { fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.97f) },
                exitTransition = { fadeOut(tween(120)) },
                popEnterTransition = { fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.97f) },
                popExitTransition = { fadeOut(tween(120)) }
            ) {
                composable(MainTab.Gallery.route) {
                    GalleryScreen(
                        onOpenSettings = { navController.navigate(SETTINGS_ROUTE) },
                        onEditPhoto = { id -> navController.navigate(editorRoute(id)) }
                    )
                }
                composable(MainTab.Create.route) {
                    CreateScreen(
                        onOpenEditor = { navController.navigate(PICKER_ROUTE) },
                        onOpenCollage = { navController.navigate(COLLAGE_ROUTE) }
                    )
                }
                composable(MainTab.Discover.route) {
                    DiscoverScreen(
                        onOpenTimeTravel = { navController.navigate(TIMETRAVEL_ROUTE) },
                        onOpenMissions = { navController.navigate(MISSIONS_ROUTE) }
                    )
                }
                composable(MainTab.Boards.route) { PlaceholderScreen(MainTab.Boards) }
                composable(MainTab.Vault.route) { VaultScreen() }

                composable(MISSIONS_ROUTE) {
                    MissionsScreen(onBack = { navController.popBackStack() })
                }
                composable(COLLAGE_ROUTE) {
                    CollageScreen(onBack = { navController.popBackStack() })
                }
                composable(SETTINGS_ROUTE) {
                    SettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(TIMETRAVEL_ROUTE) {
                    TimeTravelScreen(onBack = { navController.popBackStack() })
                }
                composable(PICKER_ROUTE) {
                    PhotoPickerScreen(
                        onBack = { navController.popBackStack() },
                        onPick = { id -> navController.navigate(editorRoute(id)) }
                    )
                }
                composable(
                    route = EDITOR_ROUTE,
                    arguments = listOf(navArgument("photoId") { type = NavType.LongType })
                ) {
                    EditorScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
