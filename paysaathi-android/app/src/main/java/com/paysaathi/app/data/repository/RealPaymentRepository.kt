package com.paysaathi.app.data.repository

import com.paysaathi.app.data.local.RealPaymentAttemptDao
import com.paysaathi.app.data.local.toDomainModel
import com.paysaathi.app.data.local.toEntity
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.payment.RealUpiReturnOutcome
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Room-backed repository strictly for real UPI payment initiation logs (`real_upi_attempts`).
 * Isolated from [TransactionRepository] (`simulated_transactions`) so real UPI attempts are
 * never mixed into simulated demo totals, charts, or demo exports.
 */
class RealPaymentRepository(
    private val realAttemptDao: RealPaymentAttemptDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val idGenerator: () -> String = { UUID.randomUUID().toString().replace("-", "").take(8).uppercase() },
) {

    fun observeAllAttempts(): Flow<List<RealPaymentAttempt>> =
        realAttemptDao.observeAllAttempts().map { entities ->
            entities.map { it.toDomainModel() }
        }

    fun observeAttemptById(attemptId: String): Flow<RealPaymentAttempt?> =
        realAttemptDao.observeAttemptById(attemptId).map { it?.toDomainModel() }

    suspend fun getAttemptById(attemptId: String): RealPaymentAttempt? = withContext(ioDispatcher) {
        realAttemptDao.getAttemptById(attemptId)?.toDomainModel()
    }

    suspend fun getAllAttemptsOnce(): List<RealPaymentAttempt> = withContext(ioDispatcher) {
        realAttemptDao.getAllAttemptsOnce().map { it.toDomainModel() }
    }

    fun generateNewPaySathiRef(): String = "PSUPI${idGenerator()}"

    suspend fun recordInitiatedAttempt(
        request: RealPaymentRequest,
        initialStatus: RealPaymentAttemptStatus = RealPaymentAttemptStatus.INITIATED,
        initialSummary: String? = null,
    ): RealPaymentAttempt = withContext(ioDispatcher) {
        val now = timeProvider()
        val suffix = idGenerator()
        val attemptId = "PS-REAL-$now-$suffix"

        val attempt = RealPaymentAttempt(
            id = attemptId,
            paySathiRef = request.paySathiRef,
            recipientName = request.payeeName,
            recipientUpiId = request.payeeUpiId,
            amountPaise = request.amountPaise,
            currency = request.currency,
            transactionNote = request.transactionNote,
            merchantCode = request.merchantCode,
            qrTransactionRef = request.transactionRef,
            timestampMillis = now,
            updatedAtMillis = now,
            status = initialStatus,
            paymentMethod = "UPI_INTENT",
            isDemo = false,
            rawResponseSummary = initialSummary,
            externalTxnRef = null,
            safetyRiskLevel = request.safetyRiskLevel,
            safetyRiskScore = request.safetyRiskScore,
            safetyWarningSummary = request.safetyWarningSummary,
        )
        realAttemptDao.insertAttempt(attempt.toEntity())
        attempt
    }

    suspend fun updateAttemptOutcome(
        attemptId: String,
        outcome: RealUpiReturnOutcome,
    ): RealPaymentAttempt? = withContext(ioDispatcher) {
        val now = timeProvider()
        realAttemptDao.updateAttemptOutcome(
            attemptId = attemptId,
            status = outcome.status.name,
            updatedAtMillis = now,
            rawResponseSummary = outcome.rawResponseSummary,
            externalTxnRef = outcome.externalTxnRef,
        )
        realAttemptDao.getAttemptById(attemptId)?.toDomainModel()
    }

    suspend fun markLaunchFailed(
        attemptId: String,
        reason: String,
    ): RealPaymentAttempt? = withContext(ioDispatcher) {
        val now = timeProvider()
        realAttemptDao.updateAttemptOutcome(
            attemptId = attemptId,
            status = RealPaymentAttemptStatus.LAUNCH_FAILED.name,
            updatedAtMillis = now,
            rawResponseSummary = reason,
            externalTxnRef = null,
        )
        realAttemptDao.getAttemptById(attemptId)?.toDomainModel()
    }

    suspend fun clearAllAttempts(): Int = withContext(ioDispatcher) {
        realAttemptDao.deleteAllAttempts()
    }
}
