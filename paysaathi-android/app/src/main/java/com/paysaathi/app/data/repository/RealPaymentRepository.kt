package com.paysaathi.app.data.repository

import com.paysaathi.app.data.local.RealPaymentAttemptDao
import com.paysaathi.app.data.local.toDomainModel
import com.paysaathi.app.data.local.toEntity
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import com.paysaathi.app.domain.model.UserReportedPaymentStatus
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

    fun observeInterruptedAttempts(): Flow<List<RealPaymentAttempt>> =
        realAttemptDao.observeAttemptsByStatus(RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION.name)
            .map { entities -> entities.map { it.toDomainModel() } }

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
        initialSummary: String? = INITIAL_HANDOFF_SUMMARY,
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

    /**
     * Updates an active initiation record with the conservative external UPI response outcome.
     * Guarded to only transition `INITIATED` or `UNKNOWN_AFTER_INTERRUPTION` attempts, ensuring
     * duplicate activity callbacks never overwrite a completed/recorded outcome.
     */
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
            allowedCurrentStatuses = listOf(
                RealPaymentAttemptStatus.INITIATED.name,
                RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION.name,
            ),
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
            allowedCurrentStatuses = listOf(RealPaymentAttemptStatus.INITIATED.name),
        )
        realAttemptDao.getAttemptById(attemptId)?.toDomainModel()
    }

    /**
     * Idempotently transitions unfinished `INITIATED` records left over after PaySathi was closed,
     * killed, or restarted into `UNKNOWN_AFTER_INTERRUPTION`.
     * Never marks interrupted attempts successful and never modifies already-finalized records.
     */
    suspend fun recoverInterruptedAttempts(excludeAttemptId: String? = null): Int =
        withContext(ioDispatcher) {
            realAttemptDao.recoverInterruptedAttempts(
                interruptedStatus = RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION.name,
                updatedAtMillis = timeProvider(),
                initialHandoffSummary = INITIAL_HANDOFF_SUMMARY,
                recoverySummary = INTERRUPTION_RECOVERY_SUMMARY,
                expectedStatus = RealPaymentAttemptStatus.INITIATED.name,
                excludeAttemptId = excludeAttemptId,
            )
        }

    /**
     * Persists a user-reported personal observation after checking an external UPI app or bank
     * statement. Does NOT alter [RealPaymentAttempt.status] or treat the observation as verified.
     */
    suspend fun recordUserReportedObservation(
        attemptId: String,
        checkedUpiApp: Boolean,
        checkedBankStatement: Boolean,
        userReportedStatus: UserReportedPaymentStatus?,
    ): RealPaymentAttempt? = withContext(ioDispatcher) {
        val hasAnyObservation = checkedUpiApp || checkedBankStatement || userReportedStatus != null
        val reportedAt = if (hasAnyObservation) timeProvider() else null
        realAttemptDao.updateUserReportedObservation(
            attemptId = attemptId,
            checkedUpiApp = checkedUpiApp,
            checkedBankStatement = checkedBankStatement,
            userReportedStatus = userReportedStatus?.name,
            userReportedAtMillis = reportedAt,
        )
        realAttemptDao.getAttemptById(attemptId)?.toDomainModel()
    }

    suspend fun clearAllAttempts(): Int = withContext(ioDispatcher) {
        realAttemptDao.deleteAllAttempts()
    }

    companion object {
        const val INITIAL_HANDOFF_SUMMARY = "Handed off to external UPI app via Android Intent"
        const val INTERRUPTION_RECOVERY_SUMMARY =
            "PaySathi was closed or restarted while awaiting return from the UPI app. Check your UPI app or bank statement before retrying."
    }
}
