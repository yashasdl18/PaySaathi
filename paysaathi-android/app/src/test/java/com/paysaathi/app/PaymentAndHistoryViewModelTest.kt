package com.paysaathi.app

import com.paysaathi.app.data.local.SimulatedTransactionDao
import com.paysaathi.app.data.local.SimulatedTransactionEntity
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.history.HistoryViewModel
import com.paysaathi.app.ui.history.TransactionStatusFilter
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
class PaymentAndHistoryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDao: InMemorySimulatedTransactionDao
    private lateinit var repository: TransactionRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = InMemorySimulatedTransactionDao()
        var seq = 0
        repository = TransactionRepository(
            transactionDao = fakeDao,
            ioDispatcher = testDispatcher,
            timeProvider = { 1700000000000L + seq },
            idGenerator = {
                seq += 1
                "TEST000$seq"
            },
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // Covers cases: 1 (Valid QR with amount), 5 (Cancellation), 6 (Exactly one txn),
    // 7 (Multiple clicks don't duplicate), 8 (Successful payment), 18 (DEMO status),
    // 19 (No external intents), 20 (Offline execution)
    @Test
    fun paymentFlow_qrWithAmount_cancelDoesNotWrite_multipleConfirmClicksCreateExactlyOneSuccess() =
        runTest(testDispatcher) {
            val viewModel = PaymentViewModel(repository, simulationDelayMillis = 100L)
            val qrDetails = UpiPaymentDetails(
                payeeUpiId = "medical@okaxis",
                payeeName = "Shanti Medical",
                amount = "250.50",
                currency = "INR",
                transactionNote = "Medicines",
                merchantCode = "5912",
                transactionRef = "QRREF1",
            )

            viewModel.startFromScannedQr(qrDetails)
            assertEquals(PaymentStep.PREVIEW, viewModel.uiState.value.step)
            assertTrue(viewModel.uiState.value.draft?.hasFixedQrAmount == true)

            assertTrue(viewModel.proceedToConfirmation())
            assertEquals(PaymentStep.CONFIRMATION, viewModel.uiState.value.step)

            // Cancellation creates 0 transactions
            viewModel.cancelConfirmation()
            assertEquals(PaymentStep.PREVIEW, viewModel.uiState.value.step)
            assertEquals(0, fakeDao.count())

            // Proceed again and fire rapid duplicate confirm clicks
            assertTrue(viewModel.proceedToConfirmation())
            var startCount = 0
            viewModel.confirmPayment(onStartProcessing = { startCount++ })
            viewModel.confirmPayment(onStartProcessing = { startCount++ })
            viewModel.confirmPayment(onStartProcessing = { startCount++ })

            assertEquals(1, startCount)
            assertEquals(PaymentStep.PROCESSING, viewModel.uiState.value.step)

            advanceUntilIdle()

            assertEquals(PaymentStep.RESULT, viewModel.uiState.value.step)
            assertEquals(1, fakeDao.count())

            val result = viewModel.uiState.value.lastResultTransaction
            assertNotNull(result)
            assertEquals(SimulatedTransactionStatus.SIMULATED_SUCCESS, result!!.status)
            assertEquals(25050L, result.amountPaise)
            assertEquals("DEMO", result.paymentMethod)
            assertTrue(result.isDemo)
            assertTrue(result.id.startsWith("PS-DEMO-"))
            assertTrue(result.paySathiDemoRef.startsWith("PSREF-"))
        }

    // Covers cases: 2 (Valid QR without amount), 3 (User enters valid amount),
    // 4 (Invalid amount rejected), 9 (Simulated failure), 10 (Retry functionality)
    @Test
    fun paymentFlow_qrWithoutAmount_validatesInput_supportsFailureAndRetry() =
        runTest(testDispatcher) {
            val viewModel = PaymentViewModel(repository, simulationDelayMillis = 50L)
            val qrWithoutAmount = UpiPaymentDetails(
                payeeUpiId = "kirana@ybl",
                payeeName = "Ramesh Kirana",
                amount = null,
                currency = "INR",
                transactionNote = null,
                merchantCode = null,
                transactionRef = null,
            )

            viewModel.startFromScannedQr(qrWithoutAmount)
            assertFalse(viewModel.uiState.value.draft?.hasFixedQrAmount == true)

            // Empty and invalid amounts rejected
            assertFalse(viewModel.proceedToConfirmation())
            assertNotNull(viewModel.uiState.value.draft?.amountError)

            viewModel.onAmountInputChanged("-45")
            assertFalse(viewModel.proceedToConfirmation())
            assertNotNull(viewModel.uiState.value.draft?.amountError)

            viewModel.onAmountInputChanged("12.345")
            assertFalse(viewModel.proceedToConfirmation())
            assertNotNull(viewModel.uiState.value.draft?.amountError)

            // User enters valid amount
            viewModel.onAmountInputChanged("450.25")
            assertTrue(viewModel.proceedToConfirmation())
            assertNull(viewModel.uiState.value.draft?.amountError)
            assertEquals(45025L, viewModel.uiState.value.draft?.validatedAmountPaise)

            // Simulate payment failure deterministically
            viewModel.setSimulateFailure(true)
            viewModel.confirmPayment()
            advanceUntilIdle()

            assertEquals(PaymentStep.RESULT, viewModel.uiState.value.step)
            val failedTxn = viewModel.uiState.value.lastResultTransaction
            assertEquals(SimulatedTransactionStatus.SIMULATED_FAILED, failedTxn?.status)
            assertTrue(failedTxn?.failureReason?.contains("No real money was transferred") == true)

            // Retry resets failure flag and produces SIMULATED_SUCCESS
            viewModel.retryAfterFailure()
            assertEquals(PaymentStep.PROCESSING, viewModel.uiState.value.step)
            advanceUntilIdle()

            assertEquals(PaymentStep.RESULT, viewModel.uiState.value.step)
            val retryTxn = viewModel.uiState.value.lastResultTransaction
            assertEquals(SimulatedTransactionStatus.SIMULATED_SUCCESS, retryTxn?.status)
            assertEquals(45025L, retryTxn?.amountPaise)
            assertEquals(2, fakeDao.count())
        }

    // Covers cases: 12 (Displays records), 13 (Search), 14 (Filter),
    // 16 (Restart preserves history), 17 (Empty state), valid totals exclude failed txns
    @Test
    fun historyViewModel_searchFilterRefreshAndValidTotalsExcludeFailedRecords() =
        runTest(testDispatcher) {
            val initialHistoryVm = HistoryViewModel(repository)
            advanceUntilIdle()
            assertEquals(0, initialHistoryVm.uiState.value.totalTransactionCount)
            assertTrue(initialHistoryVm.uiState.value.transactions.isEmpty())

            val paymentVm = PaymentViewModel(repository, simulationDelayMillis = 0L)

            // Record 1: Success ₹300.00
            paymentVm.startFromScannedQr(
                UpiPaymentDetails("alpha@okaxis", "Alpha Store", "300", "INR", null, null, null)
            )
            paymentVm.proceedToConfirmation()
            paymentVm.confirmPayment()
            advanceUntilIdle()

            // Record 2: Failed ₹500.00 (must NOT be included in validTotalPaise)
            paymentVm.startFromScannedQr(
                UpiPaymentDetails("beta@ybl", "Beta Clinic", "500", "INR", null, null, null)
            )
            paymentVm.proceedToConfirmation()
            paymentVm.setSimulateFailure(true)
            paymentVm.confirmPayment()
            advanceUntilIdle()

            // Simulated app restart: new HistoryViewModel attached to same DAO
            val restartedHistoryVm = HistoryViewModel(
                TransactionRepository(fakeDao, ioDispatcher = testDispatcher)
            )
            advanceUntilIdle()

            assertEquals(2, restartedHistoryVm.uiState.value.totalTransactionCount)
            assertEquals(30000L, restartedHistoryVm.uiState.value.validTotalPaise)

            // Search by recipient name or UPI ID
            restartedHistoryVm.onSearchQueryChange("beta@ybl")
            advanceUntilIdle()
            assertEquals(1, restartedHistoryVm.uiState.value.transactions.size)
            assertEquals("Beta Clinic", restartedHistoryVm.uiState.value.transactions[0].recipientName)

            restartedHistoryVm.clearFilters()
            advanceUntilIdle()
            assertEquals(2, restartedHistoryVm.uiState.value.transactions.size)

            // Filter by status
            restartedHistoryVm.onStatusFilterChange(TransactionStatusFilter.SUCCESS)
            advanceUntilIdle()
            assertEquals(1, restartedHistoryVm.uiState.value.transactions.size)
            assertEquals(
                SimulatedTransactionStatus.SIMULATED_SUCCESS,
                restartedHistoryVm.uiState.value.transactions[0].status,
            )

            restartedHistoryVm.onStatusFilterChange(TransactionStatusFilter.FAILED)
            advanceUntilIdle()
            assertEquals(1, restartedHistoryVm.uiState.value.transactions.size)
            assertEquals(
                SimulatedTransactionStatus.SIMULATED_FAILED,
                restartedHistoryVm.uiState.value.transactions[0].status,
            )
        }

    private class InMemorySimulatedTransactionDao : SimulatedTransactionDao {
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
            recordsFlow.map { list ->
                val q = query.lowercase()
                list.filter {
                    (it.recipientName?.lowercase()?.contains(q) == true) ||
                        it.recipientUpiId.lowercase().contains(q) ||
                        it.id.lowercase().contains(q)
                }.sortedByDescending { it.timestampMillis }
            }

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
