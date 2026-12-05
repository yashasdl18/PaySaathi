package com.paysaathi.app.ui.screens

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.paysaathi.app.data.local.PaySathiDatabase
import com.paysaathi.app.data.local.SettingsDataStore
import com.paysaathi.app.data.local.SettingsStorage
import com.paysaathi.app.data.notifications.SystemNotificationHelper
import com.paysaathi.app.data.repository.DemoSampleGenerationMode
import com.paysaathi.app.data.repository.NotificationRepository
import com.paysaathi.app.data.repository.RealPaymentRepository
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.data.upi.AndroidUpiIntentLauncher
import com.paysaathi.app.data.upi.InstalledUpiAppShortcut
import com.paysaathi.app.data.upi.UpiIntentLauncher
import com.paysaathi.app.domain.model.DashboardTransactionStats
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.ui.history.HistoryViewModel
import com.paysaathi.app.ui.history.RealAttemptDetailsScreen
import com.paysaathi.app.ui.history.TransactionDetailsScreen
import com.paysaathi.app.ui.insights.InsightsViewModel
import com.paysaathi.app.ui.notifications.NotificationsViewModel
import com.paysaathi.app.ui.payment.PayByUpiIdScreen
import com.paysaathi.app.ui.payment.PaymentConfirmationScreen
import com.paysaathi.app.ui.payment.PaymentProcessingScreen
import com.paysaathi.app.ui.payment.PaymentResultScreen
import com.paysaathi.app.ui.payment.PaymentViewModel
import com.paysaathi.app.ui.payment.RealPaymentGuidanceScreen
import com.paysaathi.app.ui.payment.RealPaymentStep
import com.paysaathi.app.ui.payment.RealPaymentViewModel
import com.paysaathi.app.ui.payment.RealUpiPreviewScreen
import com.paysaathi.app.ui.payment.RealUpiResultScreen
import com.paysaathi.app.ui.payment.ReceiveMoneyScreen
import com.paysaathi.app.ui.payment.UpiAppPickerDialog
import com.paysaathi.app.ui.scanner.QrScannerScreen
import com.paysaathi.app.ui.scanner.UpiPaymentPreviewScreen
import com.paysaathi.app.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch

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
private const val ROUTE_PAYMENT_CONFIRMATION = "payment_confirmation"
private const val ROUTE_PAYMENT_PROCESSING = "payment_processing"
private const val ROUTE_PAYMENT_RESULT = "payment_result"
private const val ROUTE_REAL_UPI_PREVIEW = "real_upi_preview"
private const val ROUTE_REAL_UPI_RESULT = "real_upi_result"
private const val ROUTE_PAY_BY_UPI_ID = "pay_by_upi_id"
private const val ROUTE_RECEIVE_MONEY = "receive_money"
private const val ROUTE_NOTIFICATIONS = "notifications_center"
private const val ROUTE_SETTINGS = "app_settings"
private const val ROUTE_ABOUT = "about_paysathi"
private const val ROUTE_INSIGHTS = "transaction_insights"
private const val ROUTE_TRANSACTION_DETAILS_PATTERN = "transaction_details/{transactionId}"
private const val ROUTE_REAL_ATTEMPT_DETAILS_PATTERN = "real_attempt_details/{attemptId}"
private const val ROUTE_REAL_VERIFICATION_GUIDANCE_PATTERN = "real_verification_guidance/{attemptId}"

private fun transactionDetailsRoute(transactionId: String): String =
    "transaction_details/$transactionId"

private fun realAttemptDetailsRoute(attemptId: String): String =
    "real_attempt_details/$attemptId"

private fun realVerificationGuidanceRoute(attemptId: String): String =
    "real_verification_guidance/$attemptId"

