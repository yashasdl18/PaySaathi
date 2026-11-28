package com.paysaathi.app.data.repository

import com.paysaathi.app.data.local.SimulatedTransactionDao
import com.paysaathi.app.data.local.toDomainModel
import com.paysaathi.app.data.local.toEntity
import com.paysaathi.app.domain.model.DashboardTransactionStats
import com.paysaathi.app.domain.model.SimulatedPaymentRequest
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.model.SimulatedTransactionType
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Repository for locally simulated UPI transactions stored in Room.
 * Strictly offline and local-only: never contacts any payment gateway, bank API, or external app.
 */
class TransactionRepository(
    private val transactionDao: SimulatedTransactionDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val idGenerator: () -> String = { UUID.randomUUID().toString().replace("-", "").take(8).uppercase() },
) {

    fun observeAllTransactions(): Flow<List<SimulatedTransaction>> =
        transactionDao.observeAllTransactions().map { entities ->
            entities.map { it.toDomainModel() }
        }

    fun observeDashboardStats(recentLimit: Int = 3): Flow<DashboardTransactionStats> =
        observeAllTransactions().map { transactions ->
            val successfulTxns = transactions.filter {
                it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS && it.amountPaise > 0L
            }
            val failedCount = transactions.count {
                it.status == SimulatedTransactionStatus.SIMULATED_FAILED
            }
            DashboardTransactionStats(
                totalCount = transactions.size,
                successCount = successfulTxns.size,
                failedCount = failedCount,
                successfulTotalPaise = successfulTxns.sumOf { it.amountPaise },
                recentTransactions = transactions.take(recentLimit),
            )
        }

    fun observeTransactionsByStatus(status: SimulatedTransactionStatus): Flow<List<SimulatedTransaction>> =
        transactionDao.observeTransactionsByStatus(status.name).map { entities ->
            entities.map { it.toDomainModel() }
        }

    fun searchTransactions(query: String): Flow<List<SimulatedTransaction>> =
        transactionDao.searchTransactions(query.trim()).map { entities ->
            entities.map { it.toDomainModel() }
        }

    fun observeValidTotalPaise(): Flow<Long> = transactionDao.observeValidTotalPaise()

    suspend fun getValidTotalPaise(): Long = withContext(ioDispatcher) {
        transactionDao.getValidTotalPaise()
    }

    suspend fun getAllTransactionsOnce(): List<SimulatedTransaction> = withContext(ioDispatcher) {
        transactionDao.getAllTransactionsOnce().map { it.toDomainModel() }
    }

    suspend fun getTransactionById(transactionId: String): SimulatedTransaction? = withContext(ioDispatcher) {
        transactionDao.getTransactionById(transactionId)?.toDomainModel()
    }

    fun observeTransactionById(transactionId: String): Flow<SimulatedTransaction?> =
        transactionDao.observeTransactionById(transactionId).map { it?.toDomainModel() }

    /**
     * Simulates an offline local payment attempt after a short coroutine delay and records the
     * DEMO transaction in Room. Never transfers money or launches external payment apps.
     */
    suspend fun simulateAndRecordPayment(
        request: SimulatedPaymentRequest,
        processingDelayMillis: Long = DEFAULT_SIMULATION_DELAY_MS,
    ): SimulatedTransaction = withContext(ioDispatcher) {
        require(request.recipientUpiId.isNotBlank()) { "Recipient UPI ID cannot be blank." }
        require(
            request.amountPaise in 1L..PaymentAmountValidator.MAX_SIMULATED_AMOUNT_PAISE
        ) {
            "Simulated amount must be between ₹0.01 and ₹1,00,000.00."
        }

        if (processingDelayMillis > 0L) {
            delay(processingDelayMillis)
        }

        val timestamp = timeProvider()
        val suffix = idGenerator()
        val localTxnId = "PS-DEMO-$timestamp-$suffix"
        val demoRef = "PSREF-$suffix"

        val status = if (request.simulateFailure) {
            SimulatedTransactionStatus.SIMULATED_FAILED
        } else {
            SimulatedTransactionStatus.SIMULATED_SUCCESS
        }

        val failureReason = if (request.simulateFailure) {
            "Simulated payment failure for demo testing. No real money was transferred."
        } else {
            null
        }

        val record = SimulatedTransaction(
            id = localTxnId,
            recipientName = request.recipientName?.trim()?.ifEmpty { null },
            recipientUpiId = request.recipientUpiId.trim(),
            amountPaise = request.amountPaise,
            currency = request.currency.ifBlank { "INR" },
            transactionNote = request.transactionNote?.trim()?.ifEmpty { null },
            merchantCode = request.merchantCode?.trim()?.ifEmpty { null },
            qrTransactionRef = request.qrTransactionRef?.trim()?.ifEmpty { null },
            paySathiDemoRef = demoRef,
            timestampMillis = timestamp,
            status = status,
            transactionType = SimulatedTransactionType.SIMULATED_PAYMENT,
            paymentMethod = "DEMO",
            isDemo = true,
            failureReason = failureReason,
            safetyRiskLevel = request.safetyRiskLevel,
            safetyRiskScore = request.safetyRiskScore,
            safetyWarningSummary = request.safetyWarningSummary,
        )

        transactionDao.insertTransaction(record.toEntity())
        record
    }

    suspend fun clearAllTransactions(): Int = withContext(ioDispatcher) {
        transactionDao.deleteAllTransactions()
    }

    /**
     * Development/demo utility for generating clearly-labeled DEMO transactions on explicit user request.
     * Never runs automatically on app launch and never performs real payments.
     */
    suspend fun generateSampleDemoTransactions(
        mode: DemoSampleGenerationMode,
    ): List<SimulatedTransaction> = withContext(ioDispatcher) {
        val now = timeProvider()
        val dayMillis = 24L * 60L * 60L * 1000L

        val templates = when (mode) {
            DemoSampleGenerationMode.SMALL_SAMPLE_SET -> listOf(
                SampleTemplate(
                    recipientName = "Shanti Medical Store",
                    recipientUpiId = "shantimedical@okaxis",
                    amountPaise = 42500L, // ₹425.00
                    note = "Prescription medicines (Demo)",
                    merchantCode = "5912",
                    simulateFailure = false,
                    daysAgo = 0,
                ),
                SampleTemplate(
                    recipientName = "Annapurna Kirana",
                    recipientUpiId = "annapurna@okicici",
                    amountPaise = 18550L, // ₹185.50
                    note = "Monthly groceries (Demo)",
                    merchantCode = "5411",
                    simulateFailure = false,
                    daysAgo = 1,
                ),
                SampleTemplate(
                    recipientName = "Metro Electronics",
                    recipientUpiId = "metroelec@hdfcbank",
                    amountPaise = 1450000L, // ₹14,500.00 -> Caution
                    note = "Home appliance order",
                    merchantCode = "5732",
                    simulateFailure = false,
                    daysAgo = 2,
                ),
                SampleTemplate(
                    recipientName = "Bank Customer Care",
                    recipientUpiId = "refund.support@upi",
                    amountPaise = 6200000L, // ₹62,000.00 -> High Risk
                    note = "Urgent OTP KYC refund verification",
                    merchantCode = null,
                    simulateFailure = true,
                    daysAgo = 4,
                ),
                SampleTemplate(
                    recipientName = "City Book Depot",
                    recipientUpiId = "citybooks@sbi",
                    amountPaise = 65000L, // ₹650.00
                    note = "Stationery (Demo)",
                    merchantCode = "5942",
                    simulateFailure = true,
                    daysAgo = 6,
                ),
                SampleTemplate(
                    recipientName = "Green Valley Dairy",
                    recipientUpiId = "greenvalley@ybl",
                    amountPaise = 9500L, // ₹95.00
                    note = "Fresh milk (Demo)",
                    merchantCode = "5451",
                    simulateFailure = false,
                    daysAgo = 10,
                ),
            )

            DemoSampleGenerationMode.SUCCESSFUL_ONLY -> listOf(
                SampleTemplate(
                    recipientName = "Asha Pharmacy",
                    recipientUpiId = "ashapharm@okaxis",
                    amountPaise = 31000L,
                    note = "Health checkup (Demo)",
                    merchantCode = "5912",
                    simulateFailure = false,
                    daysAgo = 0,
                ),
                SampleTemplate(
                    recipientName = "Surya Fruits",
                    recipientUpiId = "suryafruits@ybl",
                    amountPaise = 24000L,
                    note = "Fruits basket (Demo)",
                    merchantCode = "5499",
                    simulateFailure = false,
                    daysAgo = 2,
                ),
                SampleTemplate(
                    recipientName = "Bharat Opticals",
                    recipientUpiId = "bharatopticals@sbi",
                    amountPaise = 180000L,
                    note = "Reading glasses (Demo)",
                    merchantCode = "8043",
                    simulateFailure = false,
                    daysAgo = 5,
                ),
            )

            DemoSampleGenerationMode.FAILED_ONLY -> listOf(
                SampleTemplate(
                    recipientName = "Sample Telecom Bill",
                    recipientUpiId = "telecomdemo@icici",
                    amountPaise = 79900L,
                    note = "Simulated failed bill payment",
                    merchantCode = "4814",
                    simulateFailure = true,
                    daysAgo = 0,
                ),
                SampleTemplate(
                    recipientName = "Helpdesk Agent",
                    recipientUpiId = "helpdesk@upi",
                    amountPaise = 5500000L,
                    note = "Urgent account blocked pay PIN",
                    merchantCode = null,
                    simulateFailure = true,
                    daysAgo = 3,
                ),
            )

            DemoSampleGenerationMode.RISK_SPECTRUM -> listOf(
                SampleTemplate(
                    recipientName = "Seva Clinic",
                    recipientUpiId = "sevaclinic@okaxis",
                    amountPaise = 50000L,
                    note = "Consultation (Low Risk Demo)",
                    merchantCode = "8011",
                    simulateFailure = false,
                    daysAgo = 1,
                ),
                SampleTemplate(
                    recipientName = "Heritage Furniture",
                    recipientUpiId = "heritage@hdfcbank",
                    amountPaise = 1850000L,
                    note = "Advance booking (Caution Demo)",
                    merchantCode = "5712",
                    simulateFailure = false,
                    daysAgo = 3,
                ),
                SampleTemplate(
                    recipientName = "Prize Claim Desk",
                    recipientUpiId = "lottery.refund@upi",
                    amountPaise = 7500000L,
                    note = "Urgent lottery prize claim share OTP",
                    merchantCode = null,
                    simulateFailure = true,
                    daysAgo = 5,
                ),
            )
        }

        val created = templates.mapIndexed { idx, tpl ->
            val ts = (now - tpl.daysAgo * dayMillis - idx * 60_000L).coerceAtLeast(1L)
            val suffix = idGenerator()
            val qrDetails = com.paysaathi.app.domain.upi.UpiPaymentDetails(
                payeeUpiId = tpl.recipientUpiId,
                payeeName = tpl.recipientName,
                amount = java.math.BigDecimal(tpl.amountPaise).movePointLeft(2).toPlainString(),
                currency = "INR",
                transactionNote = tpl.note,
                merchantCode = tpl.merchantCode,
                transactionRef = "QR$suffix",
            )
            val safety = com.paysaathi.app.domain.safety.QrSafetyAnalyzer.analyze(
                details = qrDetails,
                enteredAmountPaise = tpl.amountPaise,
            )
            val status = if (tpl.simulateFailure) {
                SimulatedTransactionStatus.SIMULATED_FAILED
            } else {
                SimulatedTransactionStatus.SIMULATED_SUCCESS
            }
            SimulatedTransaction(
                id = "PS-DEMO-$ts-$suffix",
                recipientName = tpl.recipientName,
                recipientUpiId = tpl.recipientUpiId,
                amountPaise = tpl.amountPaise,
                currency = "INR",
                transactionNote = tpl.note,
                merchantCode = tpl.merchantCode,
                qrTransactionRef = "QR$suffix",
                paySathiDemoRef = "PSREF-$suffix",
                timestampMillis = ts,
                status = status,
                transactionType = SimulatedTransactionType.SIMULATED_PAYMENT,
                paymentMethod = "DEMO",
                isDemo = true,
                failureReason = if (tpl.simulateFailure) {
                    "Simulated demo failure sample. No real money was transferred."
                } else {
                    null
                },
                safetyRiskLevel = safety.riskLevel,
                safetyRiskScore = safety.riskScore,
                safetyWarningSummary = safety.warningSummary,
            )
        }

        transactionDao.insertTransactions(created.map { it.toEntity() })
        created
    }

    private data class SampleTemplate(
        val recipientName: String,
        val recipientUpiId: String,
        val amountPaise: Long,
        val note: String,
        val merchantCode: String?,
        val simulateFailure: Boolean,
        val daysAgo: Int,
    )

    companion object {
        const val DEFAULT_SIMULATION_DELAY_MS = 1400L
    }
}

enum class DemoSampleGenerationMode(val label: String, val description: String) {
    SMALL_SAMPLE_SET("Sample Set (6)", "Mixed success, failure & risk levels across recent days"),
    SUCCESSFUL_ONLY("Successful (3)", "3 simulated successful payments"),
    FAILED_ONLY("Failed (2)", "2 simulated failed payments"),
    RISK_SPECTRUM("Risk Levels (3)", "1 Low Risk, 1 Caution, and 1 High Risk sample"),
}
