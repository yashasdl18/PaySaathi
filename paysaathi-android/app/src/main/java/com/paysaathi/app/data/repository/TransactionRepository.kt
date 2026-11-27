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

    companion object {
        const val DEFAULT_SIMULATION_DELAY_MS = 1400L
    }
}
