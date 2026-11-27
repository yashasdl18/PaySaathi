package com.paysaathi.app.domain.model

import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.safety.QrRiskLevel

enum class SimulatedTransactionStatus(
    val displayLabel: String,
    val historyBadgeLabel: String,
) {
    SIMULATED_SUCCESS(
        displayLabel = "SIMULATED SUCCESS",
        historyBadgeLabel = "SUCCESSFUL — SIMULATED",
    ),
    SIMULATED_FAILED(
        displayLabel = "SIMULATED FAILED",
        historyBadgeLabel = "FAILED — SIMULATED",
    ),
    ;

    companion object {
        fun fromStorage(raw: String): SimulatedTransactionStatus =
            entries.firstOrNull { it.name == raw } ?: SIMULATED_FAILED
    }
}

enum class SimulatedTransactionType(val displayLabel: String) {
    SIMULATED_PAYMENT("SIMULATED PAYMENT"),
    ;

    companion object {
        fun fromStorage(raw: String): SimulatedTransactionType =
            entries.firstOrNull { it.name == raw } ?: SIMULATED_PAYMENT
    }
}

data class DashboardTransactionStats(
    val totalCount: Int = 0,
    val successCount: Int = 0,
    val failedCount: Int = 0,
    val successfulTotalPaise: Long = 0L,
    val recentTransactions: List<SimulatedTransaction> = emptyList(),
)

/**
 * Domain model representing a locally simulated demo UPI payment.
 * SECURITY INVARIANT: Never stores PINs, OTPs, card numbers, or bank credentials.
 */
data class SimulatedTransaction(
    val id: String,
    val recipientName: String?,
    val recipientUpiId: String,
    val amountPaise: Long,
    val currency: String = "INR",
    val transactionNote: String? = null,
    val merchantCode: String? = null,
    val qrTransactionRef: String? = null,
    val paySathiDemoRef: String,
    val timestampMillis: Long,
    val status: SimulatedTransactionStatus,
    val transactionType: SimulatedTransactionType = SimulatedTransactionType.SIMULATED_PAYMENT,
    val paymentMethod: String = "DEMO",
    val isDemo: Boolean = true,
    val failureReason: String? = null,
    val safetyRiskLevel: QrRiskLevel? = null,
    val safetyRiskScore: Int? = null,
    val safetyWarningSummary: String? = null,
) {
    val displayRecipientName: String
        get() = recipientName?.takeIf { it.isNotBlank() } ?: recipientUpiId

    val formattedAmount: String
        get() = PaymentAmountValidator.formatInr(amountPaise)
}

data class SimulatedPaymentRequest(
    val recipientName: String?,
    val recipientUpiId: String,
    val amountPaise: Long,
    val currency: String = "INR",
    val transactionNote: String? = null,
    val merchantCode: String? = null,
    val qrTransactionRef: String? = null,
    val simulateFailure: Boolean = false,
    val safetyRiskLevel: QrRiskLevel? = null,
    val safetyRiskScore: Int? = null,
    val safetyWarningSummary: String? = null,
)
