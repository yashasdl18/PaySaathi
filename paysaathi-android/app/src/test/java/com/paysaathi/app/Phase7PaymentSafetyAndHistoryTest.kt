package com.paysaathi.app

import com.paysaathi.app.data.local.SimulatedTransactionDao
import com.paysaathi.app.data.local.SimulatedTransactionEntity
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.model.DashboardTransactionStats
import com.paysaathi.app.domain.model.SimulatedPaymentRequest
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.payment.AmountValidationResult
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.history.HistoryViewModel
import com.paysaathi.app.ui.history.TransactionRiskFilter
import com.paysaathi.app.ui.history.TransactionStatusFilter
import com.paysaathi.app.ui.payment.PaymentStep
import com.paysaathi.app.ui.payment.PaymentViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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
class Phase7PaymentSafetyAndHistoryTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDao: InMemoryTransactionDao
    private lateinit var repository: TransactionRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = InMemoryTransactionDao()
        var seq = 0
        repository = TransactionRepository(
            transactionDao = fakeDao,
            ioDispatcher = testDispatcher,
            timeProvider = { 1712000000000L + seq * 1000L },
            idGenerator = {
                seq += 1
                "P7TEST$seq"
            },
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // Regression cases 1-5 & 9-10:
    // Acknowledgment initially false -> set true -> edit ₹15,000 -> ₹90,000 (still HIGH_RISK)
    // resets acknowledgment, recalculates score/warnings, blocks proceed until re-acknowledged,
    // and uses latest ₹90,000 + latest score at confirmation.
    @Test
    fun highRiskAcknowledgment_resetsImmediatelyOnAmountEdit_evenWhenStillHighRisk() =
        runTest(testDispatcher) {
            val viewModel = PaymentViewModel(repository, simulationDelayMillis = 0L)
            val openAmountHighRiskQr = UpiPaymentDetails(
                payeeUpiId = "refund.support@upi",
                payeeName = "Bank Customer Care",
                amount = null,
                currency = "INR",
                transactionNote = "Urgent refund verification",
                merchantCode = null,
                transactionRef = null,
            )

            viewModel.startFromScannedQr(openAmountHighRiskQr)
            val initialDraft = viewModel.uiState.value.draft!!
            assertFalse(initialDraft.highRiskAcknowledged)

            // Step 2: Enter ₹15,000 -> HIGH_RISK
            viewModel.onAmountInputChanged("15000")
            val draft15k = viewModel.uiState.value.draft!!
            assertEquals(QrRiskLevel.HIGH_RISK, draft15k.safetyResult.riskLevel)
            val scoreAt15k = draft15k.safetyResult.riskScore
            assertFalse(draft15k.highRiskAcknowledged)

            // Cannot proceed before acknowledgment
            assertFalse(viewModel.proceedToConfirmation())
            assertEquals(PaymentStep.PREVIEW, viewModel.uiState.value.step)

            // Acknowledge explicitly
            viewModel.setHighRiskAcknowledged(true)
            assertTrue(viewModel.uiState.value.draft!!.highRiskAcknowledged)

            // Step 5: Change amount to ₹90,000 -> still HIGH_RISK, score increases (+20 -> +35 = +15)
            viewModel.onAmountInputChanged("90000")
            val draft90k = viewModel.uiState.value.draft!!
            assertEquals(QrRiskLevel.HIGH_RISK, draft90k.safetyResult.riskLevel)
            assertTrue(draft90k.safetyResult.riskScore > scoreAt15k)
            assertTrue(
                draft90k.safetyResult.warnings.any { it.id == "amount_strong_warning" }
            )

            // CRITICAL ASSERTION: previous acknowledgment MUST immediately be invalid/false
            assertFalse(draft90k.highRiskAcknowledged)
            assertNull(draft90k.acknowledgedSignature)

            // Must NOT proceed without re-acknowledging ₹90,000
            assertFalse(viewModel.proceedToConfirmation())
            assertEquals(PaymentStep.PREVIEW, viewModel.uiState.value.step)
            assertNotNull(viewModel.uiState.value.draft?.acknowledgmentError)

            // Re-acknowledge for ₹90,000 -> confirmation uses latest amount & score
            viewModel.setHighRiskAcknowledged(true)
            assertTrue(viewModel.proceedToConfirmation())
            assertEquals(PaymentStep.CONFIRMATION, viewModel.uiState.value.step)

            viewModel.confirmPayment()
            advanceUntilIdle()

            val recorded = viewModel.uiState.value.lastResultTransaction
            assertNotNull(recorded)
            assertEquals(9_000_000L, recorded!!.amountPaise)
            assertEquals(draft90k.safetyResult.riskScore, recorded.safetyRiskScore)
            assertEquals(QrRiskLevel.HIGH_RISK, recorded.safetyRiskLevel)
        }

    // Regression cases 6 & 7: Changing recipient or scanning a new QR resets acknowledgment
    @Test
    fun recipientOrNewQrScan_resetsHighRiskAcknowledgment() = runTest(testDispatcher) {
        val viewModel = PaymentViewModel(repository, simulationDelayMillis = 0L)
        val firstQr = UpiPaymentDetails(
            payeeUpiId = "support1@upi",
            payeeName = "Support Desk",
            amount = "15000.00",
            currency = "INR",
            transactionNote = "Urgent OTP check",
            merchantCode = null,
            transactionRef = null,
        )

        viewModel.startFromScannedQr(firstQr)
        viewModel.setHighRiskAcknowledged(true)
        assertTrue(viewModel.uiState.value.draft!!.highRiskAcknowledged)

        // Changing recipient UPI ID resets acknowledgment
        viewModel.updateQrDetails(firstQr.copy(payeeUpiId = "support2@upi"))
        assertFalse(viewModel.uiState.value.draft!!.highRiskAcknowledged)

        // Re-acknowledge, then scan a new QR -> resets acknowledgment
        viewModel.setHighRiskAcknowledged(true)
        assertTrue(viewModel.uiState.value.draft!!.highRiskAcknowledged)

        viewModel.startFromScannedQr(
            firstQr.copy(payeeUpiId = "helpdesk99@upi", transactionNote = "Share UPI PIN urgent")
        )
        assertFalse(viewModel.uiState.value.draft!!.highRiskAcknowledged)
    }

    // Regression case 8: Retry does not reuse stale HIGH_RISK acknowledgment
    @Test
    fun retryAfterHighRiskFailure_clearsAcknowledgment_andRequiresReVerification() =
        runTest(testDispatcher) {
            val viewModel = PaymentViewModel(repository, simulationDelayMillis = 0L)
            val highRiskQr = UpiPaymentDetails(
                payeeUpiId = "refund.support@upi",
                payeeName = "Bank Support",
                amount = "60000.00",
                currency = "INR",
                transactionNote = "Urgent KYC verification",
                merchantCode = null,
                transactionRef = null,
            )

            viewModel.startFromScannedQr(highRiskQr)
            viewModel.setHighRiskAcknowledged(true)
            assertTrue(viewModel.proceedToConfirmation())
            viewModel.setSimulateFailure(true)
            viewModel.confirmPayment()
            advanceUntilIdle()

            assertEquals(PaymentStep.RESULT, viewModel.uiState.value.step)
            assertEquals(
                SimulatedTransactionStatus.SIMULATED_FAILED,
                viewModel.uiState.value.lastResultTransaction?.status,
            )
            // Acknowledgment cleared after transaction completion
            assertFalse(viewModel.uiState.value.draft!!.highRiskAcknowledged)

            // Retry must NOT auto-resubmit unacknowledged HIGH_RISK transaction
            var reverificationTriggered = false
            viewModel.retryAfterFailure(
                onRequireReverification = { reverificationTriggered = true },
            )
            assertTrue(reverificationTriggered)
            assertEquals(PaymentStep.PREVIEW, viewModel.uiState.value.step)
            assertEquals(1, fakeDao.count())
        }

    // Payment validation & BigDecimal paise accuracy + duplicate / cancel / retry guards
    @Test
    fun paymentValidation_enforcesBoundsAndPrecision_andPreventsDuplicateOrCancelledTotals() =
        runTest(testDispatcher) {
            assertTrue(PaymentAmountValidator.parseAndValidate("") is AmountValidationResult.Invalid)
            assertTrue(PaymentAmountValidator.parseAndValidate("0") is AmountValidationResult.Invalid)
            assertTrue(PaymentAmountValidator.parseAndValidate("0.00") is AmountValidationResult.Invalid)
            assertTrue(PaymentAmountValidator.parseAndValidate("-25") is AmountValidationResult.Invalid)
            assertTrue(PaymentAmountValidator.parseAndValidate("12.345") is AmountValidationResult.Invalid)
            assertTrue(PaymentAmountValidator.parseAndValidate("1e2") is AmountValidationResult.Invalid)
            assertTrue(PaymentAmountValidator.parseAndValidate("100000.01") is AmountValidationResult.Invalid)

            val exact1999 = PaymentAmountValidator.parseAndValidate("19.99") as AmountValidationResult.Valid
            assertEquals(1999L, exact1999.amountPaise)
            val exactMax = PaymentAmountValidator.parseAndValidate("100000.00") as AmountValidationResult.Valid
            assertEquals(10_000_000L, exactMax.amountPaise)

            val viewModel = PaymentViewModel(repository, simulationDelayMillis = 100L)
            viewModel.startFromScannedQr(
                UpiPaymentDetails("kirana@okaxis", "Ramesh Kirana", "200.00", "INR", null, null, null)
            )
            assertTrue(viewModel.proceedToConfirmation())
            // Cancelled payment records zero transactions
            viewModel.cancelConfirmation()
            assertEquals(PaymentStep.PREVIEW, viewModel.uiState.value.step)
            assertEquals(0, fakeDao.count())

            // Duplicate confirmPayment taps create strictly 1 record
            assertTrue(viewModel.proceedToConfirmation())
            viewModel.confirmPayment()
            viewModel.confirmPayment()
            advanceUntilIdle()
            assertEquals(1, fakeDao.count())

            // Retry after SIMULATED_SUCCESS must not create another transaction
            viewModel.retryAfterFailure()
            advanceUntilIdle()
            assertEquals(1, fakeDao.count())
        }

    // Dashboard stats + History search (recipient, UPI ID, Transaction ID) + combined status/risk filters
    @Test
    fun dashboardStatsAndHistoryFilters_combineSearchStatusAndRiskAccurately() =
        runTest(testDispatcher) {
            // Initially empty dashboard stats
            assertEquals(DashboardTransactionStats(), repository.observeDashboardStats().first())

            val t1 = repository.simulateAndRecordPayment(
                request = SimulatedPaymentRequest(
                    recipientName = "Shanti Medical",
                    recipientUpiId = "shanti@okaxis",
                    amountPaise = 25000L, // ₹250.00
                    simulateFailure = false,
                    safetyRiskLevel = QrRiskLevel.LOW_RISK_INDICATORS,
                    safetyRiskScore = 0,
                    safetyWarningSummary = "No suspicious indicators flagged by basic offline checks.",
                ),
                processingDelayMillis = 0L,
            )
            val t2 = repository.simulateAndRecordPayment(
                request = SimulatedPaymentRequest(
                    recipientName = "Bank Support Desk",
                    recipientUpiId = "support@ybl",
                    amountPaise = 900000L, // ₹9,000.00
                    simulateFailure = true,
                    safetyRiskLevel = QrRiskLevel.HIGH_RISK,
                    safetyRiskScore = 65,
                    safetyWarningSummary = "Support or official-sounding UPI handle; Note mentions OTP",
                ),
                processingDelayMillis = 0L,
            )
            val t3 = repository.simulateAndRecordPayment(
                request = SimulatedPaymentRequest(
                    recipientName = "City Electronics",
                    recipientUpiId = "city@icici",
                    amountPaise = 1250000L, // ₹12,500.00
                    simulateFailure = false,
                    safetyRiskLevel = QrRiskLevel.CAUTION,
                    safetyRiskScore = 20,
                    safetyWarningSummary = "Higher payment amount (above ₹10,000)",
                ),
                processingDelayMillis = 0L,
            )

            // Dashboard statistics match Room records and exclude failed txn t2
            val stats = repository.observeDashboardStats().first()
            assertEquals(3, stats.totalCount)
            assertEquals(2, stats.successCount)
            assertEquals(1, stats.failedCount)
            assertEquals(25000L + 1250000L, stats.successfulTotalPaise)
            // Newest first
            assertEquals(listOf(t3.id, t2.id, t1.id), stats.recentTransactions.map { it.id })

            // History ViewModel filtering & searching
            val historyVm = HistoryViewModel(repository)
            advanceUntilIdle()
            assertEquals(3, historyVm.uiState.value.transactions.size)

            // Search by recipient name
            historyVm.onSearchQueryChange("Shanti")
            advanceUntilIdle()
            assertEquals(listOf(t1.id), historyVm.uiState.value.transactions.map { it.id })

            // Search by UPI ID
            historyVm.onSearchQueryChange("city@icici")
            advanceUntilIdle()
            assertEquals(listOf(t3.id), historyVm.uiState.value.transactions.map { it.id })

            // Search by Transaction ID
            historyVm.onSearchQueryChange(t2.id)
            advanceUntilIdle()
            assertEquals(listOf(t2.id), historyVm.uiState.value.transactions.map { it.id })

            // Risk filter alone
            historyVm.clearFilters()
            historyVm.onRiskFilterChange(TransactionRiskFilter.CAUTION)
            advanceUntilIdle()
            assertEquals(listOf(t3.id), historyVm.uiState.value.transactions.map { it.id })

            // Combined Status + Risk + Search
            historyVm.clearFilters()
            historyVm.onStatusFilterChange(TransactionStatusFilter.SUCCESS)
            historyVm.onRiskFilterChange(TransactionRiskFilter.HIGH_RISK)
            advanceUntilIdle()
            assertTrue(historyVm.uiState.value.transactions.isEmpty())

            historyVm.onStatusFilterChange(TransactionStatusFilter.FAILED)
            historyVm.onSearchQueryChange("support")
            advanceUntilIdle()
            assertEquals(listOf(t2.id), historyVm.uiState.value.transactions.map { it.id })
        }

    private class InMemoryTransactionDao : SimulatedTransactionDao {
        private val recordsFlow = MutableStateFlow<List<SimulatedTransactionEntity>>(emptyList())

        override suspend fun insertTransaction(transaction: SimulatedTransactionEntity) {
            recordsFlow.value = listOf(transaction) + recordsFlow.value
        }

        override suspend fun insertTransactions(transactions: List<SimulatedTransactionEntity>) {
            val existingIds = recordsFlow.value.map { it.id }.toSet()
            val fresh = transactions.filterNot { it.id in existingIds }
            recordsFlow.value = fresh + recordsFlow.value
        }

        override suspend fun deleteAllTransactions(): Int {
            val removed = recordsFlow.value.size
            recordsFlow.value = emptyList()
            return removed
        }

        override fun observeAllTransactions(): Flow<List<SimulatedTransactionEntity>> =
            recordsFlow.map { list -> list.sortedByDescending { it.timestampMillis } }

        override suspend fun getAllTransactionsOnce(): List<SimulatedTransactionEntity> =
            recordsFlow.value.sortedByDescending { it.timestampMillis }

        override suspend fun getTransactionById(transactionId: String): SimulatedTransactionEntity? =
            recordsFlow.value.firstOrNull { it.id == transactionId }

        override fun observeTransactionById(transactionId: String): Flow<SimulatedTransactionEntity?> =
            recordsFlow.map { list -> list.firstOrNull { it.id == transactionId } }

        override fun observeTransactionsByStatus(status: String): Flow<List<SimulatedTransactionEntity>> =
            recordsFlow.map { list ->
                list.filter { it.status == status }.sortedByDescending { it.timestampMillis }
            }

        override fun searchTransactions(query: String): Flow<List<SimulatedTransactionEntity>> =
            recordsFlow

        override fun observeValidTotalPaise(): Flow<Long> =
            recordsFlow.map { list ->
                list.filter { it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS.name && it.amountPaise > 0L }
                    .sumOf { it.amountPaise }
            }

        override suspend fun getValidTotalPaise(): Long =
            recordsFlow.value
                .filter { it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS.name && it.amountPaise > 0L }
                .sumOf { it.amountPaise }

        fun count(): Int = recordsFlow.value.size
    }
}
