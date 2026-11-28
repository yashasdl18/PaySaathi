package com.paysaathi.app

import com.paysaathi.app.data.local.SimulatedTransactionDao
import com.paysaathi.app.data.local.SimulatedTransactionEntity
import com.paysaathi.app.data.repository.DemoSampleGenerationMode
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.export.InsightsReportExporter
import com.paysaathi.app.domain.export.TransactionCsvExporter
import com.paysaathi.app.domain.insights.InsightsTimePeriod
import com.paysaathi.app.domain.insights.TransactionInsightsCalculator
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.ui.history.HistoryViewModel
import com.paysaathi.app.ui.history.TransactionAmountFilter
import com.paysaathi.app.ui.history.TransactionDateFilter
import com.paysaathi.app.ui.history.TransactionRiskFilter
import com.paysaathi.app.ui.history.TransactionSortOrder
import com.paysaathi.app.ui.history.TransactionStatusFilter
import com.paysaathi.app.ui.insights.InsightsViewModel
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Phase9InsightsExportDemoTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDao: Phase9FakeTransactionDao
    private lateinit var repository: TransactionRepository

    // Fixed reference timestamp: 2026-04-18 14:00:00 local time
    private val referenceNowMillis: Long = Calendar.getInstance().apply {
        set(2026, Calendar.APRIL, 18, 14, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private val dayMillis = 24L * 60L * 60L * 1000L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = Phase9FakeTransactionDao()
        var seq = 0
        repository = TransactionRepository(
            transactionDao = fakeDao,
            ioDispatcher = testDispatcher,
            timeProvider = { referenceNowMillis },
            idGenerator = {
                seq += 1
                "P9TEST$seq"
            },
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun sampleTxn(
        id: String,
        name: String? = "Demo Merchant",
        upiId: String = "merchant@okaxis",
        amountPaise: Long = 25000L,
        status: SimulatedTransactionStatus = SimulatedTransactionStatus.SIMULATED_SUCCESS,
        riskLevel: QrRiskLevel? = QrRiskLevel.LOW_RISK_INDICATORS,
        riskScore: Int? = 0,
        note: String? = null,
        warningSummary: String? = null,
        daysAgo: Int = 0,
    ): SimulatedTransaction = SimulatedTransaction(
        id = id,
        paySathiDemoRef = "PSREF-$id",
        recipientName = name,
        recipientUpiId = upiId,
        amountPaise = amountPaise,
        currency = "INR",
        transactionNote = note,
        timestampMillis = referenceNowMillis - daysAgo * dayMillis,
        status = status,
        safetyRiskLevel = riskLevel,
        safetyRiskScore = riskScore,
        safetyWarningSummary = warningSummary,
    )

    @Test
    fun insightsCalculator_computesAccurateTotalsPercentagesRisksAndPeriods() {
        val txns = listOf(
            sampleTxn(
                id = "TXN-TODAY-OK",
                amountPaise = 40000L, // ₹400
                status = SimulatedTransactionStatus.SIMULATED_SUCCESS,
                riskLevel = QrRiskLevel.LOW_RISK_INDICATORS,
                daysAgo = 0,
            ),
            sampleTxn(
                id = "TXN-3D-OK",
                amountPaise = 60000L, // ₹600
                status = SimulatedTransactionStatus.SIMULATED_SUCCESS,
                riskLevel = QrRiskLevel.CAUTION,
                daysAgo = 3,
            ),
            sampleTxn(
                id = "TXN-5D-FAIL",
                amountPaise = 200000L, // ₹2,000 failed -> excluded from simulated amount sum
                status = SimulatedTransactionStatus.SIMULATED_FAILED,
                riskLevel = QrRiskLevel.HIGH_RISK,
                daysAgo = 5,
            ),
            sampleTxn(
                id = "TXN-20D-OK",
                amountPaise = 100000L, // ₹1,000 (March 29, outside Last 7 Days & This Month April 1..18)
                status = SimulatedTransactionStatus.SIMULATED_SUCCESS,
                riskLevel = QrRiskLevel.LOW_RISK_INDICATORS,
                daysAgo = 20,
            ),
            sampleTxn(
                id = "TXN-45D-FAIL",
                amountPaise = 50000L, // Outside Last 30 Days
                status = SimulatedTransactionStatus.SIMULATED_FAILED,
                riskLevel = null,
                daysAgo = 45,
            ),
        )

        val allTime = TransactionInsightsCalculator.calculate(txns, InsightsTimePeriod.ALL_TIME, referenceNowMillis)
        assertEquals(5, allTime.totalCount)
        assertEquals(3, allTime.successCount)
        assertEquals(2, allTime.failedCount)
        assertEquals(200_000L, allTime.totalSimulatedAmountPaise) // ₹2,000.00
        assertEquals(66_666L, allTime.averageSimulatedAmountPaise) // 200000 / 3
        assertEquals(60f, allTime.successPercentage, 0.01f)
        assertEquals(40f, allTime.failurePercentage, 0.01f)
        assertEquals(2, allTime.lowRiskCount)
        assertEquals(1, allTime.cautionRiskCount)
        assertEquals(1, allTime.highRiskCount)
        assertEquals(1, allTime.unclassifiedRiskCount)
        assertEquals(5, allTime.dailySeries.size)
        assertTrue(allTime.dailySeries.zipWithNext().all { (a, b) -> a.dayStartMillis <= b.dayStartMillis })

        val last7 = TransactionInsightsCalculator.calculate(txns, InsightsTimePeriod.LAST_7_DAYS, referenceNowMillis)
        assertEquals(3, last7.totalCount)
        assertEquals(2, last7.successCount)
        assertEquals(1, last7.failedCount)
        assertEquals(100_000L, last7.totalSimulatedAmountPaise) // ₹1,000.00
        assertEquals(50_000L, last7.averageSimulatedAmountPaise)

        val last30 = TransactionInsightsCalculator.calculate(txns, InsightsTimePeriod.LAST_30_DAYS, referenceNowMillis)
        assertEquals(4, last30.totalCount)
        assertEquals(3, last30.successCount)

        val thisMonth = TransactionInsightsCalculator.calculate(txns, InsightsTimePeriod.THIS_MONTH, referenceNowMillis)
        assertEquals(3, thisMonth.totalCount) // April 18, April 15, April 13

        val empty = TransactionInsightsCalculator.calculate(emptyList(), InsightsTimePeriod.ALL_TIME, referenceNowMillis)
        assertEquals(0, empty.totalCount)
        assertEquals(0L, empty.totalSimulatedAmountPaise)
        assertEquals(0f, empty.successPercentage, 0.01f)
        assertTrue(empty.dailySeries.isEmpty())
    }

    @Test
    fun insightsViewModel_updatesWhenPeriodSelectedAndRepositoryChanges() = runTest(testDispatcher) {
        val viewModel = InsightsViewModel(repository, timeProvider = { referenceNowMillis })
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.insights.totalCount)

        repository.generateSampleDemoTransactions(DemoSampleGenerationMode.SMALL_SAMPLE_SET)
        advanceUntilIdle()

        assertEquals(6, viewModel.uiState.value.insights.totalCount)
        assertEquals(InsightsTimePeriod.ALL_TIME, viewModel.uiState.value.selectedPeriod)

        viewModel.selectPeriod(InsightsTimePeriod.LAST_7_DAYS)
        advanceUntilIdle()
        assertEquals(InsightsTimePeriod.LAST_7_DAYS, viewModel.uiState.value.selectedPeriod)
        assertEquals(5, viewModel.uiState.value.insights.totalCount) // 1 sample is 10 days ago

        repository.clearAllTransactions()
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.insights.totalCount)

        collectJob.cancel()
    }

    @Test
    fun historyViewModel_supportsDateAmountSortNoteSearchAndReset() = runTest(testDispatcher) {
        val records = listOf(
            sampleTxn(
                id = "TXN-1",
                name = "Asha Dairy",
                upiId = "asha@okaxis",
                amountPaise = 20000L, // ₹200 (UP_TO_500)
                status = SimulatedTransactionStatus.SIMULATED_SUCCESS,
                riskLevel = QrRiskLevel.LOW_RISK_INDICATORS,
                note = "Morning milk delivery",
                daysAgo = 0,
            ),
            sampleTxn(
                id = "TXN-2",
                name = "Metro Store",
                upiId = "metro@icici",
                amountPaise = 250000L, // ₹2,500 (FROM_501_TO_10000)
                status = SimulatedTransactionStatus.SIMULATED_SUCCESS,
                riskLevel = QrRiskLevel.CAUTION,
                note = "Kitchen mixer",
                daysAgo = 4,
            ),
            sampleTxn(
                id = "TXN-3",
                name = "Prize Desk",
                upiId = "prize@upi",
                amountPaise = 6500000L, // ₹65,000 (ABOVE_10000)
                status = SimulatedTransactionStatus.SIMULATED_FAILED,
                riskLevel = QrRiskLevel.HIGH_RISK,
                note = "Urgent lottery claim",
                daysAgo = 15,
            ),
        )
        records.forEach { txn ->
            fakeDao.insertTransaction(
                SimulatedTransactionEntity(
                    id = txn.id,
                    recipientName = txn.recipientName,
                    recipientUpiId = txn.recipientUpiId,
                    amountPaise = txn.amountPaise,
                    currency = txn.currency,
                    transactionNote = txn.transactionNote,
                    merchantCode = txn.merchantCode,
                    qrTransactionRef = txn.qrTransactionRef,
                    paySathiDemoRef = txn.paySathiDemoRef,
                    timestampMillis = txn.timestampMillis,
                    status = txn.status.name,
                    transactionType = txn.transactionType.name,
                    paymentMethod = txn.paymentMethod,
                    isDemo = txn.isDemo,
                    failureReason = txn.failureReason,
                    safetyRiskLevel = txn.safetyRiskLevel?.name,
                    safetyRiskScore = txn.safetyRiskScore,
                    safetyWarningSummary = txn.safetyWarningSummary,
                )
            )
        }

        val viewModel = HistoryViewModel(repository, timeProvider = { referenceNowMillis })
        advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.allTransactions.size)
        assertFalse(viewModel.uiState.value.hasActiveFilters)

        // Note search
        viewModel.onSearchQueryChange("milk")
        advanceUntilIdle()
        assertEquals(listOf("TXN-1"), viewModel.uiState.value.transactions.map { it.id })
        assertTrue(viewModel.uiState.value.hasActiveFilters)

        viewModel.clearFilters()
        advanceUntilIdle()

        // Date filter: TODAY
        viewModel.onDateFilterChange(TransactionDateFilter.TODAY)
        advanceUntilIdle()
        assertEquals(listOf("TXN-1"), viewModel.uiState.value.transactions.map { it.id })

        // Date filter: LAST_7_DAYS + Amount filter: FROM_501_TO_10000
        viewModel.onDateFilterChange(TransactionDateFilter.LAST_7_DAYS)
        viewModel.onAmountFilterChange(TransactionAmountFilter.FROM_501_TO_10000)
        advanceUntilIdle()
        assertEquals(listOf("TXN-2"), viewModel.uiState.value.transactions.map { it.id })

        // Reset filters and check sort orders
        viewModel.clearFilters()
        advanceUntilIdle()
        assertEquals(listOf("TXN-1", "TXN-2", "TXN-3"), viewModel.uiState.value.transactions.map { it.id })

        viewModel.onSortOrderChange(TransactionSortOrder.OLDEST)
        advanceUntilIdle()
        assertEquals(listOf("TXN-3", "TXN-2", "TXN-1"), viewModel.uiState.value.transactions.map { it.id })

        viewModel.onSortOrderChange(TransactionSortOrder.AMOUNT_HIGH)
        advanceUntilIdle()
        assertEquals(listOf("TXN-3", "TXN-2", "TXN-1"), viewModel.uiState.value.transactions.map { it.id })

        viewModel.onSortOrderChange(TransactionSortOrder.AMOUNT_LOW)
        advanceUntilIdle()
        assertEquals(listOf("TXN-1", "TXN-2", "TXN-3"), viewModel.uiState.value.transactions.map { it.id })

        // Combined status + risk + amount
        viewModel.onStatusFilterChange(TransactionStatusFilter.FAILED)
        viewModel.onRiskFilterChange(TransactionRiskFilter.HIGH_RISK)
        viewModel.onAmountFilterChange(TransactionAmountFilter.ABOVE_10000)
        advanceUntilIdle()
        assertEquals(listOf("TXN-3"), viewModel.uiState.value.transactions.map { it.id })

        viewModel.clearFilters()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.hasActiveFilters)
        assertEquals(3, viewModel.uiState.value.transactions.size)
    }

    @Test
    fun csvExporter_formatsCorrectly_escapesRfc4180_andExcludesAuthData() {
        // Empty dataset exports headers cleanly
        val emptyCsv = TransactionCsvExporter.exportToCsv(emptyList())
        val emptyLines = emptyCsv.trim().lines()
        assertEquals(1, emptyLines.size)
        assertTrue(emptyLines[0].contains("Transaction ID"))
        assertTrue(emptyLines[0].contains("Mode"))

        val trickyTxn = sampleTxn(
            id = "TXN-CSV-1",
            name = "Shree \"Ganesh\", Kirana",
            upiId = "ganesh@okaxis",
            amountPaise = 12345L, // 123.45
            note = "Tea, sugar\nand \"biscuits\"",
            warningSummary = "Warning A; Warning B",
            riskLevel = QrRiskLevel.CAUTION,
            riskScore = 25,
        )

        val csv = TransactionCsvExporter.exportToCsv(listOf(trickyTxn))
        assertTrue(csv.contains("\"Shree \"\"Ganesh\"\", Kirana\""))
        assertTrue(csv.contains("\"Tea, sugar\nand \"\"biscuits\"\"\""))
        assertTrue(csv.contains("123.45"))
        assertTrue(csv.contains("SIMULATED_SUCCESS (DEMO)"))
        assertTrue(csv.contains("DEMO_SIMULATION_ONLY"))

        // Security check: no password or auth keywords leaked
        assertFalse(csv.contains("passwordHash"))
        assertFalse(csv.contains("passwordSalt"))
        assertFalse(csv.contains("session"))

        val suggested = TransactionCsvExporter.buildSuggestedFilename(referenceNowMillis)
        assertTrue(suggested.startsWith("paysathi_demo_transactions_"))
        assertTrue(suggested.endsWith(".csv"))
    }

    @Test
    fun insightsReportExporter_includesDemoBannerMetricsAndDisclaimer() {
        val txns = listOf(
            sampleTxn(id = "R1", amountPaise = 100000L, riskLevel = QrRiskLevel.LOW_RISK_INDICATORS),
            sampleTxn(
                id = "R2",
                amountPaise = 50000L,
                status = SimulatedTransactionStatus.SIMULATED_FAILED,
                riskLevel = QrRiskLevel.HIGH_RISK,
            ),
        )
        val insights = TransactionInsightsCalculator.calculate(txns, InsightsTimePeriod.LAST_7_DAYS, referenceNowMillis)
        val text = InsightsReportExporter.exportToPlainText(insights, referenceNowMillis)

        assertTrue(text.contains("PaySathi Demo Report — No real money transactions were performed."))
        assertTrue(text.contains("Selected Reporting Period: Last 7 Days"))
        assertTrue(text.contains("Total Simulated Transactions: 2"))
        assertTrue(text.contains("Simulated Successful Count: 1 (50.0%)"))
        assertTrue(text.contains("Simulated Failed Count: 1 (50.0%)"))
        assertTrue(text.contains("Low Risk Indicators: 1"))
        assertTrue(text.contains("High Risk: 1"))
        assertTrue(text.contains(InsightsReportExporter.DISCLAIMER_TEXT))
        assertTrue(InsightsReportExporter.buildSuggestedFilename("pdf", referenceNowMillis).endsWith(".pdf"))
    }

    @Test
    fun repository_demoSampleGeneratorAndClear_workAcrossAllModes() = runTest(testDispatcher) {
        val sampleSet = repository.generateSampleDemoTransactions(DemoSampleGenerationMode.SMALL_SAMPLE_SET)
        assertEquals(6, sampleSet.size)
        assertTrue(sampleSet.all { it.isDemo && it.paymentMethod == "DEMO" })
        assertEquals(6, repository.getAllTransactionsOnce().size)

        val deleted = repository.clearAllTransactions()
        assertEquals(6, deleted)
        assertEquals(0, repository.getAllTransactionsOnce().size)

        val successOnly = repository.generateSampleDemoTransactions(DemoSampleGenerationMode.SUCCESSFUL_ONLY)
        assertEquals(3, successOnly.size)
        assertTrue(successOnly.all { it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS })

        val failedOnly = repository.generateSampleDemoTransactions(DemoSampleGenerationMode.FAILED_ONLY)
        assertEquals(2, failedOnly.size)
        assertTrue(failedOnly.all { it.status == SimulatedTransactionStatus.SIMULATED_FAILED })

        val spectrum = repository.generateSampleDemoTransactions(DemoSampleGenerationMode.RISK_SPECTRUM)
        assertEquals(3, spectrum.size)
        assertTrue(spectrum.any { it.safetyRiskLevel == QrRiskLevel.LOW_RISK_INDICATORS })
        assertTrue(spectrum.any { it.safetyRiskLevel == QrRiskLevel.CAUTION })
        assertTrue(spectrum.any { it.safetyRiskLevel == QrRiskLevel.HIGH_RISK })
    }
}

