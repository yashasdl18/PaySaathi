package com.paysaathi.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paysaathi.app.data.local.PaySathiDatabase
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.history.TransactionDetailsScreen
import com.paysaathi.app.ui.payment.PaymentConfirmationScreen
import com.paysaathi.app.ui.payment.PaymentStep
import com.paysaathi.app.ui.payment.PaymentViewModel
import com.paysaathi.app.ui.scanner.UpiPaymentPreviewScreen
import com.paysaathi.app.ui.screens.SecurityCenterScreen
import com.paysaathi.app.ui.theme.PaySaathiTheme
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase6QrSafetyAnalyzerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var memoryDb: PaySathiDatabase
    private lateinit var repository: TransactionRepository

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

    // Covers case 18 (UI displays risk warnings), 19 (User can cancel high-risk payment),
    // and 20 (User must acknowledge high-risk warnings before proceeding).
    @Test
    fun paymentPreview_highRiskQr_blocksProceedUntilAcknowledged_andAllowsCancel() {
        val paymentViewModel = PaymentViewModel(repository, simulationDelayMillis = 50L)
        val highRiskQr = UpiPaymentDetails(
            payeeUpiId = "refund.support@upi",
            payeeName = "Bank Customer Care",
            amount = "15000.00",
            currency = "INR",
            transactionNote = "Urgent OTP verification for refund",
            merchantCode = "5999",
            transactionRef = "REF777",
        )
        paymentViewModel.startFromScannedQr(highRiskQr)

        var cancelledToHome = false

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                val state by paymentViewModel.uiState.collectAsStateWithLifecycle()
                val draft = state.draft

                when {
                    state.step == PaymentStep.PREVIEW && draft != null -> {
                        UpiPaymentPreviewScreen(
                            details = draft.qrDetails,
                            hasFixedQrAmount = draft.hasFixedQrAmount,
                            amountInput = draft.amountInput,
                            amountError = draft.amountError,
                            onAmountChange = paymentViewModel::onAmountInputChanged,
                            onReviewAndPay = { paymentViewModel.proceedToConfirmation() },
                            safetyResult = draft.safetyResult,
                            highRiskAcknowledged = draft.highRiskAcknowledged,
                            acknowledgmentError = draft.acknowledgmentError,
                            onHighRiskAcknowledgedChange = paymentViewModel::setHighRiskAcknowledged,
                            onScanAgain = {},
                            onBackToHome = { cancelledToHome = true },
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
                }
            }
        }

        // Safety Check card & High Risk warnings rendered
        composeTestRule.onNodeWithText("PaySathi QR Safety Check").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("HIGH RISK").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(QrSafetyAnalyzer.OFFLINE_DISCLAIMER).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Verified Safe", substring = true).assertDoesNotExist()

        // Review & Pay is disabled until explicit acknowledgment
        composeTestRule.onNodeWithText("Review & Pay").performScrollTo().assertIsNotEnabled()

        // Cancel Demo Payment works cleanly on high-risk preview
        composeTestRule.onNodeWithText("Cancel Demo Payment").performScrollTo().performClick()
        assertTrue(cancelledToHome)

        // Check acknowledgment box -> Review & Pay becomes enabled and advances with safety banner
        composeTestRule.onNodeWithText(
            "I understand these warnings and want to continue with this demo payment."
        ).performScrollTo().performClick()

        composeTestRule.onNodeWithText("Review & Pay").performScrollTo().assertIsEnabled().performClick()
        composeTestRule.onNodeWithText("Confirm Demo Payment").assertIsDisplayed()
        composeTestRule.onNodeWithText("Safety Reminder: HIGH RISK", substring = true).assertIsDisplayed()
    }

    @Test
    fun securityCenter_displaysQrSafetyAnalyzerExplanationAndOfflineBadge() {
        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                SecurityCenterScreen(
                    onOpenQrScanner = {},
                    onOpenPlaceholderFeature = {},
                )
            }
        }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("QR Safety Analyzer"))
        composeTestRule.onNodeWithText("QR Safety Analyzer").assertIsDisplayed()
        composeTestRule.onNodeWithText("Basic Offline Risk Analysis — DEMO").assertIsDisplayed()
        composeTestRule.onNodeWithText("Scanning a QR code only reads embedded text", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun transactionDetails_displaysSavedSafetyAnalysisMetadata() {
        val txn = SimulatedTransaction(
            id = "PS-DEMO-20260401-SAFETY1",
            paySathiDemoRef = "PSREF-SAFETY1",
            recipientName = "Helpdesk Agent",
            recipientUpiId = "helpdesk@okaxis",
            amountPaise = 250000L,
            currency = "INR",
            transactionNote = "Urgent KYC check",
            merchantCode = "5999",
            qrTransactionRef = "QR999",
            timestampMillis = 1712000000000L,
            status = SimulatedTransactionStatus.SIMULATED_SUCCESS,
            safetyRiskLevel = QrRiskLevel.HIGH_RISK,
            safetyRiskScore = 60,
            safetyWarningSummary = "Support or official-sounding UPI handle; Note contains urgency wording",
        )

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                TransactionDetailsScreen(
                    transaction = txn,
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Safety Analysis at Time of Demo Transaction")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("HIGH RISK").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("60 / 100").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Support or official-sounding UPI handle", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }
}
