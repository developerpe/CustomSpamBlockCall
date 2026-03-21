package com.example.customspamblockcall.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.customspamblockcall.data.preferences.SettingsDataStore
import com.example.customspamblockcall.ui.screens.blocklist.BlocklistScreen
import com.example.customspamblockcall.ui.screens.dashboard.DashboardScreen
import com.example.customspamblockcall.ui.screens.history.HistoryScreen
import com.example.customspamblockcall.ui.screens.monitor.MonitorScreen
import com.example.customspamblockcall.ui.screens.onboarding.OnboardingScreen
import com.example.customspamblockcall.ui.screens.privacy.PrivacyPolicyScreen
import com.example.customspamblockcall.ui.screens.settings.SettingsScreen
import com.example.customspamblockcall.ui.screens.stats.StatsScreen
import com.example.customspamblockcall.ui.theme.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : Screen("dashboard", "Inicio", Icons.Default.Home)
    data object Monitor : Screen("monitor", "Monitor", Icons.Default.MonitorHeart)
    data object Stats : Screen("stats", "Stats", Icons.Default.BarChart)
    data object History : Screen("history", "Historial", Icons.Default.History)
    data object Settings : Screen("settings", "Ajustes", Icons.Default.Settings)
}

private val screens = listOf(Screen.Dashboard, Screen.Monitor, Screen.Stats, Screen.History, Screen.Settings)

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val settings = remember { SettingsDataStore(context) }
    var showOnboarding by remember { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        showOnboarding = !settings.onboardingCompleted.first()
    }

    when (showOnboarding) {
        null -> { /* Loading */ }
        true -> {
            OnboardingScreen(
                onComplete = {
                    scope.launch {
                        settings.setOnboardingCompleted(true)
                        showOnboarding = false
                    }
                }
            )
        }
        false -> MainNavigation()
    }
}

@Composable
private fun MainNavigation() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route

    val showBottomBar = currentRoute != "privacy_policy" && currentRoute != "blocklist"

    Scaffold(
        containerColor = DarkBackground,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = DarkSurface,
                    contentColor = TextPrimary,
                    tonalElevation = 0.dp
                ) {
                    screens.forEach { screen ->
                        val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = screen.icon,
                                    contentDescription = screen.label
                                )
                            },
                            label = {
                                Text(
                                    text = screen.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            selected = selected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Primary,
                                selectedTextColor = Primary,
                                unselectedIconColor = TextDisabled,
                                unselectedTextColor = TextDisabled,
                                indicatorColor = Primary.copy(alpha = 0.12f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(onNavigateToBlocklist = { navController.navigate("blocklist") })
            }
            composable(Screen.Monitor.route) { MonitorScreen() }
            composable(Screen.Stats.route) { StatsScreen() }
            composable(Screen.History.route) { HistoryScreen() }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateToPrivacy = { navController.navigate("privacy_policy") }
                )
            }
            composable("blocklist") { BlocklistScreen() }
            composable("privacy_policy") {
                PrivacyPolicyScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
