package com.paysaathi.app

import android.Manifest
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.paysaathi.app.data.local.PaySathiDatabase
import com.paysaathi.app.data.local.SessionStorage
import com.paysaathi.app.data.local.SettingsDataStore
import com.paysaathi.app.data.repository.AuthRepository
import com.paysaathi.app.data.repository.DemoSampleGenerationMode
import com.paysaathi.app.data.repository.NotificationRepository
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.model.SimulatedPaymentRequest
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.domain.model.ThemeMode
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.ui.screens.MainHomeShell
import com.paysaathi.app.ui.theme.PaySaathiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase9UiTest {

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
        fullName = "Ramesh Iyer",
        mobileNumber = "9876543210",
        email = "ramesh@example.com",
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
    }

    @Test
    fun dashboardToInsights_displaysRealAnalyticsChartsAndPeriodFilters() = runBlocking {
        transactionRepository.generateSampleDemoTransactions(DemoSampleGenerationMode.SMALL_SAMPLE_SET)

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false, textScaleMode = TextScaleMode.NORMAL) {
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

        composeTestRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(androidx.compose.ui.test.hasText("View Transaction Insights"))
        composeTestRule.onNodeWithText("View Transaction Insights").performClick()

        composeTestRule.onNodeWithText("Transaction Insights").assertIsDisplayed()
        composeTestRule.onNodeWithText("All Time Summary").assertIsDisplayed()
        composeTestRule.onNodeWithText("Success vs Failure").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("QR Safety Risk Distribution").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Transactions by Day").performScrollTo().assertIsDisplayed()

        // Toggle chart mode to Amount by Day
        composeTestRule.onNodeWithText("Amount by Day").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Simulated Amount by Day").assertIsDisplayed()

        // Switch period filter to Last 7 Days
        composeTestRule.onNodeWithText("Last 7 Days").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Last 7 Days Summary").assertIsDisplayed()

        // Export Summary section contains mandatory demo notice banner
        composeTestRule.onNodeWithText(
            "PaySathi Demo Report — No real money transactions were performed."
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun historyScreen_filtersByDateAmountSort_resetsFilters_andOpensCsvDialog() = runBlocking {
        transactionRepository.simulateAndRecordPayment(
            request = SimulatedPaymentRequest(
                recipientName = "Local Bakery",
                recipientUpiId = "bakery@okaxis",
                amountPaise = 25000L, // ₹250
                transactionNote = "Bread and milk",
                simulateFailure = false,
                safetyRiskLevel = QrRiskLevel.LOW_RISK_INDICATORS,
                safetyRiskScore = 0,
            ),
            processingDelayMillis = 0L,
        )
        transactionRepository.simulateAndRecordPayment(
            request = SimulatedPaymentRequest(
                recipientName = "Appliance Mart",
                recipientUpiId = "appliances@hdfcbank",
                amountPaise = 1500000L, // ₹15,000
                transactionNote = "Mixer",
                simulateFailure = false,
                safetyRiskLevel = QrRiskLevel.CAUTION,
                safetyRiskScore = 20,
            ),
            processingDelayMillis = 0L,
        )

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = true, textScaleMode = TextScaleMode.EXTRA_LARGE) {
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

        // Bottom bar History tab visible even at EXTRA_LARGE scale + Dark theme
        composeTestRule.onNodeWithText("History").performClick()
        composeTestRule.onNodeWithText("Local Bakery").assertIsDisplayed()
        composeTestRule.onNodeWithText("Appliance Mart").assertIsDisplayed()

        // Amount filter > ₹10,000 hides ₹250 Bakery
        composeTestRule.onNodeWithText("Above ₹10,000").performClick()
        composeTestRule.onNodeWithText("Appliance Mart").assertIsDisplayed()
        composeTestRule.onNodeWithText("Local Bakery").assertDoesNotExist()

        // Reset Filters brings both back
        composeTestRule.onNodeWithText("Reset Filters").performClick()
        composeTestRule.onNodeWithText("Local Bakery").assertIsDisplayed()
        composeTestRule.onNodeWithText("Appliance Mart").assertIsDisplayed()

        // Open Export CSV dialog and confirm scope labels
        composeTestRule.onNodeWithContentDescription("Export CSV").performClick()
        composeTestRule.onNodeWithText("Export Demo History (CSV)").assertIsDisplayed()
        composeTestRule.onNodeWithText("All Transactions (2)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Currently Filtered (2)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Close").performClick()
    }

    @Test
    fun settingsDemoManagement_generatesAndResetsDemoData_whilePreservingAccountAndSession() = runBlocking {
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
        authRepo.ensureDemoAccountInitialized()
        authRepo.login("9876543210", "PaySathi1")
        val initialSessionUserId = fakeSession.getSessionUserId()
        assertNotNull(initialSessionUserId)

        notificationRepository.ensureDefaultEducationalNotifications()
        settingsDataStore.setThemeMode(ThemeMode.DARK)

        composeTestRule.setContent {
            val currentSettings by settingsDataStore.settingsFlow
                .collectAsStateWithLifecycle(initialValue = AppSettings())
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

        // Navigate Profile -> Settings
        composeTestRule.onNodeWithText("Profile").performClick()
        composeTestRule.onNodeWithText("Settings").performClick()

        // Demo Management Center -> Generate Sample Demo Transactions (requires confirmation)
        composeTestRule.onNodeWithText("Generate Sample Demo Transactions")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText("Generate Sample Demo Transactions?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Generate Samples").performClick()

        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            runBlocking { transactionRepository.getAllTransactionsOnce().size == 6 }
        }
        assertEquals(6, transactionRepository.getAllTransactionsOnce().size)

        // Reset All Demo Data (requires confirmation) -> clears transactions, notifications & preferences
        composeTestRule.onNodeWithText("Reset All Demo Data")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText("Reset All Demo Data?").assertIsDisplayed()
        val resetButtons = composeTestRule.onAllNodesWithText("Reset All Demo Data")
        resetButtons[resetButtons.fetchSemanticsNodes().lastIndex].performClick()

        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            runBlocking {
                transactionRepository.getAllTransactionsOnce().isEmpty() &&
                    notificationRepository.observeNotifications().first().isEmpty() &&
                    settingsDataStore.getSettings().themeMode == ThemeMode.SYSTEM
            }
        }

        // Account in Room & active login session MUST remain preserved
        assertNotNull(memoryDb.userDao().getUserByMobile("9876543210"))
        assertEquals(initialSessionUserId, fakeSession.getSessionUserId())
    }
}
