package com.paysaathi.app.domain.model

import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.safety.QrRiskLevel

enum class RealPaymentAttemptStatus(
    val displayLabel: String,
    val historyBadgeLabel: String,
) {
    INITIATED(
        displayLabel = "Payment initiated",
        historyBadgeLabel = "INITIATED — EXTERNAL UPI APP",
    ),
    USER_RETURNED_UNVERIFIED(
        displayLabel = "User returned from UPI app",
        historyBadgeLabel = "RETURNED — STATUS UNKNOWN",
    ),
    SUCCESS_UNVERIFIED(
        displayLabel = "Success response received (unverified)",
        historyBadgeLabel = "SUCCESS RESPONSE (UNVERIFIED)",
    ),
    FAILED_UNVERIFIED(
        displayLabel = "Failure response received (unverified)",
        historyBadgeLabel = "FAILED RESPONSE (UNVERIFIED)",
    ),
    PENDING_UNVERIFIED(
        displayLabel = "Pending / unknown status (not verified)",
        historyBadgeLabel = "PENDING / UNKNOWN (UNVERIFIED)",
    ),
    LAUNCH_FAILED(
        displayLabel = "Unable to launch UPI app",
        historyBadgeLabel = "LAUNCH FAILED",
    ),
    ;

    companion object {
        fun fromStorage(raw: String): RealPaymentAttemptStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_UNVERIFIED
    }
}

/**
 * Domain model representing a REAL UPI payment initiation handed off to an external
 * installed UPI application via Android Intent.
 *
 * SECURITY INVARIANT:
 * - Never stores UPI PINs, OTPs, passwords, or bank account credentials.
 * - Strictly separated from simulated DEMO transactions; status is unverified unless
 *   checked directly by the user in their UPI app or bank statement.
 */
data class RealPaymentAttempt(
    val id: String,
    val paySathiRef: String,
    val recipientName: String?,
    val recipientUpiId: String,
    val amountPaise: Long,
    val currency: String = "INR",
    val transactionNote: String? = null,
    val merchantCode: String? = null,
    val qrTransactionRef: String? = null,
    val timestampMillis: Long,
    val updatedAtMillis: Long,
    val status: RealPaymentAttemptStatus,
    val paymentMethod: String = "UPI_INTENT",
    val isDemo: Boolean = false,
    val rawResponseSummary: String? = null,
    val externalTxnRef: String? = null,
    val safetyRiskLevel: QrRiskLevel? = null,
    val safetyRiskScore: Int? = null,
    val safetyWarningSummary: String? = null,
) {
    val displayRecipientName: String
        get() = recipientName?.takeIf { it.isNotBlank() } ?: recipientUpiId

    val formattedAmount: String
        get() = PaymentAmountValidator.formatInr(amountPaise)
}
