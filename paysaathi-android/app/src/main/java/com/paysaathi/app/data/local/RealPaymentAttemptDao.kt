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
            "WHERE id = :attemptId"
    )
    suspend fun updateAttemptOutcome(
        attemptId: String,
        status: String,
        updatedAtMillis: Long,
        rawResponseSummary: String?,
        externalTxnRef: String?,
    ): Int

    @Query("SELECT * FROM real_upi_attempts ORDER BY timestampMillis DESC")
    fun observeAllAttempts(): Flow<List<RealPaymentAttemptEntity>>

    @Query("SELECT * FROM real_upi_attempts ORDER BY timestampMillis DESC")
    suspend fun getAllAttemptsOnce(): List<RealPaymentAttemptEntity>

    @Query("SELECT * FROM real_upi_attempts WHERE id = :attemptId LIMIT 1")
    suspend fun getAttemptById(attemptId: String): RealPaymentAttemptEntity?

    @Query("SELECT * FROM real_upi_attempts WHERE id = :attemptId LIMIT 1")
    fun observeAttemptById(attemptId: String): Flow<RealPaymentAttemptEntity?>

    @Query("DELETE FROM real_upi_attempts")
    suspend fun deleteAllAttempts(): Int
}
