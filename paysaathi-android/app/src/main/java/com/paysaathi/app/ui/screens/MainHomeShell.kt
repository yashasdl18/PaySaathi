package com.paysaathi.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.scanner.QrScannerScreen
import com.paysaathi.app.ui.scanner.UpiPaymentPreviewScreen
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.NavyPrimaryContainer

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

private const val ROUTE_QR_SCANNER = "scanner_qr"
private const val ROUTE_UPI_PREVIEW = "upi_payment_preview"

/**
 * Hosts the 4-tab Material 3 Bottom Navigation (Home, Security, History, Profile),
 * the real CameraX + ML Kit QR Scanner, the UPI Payment Preview screen,
 * and dedicated Coming Soon placeholder screens.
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
    val currentRoute = currentDestination?.route
    val isTopLevelTab = BottomTab.entries.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    } || currentDestination == null

    // Ephemeral in-memory scanned details (Phase 4 strictly does NOT store scanned UPI details in Room)
    var scannedPaymentDetails by remember { mutableStateOf<UpiPaymentDetails?>(null) }
    var scannerResetTrigger by remember { mutableIntStateOf(0) }
    var previousRoute by remember { mutableStateOf<String?>(null) }

    // Ensure returning from preview (including system Back) resets the scanner and clears stale details
    LaunchedEffect(currentRoute) {
        if (currentRoute == ROUTE_QR_SCANNER) {
            scannedPaymentDetails = null
            if (previousRoute == ROUTE_UPI_PREVIEW) {
                scannerResetTrigger += 1
            }
        } else if (currentRoute != ROUTE_UPI_PREVIEW) {
            scannedPaymentDetails = null
        }
        previousRoute = currentRoute
    }

    fun navigateToTab(tab: BottomTab) {
        tabNavController.navigate(tab.route) {
            popUpTo(tabNavController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openQrScanner() {
        scannedPaymentDetails = null
        scannerResetTrigger += 1
        tabNavController.navigate(ROUTE_QR_SCANNER) {
            launchSingleTop = true
        }
    }

    fun returnToQrScanner() {
        scannerResetTrigger += 1
        tabNavController.popBackStack(ROUTE_QR_SCANNER, inclusive = false)
    }

    fun openPlaceholderFeature(feature: PlaceholderFeature) {
        tabNavController.navigate(feature.route) {
            launchSingleTop = true
        }
    }

    Scaffold(
        bottomBar = {
            if (isTopLevelTab) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                ) {
                    BottomTab.entries.forEach { tab ->
                        val selected =
                            currentDestination?.hierarchy?.any { it.route == tab.route } == true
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
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = NavyPrimary,
                                selectedTextColor = NavyPrimary,
                                indicatorColor = NavyPrimaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        NavHost(
            navController = tabNavController,
            startDestination = BottomTab.HOME.route,
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(BottomTab.HOME.route) {
                HomeDashboardScreen(
                    userName = user.fullName,
                    onProfileClick = { navigateToTab(BottomTab.PROFILE) },
                    onNotificationsClick = { openPlaceholderFeature(PlaceholderFeature.NOTIFICATIONS) },
                    onViewSecurityCenter = { navigateToTab(BottomTab.SECURITY) },
                    onHistoryShortcutClick = { navigateToTab(BottomTab.HISTORY) },
                    onOpenQrScanner = ::openQrScanner,
                    onOpenPlaceholderFeature = ::openPlaceholderFeature,
                )
            }
            composable(BottomTab.SECURITY.route) {
                SecurityCenterScreen(
                    onOpenQrScanner = ::openQrScanner,
                    onOpenPlaceholderFeature = ::openPlaceholderFeature,
                )
            }
            composable(BottomTab.HISTORY.route) {
                HistoryScreen()
            }
            composable(BottomTab.PROFILE.route) {
                ProfileScreen(
                    user = user,
                    isSavingProfile = isSavingProfile,
                    profileStatusMessage = profileStatusMessage,
                    profileError = profileError,
                    onClearProfileMessages = onClearProfileMessages,
                    onOpenSettings = { openPlaceholderFeature(PlaceholderFeature.SETTINGS) },
                    onEditProfile = onEditProfile,
                    onLogout = onLogout,
                )
            }

            composable(ROUTE_QR_SCANNER) {
                QrScannerScreen(
                    onValidUpiScanned = { details ->
                        scannedPaymentDetails = details
                        tabNavController.navigate(ROUTE_UPI_PREVIEW) {
                            launchSingleTop = true
                        }
                    },
                    onBack = { tabNavController.popBackStack() },
                    resetTrigger = scannerResetTrigger,
                )
            }

            composable(ROUTE_UPI_PREVIEW) {
                BackHandler {
                    returnToQrScanner()
                }
                val details = scannedPaymentDetails
                if (details == null) {
                    LaunchedEffect(Unit) {
                        returnToQrScanner()
                    }
                } else {
                    UpiPaymentPreviewScreen(
                        details = details,
                        onScanAgain = ::returnToQrScanner,
                        onBackToHome = {
                            tabNavController.popBackStack(BottomTab.HOME.route, inclusive = false)
                        },
                        onBack = ::returnToQrScanner,
                    )
                }
            }

            PlaceholderFeature.entries.forEach { feature ->
                composable(feature.route) {
                    ReusablePlaceholderFeatureScreen(
                        feature = feature,
                        onBack = { tabNavController.popBackStack() },
                    )
                }
            }
        }
    }
}
