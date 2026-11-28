package com.paysaathi.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import com.paysaathi.app.domain.model.UserReportedPaymentStatus
import com.paysaathi.app.domain.safety.QrRiskLevel

@Entity(
    tableName = "real_upi_attempts",
    indices = [
        Index(value = ["status"]),
        Index(value = ["timestampMillis"]),
    ],
)
data class RealPaymentAttemptEntity(
    @PrimaryKey
    val id: String,
    val paySathiRef: String,
    val recipientName: String?,
    val recipientUpiId: String,
    val amountPaise: Long,
    val currency: String,
    val transactionNote: String?,
    val merchantCode: String?,
    val qrTransactionRef: String?,
    val timestampMillis: Long,
    val updatedAtMillis: Long,
    val status: String,
    val paymentMethod: String,
    val isDemo: Boolean,
    val rawResponseSummary: String?,
    val externalTxnRef: String?,
    val safetyRiskLevel: String?,
    val safetyRiskScore: Int?,
    val safetyWarningSummary: String?,
    @ColumnInfo(defaultValue = "0")
    val userCheckedUpiApp: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val userCheckedBankStatement: Boolean = false,
    val userReportedStatus: String? = null,
    val userReportedAtMillis: Long? = null,
)

fun RealPaymentAttemptEntity.toDomainModel(): RealPaymentAttempt = RealPaymentAttempt(
    id = id,
    paySathiRef = paySathiRef,
    recipientName = recipientName,
    recipientUpiId = recipientUpiId,
    amountPaise = amountPaise,
    currency = currency,
    transactionNote = transactionNote,
    merchantCode = merchantCode,
    qrTransactionRef = qrTransactionRef,
    timestampMillis = timestampMillis,
    updatedAtMillis = updatedAtMillis,
    status = RealPaymentAttemptStatus.fromStorage(status),
    paymentMethod = paymentMethod,
    isDemo = isDemo,
    rawResponseSummary = rawResponseSummary,
    externalTxnRef = externalTxnRef,
    safetyRiskLevel = safetyRiskLevel?.let { raw ->
        QrRiskLevel.entries.firstOrNull { it.name == raw }
    },
    safetyRiskScore = safetyRiskScore,
    safetyWarningSummary = safetyWarningSummary,
    userCheckedUpiApp = userCheckedUpiApp,
    userCheckedBankStatement = userCheckedBankStatement,
    userReportedStatus = UserReportedPaymentStatus.fromStorage(userReportedStatus),
    userReportedAtMillis = userReportedAtMillis,
)

fun RealPaymentAttempt.toEntity(): RealPaymentAttemptEntity = RealPaymentAttemptEntity(
    id = id,
    paySathiRef = paySathiRef,
    recipientName = recipientName,
    recipientUpiId = recipientUpiId,
    amountPaise = amountPaise,
    currency = currency,
    transactionNote = transactionNote,
    merchantCode = merchantCode,
    qrTransactionRef = qrTransactionRef,
    timestampMillis = timestampMillis,
    updatedAtMillis = updatedAtMillis,
    status = status.name,
    paymentMethod = paymentMethod,
    isDemo = isDemo,
    rawResponseSummary = rawResponseSummary,
    externalTxnRef = externalTxnRef,
    safetyRiskLevel = safetyRiskLevel?.name,
    safetyRiskScore = safetyRiskScore,
    safetyWarningSummary = safetyWarningSummary,
    userCheckedUpiApp = userCheckedUpiApp,
    userCheckedBankStatement = userCheckedBankStatement,
    userReportedStatus = userReportedStatus?.name,
    userReportedAtMillis = userReportedAtMillis,
)
