package com.paysaathi.app

import com.paysaathi.app.data.local.SimulatedTransactionDao
import com.paysaathi.app.data.local.SimulatedTransactionEntity
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.safety.QrSafetyThresholds
import com.paysaathi.app.domain.safety.WarningSeverity
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.payment.PaymentStep
import com.paysaathi.app.ui.payment.PaymentViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QrSafetyAnalyzerTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // 1. Normal valid UPI details -> LOW_RISK_INDICATORS, never claims "Verified Safe"
    @Test
    fun normalValidUpiDetails_returnsLowRiskIndicatorsWithoutOverclaiming() {
        val details = UpiPaymentDetails(
            payeeUpiId = "shantimed@mycustompsp", // unfamiliar PSP suffix must NOT be penalized
            payeeName = "Shanti Medical Store",
            amount = "450.00",
            currency = "INR",
            transactionNote = "Medicines purchase",
            merchantCode = "5912",
            transactionRef = "INV-2026-101",
        )

        val result = QrSafetyAnalyzer.analyze(details)

        assertEquals(QrRiskLevel.LOW_RISK_INDICATORS, result.riskLevel)
        assertEquals(0, result.riskScore)
        assertTrue(result.warnings.isEmpty())
        assertTrue(result.summaryMessage.contains("does not guarantee that the recipient is safe"))
        assertFalse(result.summaryMessage.contains("Verified Safe", ignoreCase = true))
        assertFalse(result.riskLevel.displayLabel.contains("Verified Safe", ignoreCase = true))
        assertEquals(QrSafetyAnalyzer.OFFLINE_DISCLAIMER, result.disclaimer)
    }

    // 2. Missing recipient name -> MINOR warning (+10)
    @Test
    fun missingRecipientName_addsMinorWarning() {
        val details = UpiPaymentDetails(
            payeeUpiId = "shop12@okaxis",
            payeeName = null,
            amount = "200.00",
            currency = "INR",
            transactionNote = null,
            merchantCode = null,
            transactionRef = null,
        )

        val result = QrSafetyAnalyzer.analyze(details)

        assertTrue(result.warnings.any { it.id == "name_missing" && it.severity == WarningSeverity.MINOR })
        assertEquals(10, result.riskScore)
        assertEquals(QrRiskLevel.LOW_RISK_INDICATORS, result.riskLevel)
    }

    // 3. Invalid UPI ID -> SERIOUS warning (+35)
    @Test
    fun invalidUpiId_addsSeriousWarning() {
        val details = UpiPaymentDetails(
            payeeUpiId = "invalid..upi@@bank",
            payeeName = "Local Shop",
            amount = "100.00",
            currency = "INR",
            transactionNote = null,
            merchantCode = null,
            transactionRef = null,
        )

        val result = QrSafetyAnalyzer.analyze(details)

        assertTrue(result.warnings.any { it.id == "upi_invalid_format" && it.severity == WarningSeverity.SERIOUS })
        assertEquals(35, result.riskScore)
        assertEquals(QrRiskLevel.CAUTION, result.riskLevel)
    }

    // 4. Unusual recipient identifier (long, repeated separators / long digit run, placeholder, impersonation)
    // and verify standard 10-digit phone UPI handle is NOT penalized as unusual digit run
    @Test
    fun unusualRecipientIdentifiers_flagAppropriateWarnings_whilePhoneHandleIsNormal() {
        val unusual = UpiPaymentDetails(
            payeeUpiId = "test..support1234567890_very_long_recipient_handle@okaxis",
            payeeName = "Bank Customer Care",
            amount = "500.00",
            currency = "INR",
            transactionNote = null,
            merchantCode = null,
            transactionRef = null,
        )

        val result = QrSafetyAnalyzer.analyze(unusual)
        val ids = result.warnings.map { it.id }.toSet()

        assertTrue(ids.contains("upi_excessive_length"))
        assertTrue(ids.contains("upi_unusual_characters"))
        assertTrue(ids.contains("upi_impersonation_pattern"))
        assertTrue(ids.contains("name_impersonation_pattern"))

        val phoneHandle = UpiPaymentDetails(
            payeeUpiId = "9876543210@ybl",
            payeeName = "Ramesh Kumar",
            amount = "350.00",
            currency = "INR",
            transactionNote = null,
            merchantCode = null,
            transactionRef = null,
        )
        val phoneResult = QrSafetyAnalyzer.analyze(phoneHandle)
        assertEquals(0, phoneResult.riskScore)
        assertTrue(phoneResult.warnings.isEmpty())
    }

    // 5. Small payment amount (₹1 - ₹1,000) -> no amount warning
    @Test
    fun smallPaymentAmount_triggersNoAmountWarning() {
        val details = baseSafeQr(amount = "950.00")

        val result = QrSafetyAnalyzer.analyze(details)

        assertEquals(0, result.riskScore)
        assertTrue(result.warnings.isEmpty())
        assertEquals(QrRiskLevel.LOW_RISK_INDICATORS, result.riskLevel)
    }

    // 6. Moderate payment amount (₹1,001 - ₹10,000) -> MINOR (+10)
    @Test
    fun moderatePaymentAmount_triggersMinorCaution() {
        val details = baseSafeQr(amount = "5000.00")

        val result = QrSafetyAnalyzer.analyze(details)

        assertTrue(
            result.warnings.any { it.id == "amount_moderate_caution" && it.severity == WarningSeverity.MINOR }
        )
        assertEquals(10, result.riskScore)
        assertEquals(QrRiskLevel.LOW_RISK_INDICATORS, result.riskLevel)
    }

    // 7. High payment amounts (> ₹10,000 MODERATE +20; > ₹50,000 SERIOUS +35) never auto-label as scam
    @Test
    fun highPaymentAmounts_triggerTieredWarningsWithoutClaimingScam() {
        val aboveTenThousand = QrSafetyAnalyzer.analyze(baseSafeQr(amount = "25000.00"))
        assertTrue(
            aboveTenThousand.warnings.any {
                it.id == "amount_higher_caution" && it.severity == WarningSeverity.MODERATE
            }
        )
        assertEquals(20, aboveTenThousand.riskScore)
        assertEquals(QrRiskLevel.CAUTION, aboveTenThousand.riskLevel)

        val aboveFiftyThousand = QrSafetyAnalyzer.analyze(baseSafeQr(amount = "75000.00"))
        val strongWarning = aboveFiftyThousand.warnings.firstOrNull { it.id == "amount_strong_warning" }
        assertNotNull(strongWarning)
        assertEquals(WarningSeverity.SERIOUS, strongWarning?.severity)
        assertTrue(strongWarning?.explanation?.contains("does not automatically mean", ignoreCase = true) == true)
        assertEquals(35, aboveFiftyThousand.riskScore)
    }

    // 8. Maximum allowed demo amount (₹1,00,000.00) -> SERIOUS (+35) with max amount notice
    @Test
    fun maximumAllowedAmount_triggersMaxDemoAmountWarning() {
        val details = baseSafeQr(amount = null)
        // Missing amount in QR (+10) + entered ₹1,00,000.00 (+35) = 45 -> HIGH_RISK
        val result = QrSafetyAnalyzer.analyze(details, enteredAmountPaise = 10_000_000L)

        assertTrue(
            result.warnings.any { it.id == "amount_strong_warning_max" && it.severity == WarningSeverity.SERIOUS }
        )
        assertTrue(result.warnings.any { it.id == "behavior_missing_amount" && it.severity == WarningSeverity.MINOR })
        assertEquals(45, result.riskScore)
        assertEquals(QrRiskLevel.HIGH_RISK, result.riskLevel)
    }

    // 9. Urgent payment wording -> MODERATE (+20)
    @Test
    fun urgentPaymentWording_triggersModerateWarning() {
        val result = QrSafetyAnalyzer.analyze(
            baseSafeQr(amount = "500.00", note = "Urgent pay now within 5 min")
        )

        assertTrue(
            result.warnings.any { it.id == "note_urgent_pressure" && it.severity == WarningSeverity.MODERATE }
        )
        assertEquals(QrRiskLevel.CAUTION, result.riskLevel)
    }

    // 10. Refund-related wording -> MODERATE (+20)
    @Test
    fun refundWording_triggersModerateWarning() {
        val result = QrSafetyAnalyzer.analyze(
            baseSafeQr(amount = "500.00", note = "Claim refund processing fee")
        )

        assertTrue(
            result.warnings.any { it.id == "note_refund_processing" && it.severity == WarningSeverity.MODERATE }
        )
        assertEquals(QrRiskLevel.CAUTION, result.riskLevel)
    }

    // 11. OTP-related wording -> SERIOUS (+35)
    @Test
    fun otpWording_triggersSeriousWarning() {
        val result = QrSafetyAnalyzer.analyze(
            baseSafeQr(amount = "500.00", note = "Send OTP verification code")
        )

        assertTrue(
            result.warnings.any { it.id == "note_otp_request" && it.severity == WarningSeverity.SERIOUS }
        )
        assertEquals(35, result.riskScore)
    }

    // 12. PIN-related wording -> SERIOUS (+35), while unrelated word "shopping" does NOT false-positive
    @Test
    fun pinWording_triggersSeriousWarning_withoutSubstringFalsePositive() {
        val pinResult = QrSafetyAnalyzer.analyze(
            baseSafeQr(amount = "500.00", note = "Enter UPI PIN to receive")
        )
        assertTrue(
            pinResult.warnings.any { it.id == "note_pin_request" && it.severity == WarningSeverity.SERIOUS }
        )

        val shoppingResult = QrSafetyAnalyzer.analyze(
            baseSafeQr(amount = "500.00", note = "Monthly shopping")
        )
        assertFalse(shoppingResult.warnings.any { it.id == "note_pin_request" })
        assertEquals(0, shoppingResult.riskScore)
    }

    // 13. Account-blocking threats -> SERIOUS (+35)
    @Test
    fun accountBlockingThreat_triggersSeriousWarning() {
        val result = QrSafetyAnalyzer.analyze(
            baseSafeQr(amount = "500.00", note = "Account blocked KYC expired update today")
        )

        assertTrue(
            result.warnings.any {
                it.id == "note_account_blocking_threat" && it.severity == WarningSeverity.SERIOUS
            }
        )
        assertEquals(35, result.riskScore)
    }

    // 14. Suspicious note combinations (password/CVV, remote access, prize/lottery, long note)
    @Test
    fun suspiciousNoteCombinations_detectMultipleSignals_andExplainNotProofOfFraud() {
        val result = QrSafetyAnalyzer.analyze(
            baseSafeQr(
                amount = "500.00",
                note = "Congratulations prize winner install AnyDesk share CVV password immediately before expiry today",
            )
        )

        val ids = result.warnings.map { it.id }.toSet()
        assertTrue(ids.contains("note_unusually_long"))
        assertTrue(ids.contains("note_password_request"))
        assertTrue(ids.contains("note_remote_access"))
        assertTrue(ids.contains("note_prize_lottery"))
        assertTrue(ids.contains("note_urgent_pressure"))
        assertTrue(result.warnings.any { it.explanation.contains("not proof of fraud", ignoreCase = true) })
        assertEquals(QrRiskLevel.HIGH_RISK, result.riskLevel)
    }

    // 15. Multiple risk indicators across recipient name conflict, missing amount, ref, merchant code, currency
    @Test
    fun multipleRiskIndicators_acrossMetadataFields_areDetectedIndependently() {
        val details = UpiPaymentDetails(
            payeeUpiId = "helpdesk12345678@bank",
            payeeName = "different@ybl",
            amount = null,
            currency = "USD",
            transactionNote = "Verify KYC urgently",
            merchantCode = "AB12",
            transactionRef = "bad ref with spaces && symbols !!",
        )

        val result = QrSafetyAnalyzer.analyze(details)
        val ids = result.warnings.map { it.id }.toSet()

        assertTrue(ids.contains("upi_impersonation_pattern"))
        assertTrue(ids.contains("upi_unusual_characters"))
        assertTrue(ids.contains("name_conflicts_with_upi_id"))
        assertTrue(ids.contains("behavior_missing_amount"))
        assertTrue(ids.contains("behavior_non_inr_currency"))
        assertTrue(ids.contains("behavior_unexpected_merchant_code"))
        assertTrue(ids.contains("behavior_unusual_reference"))
        assertEquals(QrRiskLevel.HIGH_RISK, result.riskLevel)
    }

    // 16. Score calculation (sum of severities, capped at 100)
    @Test
    fun scoreCalculation_sumsSeverityPoints_andCapsAt100() {
        val details = UpiPaymentDetails(
            payeeUpiId = "bad@@upi", // +35
            payeeName = null, // +10
            amount = null, // +10
            currency = "EUR", // +10
            transactionNote = "Share OTP and UPI PIN now or account blocked install AnyDesk CVV urgent", // +35+35+35+35+35+20+10
            merchantCode = "XYZ", // +10
            transactionRef = "???", // +10
        )

        val result = QrSafetyAnalyzer.analyze(details)

        assertTrue(result.warnings.sumOf { it.severity.points } > 100)
        assertEquals(100, result.riskScore)
        assertEquals(QrRiskLevel.HIGH_RISK, result.riskLevel)
    }

    // 17. Risk-level threshold mapping & configurable thresholds
    @Test
    fun riskLevelMapping_respectsDefaultAndCustomThresholds() {
        assertEquals(QrRiskLevel.LOW_RISK_INDICATORS, QrSafetyAnalyzer.mapScoreToRiskLevel(0))
        assertEquals(QrRiskLevel.LOW_RISK_INDICATORS, QrSafetyAnalyzer.mapScoreToRiskLevel(19))
        assertEquals(QrRiskLevel.CAUTION, QrSafetyAnalyzer.mapScoreToRiskLevel(20))
        assertEquals(QrRiskLevel.CAUTION, QrSafetyAnalyzer.mapScoreToRiskLevel(44))
        assertEquals(QrRiskLevel.HIGH_RISK, QrSafetyAnalyzer.mapScoreToRiskLevel(45))
        assertEquals(QrRiskLevel.HIGH_RISK, QrSafetyAnalyzer.mapScoreToRiskLevel(100))

        val customThresholds = QrSafetyThresholds(
            cautionScoreThreshold = 15,
            highRiskScoreThreshold = 30,
        )
        assertEquals(
            QrRiskLevel.LOW_RISK_INDICATORS,
            QrSafetyAnalyzer.mapScoreToRiskLevel(14, customThresholds),
        )
        assertEquals(QrRiskLevel.CAUTION, QrSafetyAnalyzer.mapScoreToRiskLevel(15, customThresholds))
        assertEquals(QrRiskLevel.HIGH_RISK, QrSafetyAnalyzer.mapScoreToRiskLevel(30, customThresholds))
    }

    // 20 (ViewModel / Repository integration): High-risk payment blocked until explicitly acknowledged,
    // and persisted SimulatedTransaction includes safetyRiskLevel, safetyRiskScore, and safetyWarningSummary.
    @Test
    fun paymentViewModel_requiresHighRiskAcknowledgment_andPersistsSafetyMetadata() =
        runTest(testDispatcher) {
            val fakeDao = InMemoryTransactionDao()
            val repo = TransactionRepository(
                transactionDao = fakeDao,
                ioDispatcher = testDispatcher,
            )
            val viewModel = PaymentViewModel(repo, simulationDelayMillis = 0L)

            val highRiskQr = UpiPaymentDetails(
                payeeUpiId = "refund.support@upi",
                payeeName = "Bank Customer Care",
                amount = "15000.00",
                currency = "INR",
                transactionNote = "Urgent OTP verification for refund",
                merchantCode = "5999",
                transactionRef = "REF123",
            )

            viewModel.startFromScannedQr(highRiskQr)
            val initialDraft = viewModel.uiState.value.draft
            assertNotNull(initialDraft)
            assertEquals(QrRiskLevel.HIGH_RISK, initialDraft?.safetyResult?.riskLevel)
            assertFalse(initialDraft?.highRiskAcknowledged == true)

            // Cannot proceed without explicit high-risk acknowledgment
            assertFalse(viewModel.proceedToConfirmation())
            assertEquals(PaymentStep.PREVIEW, viewModel.uiState.value.step)
            assertNotNull(viewModel.uiState.value.draft?.acknowledgmentError)

            // Acknowledge -> proceeds cleanly
            viewModel.setHighRiskAcknowledged(true)
            assertNull(viewModel.uiState.value.draft?.acknowledgmentError)
            assertTrue(viewModel.proceedToConfirmation())
            assertEquals(PaymentStep.CONFIRMATION, viewModel.uiState.value.step)

            // Confirm demo payment -> safety fields persisted in repository
            viewModel.confirmPayment()
            advanceUntilIdle()

            assertEquals(PaymentStep.RESULT, viewModel.uiState.value.step)
            val recorded = viewModel.uiState.value.lastResultTransaction
            assertNotNull(recorded)
            assertEquals(QrRiskLevel.HIGH_RISK, recorded?.safetyRiskLevel)
            assertEquals(initialDraft?.safetyResult?.riskScore, recorded?.safetyRiskScore)
            assertTrue(recorded?.safetyWarningSummary?.isNotBlank() == true)
        }

    private fun baseSafeQr(
        amount: String? = "250.00",
        note: String? = "Store purchase",
    ) = UpiPaymentDetails(
        payeeUpiId = "shantimed@okaxis",
        payeeName = "Shanti Medical Store",
        amount = amount,
        currency = "INR",
        transactionNote = note,
        merchantCode = "5912",
        transactionRef = "INV-1001",
    )

    private class InMemoryTransactionDao : SimulatedTransactionDao {
        private val recordsFlow = MutableStateFlow<List<SimulatedTransactionEntity>>(emptyList())

        override suspend fun insertTransaction(transaction: SimulatedTransactionEntity) {
            recordsFlow.value = listOf(transaction) + recordsFlow.value
        }

        override suspend fun insertTransactions(transactions: List<SimulatedTransactionEntity>) {
            val incoming = transactions.map { it.id }.toSet()
            recordsFlow.value = transactions + recordsFlow.value.filterNot { it.id in incoming }
        }

        override suspend fun deleteAllTransactions(): Int {
            val count = recordsFlow.value.size
            recordsFlow.value = emptyList()
            return count
        }

        override fun observeAllTransactions(): Flow<List<SimulatedTransactionEntity>> = recordsFlow

        override suspend fun getAllTransactionsOnce(): List<SimulatedTransactionEntity> = recordsFlow.value

        override suspend fun getTransactionById(transactionId: String): SimulatedTransactionEntity? =
            recordsFlow.value.firstOrNull { it.id == transactionId }

        override fun observeTransactionById(transactionId: String): Flow<SimulatedTransactionEntity?> =
            recordsFlow.map { list -> list.firstOrNull { it.id == transactionId } }

        override fun observeTransactionsByStatus(status: String): Flow<List<SimulatedTransactionEntity>> =
            recordsFlow.map { list -> list.filter { it.status == status } }

        override fun searchTransactions(query: String): Flow<List<SimulatedTransactionEntity>> =
            recordsFlow

        override fun observeValidTotalPaise(): Flow<Long> =
            recordsFlow.map { list -> list.sumOf { it.amountPaise } }

        override suspend fun getValidTotalPaise(): Long =
            recordsFlow.value.sumOf { it.amountPaise }
    }
}
