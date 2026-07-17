package com.livecatcher.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.livecatcher.app.ui.screens.CreatorsScreen
import com.livecatcher.app.ui.screens.LibraryScreen
import com.livecatcher.app.ui.screens.PlayerScreen
import com.livecatcher.app.ui.screens.SettingsScreen
import com.livecatcher.app.ui.theme.LiveCatcherTheme

sealed class Destination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    data object Creators : Destination("creators", "Creator", Icons.Filled.People)
    data object Library : Destination("library", "Libreria", Icons.Filled.PlayCircle)
    data object Settings : Destination("settings", "Impostazioni", Icons.Filled.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LiveCatcherTheme {
                LiveCatcherRoot()
            }
        }
    }
}

@Composable
fun LiveCatcherRoot() {
    val navController = rememberNavController()
    val items = listOf(Destination.Creators, Destination.Library, Destination.Settings)

    Scaffold(
        bottomBar = {
            NavigationBar {
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = backStackEntry?.destination

                items.forEach { destination ->
                    NavigationBarItem(
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                        selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destination.Creators.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Destination.Creators.route) { CreatorsScreen() }
            composable(Destination.Library.route) {
                LibraryScreen(onPlay = { path ->
                    navController.navigate("player/${android.net.Uri.encode(path)}")
                })
            }
            composable(Destination.Settings.route) { SettingsScreen() }
            composable("player/{path}") { backStackEntry ->
                val encodedPath = backStackEntry.arguments?.getString("path").orEmpty()
                PlayerScreen(
                    filePath = android.net.Uri.decode(encodedPath),
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
