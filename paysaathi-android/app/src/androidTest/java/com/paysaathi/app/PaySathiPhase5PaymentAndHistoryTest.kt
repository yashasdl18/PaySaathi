package com.paysaathi.app

import android.Manifest
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.paysaathi.app.data.local.PaySathiDatabase
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.model.SimulatedPaymentRequest
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.payment.PaymentConfirmationScreen
import com.paysaathi.app.ui.payment.PaymentProcessingScreen
import com.paysaathi.app.ui.payment.PaymentResultScreen
import com.paysaathi.app.ui.payment.PaymentStep
import com.paysaathi.app.ui.payment.PaymentViewModel
import com.paysaathi.app.ui.scanner.UpiPaymentPreviewScreen
import com.paysaathi.app.ui.screens.MainHomeShell
import com.paysaathi.app.ui.theme.PaySaathiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase5PaymentAndHistoryTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val cameraPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    private lateinit var context: Context
    private lateinit var memoryDb: PaySathiDatabase
    private lateinit var repository: TransactionRepository

    private val demoUser = UserAccount(
        id = 1L,
        fullName = "Asha Devi",
        mobileNumber = "9876543210",
        email = "asha@example.com",
        isDemoAccount = false,
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        memoryDb = Room.inMemoryDatabaseBuilder(context, PaySathiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TransactionRepository(
            transactionDao = memoryDb.simulatedTransactionDao(),
            ioDispatcher = Dispatchers.IO,
        )
    }

    @After
    fun tearDown() {
        memoryDb.close()
        context.deleteDatabase("phase5_migration_restart_test.db")
        context.deleteDatabase("phase6_migration_2_to_3_test.db")
    }

    @Test
    fun roomMigration1To2_preservesUsers_andPersistsSimulatedHistoryAcrossRestart() = runBlocking {
        val dbName = "phase5_migration_restart_test.db"
        context.deleteDatabase(dbName)

        // Create version 1 database manually with Phase 2 users table
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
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
                        VALUES (1, 'Asha Devi', '9876543210', 'asha@example.com', 'hash', 'salt', 0, 1000, 1000)
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        v1Helper.writableDatabase.close()
        v1Helper.close()

        // Open v5 Room database using explicit MIGRATION_1_2..MIGRATION_4_5 (non-destructive)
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
        assertEquals("Asha Devi", preservedUser?.fullName)

        val migratedRepo = TransactionRepository(migratedDb.simulatedTransactionDao(), Dispatchers.IO)
        val inserted = migratedRepo.simulateAndRecordPayment(
            request = SimulatedPaymentRequest(
                recipientName = "Shanti Medical",
                recipientUpiId = "shanti@okaxis",
                amountPaise = 27500L,
                transactionNote = "Tablets",
                simulateFailure = false,
            ),
            processingDelayMillis = 0L,
        )
        migratedDb.close()

        // Reopen database simulating full app restart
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

        val persisted = reopenedDb.simulatedTransactionDao().getTransactionById(inserted.id)
        assertNotNull(persisted)
        assertEquals("Shanti Medical", persisted?.recipientName)
        assertEquals("shanti@okaxis", persisted?.recipientUpiId)
        assertEquals(27500L, persisted?.amountPaise)
        assertEquals(SimulatedTransactionStatus.SIMULATED_SUCCESS.name, persisted?.status)
        assertTrue(persisted?.isDemo == true)
        reopenedDb.close()
    }

    @Test
    fun roomMigration2To3_preservesExistingUsersAndTransactions() = runBlocking {
        val dbName = "phase6_migration_2_to_3_test.db"
        context.deleteDatabase(dbName)

        // Create version 2 database with Phase 2 users and Phase 5 simulated_transactions (before Phase 6 columns)
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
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
                        VALUES (1, 'Asha Devi', '9876543210', 'asha@example.com', 'hash', 'salt', 0, 1000, 1000)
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
                            `timestampMillis`, `status`, `transactionType`, `paymentMethod`, `isDemo`, `failureReason`
                        ) VALUES (
                            'PS-DEMO-OLD01', 'Legacy Pharmacy', 'legacy@okaxis', 15000, 'INR',
                            'Medicines', '5912', 'OLDREF1', 'PSREF-LEGACY1',
                            1700000000000, 'SIMULATED_SUCCESS', 'SIMULATED PAYMENT', 'DEMO', 1, NULL
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        val v2Helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        v2Helper.writableDatabase.close()
        v2Helper.close()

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
        assertEquals("Asha Devi", preservedUser?.fullName)

        val preservedOldTxn = migratedDb.simulatedTransactionDao().getTransactionById("PS-DEMO-OLD01")
        assertNotNull(preservedOldTxn)
        assertEquals("Legacy Pharmacy", preservedOldTxn?.recipientName)
        assertEquals(15000L, preservedOldTxn?.amountPaise)
        assertEquals(null, preservedOldTxn?.safetyRiskLevel)
        assertEquals(null, preservedOldTxn?.safetyRiskScore)
        migratedDb.close()
    }

    @Test
    fun emptyHistoryScreen_showsEmptyState() {
        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                MainHomeShell(
                    user = demoUser,
                    onEditProfile = { _, _, onResult -> onResult(null) },
                    onLogout = {},
                    transactionRepository = repository,
                    simulationDelayMillis = 100L,
                )
            }
        }

        composeTestRule.onNodeWithText("History").performClick()
        composeTestRule.onNodeWithText("Transaction History").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your transactions will appear here.").assertIsDisplayed()
    }

    @Test
    fun fullPaymentFlow_amountEntryValidation_cancel_confirm_success_andFailureRetry() {
        val paymentViewModel = PaymentViewModel(repository, simulationDelayMillis = 100L)
        val qrWithoutAmount = UpiPaymentDetails(
            payeeUpiId = "kirana@okaxis",
            payeeName = "Ramesh Kirana",
            amount = null,
            currency = "INR",
            transactionNote = "Groceries",
            merchantCode = "5411",
            transactionRef = "QR-001",
        )
        paymentViewModel.startFromScannedQr(qrWithoutAmount)

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                val state by paymentViewModel.uiState.collectAsStateWithLifecycle()
                val draft = state.draft
                val txn = state.lastResultTransaction

                when {
                    state.step == PaymentStep.PREVIEW && draft != null -> {
                        UpiPaymentPreviewScreen(
                            details = draft.qrDetails,
                            hasFixedQrAmount = draft.hasFixedQrAmount,
                            amountInput = draft.amountInput,
                            amountError = draft.amountError,
                            onAmountChange = paymentViewModel::onAmountInputChanged,
                            onReviewAndPay = { paymentViewModel.proceedToConfirmation() },
                            onScanAgain = {},
                            onBackToHome = {},
                            onBack = {},
                        )
                    }

                    state.step == PaymentStep.CONFIRMATION && draft != null -> {
                        PaymentConfirmationScreen(
                            draft = draft,
                            isProcessing = state.isProcessing,
                            processingError = state.processingError,
                            onSimulateFailureChanged = paymentViewModel::setSimulateFailure,
                            onConfirmPayment = { paymentViewModel.confirmPayment() },
                            onCancel = { paymentViewModel.cancelConfirmation() },
                        )
                    }

                    state.step == PaymentStep.PROCESSING && draft != null -> {
                        PaymentProcessingScreen(
                            recipientName = draft.qrDetails.payeeName ?: draft.qrDetails.payeeUpiId,
                            recipientUpiId = draft.qrDetails.payeeUpiId,
                            formattedAmount = draft.formattedAmountOrEmpty,
                        )
                    }

                    state.step == PaymentStep.RESULT && txn != null -> {
                        PaymentResultScreen(
                            transaction = txn,
                            onGoToHome = {},
                            onViewHistory = {},
                            onMakeAnotherPayment = {},
                            onRetry = { paymentViewModel.retryAfterFailure() },
                        )
                    }
                }
            }
        }

        // 1. Empty amount rejected
        composeTestRule.onNodeWithText("Review & Pay").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Please enter a payment amount.").assertIsDisplayed()

        // 2. Invalid negative amount rejected
        composeTestRule.onNodeWithText("Enter Amount (INR)").performTextInput("-50")
        composeTestRule.onNodeWithText("Review & Pay").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Amount must be greater than ₹0.").assertIsDisplayed()

        // 3. Enter valid amount -> Review & Pay -> Confirmation -> Cancel -> returns to Preview
        composeTestRule.onNodeWithText("Enter Amount (INR)").performTextClearance()
        composeTestRule.onNodeWithText("Enter Amount (INR)").performTextInput("180.50")
        composeTestRule.onNodeWithText("Review & Pay").performScrollTo().performClick()

        composeTestRule.onNodeWithText("Confirm Demo Payment").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "This is a simulated transaction. No real money will be transferred."
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("DEMO MODE").assertIsDisplayed()
        composeTestRule.onNodeWithText("SIMULATED PAYMENT").assertIsDisplayed()

        composeTestRule.onNodeWithText("Cancel").performScrollTo().performClick()
        composeTestRule.onNodeWithText("UPI Payment Preview").assertIsDisplayed()

        // 4. Proceed again -> toggle Simulated Failure -> Confirm -> Payment Failed — DEMO -> Retry -> Success
        composeTestRule.onNodeWithText("Review & Pay").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Simulate Failed Payment").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Confirm Payment").performScrollTo().performClick()

        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            paymentViewModel.uiState.value.step == PaymentStep.RESULT
        }
        composeTestRule.onNodeWithText("Payment Failed — DEMO").assertIsDisplayed()
        composeTestRule.onNodeWithText("Retry").performScrollTo().performClick()

        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            paymentViewModel.uiState.value.step == PaymentStep.RESULT &&
                paymentViewModel.uiState.value.lastResultTransaction?.status ==
                SimulatedTransactionStatus.SIMULATED_SUCCESS
        }
        composeTestRule.onNodeWithText("Payment Successful — DEMO").assertIsDisplayed()
        composeTestRule.onNodeWithText("SIMULATED SUCCESS").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun historyScreen_displaysPersistedRecords_searchFilterAndTransactionDetailsNavigation() = runBlocking {
        repository.simulateAndRecordPayment(
            request = SimulatedPaymentRequest(
                recipientName = "City Pharmacy",
                recipientUpiId = "citypharm@icici",
                amountPaise = 52000L,
                transactionNote = "First Aid",
                simulateFailure = true,
            ),
            processingDelayMillis = 0L,
        )
        repository.simulateAndRecordPayment(
            request = SimulatedPaymentRequest(
                recipientName = "Anand Bakery",
                recipientUpiId = "anand@okaxis",
                amountPaise = 14000L,
                transactionNote = "Bread & Milk",
                simulateFailure = false,
            ),
            processingDelayMillis = 0L,
        )

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                MainHomeShell(
                    user = demoUser,
                    onEditProfile = { _, _, onResult -> onResult(null) },
                    onLogout = {},
                    transactionRepository = repository,
                    simulationDelayMillis = 50L,
                )
            }
        }

        // Open History tab -> persisted records visible with DEMO indicator & total ₹140.00 (excludes ₹520.00 failed)
        composeTestRule.onNodeWithText("History").performClick()
        composeTestRule.onNodeWithText("Transaction History").assertIsDisplayed()
        composeTestRule.onNodeWithText("Simulated Total (Successful)").assertIsDisplayed()
        composeTestRule.onNodeWithText("₹140.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Anand Bakery").assertIsDisplayed()
        composeTestRule.onNodeWithText("City Pharmacy").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("DEMO").fetchSemanticsNodes().size >= 2)

        // Filter by Failed
        composeTestRule.onNodeWithText("Simulated Failed").performClick()
        composeTestRule.onNodeWithText("City Pharmacy").assertIsDisplayed()
        composeTestRule.onNodeWithText("Anand Bakery").assertDoesNotExist()

        // Reset filter to All & Search for Anand
        composeTestRule.onNodeWithText("All").performClick()
        composeTestRule.onNodeWithText("Search transactions or UPI IDs").performTextInput("anand")
        composeTestRule.onNodeWithText("Anand Bakery").assertIsDisplayed()
        composeTestRule.onNodeWithText("City Pharmacy").assertDoesNotExist()

        // Click Anand Bakery -> Transaction Details Screen
        composeTestRule.onNodeWithText("Anand Bakery").performClick()
        composeTestRule.onNodeWithText("Transaction Details").assertIsDisplayed()
        composeTestRule.onNodeWithText("PaySathi Demo Reference").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("SIMULATED / DEMO").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bread & Milk").performScrollTo().assertIsDisplayed()

        // Navigate back to History
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.onNodeWithText("Transaction History").assertIsDisplayed()
    }
}
