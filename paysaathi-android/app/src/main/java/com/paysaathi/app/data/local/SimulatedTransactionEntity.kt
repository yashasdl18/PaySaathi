package com.paysaathi.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.model.SimulatedTransactionType
import com.paysaathi.app.domain.safety.QrRiskLevel

@Entity(
    tableName = "simulated_transactions",
    indices = [
        Index(value = ["status"]),
        Index(value = ["timestampMillis"]),
    ],
)
data class SimulatedTransactionEntity(
    @PrimaryKey
    val id: String,
    val recipientName: String?,
    val recipientUpiId: String,
    val amountPaise: Long,
    val currency: String,
    val transactionNote: String?,
    val merchantCode: String?,
    val qrTransactionRef: String?,
    val paySathiDemoRef: String,
    val timestampMillis: Long,
    val status: String,
    val transactionType: String,
    val paymentMethod: String,
    val isDemo: Boolean,
    val failureReason: String?,
    val safetyRiskLevel: String? = null,
    val safetyRiskScore: Int? = null,
    val safetyWarningSummary: String? = null,
)

fun SimulatedTransactionEntity.toDomainModel(): SimulatedTransaction = SimulatedTransaction(
    id = id,
    recipientName = recipientName,
    recipientUpiId = recipientUpiId,
    amountPaise = amountPaise,
    currency = currency,
    transactionNote = transactionNote,
    merchantCode = merchantCode,
    qrTransactionRef = qrTransactionRef,
    paySathiDemoRef = paySathiDemoRef,
    timestampMillis = timestampMillis,
    status = SimulatedTransactionStatus.fromStorage(status),
    transactionType = SimulatedTransactionType.fromStorage(transactionType),
    paymentMethod = paymentMethod,
    isDemo = true, // Every stored transaction in Phase 5+ is strictly simulated/demo
    failureReason = failureReason,
    safetyRiskLevel = QrRiskLevel.fromStorage(safetyRiskLevel),
    safetyRiskScore = safetyRiskScore,
    safetyWarningSummary = safetyWarningSummary,
)

fun SimulatedTransaction.toEntity(): SimulatedTransactionEntity = SimulatedTransactionEntity(
    id = id,
    recipientName = recipientName,
    recipientUpiId = recipientUpiId,
    amountPaise = amountPaise,
    currency = currency,
    transactionNote = transactionNote,
    merchantCode = merchantCode,
    qrTransactionRef = qrTransactionRef,
    paySathiDemoRef = paySathiDemoRef,
    timestampMillis = timestampMillis,
    status = status.name,
    transactionType = transactionType.name,
    paymentMethod = "DEMO",
    isDemo = true,
    failureReason = failureReason,
    safetyRiskLevel = safetyRiskLevel?.name,
    safetyRiskScore = safetyRiskScore,
    safetyWarningSummary = safetyWarningSummary,
)
