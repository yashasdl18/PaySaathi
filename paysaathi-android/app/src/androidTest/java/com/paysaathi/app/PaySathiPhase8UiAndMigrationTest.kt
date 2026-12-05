package com.paysaathi.app

import android.Manifest
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.paysaathi.app.data.local.PaySathiDatabase
import com.paysaathi.app.data.local.SessionStorage
import com.paysaathi.app.data.local.SettingsDataStore
import com.paysaathi.app.data.repository.AuthRepository
import com.paysaathi.app.data.repository.NotificationRepository
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.data.repository.UserRepository
import com.paysaathi.app.domain.model.NotificationCategory
import com.paysaathi.app.domain.model.SimulatedPaymentRequest
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.domain.model.ThemeMode
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.auth.AuthViewModel
import com.paysaathi.app.ui.navigation.PaySaathiNavHost
import com.paysaathi.app.ui.navigation.PaySaathiRoute
import com.paysaathi.app.ui.screens.MainHomeShell
import com.paysaathi.app.ui.screens.SecurityCenterScreen
import com.paysaathi.app.ui.settings.SettingsViewModel
import com.paysaathi.app.ui.theme.PaySaathiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase8UiAndMigrationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val cameraPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    private lateinit var context: Context
    private lateinit var memoryDb: PaySathiDatabase
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var notificationRepository: NotificationRepository
    private lateinit var settingsDataStore: SettingsDataStore

    private val testUser = UserAccount(
        id = 1L,
        fullName = "Kavita Joshi",
        mobileNumber = "9876543210",
        email = "kavita@example.com",
        isDemoAccount = false,
        createdAtMillis = 1_740_000_000_000L,
    )

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        memoryDb = Room.inMemoryDatabaseBuilder(context, PaySathiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        transactionRepository = TransactionRepository(
            transactionDao = memoryDb.simulatedTransactionDao(),
            ioDispatcher = Dispatchers.IO,
        )
        notificationRepository = NotificationRepository(
            notificationDao = memoryDb.notificationDao(),
            ioDispatcher = Dispatchers.IO,
        )
        settingsDataStore = SettingsDataStore(context)
        settingsDataStore.resetToDefaults()
    }

    @After
    fun tearDown() = runBlocking {
        memoryDb.close()
        settingsDataStore.resetToDefaults()
        context.deleteDatabase("phase8_migration_3_to_4_test.db")
    }

    @Test
    fun roomMigration3To4_preservesUsersAndTransactions_andPersistsNotifications() = runBlocking {
        val dbName = "phase8_migration_3_to_4_test.db"
        context.deleteDatabase(dbName)

        // Create version 3 database manually (users + simulated_transactions with Phase 6 columns)
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `users` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `fullName` TEXT NOT NULL,
                            `mobileNumber` TEXT NOT NULL,
                            `email` TEXT NOT NULL,
                            `passwordHash` TEXT NOT NULL,
                            `passwordSalt` TEXT NOT NULL,
                            `isDemoAccount` INTEGER NOT NULL,
                            `createdAtMillis` INTEGER NOT NULL,
                            `updatedAtMillis` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE UNIQUE INDEX IF NOT EXISTS `index_users_mobileNumber` ON `users` (`mobileNumber`)"
                    )
                    db.execSQL(
                        """
                        INSERT INTO `users` (`id`, `fullName`, `mobileNumber`, `email`, `passwordHash`, `passwordSalt`, `isDemoAccount`, `createdAtMillis`, `updatedAtMillis`)
                        VALUES (1, 'Kavita Joshi', '9876543210', 'kavita@example.com', 'hash', 'salt', 0, 1740000000000, 1740000000000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `simulated_transactions` (
                            `id` TEXT NOT NULL,
                            `recipientName` TEXT,
                            `recipientUpiId` TEXT NOT NULL,
                            `amountPaise` INTEGER NOT NULL,
                            `currency` TEXT NOT NULL,
                            `transactionNote` TEXT,
                            `merchantCode` TEXT,
                            `qrTransactionRef` TEXT,
                            `paySathiDemoRef` TEXT NOT NULL,
                            `timestampMillis` INTEGER NOT NULL,
                            `status` TEXT NOT NULL,
                            `transactionType` TEXT NOT NULL,
                            `paymentMethod` TEXT NOT NULL,
                            `isDemo` INTEGER NOT NULL,
                            `failureReason` TEXT,
                            `safetyRiskLevel` TEXT,
                            `safetyRiskScore` INTEGER,
                            `safetyWarningSummary` TEXT,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_simulated_transactions_status` ON `simulated_transactions` (`status`)"
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_simulated_transactions_timestampMillis` ON `simulated_transactions` (`timestampMillis`)"
                    )
                    db.execSQL(
                        """
                        INSERT INTO `simulated_transactions` (
                            `id`, `recipientName`, `recipientUpiId`, `amountPaise`, `currency`,
                            `transactionNote`, `merchantCode`, `qrTransactionRef`, `paySathiDemoRef`,
                            `timestampMillis`, `status`, `transactionType`, `paymentMethod`, `isDemo`,
                            `failureReason`, `safetyRiskLevel`, `safetyRiskScore`, `safetyWarningSummary`
                        ) VALUES (
                            'PS-DEMO-V3TXN', 'Seva Medical', 'seva@okaxis', 32000, 'INR',
                            'Medicines', '5912', 'REFV3', 'PSREF-V3',
                            1740000005000, 'SIMULATED_SUCCESS', 'SIMULATED_PAYMENT', 'DEMO', 1,
                            NULL, 'LOW_RISK_INDICATORS', 0, 'No suspicious indicators'
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        val v3Helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        v3Helper.writableDatabase.close()
        v3Helper.close()

        // Migrate non-destructively v3 -> v4
        val migratedDb = Room.databaseBuilder(context, PaySathiDatabase::class.java, dbName)
            .addMigrations(
                PaySathiDatabase.MIGRATION_1_2,
                PaySathiDatabase.MIGRATION_2_3,
                PaySathiDatabase.MIGRATION_3_4,
                PaySathiDatabase.MIGRATION_4_5,
                PaySathiDatabase.MIGRATION_5_6,
            )
            .allowMainThreadQueries()
            .build()

        val preservedUser = migratedDb.userDao().getUserByMobile("9876543210")
        assertNotNull(preservedUser)
        assertEquals("Kavita Joshi", preservedUser?.fullName)

        val preservedTxn = migratedDb.simulatedTransactionDao().getTransactionById("PS-DEMO-V3TXN")
        assertNotNull(preservedTxn)
        assertEquals("Seva Medical", preservedTxn?.recipientName)

        val migratedNotifRepo = NotificationRepository(migratedDb.notificationDao(), Dispatchers.IO)
        migratedNotifRepo.ensureDefaultEducationalNotifications()
        migratedDb.close()

        // Reopen DB simulating full restart
        val reopenedDb = Room.databaseBuilder(context, PaySathiDatabase::class.java, dbName)
            .addMigrations(
                PaySathiDatabase.MIGRATION_1_2,
                PaySathiDatabase.MIGRATION_2_3,
                PaySathiDatabase.MIGRATION_3_4,
                PaySathiDatabase.MIGRATION_4_5,
                PaySathiDatabase.MIGRATION_5_6,
            )
            .allowMainThreadQueries()
            .build()

        val reopenedRepo = NotificationRepository(reopenedDb.notificationDao(), Dispatchers.IO)
        val notifications = reopenedRepo.observeNotifications().first()
        assertEquals(2, notifications.size)
        assertEquals(2, reopenedRepo.observeUnreadCount().first())
        reopenedDb.close()
    }

    @Test
    fun notificationsScreen_displaysGeneratedAlerts_filtersMarksReadAndClears() = runBlocking {
        val txn = transactionRepository.simulateAndRecordPayment(
            request = SimulatedPaymentRequest(
                recipientName = "Asha Dairy",
                recipientUpiId = "asha@okaxis",
                amountPaise = 12500L,
                simulateFailure = false,
                safetyRiskLevel = QrRiskLevel.LOW_RISK_INDICATORS,
                safetyRiskScore = 0,
            ),
            processingDelayMillis = 0L,
        )
        notificationRepository.recordSimulatedPaymentNotification(txn, enabled = true)

        val riskyQr = UpiPaymentDetails(
            payeeUpiId = "refund.support@upi",
            payeeName = "Bank Customer Care",
            amount = "60000.00",
            currency = "INR",
            transactionNote = "Urgent OTP refund",
            merchantCode = null,
            transactionRef = null,
        )
        val highRisk = QrSafetyAnalyzer.analyze(riskyQr)
        notificationRepository.recordHighRiskQrNotification(riskyQr, highRisk, enabled = true)

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                MainHomeShell(
                    user = testUser,
                    onEditProfile = { _, _, onResult -> onResult(null) },
                    onLogout = {},
                    transactionRepository = transactionRepository,
                    notificationRepository = notificationRepository,
                    settingsStorage = settingsDataStore,
                    simulationDelayMillis = 0L,
                )
            }
        }

        // Wait for educational seed + 2 generated notifications (4 unread total -> badge visible on Dashboard)
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule.onAllNodesWithText("4").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("4").assertIsDisplayed()

        // Open Notifications Screen
        composeTestRule.onNodeWithContentDescription("Notifications").performClick()
        composeTestRule.onNodeWithText("Notifications").assertIsDisplayed()
        composeTestRule.onNodeWithText("4 unread").assertIsDisplayed()
        composeTestRule.onNodeWithText("Simulated Payment Successful (DEMO)").assertIsDisplayed()
        composeTestRule.onNodeWithText("High-Risk QR Indicators Detected").assertIsDisplayed()

        // Filter to High Risk QR (index 0 is the FilterChip at the top of the LazyColumn)
        composeTestRule.onAllNodesWithText(NotificationCategory.HIGH_RISK_QR.label)[0].performClick()
        composeTestRule.onNodeWithText("High-Risk QR Indicators Detected").assertIsDisplayed()
        composeTestRule.onNodeWithText("Simulated Payment Successful (DEMO)").assertDoesNotExist()

        // Back to All -> Mark all read -> All caught up
        composeTestRule.onNodeWithText("All").performClick()
        composeTestRule.onNodeWithText("Mark all read").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule.onAllNodesWithText("All caught up").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("All caught up").assertIsDisplayed()

        // Clear all -> confirm dialog -> Empty state
        composeTestRule.onNodeWithContentDescription("Clear all notifications").performClick()
        composeTestRule.onNodeWithText("Clear All Notifications?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear All").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule.onAllNodesWithText("No notifications yet").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("No notifications yet").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_persistsThemeAndToggles_andOpensAboutScreen() = runBlocking {
        composeTestRule.setContent {
            val currentSettings by settingsDataStore.settingsFlow
                .collectAsStateWithLifecycle(initialValue = com.paysaathi.app.domain.model.AppSettings())
            PaySaathiTheme(
                darkTheme = currentSettings.themeMode == ThemeMode.DARK,
                textScaleMode = currentSettings.textScaleMode,
            ) {
                MainHomeShell(
                    user = testUser,
                    onEditProfile = { _, _, onResult -> onResult(null) },
                    onLogout = {},
                    transactionRepository = transactionRepository,
                    notificationRepository = notificationRepository,
                    settingsStorage = settingsDataStore,
                    simulationDelayMillis = 0L,
                )
            }
        }

        // Profile -> Settings
        composeTestRule.onNodeWithText("Profile").performClick()
        composeTestRule.onNodeWithText("Settings").performClick()
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()

        // Change Theme Mode to Dark and Text Size to Large
        composeTestRule.onNodeWithText("Dark").performClick()
        composeTestRule.onNodeWithText("Large").performClick()

        // Toggle Pre-Payment Safety Reminders
        composeTestRule.onNodeWithText("Pre-Payment Safety Reminders").performScrollTo().performClick()

        // Verify DataStore actually persisted the new values
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            runBlocking {
                val saved = settingsDataStore.getSettings()
                saved.themeMode == ThemeMode.DARK &&
                    saved.textScaleMode == TextScaleMode.LARGE &&
                    !saved.showSecurityPreCheckTips
            }
        }
        assertEquals(ThemeMode.DARK, settingsDataStore.getSettings().themeMode)
        assertEquals(TextScaleMode.LARGE, settingsDataStore.getSettings().textScaleMode)
        assertFalse(settingsDataStore.getSettings().showSecurityPreCheckTips)

        // Open About PaySathi & Disclaimers
        composeTestRule.onNodeWithText("About PaySathi & Disclaimers").performScrollTo().performClick()
        composeTestRule.onNodeWithText("About PaySathi").assertIsDisplayed()
        composeTestRule.onNodeWithText("Version ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        composeTestRule.onNodeWithText("DEMO ONLY").assertIsDisplayed()
        composeTestRule.onNodeWithText("Demo-Mode & No Real Money Notice").assertIsDisplayed()
        composeTestRule.onNodeWithText("Privacy & Credential Policy").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Security Disclaimer").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun securityCenter_displaysUpiRulesNeverShareListAndCybercrime1930() {
        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                SecurityCenterScreen(
                    onOpenQrScanner = {},
                    onOpenPlaceholderFeature = {},
                )
            }
        }

        composeTestRule.onNodeWithText("PaySathi Safety Center").assertIsDisplayed()
        composeTestRule.onNodeWithText("Never Share With Anyone").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("• UPI PIN, ATM PIN, or Debit/Credit Card CVV")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("What To Do If A Request Feels Suspicious")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Cybercrime & Fraud Reporting (India)")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Call 1930").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("cybercrime.gov.in").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun profileAndLogout_showsCreatedDate_clearsSessionAndBlocksBackNavigation() = runBlocking {
        val fakeSession = object : SessionStorage {
            private val state = MutableStateFlow<Long?>(null)
            override val sessionUserIdFlow: Flow<Long?> = state.asStateFlow()
            override suspend fun getSessionUserId(): Long? = state.value
            override suspend fun saveSessionUserId(userId: Long) {
                state.value = userId
            }
            override suspend fun clearSession() {
                state.value = null
            }
        }

        val authRepo = AuthRepository(memoryDb.userDao(), fakeSession, Dispatchers.IO)
        val userRepo = UserRepository(memoryDb.userDao(), Dispatchers.IO)
        authRepo.ensureDemoAccountInitialized()
        authRepo.login("9876543210", "PaySathi1")
        assertNotNull(fakeSession.getSessionUserId())

        val authViewModel = AuthViewModel(authRepo, userRepo)
        lateinit var navController: NavHostController

        composeTestRule.setContent {
            val authState by authViewModel.uiState.collectAsStateWithLifecycle()
            navController = rememberNavController()
            PaySaathiTheme(darkTheme = false) {
                PaySaathiNavHost(
                    navController = navController,
                    authState = authState,
                    onLoginSubmit = authViewModel::login,
                    onRegisterSubmit = authViewModel::register,
                    onClearLoginError = authViewModel::clearLoginError,
                    onClearRegisterError = authViewModel::clearRegisterError,
                    onClearProfileMessages = authViewModel::clearProfileMessages,
                    onEditProfile = authViewModel::updateProfile,
                    onLogout = authViewModel::logout,
                    settingsStorage = settingsDataStore,
                    notificationRepository = notificationRepository,
                )
            }
        }

        // Wait for Splash -> MainHome auto-navigation
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Profile").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithText("Profile").performClick()
        composeTestRule.onNodeWithText("Account Created:", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Local Demo Account").assertIsDisplayed()

        // Trigger Logout -> Confirm
        composeTestRule.onNodeWithText("Logout").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Logout of PaySathi?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Confirm Logout").performClick()

        // Returns to Welcome with MainHome removed from back stack
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule.onAllNodesWithText("Create Account").fetchSemanticsNodes().isNotEmpty()
        }
        assertNull(fakeSession.getSessionUserId())
        composeTestRule.runOnUiThread {
            assertEquals(PaySaathiRoute.Welcome.route, navController.currentDestination?.route)
            assertNull(navController.previousBackStackEntry)
        }
    }
}