private class Phase9FakeTransactionDao : SimulatedTransactionDao {
    private val items = MutableStateFlow<List<SimulatedTransactionEntity>>(emptyList())

    override suspend fun insertTransaction(transaction: SimulatedTransactionEntity) {
        items.value = items.value.filterNot { it.id == transaction.id } + transaction
    }

    override suspend fun insertTransactions(transactions: List<SimulatedTransactionEntity>) {
        val incomingIds = transactions.map { it.id }.toSet()
        items.value = items.value.filterNot { it.id in incomingIds } + transactions
    }

    override suspend fun deleteAllTransactions(): Int {
        val count = items.value.size
        items.value = emptyList()
        return count
    }

    override fun observeAllTransactions(): Flow<List<SimulatedTransactionEntity>> =
        items.map { list -> list.sortedByDescending { it.timestampMillis } }

    override suspend fun getAllTransactionsOnce(): List<SimulatedTransactionEntity> =
        items.value.sortedByDescending { it.timestampMillis }

    override fun observeTransactionsByStatus(status: String): Flow<List<SimulatedTransactionEntity>> =
        items.map { list ->
            list.filter { it.status == status }.sortedByDescending { it.timestampMillis }
        }

    override fun searchTransactions(query: String): Flow<List<SimulatedTransactionEntity>> =
        items.map { list ->
            val q = query.lowercase()
            list.filter {
                (it.recipientName?.lowercase()?.contains(q) == true) ||
                    it.recipientUpiId.lowercase().contains(q) ||
                    it.id.lowercase().contains(q) ||
                    it.paySathiDemoRef.lowercase().contains(q)
            }.sortedByDescending { it.timestampMillis }
        }

    override suspend fun getTransactionById(transactionId: String): SimulatedTransactionEntity? =
        items.value.firstOrNull { it.id == transactionId }

    override fun observeTransactionById(transactionId: String): Flow<SimulatedTransactionEntity?> =
        items.map { list -> list.firstOrNull { it.id == transactionId } }

    override fun observeValidTotalPaise(): Flow<Long> =
        items.map { list ->
            list.filter { it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS.name && it.amountPaise > 0L }
                .sumOf { it.amountPaise }
        }

    override suspend fun getValidTotalPaise(): Long =
        items.value
            .filter { it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS.name && it.amountPaise > 0L }
            .sumOf { it.amountPaise }
}
