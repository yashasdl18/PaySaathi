package com.paysaathi.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RealPaymentAttemptDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAttempt(attempt: RealPaymentAttemptEntity)

    @Query(
        "UPDATE real_upi_attempts " +
            "SET status = :status, " +
            "updatedAtMillis = :updatedAtMillis, " +
            "rawResponseSummary = :rawResponseSummary, " +
            "externalTxnRef = :externalTxnRef " +
            "WHERE id = :attemptId " +
            "AND status IN (:allowedCurrentStatuses)"
    )
    suspend fun updateAttemptOutcome(
        attemptId: String,
        status: String,
        updatedAtMillis: Long,
        rawResponseSummary: String?,
        externalTxnRef: String?,
        allowedCurrentStatuses: List<String> = listOf("INITIATED", "UNKNOWN_AFTER_INTERRUPTION"),
    ): Int

    @Query(
        "UPDATE real_upi_attempts " +
            "SET status = :interruptedStatus, " +
            "updatedAtMillis = :updatedAtMillis, " +
            "rawResponseSummary = CASE " +
            "WHEN rawResponseSummary IS NULL OR rawResponseSummary = '' OR rawResponseSummary = :initialHandoffSummary " +
            "THEN :recoverySummary " +
            "ELSE rawResponseSummary END " +
            "WHERE status = :expectedStatus " +
            "AND (:excludeAttemptId IS NULL OR id != :excludeAttemptId)"
    )
    suspend fun recoverInterruptedAttempts(
        interruptedStatus: String,
        updatedAtMillis: Long,
        initialHandoffSummary: String,
        recoverySummary: String,
        expectedStatus: String = "INITIATED",
        excludeAttemptId: String? = null,
    ): Int

    @Query(
        "UPDATE real_upi_attempts " +
            "SET userCheckedUpiApp = :checkedUpiApp, " +
            "userCheckedBankStatement = :checkedBankStatement, " +
            "userReportedStatus = :userReportedStatus, " +
            "userReportedAtMillis = :userReportedAtMillis " +
            "WHERE id = :attemptId"
    )
    suspend fun updateUserReportedObservation(
        attemptId: String,
        checkedUpiApp: Boolean,
        checkedBankStatement: Boolean,
        userReportedStatus: String?,
        userReportedAtMillis: Long?,
    ): Int

    @Query("SELECT * FROM real_upi_attempts ORDER BY timestampMillis DESC")
    fun observeAllAttempts(): Flow<List<RealPaymentAttemptEntity>>

    @Query("SELECT * FROM real_upi_attempts WHERE status = :status ORDER BY timestampMillis DESC")
    fun observeAttemptsByStatus(status: String): Flow<List<RealPaymentAttemptEntity>>

    @Query("SELECT * FROM real_upi_attempts ORDER BY timestampMillis DESC")
    suspend fun getAllAttemptsOnce(): List<RealPaymentAttemptEntity>

    @Query("SELECT * FROM real_upi_attempts WHERE id = :attemptId LIMIT 1")
    suspend fun getAttemptById(attemptId: String): RealPaymentAttemptEntity?

    @Query("SELECT * FROM real_upi_attempts WHERE id = :attemptId LIMIT 1")
    fun observeAttemptById(attemptId: String): Flow<RealPaymentAttemptEntity?>

    @Query("DELETE FROM real_upi_attempts")
    suspend fun deleteAllAttempts(): Int
}
