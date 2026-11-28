package com.paysaathi.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SimulatedTransactionDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: SimulatedTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransactions(transactions: List<SimulatedTransactionEntity>)

    @Query("DELETE FROM simulated_transactions")
    suspend fun deleteAllTransactions(): Int

    @Query("SELECT * FROM simulated_transactions ORDER BY timestampMillis DESC")
    fun observeAllTransactions(): Flow<List<SimulatedTransactionEntity>>

    @Query("SELECT * FROM simulated_transactions ORDER BY timestampMillis DESC")
    suspend fun getAllTransactionsOnce(): List<SimulatedTransactionEntity>

    @Query("SELECT * FROM simulated_transactions WHERE id = :transactionId LIMIT 1")
    suspend fun getTransactionById(transactionId: String): SimulatedTransactionEntity?

    @Query("SELECT * FROM simulated_transactions WHERE id = :transactionId LIMIT 1")
    fun observeTransactionById(transactionId: String): Flow<SimulatedTransactionEntity?>

    @Query(
        "SELECT * FROM simulated_transactions " +
            "WHERE status = :status " +
            "ORDER BY timestampMillis DESC"
    )
    fun observeTransactionsByStatus(status: String): Flow<List<SimulatedTransactionEntity>>

    @Query(
        "SELECT * FROM simulated_transactions " +
            "WHERE COALESCE(recipientName, '') LIKE '%' || :query || '%' " +
            "OR recipientUpiId LIKE '%' || :query || '%' " +
            "OR id LIKE '%' || :query || '%' " +
            "ORDER BY timestampMillis DESC"
    )
    fun searchTransactions(query: String): Flow<List<SimulatedTransactionEntity>>

    /**
     * Calculates cumulative total strictly from valid (successful, positive-amount) simulated records.
     */
    @Query(
        "SELECT COALESCE(SUM(amountPaise), 0) FROM simulated_transactions " +
            "WHERE status = 'SIMULATED_SUCCESS' AND amountPaise > 0"
    )
    fun observeValidTotalPaise(): Flow<Long>

    @Query(
        "SELECT COALESCE(SUM(amountPaise), 0) FROM simulated_transactions " +
            "WHERE status = 'SIMULATED_SUCCESS' AND amountPaise > 0"
    )
    suspend fun getValidTotalPaise(): Long
}
