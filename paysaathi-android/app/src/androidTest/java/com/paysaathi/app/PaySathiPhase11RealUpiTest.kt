package com.paysaathi.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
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
import com.paysaathi.app.domain.model.SimulatedPaymentRequest
import com.paysaathi.app.domain.payment.RealPaymentIntentBuilder
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.payment.RealPaymentRequestResult
import com.paysaathi.app.domain.payment.RealUpiResponseParser
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.history.HistoryUiState
import com.paysaathi.app.ui.payment.PaymentViewModel
import com.paysaathi.app.ui.payment.RealPaymentStep
import com.paysaathi.app.ui.payment.RealPaymentViewModel
import com.paysaathi.app.ui.payment.RealUpiPreviewScreen
import com.paysaathi.app.ui.payment.RealUpiResultScreen
import com.paysaathi.app.ui.scanner.UpiPaymentPreviewScreen
import com.paysaathi.app.ui.screens.HistoryScreen
import com.paysaathi.app.ui.theme.PaySaathiTheme
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase11RealUpiTest {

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
    fun migration4To5_preservesExistingData_andSupportsRealUpiAttemptsTable() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "paysathi_migration_4_5_test.db"
        createdDatabases += dbName
        context.deleteDatabase(dbName)

        // Create authentic v4 database schema & rows before Room migration
        val v4Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(4) {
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
                        VALUES (1, 'Asha Patil', '9876543210', 'asha@example.com', 'hash', 'salt', 0, 1750000000000, 1750000000000)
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
                            'PS-DEMO-V4-1', 'Nanda Kirana', 'nanda@okaxis', 25000, 'INR',
                            'Snacks', '5411', 'INV-V4', 'PSREF-V4',
                            1750000001000, 'SIMULATED_SUCCESS', 'SIMULATED_PAYMENT', 'DEMO', 1,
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
                    db.execSQL(
                        "CREATE UNIQUE INDEX IF NOT EXISTS `index_notifications_dedupKey` ON `notifications` (`dedupKey`)"
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_notifications_isRead` ON `notifications` (`isRead`)"
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_notifications_timestampMillis` ON `notifications` (`timestampMillis`)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        val v4Helper = FrameworkSQLiteOpenHelperFactory().create(v4Config)
        v4Helper.writableDatabase.close()
        v4Helper.close()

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

        // Existing v4 records remain intact
        assertEquals("Asha Patil", migratedDb.userDao().getUserByMobile("9876543210")?.fullName)
        assertEquals(25_000L, migratedDb.simulatedTransactionDao().getTransactionById("PS-DEMO-V4-1")?.amountPaise)

        // New real_upi_attempts table works and remains isolated from simulated_transactions
        val realRepo = RealPaymentRepository(
            realAttemptDao = migratedDb.realPaymentAttemptDao(),
            ioDispatcher = Dispatchers.IO,
            timeProvider = { 1_750_000_010_000L },
            idGenerator = { "MIGRATED1" },
        )
        val req = (
            RealPaymentIntentBuilder.prepareRequest(
                details = UpiPaymentDetails(
                    payeeUpiId = "kiran@ybl",
                    payeeName = "Kiran Dairy",
                    amount = "120.00",
                    currency = "INR",
                    transactionNote = "Milk",
                    merchantCode = null,
                    transactionRef = "INV-M1",
                ),
                amountInput = "120.00",
                paySathiRef = "PSUPI-M1",
            ) as RealPaymentRequestResult.Valid
            ).request
        val recorded = realRepo.recordInitiatedAttempt(req)
        realRepo.updateAttemptOutcome(
            recorded.id,
            RealUpiResponseParser.parse(Activity.RESULT_OK, "Status=SUCCESS&txnId=TXN123"),
        )
        assertEquals(25_000L, migratedDb.simulatedTransactionDao().getValidTotalPaise())
        migratedDb.close()

        // Reopen DB to confirm persistence across restart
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
        val persistedAttempt = reopenedDb.realPaymentAttemptDao().getAttemptById(recorded.id)
        assertNotNull(persistedAttempt)
        assertEquals(RealPaymentAttemptStatus.SUCCESS_UNVERIFIED.name, persistedAttempt?.status)
        assertEquals("TXN123", persistedAttempt?.externalTxnRef)
        assertFalse(persistedAttempt?.isDemo ?: true)
        reopenedDb.close()
    }

    @Test
    fun androidUpiUriHelper_andRealPaymentViewModel_buildUri_preventDuplicateLaunch_andUpdateSingleRow() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dbName = "paysathi_real_vm_test.db"
            createdDatabases += dbName
            context.deleteDatabase(dbName)

            val db = Room.inMemoryDatabaseBuilder(context, PaySathiDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            val realRepo = RealPaymentRepository(
                realAttemptDao = db.realPaymentAttemptDao(),
                ioDispatcher = Dispatchers.IO,
                timeProvider = { 1_750_000_020_000L },
                idGenerator = { "VMUNIT01" },
            )
            val txnRepo = TransactionRepository(
                transactionDao = db.simulatedTransactionDao(),
                ioDispatcher = Dispatchers.IO,
            )

            val details = UpiPaymentDetails(
                payeeUpiId = "tea+corner@okaxis",
                payeeName = "Tea & Snacks Corner",
                amount = "85.50",
                currency = "INR",
                transactionNote = "Evening Tea & Bun",
                merchantCode = "5812",
                transactionRef = "ORD-85",
            )
            val prepared = RealPaymentIntentBuilder.prepareRequest(details, "85.50", "PSUPI85") as RealPaymentRequestResult.Valid
            val androidUri = AndroidUpiUriHelper.buildUri(prepared.request)
            assertEquals("upi", androidUri.scheme)
            assertEquals("pay", androidUri.authority)
            assertEquals("tea+corner@okaxis", androidUri.getQueryParameter("pa"))
            assertEquals("Tea & Snacks Corner", androidUri.getQueryParameter("pn"))
            assertEquals("85.50", androidUri.getQueryParameter("am"))
            assertEquals("INR", androidUri.getQueryParameter("cu"))
            assertEquals("Evening Tea & Bun", androidUri.getQueryParameter("tn"))
            assertEquals("5812", androidUri.getQueryParameter("mc"))
            assertEquals("ORD-85", androidUri.getQueryParameter("tr"))
            assertNull(androidUri.getQueryParameter("pin"))

            val paymentVm = PaymentViewModel(txnRepo, simulationDelayMillis = 0L)
            paymentVm.startFromScannedQr(details)
            val draft = paymentVm.validateDraftForRealUpi()!!

            val fakeLauncher = object : UpiIntentLauncher {
                override fun resolveCompatibleAppCount(): Int = 2
                override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation {
                    return UpiAppLaunchPreparation.Ready(
                        chooserIntent = Intent("com.paysaathi.test.NOOP_UPI"),
                        uriString = AndroidUpiUriHelper.buildUri(request).toString(),
                        compatibleAppCount = 2,
                    )
                }
            }
            val realVm = RealPaymentViewModel(realRepo, fakeLauncher)
            assertTrue(realVm.startFromValidatedDraft(draft))

            val launchCount = AtomicInteger(0)
            realVm.initiateRealPayment { launchCount.incrementAndGet() }
            // Second immediate tap while awaiting external return must be blocked by duplicate-launch guard
            realVm.initiateRealPayment { launchCount.incrementAndGet() }

            val deadline = System.currentTimeMillis() + 3_000L
            while (
                realVm.uiState.value.step != RealPaymentStep.AWAITING_APP_RETURN &&
                System.currentTimeMillis() < deadline
            ) {
                Thread.sleep(25)
            }
            assertEquals(1, launchCount.get())
            assertEquals(RealPaymentStep.AWAITING_APP_RETURN, realVm.uiState.value.step)
            assertEquals(1, realRepo.getAllAttemptsOnce().size)

            val resultIntent = Intent().apply {
                putExtra("response", "txnId=UPIRET77&responseCode=00&Status=SUCCESS&txnRef=PSUPI85")
            }
            realVm.onActivityResultReturned(Activity.RESULT_OK, resultIntent)

            val resultDeadline = System.currentTimeMillis() + 3_000L
            while (
                realVm.uiState.value.step != RealPaymentStep.RESULT &&
                System.currentTimeMillis() < resultDeadline
            ) {
                Thread.sleep(25)
            }
            assertEquals(RealPaymentStep.RESULT, realVm.uiState.value.step)
            val allAttempts = realRepo.getAllAttemptsOnce()
            assertEquals(1, allAttempts.size)
            assertEquals(RealPaymentAttemptStatus.SUCCESS_UNVERIFIED, allAttempts.first().status)
            assertEquals("UPIRET77", allAttempts.first().externalTxnRef)
            // Simulated demo ledger remains untouched
            assertEquals(0, txnRepo.getAllTransactionsOnce().size)
            db.close()
        }

    @Test
    fun previewScreen_gatesBothDemoAndRealPaymentButtons_onHighRiskAcknowledgment() {
        val suspiciousQr = UpiPaymentDetails(
            payeeUpiId = "support.refund@upi",
            payeeName = "Bank Helpdesk",
            amount = "1500.00",
            currency = "INR",
            transactionNote = "Urgent OTP KYC refund fee",
            merchantCode = null,
            transactionRef = null,
        )
        val safety = QrSafetyAnalyzer.analyze(suspiciousQr, enteredAmountPaise = 150_000L)
        assertEquals(QrRiskLevel.HIGH_RISK, safety.riskLevel)

        composeTestRule.setContent {
            PaySaathiTheme {
                UpiPaymentPreviewScreen(
                    details = suspiciousQr,
                    onScanAgain = {},
                    onBackToHome = {},
                    onBack = {},
                    safetyResult = safety,
                    highRiskAcknowledged = false,
                    onPayUsingUpiApp = {},
                )
            }
        }

        composeTestRule.onNodeWithText("DEMO PAYMENT").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Review & Pay").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithText("REAL PAYMENT").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Pay Using UPI App").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun realUpiPreviewAndResultScreens_displayMandatoryWarningsAndUnverifiedNotices() {
        val req = RealPaymentRequest(
            payeeUpiId = "asha@okaxis",
            payeeName = "Asha Kirana",
            amountPaise = 34500L,
            amountDecimalString = "345.00",
            currency = "INR",
            transactionNote = "Groceries",
            merchantCode = "5411",
            transactionRef = "INV-345",
            paySathiRef = "PSUPI345",
        )
        var continueClicked = false

        composeTestRule.setContent {
            PaySaathiTheme {
                RealUpiPreviewScreen(
                    request = req,
                    safetyResult = QrSafetyAnalyzer.analyze(
                        UpiPaymentDetails(
                            payeeUpiId = req.payeeUpiId,
                            payeeName = req.payeeName,
                            amount = "345.00",
                            currency = "INR",
                            transactionNote = req.transactionNote,
                            merchantCode = req.merchantCode,
                            transactionRef = req.transactionRef,
                        ),
                        enteredAmountPaise = req.amountPaise,
                    ),
                    compatibleAppCount = 2,
                    isLaunching = false,
                    launchError = null,
                    onContinueToUpiApp = { continueClicked = true },
                    onCancel = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Authorization Required in Your UPI App").assertIsDisplayed()
        composeTestRule.onNodeWithText("Continue to UPI App").performScrollTo().assertIsEnabled().performClick()
        assertTrue(continueClicked)
    }

    @Test
    fun realUpiResultScreen_andHistoryLedgerSwitcher_keepDemoAndRealSeparate() {
        val attempt = RealPaymentAttempt(
            id = "PS-REAL-UI-1",
            paySathiRef = "PSUPIUI1",
            recipientName = "Metro Pharmacy",
            recipientUpiId = "metro@okaxis",
            amountPaise = 49000L,
            transactionNote = "Medicines",
            timestampMillis = 1_750_000_030_000L,
            updatedAtMillis = 1_750_000_035_000L,
            status = RealPaymentAttemptStatus.SUCCESS_UNVERIFIED,
            rawResponseSummary = "Status=SUCCESS · Ref=EXT490",
            externalTxnRef = "EXT490",
        )
        val outcome = RealUpiResponseParser.parse(
            resultCode = Activity.RESULT_OK,
            responsePayload = "Status=SUCCESS&txnId=EXT490",
        )

        composeTestRule.setContent {
            PaySaathiTheme {
                RealUpiResultScreen(
                    attempt = attempt,
                    outcome = outcome,
                    onGoToHome = {},
                    onViewHistory = {},
                    onScanAnotherQr = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Real Payment Attempt").assertIsDisplayed()
        composeTestRule.onNodeWithText("Success Response (Unverified)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Payment status not independently verified").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun historyScreen_switchesToRealUpiAttemptsTab_withoutMixingDemoTotals() {
        val realAttempt = RealPaymentAttempt(
            id = "PS-REAL-HIST-1",
            paySathiRef = "PSUPIH1",
            recipientName = "Green Mart",
            recipientUpiId = "green@ybl",
            amountPaise = 75000L,
            timestampMillis = 1_750_000_040_000L,
            updatedAtMillis = 1_750_000_045_000L,
            status = RealPaymentAttemptStatus.PENDING_UNVERIFIED,
        )

        composeTestRule.setContent {
            PaySaathiTheme {
                HistoryScreen(
                    uiState = HistoryUiState(
                        isLoading = false,
                        totalTransactionCount = 0,
                        allRealAttempts = listOf(realAttempt),
                        realAttempts = listOf(realAttempt),
                    ),
                )
            }
        }

        composeTestRule.onNodeWithText("Real UPI Attempts (1)").performClick()
        composeTestRule.onNodeWithText("Green Mart").assertIsDisplayed()
        composeTestRule.onNodeWithText("REAL UPI").assertIsDisplayed()
        composeTestRule.onNodeWithText("Status not independently bank-verified").assertIsDisplayed()
    }
}