/**
 * Hosts the 4-tab Material 3 Bottom Navigation (Home, Security, History, Profile),
 * the real CameraX + ML Kit QR Scanner, the Simulated UPI Payment Flow,
 * persisted Room Transaction History + Details, Phase 8 In-App Notification Center,
 * App Settings (DataStore), About PaySathi, and Coming Soon placeholder screens.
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
    transactionRepository: TransactionRepository? = null,
    notificationRepository: NotificationRepository? = null,
    settingsStorage: SettingsStorage? = null,
    simulationDelayMillis: Long = TransactionRepository.DEFAULT_SIMULATION_DELAY_MS,
    realPaymentRepository: RealPaymentRepository? = null,
    upiIntentLauncher: UpiIntentLauncher? = null,
) {
    val appContext = LocalContext.current.applicationContext
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val resolvedTransactionRepository = remember(transactionRepository, appContext) {
        transactionRepository ?: TransactionRepository(
            transactionDao = PaySathiDatabase.getInstance(appContext).simulatedTransactionDao(),
        )
    }

    val resolvedRealPaymentRepository = remember(realPaymentRepository, appContext) {
        realPaymentRepository ?: RealPaymentRepository(
            realAttemptDao = PaySathiDatabase.getInstance(appContext).realPaymentAttemptDao(),
        )
    }

    val resolvedUpiIntentLauncher = remember(upiIntentLauncher, appContext) {
        upiIntentLauncher ?: AndroidUpiIntentLauncher(appContext)
    }

    val resolvedNotificationRepository = remember(notificationRepository, appContext) {
        notificationRepository ?: NotificationRepository(
            notificationDao = PaySathiDatabase.getInstance(appContext).notificationDao(),
        )
    }

    val resolvedSettingsStorage = remember(settingsStorage, appContext) {
        settingsStorage ?: SettingsDataStore(appContext)
    }

    val paymentViewModel: PaymentViewModel = if (transactionRepository == null) {
        viewModel(factory = PaymentViewModel.provideFactory(resolvedTransactionRepository))
    } else {
        remember(resolvedTransactionRepository, simulationDelayMillis) {
            PaymentViewModel(
                transactionRepository = resolvedTransactionRepository,
                simulationDelayMillis = simulationDelayMillis,
            )
        }
    }

    val realPaymentViewModel: RealPaymentViewModel = if (realPaymentRepository == null && upiIntentLauncher == null) {
        viewModel(
            factory = RealPaymentViewModel.provideFactory(
                realPaymentRepository = resolvedRealPaymentRepository,
                upiIntentLauncher = resolvedUpiIntentLauncher,
            )
        )
    } else {
        remember(resolvedRealPaymentRepository, resolvedUpiIntentLauncher) {
            RealPaymentViewModel(
                realPaymentRepository = resolvedRealPaymentRepository,
                upiIntentLauncher = resolvedUpiIntentLauncher,
            )
        }
    }

    val historyViewModel: HistoryViewModel = if (transactionRepository == null && realPaymentRepository == null) {
        viewModel(
            factory = HistoryViewModel.provideFactory(
                transactionRepository = resolvedTransactionRepository,
                realPaymentRepository = resolvedRealPaymentRepository,
            )
        )
    } else {
        remember(resolvedTransactionRepository, resolvedRealPaymentRepository) {
            HistoryViewModel(
                transactionRepository = resolvedTransactionRepository,
                realPaymentRepository = resolvedRealPaymentRepository,
            )
        }
    }

    val insightsViewModel: InsightsViewModel = if (transactionRepository == null) {
        viewModel(factory = InsightsViewModel.provideFactory(resolvedTransactionRepository))
    } else {
        remember(resolvedTransactionRepository) {
            InsightsViewModel(transactionRepository = resolvedTransactionRepository)
        }
    }

    val notificationsViewModel: NotificationsViewModel = if (notificationRepository == null) {
        viewModel(factory = NotificationsViewModel.provideFactory(resolvedNotificationRepository))
    } else {
        remember(resolvedNotificationRepository) {
            NotificationsViewModel(notificationRepository = resolvedNotificationRepository)
        }
    }

    val settingsViewModel: SettingsViewModel = if (settingsStorage == null) {
        viewModel(factory = SettingsViewModel.provideFactory(resolvedSettingsStorage))
    } else {
        remember(resolvedSettingsStorage) {
            SettingsViewModel(settingsStorage = resolvedSettingsStorage)
        }
    }

    val paymentUiState by paymentViewModel.uiState.collectAsStateWithLifecycle()
    val realPaymentUiState by realPaymentViewModel.uiState.collectAsStateWithLifecycle()
    val historyUiState by historyViewModel.uiState.collectAsStateWithLifecycle()
    val insightsUiState by insightsViewModel.uiState.collectAsStateWithLifecycle()
    val notificationsUiState by notificationsViewModel.uiState.collectAsStateWithLifecycle()
    val appSettings by settingsViewModel.settingsState.collectAsStateWithLifecycle()
    val dashboardStats by remember(resolvedTransactionRepository) {
        resolvedTransactionRepository.observeDashboardStats()
    }.collectAsStateWithLifecycle(initialValue = DashboardTransactionStats())

    var isDemoActionInProgress by remember { mutableStateOf(false) }
    var demoActionMessage by remember { mutableStateOf<String?>(null) }
    var historyInitialTab by remember { mutableStateOf(HistoryLedgerTab.DEMO_LEDGER) }
    var upiAppPickerOptions by remember { mutableStateOf<List<InstalledUpiAppShortcut>>(emptyList()) }
    var externalUpiOpenMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        realPaymentViewModel.recoverInterruptedAttemptsOnStartup()
    }

    val realUpiActivityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { activityResult ->
        realPaymentViewModel.onActivityResultReturned(
            resultCode = activityResult.resultCode,
            data = activityResult.data,
        )
    }

    val tabNavController = rememberNavController()
    val backStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route
    val isTopLevelTab = BottomTab.entries.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    } || currentDestination == null

    var scannerResetTrigger by remember { mutableIntStateOf(0) }
    var previousRoute by remember { mutableStateOf<String?>(null) }

    // Ensure returning from preview (including system Back) resets the scanner cleanly
    LaunchedEffect(currentRoute) {
        if (currentRoute == ROUTE_QR_SCANNER && previousRoute == ROUTE_UPI_PREVIEW) {
            scannerResetTrigger += 1
        }
        previousRoute = currentRoute
    }

    fun launchInstalledUpiHome(shortcut: InstalledUpiAppShortcut) {
        val homeIntent = realPaymentViewModel.buildOpenAppHomeIntent(shortcut.packageName)
        if (homeIntent == null) {
            externalUpiOpenMessage =
                "Unable to open ${shortcut.appLabel} directly. Please open it from your home screen or app drawer to check your history."
            return
        }
        try {
            appContext.startActivity(homeIntent)
            externalUpiOpenMessage = null
        } catch (_: Exception) {
            externalUpiOpenMessage =
                "Unable to open ${shortcut.appLabel} directly. Please open your UPI app manually from your device app drawer."
        }
    }

    fun openExternalUpiAppSafely() {
        val shortcuts = realPaymentViewModel.findInstalledUpiAppShortcuts()
        when {
            shortcuts.isEmpty() -> {
                externalUpiOpenMessage =
                    "Please open your UPI app from your device home screen or app drawer to check its transaction history."
            }
            shortcuts.size == 1 -> {
                launchInstalledUpiHome(shortcuts.first())
            }
            else -> {
                externalUpiOpenMessage = null
                upiAppPickerOptions = shortcuts
            }
        }
    }

    fun triggerHapticIfEnabled() {
        if (appSettings.hapticFeedbackEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun notifyPaymentCompleted(transaction: SimulatedTransaction) {
        triggerHapticIfEnabled()
        coroutineScope.launch {
            val saved = resolvedNotificationRepository.recordSimulatedPaymentNotification(
                transaction = transaction,
                enabled = appSettings.paymentNotificationsEnabled,
            )
            SystemNotificationHelper.showIfPermitted(
                context = appContext,
                notification = saved,
                systemNotificationsEnabled = appSettings.systemNotificationsEnabled,
            )
        }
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
        paymentViewModel.resetFlow()
        realPaymentViewModel.reset()
        scannerResetTrigger += 1
        tabNavController.navigate(ROUTE_QR_SCANNER) {
            launchSingleTop = true
        }
    }

    fun returnToQrScanner() {
        realPaymentViewModel.reset()
        scannerResetTrigger += 1
        tabNavController.popBackStack(ROUTE_QR_SCANNER, inclusive = false)
    }

    fun returnHomeAndClearPayment() {
        paymentViewModel.resetFlow()
        realPaymentViewModel.reset()
        tabNavController.popBackStack(BottomTab.HOME.route, inclusive = false)
    }

    fun openHistoryFromResult() {
        paymentViewModel.resetFlow()
        realPaymentViewModel.reset()
        historyInitialTab = HistoryLedgerTab.DEMO_LEDGER
        tabNavController.popBackStack(BottomTab.HOME.route, inclusive = false)
        navigateToTab(BottomTab.HISTORY)
    }

    fun openRealHistoryFromResult() {
        paymentViewModel.resetFlow()
        realPaymentViewModel.reset()
        historyInitialTab = HistoryLedgerTab.REAL_UPI_ATTEMPTS
        tabNavController.popBackStack(BottomTab.HOME.route, inclusive = false)
        navigateToTab(BottomTab.HISTORY)
    }

    fun makeAnotherPaymentFromResult() {
        paymentViewModel.resetFlow()
        realPaymentViewModel.reset()
        scannerResetTrigger += 1
        tabNavController.navigate(ROUTE_QR_SCANNER) {
            popUpTo(BottomTab.HOME.route) { inclusive = false }
            launchSingleTop = true
        }
    }

    fun openPlaceholderFeature(feature: PlaceholderFeature) {
        when (feature) {
            PlaceholderFeature.NOTIFICATIONS -> tabNavController.navigate(ROUTE_NOTIFICATIONS) {
                launchSingleTop = true
            }
            PlaceholderFeature.SETTINGS -> tabNavController.navigate(ROUTE_SETTINGS) {
                launchSingleTop = true
            }
            else -> tabNavController.navigate(feature.route) {
                launchSingleTop = true
            }
        }
    }

    fun runDemoAction(action: suspend () -> String) {
        if (isDemoActionInProgress) return
        isDemoActionInProgress = true
        coroutineScope.launch {
            try {
                demoActionMessage = action()
            } finally {
                isDemoActionInProgress = false
            }
        }
    }

    fun openInsights() {
        tabNavController.navigate(ROUTE_INSIGHTS) {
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
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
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
                    onNotificationsClick = {
                        tabNavController.navigate(ROUTE_NOTIFICATIONS) {
                            launchSingleTop = true
                        }
                    },
                    onViewSecurityCenter = { navigateToTab(BottomTab.SECURITY) },
                    onHistoryShortcutClick = { navigateToTab(BottomTab.HISTORY) },
                    onOpenQrScanner = ::openQrScanner,
                    onOpenPlaceholderFeature = ::openPlaceholderFeature,
                    dashboardStats = dashboardStats,
                    unreadNotificationCount = notificationsUiState.unreadCount,
                    onTransactionClick = { txnId ->
                        tabNavController.navigate(transactionDetailsRoute(txnId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenInsights = ::openInsights,
                    interruptedRealAttempts = realPaymentUiState.interruptedAttempts,
                    onOpenInterruptedAttempt = { attemptId ->
                        externalUpiOpenMessage = null
                        tabNavController.navigate(realVerificationGuidanceRoute(attemptId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenRealHistory = {
                        historyInitialTab = HistoryLedgerTab.REAL_UPI_ATTEMPTS
                        navigateToTab(BottomTab.HISTORY)
                    },
                    onOpenPayByUpiId = {
                        paymentViewModel.resetFlow()
                        realPaymentViewModel.reset()
                        tabNavController.navigate(ROUTE_PAY_BY_UPI_ID) {
                            launchSingleTop = true
                        }
                    },
                    onOpenReceiveMoney = {
                        tabNavController.navigate(ROUTE_RECEIVE_MONEY) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(BottomTab.SECURITY.route) {
                SecurityCenterScreen(
                    onOpenQrScanner = ::openQrScanner,
                    onOpenPlaceholderFeature = ::openPlaceholderFeature,
                )
            }
            composable(BottomTab.HISTORY.route) {
                HistoryScreen(
                    uiState = historyUiState,
                    onSearchQueryChange = historyViewModel::onSearchQueryChange,
                    onStatusFilterChange = historyViewModel::onStatusFilterChange,
                    onRiskFilterChange = historyViewModel::onRiskFilterChange,
                    onDateFilterChange = historyViewModel::onDateFilterChange,
                    onAmountFilterChange = historyViewModel::onAmountFilterChange,
                    onSortOrderChange = historyViewModel::onSortOrderChange,
                    onClearFilters = historyViewModel::clearFilters,
                    onRealStatusFilterChange = historyViewModel::onRealStatusFilterChange,
                    onRealSortOrderChange = historyViewModel::onRealSortOrderChange,
                    onClearRealFilters = historyViewModel::clearRealFilters,
                    onRefresh = historyViewModel::refresh,
                    onTransactionClick = { txnId ->
                        tabNavController.navigate(transactionDetailsRoute(txnId)) {
                            launchSingleTop = true
                        }
                    },
                    onRealAttemptClick = { attemptId ->
                        externalUpiOpenMessage = null
                        tabNavController.navigate(realAttemptDetailsRoute(attemptId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenInsights = ::openInsights,
                    initialLedgerTab = historyInitialTab,
                )
            }
            composable(BottomTab.PROFILE.route) {
                ProfileScreen(
                    user = user,
                    isSavingProfile = isSavingProfile,
                    profileStatusMessage = profileStatusMessage,
                    profileError = profileError,
                    onClearProfileMessages = onClearProfileMessages,
                    onOpenSettings = {
                        demoActionMessage = null
                        tabNavController.navigate(ROUTE_SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onEditProfile = onEditProfile,
                    onLogout = onLogout,
                    onOpenAbout = {
                        tabNavController.navigate(ROUTE_ABOUT) {
                            launchSingleTop = true
                        }
                    },
                    appSettings = appSettings,
                    onSavePersonalUpiDetails = settingsViewModel::savePersonalUpiDetails,
                    onClearPersonalUpiDetails = settingsViewModel::clearPersonalUpiDetails,
                    onOpenReceiveMoneyQr = {
                        tabNavController.navigate(ROUTE_RECEIVE_MONEY) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable(ROUTE_INSIGHTS) {
                InsightsScreen(
                    uiState = insightsUiState,
                    onSelectPeriod = insightsViewModel::selectPeriod,
                    onBack = { tabNavController.popBackStack() },
                )
            }

            composable(ROUTE_NOTIFICATIONS) {
                NotificationsScreen(
                    uiState = notificationsUiState,
                    onSelectFilter = notificationsViewModel::selectFilter,
                    onMarkAsRead = notificationsViewModel::markAsRead,
                    onMarkAllAsRead = notificationsViewModel::markAllAsRead,
                    onDeleteNotification = notificationsViewModel::deleteNotification,
                    onClearAll = notificationsViewModel::clearAll,
                    onOpenTransaction = { txnId ->
                        tabNavController.navigate(transactionDetailsRoute(txnId)) {
                            launchSingleTop = true
                        }
                    },
                    onBack = { tabNavController.popBackStack() },
                )
            }

            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    settings = appSettings,
                    onThemeModeChange = settingsViewModel::setThemeMode,
                    onTextScaleModeChange = settingsViewModel::setTextScaleMode,
                    onPaymentNotificationsChange = settingsViewModel::setPaymentNotificationsEnabled,
                    onHighRiskAlertsChange = settingsViewModel::setHighRiskAlertsEnabled,
                    onSystemNotificationsChange = settingsViewModel::setSystemNotificationsEnabled,
                    onSecurityPreCheckTipsChange = settingsViewModel::setShowSecurityPreCheckTips,
                    onHapticFeedbackChange = settingsViewModel::setHapticFeedbackEnabled,
                    onOpenAbout = {
                        tabNavController.navigate(ROUTE_ABOUT) {
                            launchSingleTop = true
                        }
                    },
                    onLogout = onLogout,
                    onBack = { tabNavController.popBackStack() },
                    isDemoActionInProgress = isDemoActionInProgress,
                    demoActionMessage = demoActionMessage,
                    demoTransactionCount = historyUiState.totalTransactionCount,
                    notificationCount = notificationsUiState.allNotifications.size,
                    realAttemptCount = historyUiState.allRealAttempts.size,
                    onClearDemoTransactions = {
                        runDemoAction {
                            val deleted = resolvedTransactionRepository.clearAllTransactions()
                            "Cleared $deleted simulated demo transaction(s). Your account and real UPI logs remain intact."
                        }
                    },
                    onClearNotifications = {
                        runDemoAction {
                            resolvedNotificationRepository.clearAll()
                            "Cleared in-app notification history."
                        }
                    },
                    onResetPreferences = {
                        runDemoAction {
                            resolvedSettingsStorage.resetToDefaults()
                            "Restored default appearance, text size, and alert preferences."
                        }
                    },
                    onResetAllDemoData = {
                        runDemoAction {
                            val deletedTxns = resolvedTransactionRepository.clearAllTransactions()
                            resolvedNotificationRepository.clearAll()
                            resolvedSettingsStorage.resetToDefaults()
                            "Reset complete ($deletedTxns demo transaction(s), notifications, and preferences cleared). Your registered account, login session, and real UPI logs remain intact."
                        }
                    },
                    onGenerateSampleTransactions = { mode ->
                        runDemoAction {
                            val created = resolvedTransactionRepository.generateSampleDemoTransactions(mode)
                            "Generated ${created.size} clearly-marked DEMO transaction(s) (${mode.label})."
                        }
                    },
                    onClearRealUpiLogs = {
                        runDemoAction {
                            val deleted = resolvedRealPaymentRepository.clearAllAttempts()
                            "Cleared $deleted real UPI initiation log(s) from this device."
                        }
                    },
                )
            }

            composable(ROUTE_ABOUT) {
                AboutPaySathiScreen(
                    onBack = { tabNavController.popBackStack() },
                )
            }

            composable(ROUTE_QR_SCANNER) {
                QrScannerScreen(
                    onValidUpiScanned = { details ->
                        triggerHapticIfEnabled()
                        paymentViewModel.startFromScannedQr(details)
                        val scannedSafety = paymentViewModel.uiState.value.draft?.safetyResult
                        if (scannedSafety != null && scannedSafety.riskLevel == QrRiskLevel.HIGH_RISK) {
                            coroutineScope.launch {
                                val saved = resolvedNotificationRepository.recordHighRiskQrNotification(
                                    details = details,
                                    safetyResult = scannedSafety,
                                    enabled = appSettings.highRiskAlertsEnabled,
                                )
                                SystemNotificationHelper.showIfPermitted(
                                    context = appContext,
                                    notification = saved,
                                    systemNotificationsEnabled = appSettings.systemNotificationsEnabled,
                                )
                            }
                        }
                        tabNavController.navigate(ROUTE_UPI_PREVIEW) {
                            launchSingleTop = true
                        }
                    },
                    onBack = { tabNavController.popBackStack() },
                    resetTrigger = scannerResetTrigger,
                )
            }

            composable(ROUTE_PAY_BY_UPI_ID) {
                PayByUpiIdScreen(
                    showSecurityPreCheckTips = appSettings.showSecurityPreCheckTips,
                    onHighRiskAttemptPrepared = { details, safetyResult ->
                        coroutineScope.launch {
                            val saved = resolvedNotificationRepository.recordHighRiskQrNotification(
                                details = details,
                                safetyResult = safetyResult,
                                enabled = appSettings.highRiskAlertsEnabled,
                            )
                            SystemNotificationHelper.showIfPermitted(
                                context = appContext,
                                notification = saved,
                                systemNotificationsEnabled = appSettings.systemNotificationsEnabled,
                            )
                        }
                    },
                    onProceedToRealPayment = { draft ->
                        if (realPaymentViewModel.startFromValidatedDraft(draft)) {
                            tabNavController.navigate(ROUTE_REAL_UPI_PREVIEW) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onBack = { tabNavController.popBackStack() },
                )
            }

            composable(ROUTE_RECEIVE_MONEY) {
                ReceiveMoneyScreen(
                    appSettings = appSettings,
                    userFullName = user.fullName,
                    onGoToProfileSetup = {
                        tabNavController.popBackStack(BottomTab.HOME.route, inclusive = false)
                        navigateToTab(BottomTab.PROFILE)
                    },
                    onReturnToDashboard = {
                        tabNavController.popBackStack(BottomTab.HOME.route, inclusive = false)
                    },
                    onBack = { tabNavController.popBackStack() },
                )
            }

            composable(ROUTE_UPI_PREVIEW) {
                BackHandler {
                    returnToQrScanner()
                }
                val draft = paymentUiState.draft
                if (draft == null) {
                    LaunchedEffect(Unit) {
                        returnToQrScanner()
                    }
                } else {
                    UpiPaymentPreviewScreen(
                        details = draft.qrDetails,
                        hasFixedQrAmount = draft.hasFixedQrAmount,
                        amountInput = draft.amountInput,
                        amountError = draft.amountError,
                        onAmountChange = paymentViewModel::onAmountInputChanged,
                        onReviewAndPay = {
                            if (paymentViewModel.proceedToConfirmation()) {
                                tabNavController.navigate(ROUTE_PAYMENT_CONFIRMATION) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onPayUsingUpiApp = {
                            val validatedDraft = paymentViewModel.validateDraftForRealUpi()
                            if (validatedDraft != null && realPaymentViewModel.startFromValidatedDraft(validatedDraft)) {
                                tabNavController.navigate(ROUTE_REAL_UPI_PREVIEW) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        draftError = draft.draftError,
                        safetyResult = draft.safetyResult,
                        highRiskAcknowledged = draft.highRiskAcknowledged,
                        acknowledgmentError = draft.acknowledgmentError,
                        onHighRiskAcknowledgedChange = paymentViewModel::setHighRiskAcknowledged,
                        showSecurityPreCheckTips = appSettings.showSecurityPreCheckTips,
                        onScanAgain = ::returnToQrScanner,
                        onBackToHome = ::returnHomeAndClearPayment,
                        onBack = ::returnToQrScanner,
                    )
                }
            }

            composable(ROUTE_REAL_UPI_PREVIEW) {
                BackHandler(enabled = !realPaymentUiState.isLaunching) {
                    realPaymentViewModel.reset()
                    tabNavController.popBackStack()
                }
                LaunchedEffect(realPaymentUiState.step) {
                    if (realPaymentUiState.step == RealPaymentStep.RESULT) {
                        tabNavController.navigate(ROUTE_REAL_UPI_RESULT) {
                            popUpTo(ROUTE_REAL_UPI_PREVIEW) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
                val request = realPaymentUiState.request
                if (request == null) {
                    LaunchedEffect(Unit) {
                        tabNavController.popBackStack()
                    }
                } else {
                    RealUpiPreviewScreen(
                        request = request,
                        safetyResult = realPaymentUiState.safetyResult,
                        compatibleAppCount = realPaymentUiState.compatibleAppCount,
                        isLaunching = realPaymentUiState.isLaunching,
                        hasLaunchedActiveRequest = realPaymentUiState.hasLaunchedActiveRequest,
                        launchError = realPaymentUiState.launchError,
                        onContinueToUpiApp = {
                            realPaymentViewModel.initiateRealPayment { chooserIntent ->
                                try {
                                    realUpiActivityLauncher.launch(chooserIntent)
                                } catch (_: ActivityNotFoundException) {
                                    realPaymentViewModel.onLaunchActivityException(
                                        "No compatible UPI payment app is available to open this request."
                                    )
                                } catch (_: SecurityException) {
                                    realPaymentViewModel.onLaunchActivityException(
                                        "Unable to open external UPI application due to system restrictions."
                                    )
                                } catch (_: Exception) {
                                    realPaymentViewModel.onLaunchActivityException(
                                        "Unable to hand off payment to an external UPI application."
                                    )
                                }
                            }
                        },
                        onCancel = {
                            realPaymentViewModel.reset()
                            tabNavController.popBackStack()
                        },
                    )
                }
            }

            composable(ROUTE_REAL_UPI_RESULT) {
                val attempt = realPaymentUiState.activeAttempt
                if (attempt == null) {
                    LaunchedEffect(Unit) {
                        returnHomeAndClearPayment()
                    }
                } else {
                    RealUpiResultScreen(
                        attempt = attempt,
                        outcome = realPaymentUiState.lastOutcome,
                        onGoToHome = ::returnHomeAndClearPayment,
                        onViewHistory = ::openRealHistoryFromResult,
                        onScanAnotherQr = ::makeAnotherPaymentFromResult,
                        onOpenVerificationGuide = {
                            externalUpiOpenMessage = null
                            tabNavController.navigate(realVerificationGuidanceRoute(attempt.id)) {
                                launchSingleTop = true
                            }
                        },
                        onOpenAttemptDetails = {
                            externalUpiOpenMessage = null
                            tabNavController.navigate(realAttemptDetailsRoute(attempt.id)) {
                                launchSingleTop = true
                            }
                        },
                        onOpenExternalUpiApp = ::openExternalUpiAppSafely,
                        externalAppStatusMessage = externalUpiOpenMessage,
                        onSaveUserObservation = { checkedUpi, checkedBank, userStatus ->
                            realPaymentViewModel.recordUserObservation(
                                attemptId = attempt.id,
                                checkedUpiApp = checkedUpi,
                                checkedBankStatement = checkedBank,
                                userReportedStatus = userStatus,
                            )
                        },
                    )
                }
            }

            composable(ROUTE_PAYMENT_CONFIRMATION) {
                BackHandler(enabled = !paymentUiState.isProcessing) {
                    paymentViewModel.cancelConfirmation()
                    tabNavController.popBackStack()
                }
                val draft = paymentUiState.draft
                if (draft == null) {
                    LaunchedEffect(Unit) {
                        tabNavController.popBackStack()
                    }
                } else {
                    PaymentConfirmationScreen(
                        draft = draft,
                        isProcessing = paymentUiState.isProcessing,
                        processingError = paymentUiState.processingError,
                        onSimulateFailureChanged = paymentViewModel::setSimulateFailure,
                        onConfirmPayment = {
                            paymentViewModel.confirmPayment(
                                onStartProcessing = {
                                    tabNavController.navigate(ROUTE_PAYMENT_PROCESSING) {
                                        launchSingleTop = true
                                    }
                                },
                                onCompleted = { txn ->
                                    notifyPaymentCompleted(txn)
                                    tabNavController.navigate(ROUTE_PAYMENT_RESULT) {
                                        popUpTo(ROUTE_PAYMENT_PROCESSING) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                            )
                        },
                        onCancel = {
                            paymentViewModel.cancelConfirmation()
                            tabNavController.popBackStack()
                        },
                    )
                }
            }

            composable(ROUTE_PAYMENT_PROCESSING) {
                val draft = paymentUiState.draft
                if (draft == null) {
                    LaunchedEffect(Unit) {
                        returnHomeAndClearPayment()
                    }
                } else {
                    val recipientLabel = draft.qrDetails.payeeName?.takeIf { it.isNotBlank() }
                        ?: draft.qrDetails.payeeUpiId
                    PaymentProcessingScreen(
                        recipientName = recipientLabel,
                        recipientUpiId = draft.qrDetails.payeeUpiId,
                        formattedAmount = draft.formattedAmountOrEmpty,
                    )
                }
            }

            composable(ROUTE_PAYMENT_RESULT) {
                val transaction = paymentUiState.lastResultTransaction
                if (transaction == null) {
                    LaunchedEffect(Unit) {
                        returnHomeAndClearPayment()
                    }
                } else {
                    PaymentResultScreen(
                        transaction = transaction,
                        onGoToHome = ::returnHomeAndClearPayment,
                        onViewHistory = ::openHistoryFromResult,
                        onMakeAnotherPayment = ::makeAnotherPaymentFromResult,
                        onRetry = {
                            paymentViewModel.retryAfterFailure(
                                onStartProcessing = {
                                    tabNavController.navigate(ROUTE_PAYMENT_PROCESSING) {
                                        popUpTo(ROUTE_PAYMENT_RESULT) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                onCompleted = { txn ->
                                    notifyPaymentCompleted(txn)
                                    tabNavController.navigate(ROUTE_PAYMENT_RESULT) {
                                        popUpTo(ROUTE_PAYMENT_PROCESSING) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                onRequireReverification = {
                                    tabNavController.popBackStack(ROUTE_UPI_PREVIEW, inclusive = false)
                                },
                            )
                        },
                    )
                }
            }

            composable(
                route = ROUTE_TRANSACTION_DETAILS_PATTERN,
                arguments = listOf(navArgument("transactionId") { type = NavType.StringType }),
            ) { entry ->
                val transactionId = entry.arguments?.getString("transactionId").orEmpty()
                val transaction by historyViewModel
                    .observeTransactionById(transactionId)
                    .collectAsStateWithLifecycle(initialValue = null)

                TransactionDetailsScreen(
                    transaction = transaction,
                    onBack = { tabNavController.popBackStack() },
                )
            }

            composable(
                route = ROUTE_REAL_ATTEMPT_DETAILS_PATTERN,
                arguments = listOf(navArgument("attemptId") { type = NavType.StringType }),
            ) { entry ->
                val attemptId = entry.arguments?.getString("attemptId").orEmpty()
                val attempt by historyViewModel
                    .observeRealAttemptById(attemptId)
                    .collectAsStateWithLifecycle(initialValue = null)

                RealAttemptDetailsScreen(
                    attempt = attempt,
                    onBack = { tabNavController.popBackStack() },
                    onOpenVerificationGuide = { id ->
                        externalUpiOpenMessage = null
                        tabNavController.navigate(realVerificationGuidanceRoute(id)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenExternalUpiApp = ::openExternalUpiAppSafely,
                    externalAppStatusMessage = externalUpiOpenMessage,
                    onSaveUserObservation = { id, checkedUpi, checkedBank, userStatus ->
                        historyViewModel.recordUserObservation(
                            attemptId = id,
                            checkedUpiApp = checkedUpi,
                            checkedBankStatement = checkedBank,
                            userReportedStatus = userStatus,
                        )
                    },
                )
            }

            composable(
                route = ROUTE_REAL_VERIFICATION_GUIDANCE_PATTERN,
                arguments = listOf(navArgument("attemptId") { type = NavType.StringType }),
            ) { entry ->
                val attemptId = entry.arguments?.getString("attemptId").orEmpty()
                val attempt by historyViewModel
                    .observeRealAttemptById(attemptId)
                    .collectAsStateWithLifecycle(initialValue = null)

                RealPaymentGuidanceScreen(
                    attempt = attempt,
                    onOpenExternalUpiApp = ::openExternalUpiAppSafely,
                    externalAppStatusMessage = externalUpiOpenMessage,
                    onSaveObservation = { checkedUpi, checkedBank, userStatus ->
                        if (attempt != null) {
                            historyViewModel.recordUserObservation(
                                attemptId = attempt!!.id,
                                checkedUpiApp = checkedUpi,
                                checkedBankStatement = checkedBank,
                                userReportedStatus = userStatus,
                            )
                        }
                    },
                    onViewAttemptDetails = { id ->
                        tabNavController.navigate(realAttemptDetailsRoute(id)) {
                            launchSingleTop = true
                        }
                    },
                    onBackToDashboard = ::returnHomeAndClearPayment,
                    onBack = { tabNavController.popBackStack() },
                )
            }

            PlaceholderFeature.entries
                .filter {
                    it != PlaceholderFeature.NOTIFICATIONS &&
                        it != PlaceholderFeature.SETTINGS
                }
                .forEach { feature ->
                    composable(feature.route) {
                        ReusablePlaceholderFeatureScreen(
                            feature = feature,
                            onBack = { tabNavController.popBackStack() },
                        )
                    }
                }
        }
    }

    if (upiAppPickerOptions.isNotEmpty()) {
        UpiAppPickerDialog(
            shortcuts = upiAppPickerOptions,
            onSelectApp = { shortcut ->
                upiAppPickerOptions = emptyList()
                launchInstalledUpiHome(shortcut)
            },
            onDismiss = { upiAppPickerOptions = emptyList() },
        )
    }
}
