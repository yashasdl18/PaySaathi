package com.paysaathi.app.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.paysaathi.app.domain.model.UserAccount

private enum class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME("tab_home", "Home", Icons.Rounded.Home),
    SECURITY("tab_security", "Security", Icons.Rounded.Security),
    HISTORY("tab_history", "History", Icons.Rounded.History),
    PROFILE("tab_profile", "Profile", Icons.Rounded.Person),
}

/**
 * Hosts the 4-tab Bottom Navigation (Home, Security, History, Profile) with preserved tab state
 * and loop-free Back behavior.
 */
@Composable
fun MainHomeShell(
    user: UserAccount,
    isSavingProfile: Boolean = false,
    profileStatusMessage: String? = null,
    profileError: String? = null,
    onClearProfileMessages: () -> Unit = {},
    onEditProfile: (fullName: String, email: String, onResult: (String?) -> Unit) -> Unit,
    onLogout: () -> Unit,
) {
    val tabNavController = rememberNavController()
    val backStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    fun navigateToTab(tab: BottomTab) {
        tabNavController.navigate(tab.route) {
            popUpTo(tabNavController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                BottomTab.entries.forEach { tab ->
                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateToTab(tab) },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = tabNavController,
            startDestination = BottomTab.HOME.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(BottomTab.HOME.route) {
                HomeDashboardScreen(
                    userName = user.fullName,
                    onProfileClick = { navigateToTab(BottomTab.PROFILE) },
                    onHistoryShortcutClick = { navigateToTab(BottomTab.HISTORY) },
                )
            }
            composable(BottomTab.SECURITY.route) {
                SecurityPlaceholderScreen()
            }
            composable(BottomTab.HISTORY.route) {
                HistoryPlaceholderScreen()
            }
            composable(BottomTab.PROFILE.route) {
                ProfileScreen(
                    user = user,
                    isSavingProfile = isSavingProfile,
                    profileStatusMessage = profileStatusMessage,
                    profileError = profileError,
                    onClearProfileMessages = onClearProfileMessages,
                    onEditProfile = onEditProfile,
                    onLogout = onLogout,
                )
            }
        }
    }
}
