package com.prioritycall.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.prioritycall.ui.history.HistoryScreen
import com.prioritycall.ui.home.HomeScreen
import com.prioritycall.ui.settings.SettingsScreen
import com.prioritycall.ui.trusted.TrustedScreen

private data class NavItem(
    val route:         String,
    val label:         String,
    val selectedIcon:  ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItem("home",     "Home",     Icons.Filled.Home,    Icons.Outlined.Home),
    NavItem("trusted",  "Trusted",  Icons.Filled.People,  Icons.Outlined.People),
    NavItem("history",  "Inbox",    Icons.Filled.History, Icons.Outlined.History),
    NavItem("settings", "Settings", Icons.Filled.Settings,Icons.Outlined.Settings),
)

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val navBackStack  by navController.currentBackStackEntryAsState()
    val currentDest   = navBackStack?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                NAV_ITEMS.forEach { item ->
                    val selected = currentDest?.hierarchy?.any { it.route == item.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick  = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState    = true
                            }
                        },
                        icon  = {
                            Icon(
                                if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController    = navController,
            startDestination = "home",
            modifier         = Modifier.padding(innerPadding)
        ) {
            composable("home")     { HomeScreen() }
            composable("trusted")  { TrustedScreen() }
            composable("history")  { HistoryScreen() }
            composable("settings") { SettingsScreen() }
        }
    }
}
