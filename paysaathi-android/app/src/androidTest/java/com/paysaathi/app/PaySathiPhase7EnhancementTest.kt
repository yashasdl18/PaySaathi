package com.paysaathi.app

import android.Manifest
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.paysaathi.app.data.local.PaySathiDatabase
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.model.SimulatedPaymentRequest
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.history.TransactionDetailsScreen
import com.paysaathi.app.ui.payment.PaymentConfirmationScreen
import com.paysaathi.app.ui.payment.PaymentStep
import com.paysaathi.app.ui.payment.PaymentViewModel
import com.paysaathi.app.ui.scanner.UpiPaymentPreviewScreen
import com.paysaathi.app.ui.screens.MainHomeShell
import com.paysaathi.app.ui.theme.PaySaathiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase7EnhancementTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val cameraPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    private lateinit var context: Context
    private lateinit var memoryDb: PaySathiDatabase
    private lateinit var repository: TransactionRepository

    private val testUser = UserAccount(
        id = 1L,
        fullName = "Suman Sharma",
        mobileNumber = "9876543210",
        email = "suman@example.com",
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
    }

    @Test
    fun amountEdit_afterHighRiskAck_unchecksBoxDisablesProceedAndUpdatesScore() {
        val paymentViewModel = PaymentViewModel(repository, simulationDelayMillis = 0L)
        val openHighRiskQr = UpiPaymentDetails(
            payeeUpiId = "refund.support@upi",
            payeeName = "Bank Customer Care",
            amount = null,
            currency = "INR",
            transactionNote = "Urgent refund verification",
            merchantCode = null,
            transactionRef = null,
        )
        paymentViewModel.startFromScannedQr(openHighRiskQr)

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                val state by paymentViewModel.uiState.collectAsStateWithLifecycle()
                val draft = state.draft
                if (state.step == PaymentStep.PREVIEW && draft != null) {
                    UpiPaymentPreviewScreen(
                        details = draft.qrDetails,
                        hasFixedQrAmount = draft.hasFixedQrAmount,
                        amountInput = draft.amountInput,
                        amountError = draft.amountError,
                        onAmountChange = paymentViewModel::onAmountInputChanged,
                        onReviewAndPay = { paymentViewModel.proceedToConfirmation() },
                        draftError = draft.draftError,
                        safetyResult = draft.safetyResult,
                        highRiskAcknowledged = draft.highRiskAcknowledged,
                        acknowledgmentError = draft.acknowledgmentError,
                        onHighRiskAcknowledgedChange = paymentViewModel::setHighRiskAcknowledged,
                        onScanAgain = {},
                        onBackToHome = {},
                        onBack = {},
                    )
                } else if (state.step == PaymentStep.CONFIRMATION && draft != null) {
                    PaymentConfirmationScreen(
                        draft = draft,
                        isProcessing = state.isProcessing,
                        processingError = state.processingError,
                        onSimulateFailureChanged = paymentViewModel::setSimulateFailure,
                        onConfirmPayment = { paymentViewModel.confirmPayment() },
                        onCancel = { paymentViewModel.cancelConfirmation() },
                    )
                }
            }
        }

        // Enter ₹15,000 -> HIGH_RISK -> Check acknowledgment -> Review & Pay enabled
        composeTestRule.onNodeWithText("Enter Amount (INR)").performTextInput("15000")
        composeTestRule.onNodeWithText(
            "I understand these warnings and want to continue with this demo payment."
        ).performScrollTo().performClick()
        composeTestRule.onNodeWithText("Review & Pay").performScrollTo().assertIsEnabled()

        // Edit amount to ₹90,000 -> acknowledgment resets and Review & Pay disables immediately
        composeTestRule.onNodeWithText("Enter Amount (INR)").performScrollTo().performTextClearance()
        composeTestRule.onNodeWithText("Enter Amount (INR)").performTextInput("90000")
        composeTestRule.onNodeWithText("Large payment amount (above ₹50,000)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Review & Pay").performScrollTo().assertIsNotEnabled()

        // Acknowledge again -> enabled and advances
        composeTestRule.onNodeWithText(
            "I understand these warnings and want to continue with this demo payment."
        ).performScrollTo().performClick()
        composeTestRule.onNodeWithText("Review & Pay").performScrollTo().assertIsEnabled().performClick()
        composeTestRule.onNodeWithText("Confirm Demo Payment").assertIsDisplayed()
    }

    @Test
    fun dashboard_displaysRoomStatsAndUpdatesHistoryRiskFilters() = runBlocking {
        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                MainHomeShell(
                    user = testUser,
                    onEditProfile = { _, _, onResult -> onResult(null) },
                    onLogout = {},
                    transactionRepository = repository,
                    simulationDelayMillis = 0L,
                )
            }
        }

        // Empty Dashboard state
        composeTestRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasText("Demo Payment Summary"))
        composeTestRule.onNodeWithText("No demo transactions yet").assertIsDisplayed()

        // Insert 1 successful + 1 failed transaction in Room
        val successTxn = repository.simulateAndRecordPayment(
            request = SimulatedPaymentRequest(
                recipientName = "Shanti Medical",
                recipientUpiId = "shanti@okaxis",
                amountPaise = 45000L, // ₹450.00
                simulateFailure = false,
                safetyRiskLevel = QrRiskLevel.LOW_RISK_INDICATORS,
                safetyRiskScore = 0,
                safetyWarningSummary = "No suspicious indicators flagged by basic offline checks.",
            ),
            processingDelayMillis = 0L,
        )
        repository.simulateAndRecordPayment(
            request = SimulatedPaymentRequest(
                recipientName = "Helpdesk Agent",
                recipientUpiId = "helpdesk@ybl",
                amountPaise = 80000L, // ₹800.00 failed -> must NOT count in total
                simulateFailure = true,
                safetyRiskLevel = QrRiskLevel.HIGH_RISK,
                safetyRiskScore = 55,
                safetyWarningSummary = "Support or official-sounding UPI handle; Note contains urgency wording",
            ),
            processingDelayMillis = 0L,
        )

        // Dashboard updates reactively from Room
        composeTestRule.onAllNodesWithText("₹450.00")[0].assertIsDisplayed()
        composeTestRule.onNodeWithText("Shanti Medical").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("View All History").performScrollTo().performClick()

        // History screen displays status & risk filters and searches by Transaction ID
        composeTestRule.onNodeWithText("Transaction History").assertIsDisplayed()
        composeTestRule.onNodeWithText("SUCCESSFUL — SIMULATED").assertIsDisplayed()
        composeTestRule.onNodeWithText("FAILED — SIMULATED").assertIsDisplayed()

        composeTestRule.onNodeWithText("High Risk").performClick()
        composeTestRule.onNodeWithText("Helpdesk Agent").assertIsDisplayed()
        composeTestRule.onNodeWithText("Shanti Medical").assertDoesNotExist()

        composeTestRule.onNodeWithText("All Risks").performClick()
        composeTestRule.onNodeWithText("Search transactions or UPI IDs").performTextInput(successTxn.id)
        composeTestRule.onNodeWithText("Shanti Medical").assertIsDisplayed()
        composeTestRule.onNodeWithText("Helpdesk Agent").assertDoesNotExist()
    }

    @Test
    fun transactionDetails_handlesFullAndLegacySafetyMetadataGracefully() {
        val legacyTransaction = SimulatedTransaction(
            id = "PS-DEMO-LEGACY1",
            paySathiDemoRef = "PSREF-LEG1",
            recipientName = "Old Kirana",
            recipientUpiId = "oldkirana@sbi",
            amountPaise = 12000L,
            currency = "INR",
            transactionNote = "Tea",
            timestampMillis = 1710000000000L,
            status = SimulatedTransactionStatus.SIMULATED_SUCCESS,
            safetyRiskLevel = null,
            safetyRiskScore = null,
            safetyWarningSummary = null,
        )

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                TransactionDetailsScreen(
                    transaction = legacyTransaction,
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("SUCCESSFUL — SIMULATED").assertIsDisplayed()
        composeTestRule.onNodeWithText("DEMO TRANSACTION").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Offline QR safety analysis metadata was not recorded for this earlier demo transaction."
        ).performScrollTo().assertIsDisplayed()
    }
}
