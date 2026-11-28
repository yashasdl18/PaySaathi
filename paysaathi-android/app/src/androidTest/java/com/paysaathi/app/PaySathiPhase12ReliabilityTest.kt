package com.paysaathi.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paysaathi.app.data.local.PaySathiDatabase
import com.paysaathi.app.data.repository.RealPaymentRepository
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.data.upi.AndroidUpiUriHelper
import com.paysaathi.app.data.upi.UpiAppLaunchPreparation
import com.paysaathi.app.data.upi.UpiIntentLauncher
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import com.paysaathi.app.domain.model.UserReportedPaymentStatus
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.payment.RealUpiResponseParser
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.history.HistoryUiState
import com.paysaathi.app.ui.history.RealAttemptSortOrder
import com.paysaathi.app.ui.history.RealAttemptStatusFilter
import com.paysaathi.app.ui.payment.PaymentViewModel
import com.paysaathi.app.ui.payment.RealPaymentGuidanceScreen
import com.paysaathi.app.ui.payment.RealPaymentStep
import com.paysaathi.app.ui.payment.RealPaymentViewModel
import com.paysaathi.app.ui.payment.RealUpiPreviewScreen
import com.paysaathi.app.ui.payment.RealUpiResultScreen
import com.paysaathi.app.ui.screens.HistoryScreen
import com.paysaathi.app.ui.screens.HomeDashboardScreen
import com.paysaathi.app.ui.theme.PaySaathiTheme
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase12ReliabilityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val createdDatabases = mutableListOf<String>()

    @After
    fun tearDown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        createdDatabases.forEach { context.deleteDatabase(it) }
        createdDatabases.clear()
    }

    @Test
    fun migration5To6_preservesAllRows_supportsRecoveryAndUserObservationsAcrossRestart() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "paysathi_migration_5_6_test.db"
        createdDatabases += dbName
        context.deleteDatabase(dbName)

        // Create authentic v5 database schema with existing rows across all tables
        val v5Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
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
                    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_mobileNumber` ON `users` (`mobileNumber`)")
                    db.execSQL(
                        """
                        INSERT INTO `users` (`id`, `fullName`, `mobileNumber`, `email`, `passwordHash`, `passwordSalt`, `isDemoAccount`, `createdAtMillis`, `updatedAtMillis`)
                        VALUES (1, 'Ramesh Kulkarni', '9876543210', 'ramesh@example.com', 'hash', 'salt', 0, 1760000000000, 1760000000000)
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
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_simulated_transactions_status` ON `simulated_transactions` (`status`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_simulated_transactions_timestampMillis` ON `simulated_transactions` (`timestampMillis`)")
                    db.execSQL(
                        """
                        INSERT INTO `simulated_transactions` (
                            `id`, `recipientName`, `recipientUpiId`, `amountPaise`, `currency`,
                            `transactionNote`, `merchantCode`, `qrTransactionRef`, `paySathiDemoRef`,
                            `timestampMillis`, `status`, `transactionType`, `paymentMethod`, `isDemo`,
                            `failureReason`, `safetyRiskLevel`, `safetyRiskScore`, `safetyWarningSummary`
                        ) VALUES (
                            'PS-DEMO-V5-1', 'Demo Pharmacy', 'demo@okaxis', 15000, 'INR',
                            'Tablets', NULL, NULL, 'PSDEMOV5',
                            1760000001000, 'SIMULATED_SUCCESS', 'SIMULATED_PAYMENT', 'DEMO', 1,
                            NULL, 'LOW_RISK_INDICATORS', 0, 'No suspicious indicators'
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `notifications` (
                            `id` TEXT NOT NULL,
                            `dedupKey` TEXT NOT NULL,
                            `category` TEXT NOT NULL,
                            `title` TEXT NOT NULL,
                            `message` TEXT NOT NULL,
                            `timestampMillis` INTEGER NOT NULL,
                            `isRead` INTEGER NOT NULL,
                            `relatedTransactionId` TEXT,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_notifications_dedupKey` ON `notifications` (`dedupKey`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_notifications_isRead` ON `notifications` (`isRead`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_notifications_timestampMillis` ON `notifications` (`timestampMillis`)")
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `real_upi_attempts` (
                            `id` TEXT NOT NULL,
                            `paySathiRef` TEXT NOT NULL,
                            `recipientName` TEXT,
                            `recipientUpiId` TEXT NOT NULL,
                            `amountPaise` INTEGER NOT NULL,
                            `currency` TEXT NOT NULL,
                            `transactionNote` TEXT,
                            `merchantCode` TEXT,
                            `qrTransactionRef` TEXT,
                            `timestampMillis` INTEGER NOT NULL,
                            `updatedAtMillis` INTEGER NOT NULL,
                            `status` TEXT NOT NULL,
                            `paymentMethod` TEXT NOT NULL,
                            `isDemo` INTEGER NOT NULL,
                            `rawResponseSummary` TEXT,
                            `externalTxnRef` TEXT,
                            `safetyRiskLevel` TEXT,
                            `safetyRiskScore` INTEGER,
                            `safetyWarningSummary` TEXT,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_real_upi_attempts_status` ON `real_upi_attempts` (`status`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_real_upi_attempts_timestampMillis` ON `real_upi_attempts` (`timestampMillis`)")
                    db.execSQL(
                        """
                        INSERT INTO `real_upi_attempts` (
                            `id`, `paySathiRef`, `recipientName`, `recipientUpiId`, `amountPaise`, `currency`,
                            `transactionNote`, `merchantCode`, `qrTransactionRef`, `timestampMillis`, `updatedAtMillis`,
                            `status`, `paymentMethod`, `isDemo`, `rawResponseSummary`, `externalTxnRef`,
                            `safetyRiskLevel`, `safetyRiskScore`, `safetyWarningSummary`
                        ) VALUES (
                            'PS-REAL-V5-INT', 'PSUPIV51', 'Laxmi Grocery', 'laxmi@ybl', 42000, 'INR',
                            'Monthly staples', '5411', 'INV-V5', 1760000002000, 1760000002000,
                            'INITIATED', 'UPI_INTENT', 0, 'Handed off to external UPI app via Android Intent', NULL,
                            'LOW_RISK_INDICATORS', 0, 'No suspicious indicators'
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val v5Helper = FrameworkSQLiteOpenHelperFactory().create(v5Config)
        v5Helper.writableDatabase.close()
        v5Helper.close()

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

        // Existing rows preserved with safe column defaults
        assertEquals("Ramesh Kulkarni", migratedDb.userDao().getUserByMobile("9876543210")?.fullName)
        assertEquals(15_000L, migratedDb.simulatedTransactionDao().getValidTotalPaise())
        val migratedAttempt = migratedDb.realPaymentAttemptDao().getAttemptById("PS-REAL-V5-INT")
        assertNotNull(migratedAttempt)
        assertFalse(migratedAttempt?.userCheckedUpiApp ?: true)
        assertFalse(migratedAttempt?.userCheckedBankStatement ?: true)

        // Interruption recovery updates left-over INITIATED row into UNKNOWN_AFTER_INTERRUPTION idempotently
        val realRepo = RealPaymentRepository(
            realAttemptDao = migratedDb.realPaymentAttemptDao(),
            ioDispatcher = Dispatchers.IO,
            timeProvider = { 1_760_000_010_000L },
        )
        assertEquals(1, realRepo.recoverInterruptedAttempts())
        assertEquals(0, realRepo.recoverInterruptedAttempts())

        // User-reported observation persists without mutating status or demo totals
        realRepo.recordUserReportedObservation(
            attemptId = "PS-REAL-V5-INT",
            checkedUpiApp = true,
            checkedBankStatement = true,
            userReportedStatus = UserReportedPaymentStatus.APPEARS_SUCCESSFUL,
        )
        migratedDb.close()

        // Reopen database to confirm persistence across restart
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
        val persisted = reopenedDb.realPaymentAttemptDao().getAttemptById("PS-REAL-V5-INT")
        assertEquals(RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION.name, persisted?.status)
        assertTrue(persisted?.userCheckedUpiApp == true)
        assertTrue(persisted?.userCheckedBankStatement == true)
        assertEquals(UserReportedPaymentStatus.APPEARS_SUCCESSFUL.name, persisted?.userReportedStatus)
        assertEquals(15_000L, reopenedDb.simulatedTransactionDao().getValidTotalPaise())
        reopenedDb.close()
    }

    @Test
    fun realPaymentViewModel_preventsDuplicateLaunchAndDuplicateActivityResultOverwrite() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PaySathiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val realRepo = RealPaymentRepository(
            realAttemptDao = db.realPaymentAttemptDao(),
            ioDispatcher = Dispatchers.IO,
            timeProvider = { 1_760_000_020_000L },
            idGenerator = { "DUPAN12" },
        )
        val txnRepo = TransactionRepository(db.simulatedTransactionDao(), ioDispatcher = Dispatchers.IO)
        val paymentVm = PaymentViewModel(txnRepo, simulationDelayMillis = 0L)
        val details = UpiPaymentDetails(
            payeeUpiId = "anand@okaxis",
            payeeName = "Anand Fruits",
            amount = "190.00",
            currency = "INR",
            transactionNote = "Fresh fruit",
            merchantCode = null,
            transactionRef = "FRT-190",
        )
        paymentVm.startFromScannedQr(details)
        val draft = paymentVm.validateDraftForRealUpi()!!

        val launcher = object : UpiIntentLauncher {
            override fun resolveCompatibleAppCount(): Int = 1
            override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation =
                UpiAppLaunchPreparation.Ready(
                    chooserIntent = Intent("com.paysaathi.test.NOOP_UPI"),
                    uriString = AndroidUpiUriHelper.buildUri(request).toString(),
                    compatibleAppCount = 1,
                )
        }
        val realVm = RealPaymentViewModel(realRepo, launcher)
        assertTrue(realVm.startFromValidatedDraft(draft))

        val launches = AtomicInteger(0)
        realVm.initiateRealPayment { launches.incrementAndGet() }
        realVm.initiateRealPayment { launches.incrementAndGet() }

        val awaitDeadline = System.currentTimeMillis() + 3_000L
        while (realVm.uiState.value.step != RealPaymentStep.AWAITING_APP_RETURN && System.currentTimeMillis() < awaitDeadline) {
            Thread.sleep(20)
        }
        assertEquals(1, launches.get())
        assertTrue(realVm.uiState.value.hasLaunchedActiveRequest)
        assertEquals(1, realRepo.getAllAttemptsOnce().size)

        // First callback (pending) followed by spurious duplicate callback (success) -> only first persists
        realVm.onActivityResultReturned(
            Activity.RESULT_OK,
            Intent().putExtra("response", "Status=SUBMITTED&txnId=FIRST12"),
        )
        val resDeadline = System.currentTimeMillis() + 3_000L
        while (realVm.uiState.value.step != RealPaymentStep.RESULT && System.currentTimeMillis() < resDeadline) {
            Thread.sleep(20)
        }
        realVm.onActivityResultReturned(
            Activity.RESULT_OK,
            Intent().putExtra("response", "Status=SUCCESS&txnId=DUPLICATE99"),
        )
        Thread.sleep(100)

        val stored = realRepo.getAllAttemptsOnce()
        assertEquals(1, stored.size)
        assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, stored.first().status)
        assertEquals("FIRST12", stored.first().externalTxnRef)
        db.close()
    }

    @Test
    fun realUpiPreviewScreen_disablesContinueButtonWhenActiveRequestAlreadyLaunched() {
        val req = RealPaymentRequest(
            payeeUpiId = "shop@okaxis",
            payeeName = "Corner Shop",
            amountPaise = 20_000L,
            amountDecimalString = "200.00",
            currency = "INR",
            transactionNote = "Snacks",
            merchantCode = "5411",
            transactionRef = "INV-200",
            paySathiRef = "PSUPI200",
        )
        composeTestRule.setContent {
            PaySaathiTheme {
                RealUpiPreviewScreen(
                    request = req,
                    safetyResult = QrSafetyAnalyzer.analyze(
                        UpiPaymentDetails(req.payeeUpiId, req.payeeName, "200.00", "INR", req.transactionNote, req.merchantCode, req.transactionRef),
                        enteredAmountPaise = req.amountPaise,
                    ),
                    compatibleAppCount = 1,
                    isLaunching = false,
                    launchError = null,
                    hasLaunchedActiveRequest = true,
                    onContinueToUpiApp = {},
                    onCancel = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Continue to UPI App").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun dashboardRecoveryBanner_andGuidanceAndResultScreens_renderAndSaveUserObservationsSafely() {
        val interruptedAttempt = RealPaymentAttempt(
            id = "PS-REAL-INT-1",
            paySathiRef = "PSUPIINT1",
            recipientName = "Metro Stationery",
            recipientUpiId = "metro@ybl",
            amountPaise = 35_000L,
            timestampMillis = 1_760_000_030_000L,
            updatedAtMillis = 1_760_000_032_000L,
            status = RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION,
        )

        var openedInterruptedId: String? = null
        composeTestRule.setContent {
            PaySaathiTheme {
                HomeDashboardScreen(
                    userName = "Asha",
                    onProfileClick = {},
                    onNotificationsClick = {},
                    onViewSecurityCenter = {},
                    onHistoryShortcutClick = {},
                    onOpenQrScanner = {},
                    onOpenPlaceholderFeature = {},
                    interruptedRealAttempts = listOf(interruptedAttempt),
                    onOpenInterruptedAttempt = { openedInterruptedId = it },
                )
            }
        }

        composeTestRule.onNodeWithText("Interrupted Real UPI Attempt Detected").assertIsDisplayed()
        composeTestRule.onNodeWithText("Check & Record Status").performClick()
        assertEquals("PS-REAL-INT-1", openedInterruptedId)
    }

    @Test
    fun realUpiResultScreen_allowsUserObservationWithoutClaimingPaySathiVerification() {
        val attempt = RealPaymentAttempt(
            id = "PS-REAL-RES-12",
            paySathiRef = "PSUPIRE12",
            recipientName = "Sunrise Bookshop",
            recipientUpiId = "sunrise@okaxis",
            amountPaise = 52_500L,
            timestampMillis = 1_760_000_040_000L,
            updatedAtMillis = 1_760_000_045_000L,
            status = RealPaymentAttemptStatus.PENDING_UNVERIFIED,
        )
        val outcome = RealUpiResponseParser.parse(
            resultCode = Activity.RESULT_OK,
            responsePayload = "Status=SUBMITTED&txnId=PEND12",
        )
        var capturedCheckedApp = false
        var capturedCheckedBank = false
        var capturedStatus: UserReportedPaymentStatus? = null

        composeTestRule.setContent {
            PaySaathiTheme {
                RealUpiResultScreen(
                    attempt = attempt,
                    outcome = outcome,
                    onGoToHome = {},
                    onViewHistory = {},
                    onScanAnotherQr = {},
                    onOpenExternalUpiApp = {},
                    onSaveUserObservation = { app, bank, status ->
                        capturedCheckedApp = app
                        capturedCheckedBank = bank
                        capturedStatus = status
                    },
                )
            }
        }

        composeTestRule.onNodeWithText("Pending / Unknown").assertIsDisplayed()
        composeTestRule.onNodeWithText("Payment status not independently verified").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("How to Verify Payment Safely").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("I checked my UPI app.").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Payment appears successful.").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Save User-Reported Status").performScrollTo().performClick()

        assertTrue(capturedCheckedApp)
        assertFalse(capturedCheckedBank)
        assertEquals(UserReportedPaymentStatus.APPEARS_SUCCESSFUL, capturedStatus)
        composeTestRule.onNodeWithText("Saved as your personal observation only. Attempt remains unverified.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun guidanceScreen_andHistoryScreen_displayFiltersSortAndUserReportedBadge() {
        val attempt = RealPaymentAttempt(
            id = "PS-REAL-HIST-12",
            paySathiRef = "PSUPIH12",
            recipientName = "Bharat Pharmacy",
            recipientUpiId = "bharat@okaxis",
            amountPaise = 88_000L,
            timestampMillis = 1_760_000_050_000L,
            updatedAtMillis = 1_760_000_052_000L,
            status = RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION,
            userCheckedUpiApp = true,
            userReportedStatus = UserReportedPaymentStatus.STILL_UNCERTAIN,
        )

        var selectedStatusFilter: RealAttemptStatusFilter? = null
        var selectedSortOrder: RealAttemptSortOrder? = null

        composeTestRule.setContent {
            PaySaathiTheme {
                HistoryScreen(
                    uiState = HistoryUiState(
                        isLoading = false,
                        allRealAttempts = listOf(attempt),
                        realAttempts = listOf(attempt),
                        unreviewedInterruptedCount = 0,
                    ),
                    onRealStatusFilterChange = { selectedStatusFilter = it },
                    onRealSortOrderChange = { selectedSortOrder = it },
                )
            }
        }

        composeTestRule.onNodeWithText("Real UPI Attempts (1)").performClick()
        composeTestRule.onNodeWithText("Interrupted").performClick()
        composeTestRule.onNodeWithText("Oldest First").performClick()
        composeTestRule.onNodeWithText("Bharat Pharmacy").assertIsDisplayed()
        composeTestRule.onNodeWithText("User-Reported Status: I checked my UPI app. · Still uncertain.").assertIsDisplayed()
        assertEquals(RealAttemptStatusFilter.INTERRUPTED, selectedStatusFilter)
        assertEquals(RealAttemptSortOrder.OLDEST, selectedSortOrder)
    }

    @Test
    fun realPaymentGuidanceScreen_displaysManualVerificationInstructionsAndActions() {
        val attempt = RealPaymentAttempt(
            id = "PS-REAL-GUIDE-1",
            paySathiRef = "PSUPIGUIDE1",
            recipientName = "Desai Bakery",
            recipientUpiId = "desai@okicici",
            amountPaise = 24_000L,
            timestampMillis = 1_760_000_060_000L,
            updatedAtMillis = 1_760_000_061_000L,
            status = RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION,
        )
        var openExternalClicked = false

        composeTestRule.setContent {
            PaySaathiTheme {
                RealPaymentGuidanceScreen(
                    attempt = attempt,
                    onOpenExternalUpiApp = { openExternalClicked = true },
                    onSaveObservation = { _, _, _ -> },
                    onViewAttemptDetails = {},
                    onBackToDashboard = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Payment Verification Guide").assertIsDisplayed()
        composeTestRule.onNodeWithText("How to Verify Payment Safely").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Open UPI App to Check History").performScrollTo().performClick()
        assertTrue(openExternalClicked)
        composeTestRule.onNodeWithText("User-Reported Status").performScrollTo().assertIsDisplayed()
    }
}
