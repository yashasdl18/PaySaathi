package com.paysaathi.app.domain.model

import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.safety.QrRiskLevel

enum class RealPaymentAttemptStatus(
    val displayLabel: String,
    val historyBadgeLabel: String,
) {
    INITIATED(
        displayLabel = "Initiated",
        historyBadgeLabel = "INITIATED — EXTERNAL UPI APP",
    ),
    SUCCESS_UNVERIFIED(
        displayLabel = "Success Response (Unverified)",
        historyBadgeLabel = "SUCCESS RESPONSE (UNVERIFIED)",
    ),
    FAILED_UNVERIFIED(
        displayLabel = "Failure Response (Unverified)",
        historyBadgeLabel = "FAILURE RESPONSE (UNVERIFIED)",
    ),
    PENDING_UNVERIFIED(
        displayLabel = "Pending / Unknown",
        historyBadgeLabel = "PENDING / UNKNOWN (UNVERIFIED)",
    ),
    USER_RETURNED_UNVERIFIED(
        displayLabel = "Returned Without Confirmation",
        historyBadgeLabel = "RETURNED WITHOUT CONFIRMATION",
    ),
    LAUNCH_FAILED(
        displayLabel = "Launch Failed",
        historyBadgeLabel = "LAUNCH FAILED",
    ),
    UNKNOWN_AFTER_INTERRUPTION(
        displayLabel = "Interrupted — Status Unknown",
        historyBadgeLabel = "INTERRUPTED — STATUS UNKNOWN",
    ),
    ;

    val isTerminalHandoffResponse: Boolean
        get() = this != INITIATED

    companion object {
        fun fromStorage(raw: String): RealPaymentAttemptStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_UNVERIFIED
    }
}

/**
 * Optional user-provided observation recorded manually after checking an external UPI app
 * or bank statement. Never treated as PaySathi-verified or bank-confirmed settlement.
 */
enum class UserReportedPaymentStatus(
    val displayLabel: String,
) {
    APPEARS_SUCCESSFUL("Payment appears successful."),
    APPEARS_FAILED("Payment appears failed."),
    STILL_UNCERTAIN("Still uncertain."),
    ;

    companion object {
        fun fromStorage(raw: String?): UserReportedPaymentStatus? =
            raw?.let { candidate -> entries.firstOrNull { it.name == candidate } }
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
 * - User-reported observations are stored separately and never overwrite [status].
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
    val userCheckedUpiApp: Boolean = false,
    val userCheckedBankStatement: Boolean = false,
    val userReportedStatus: UserReportedPaymentStatus? = null,
    val userReportedAtMillis: Long? = null,
) {
    val displayRecipientName: String
        get() = recipientName?.takeIf { it.isNotBlank() } ?: recipientUpiId

    val formattedAmount: String
        get() = PaymentAmountValidator.formatInr(amountPaise)

    val hasUserObservation: Boolean
        get() = userCheckedUpiApp || userCheckedBankStatement || userReportedStatus != null

    val needsVerificationGuidance: Boolean
        get() = status == RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION ||
            status == RealPaymentAttemptStatus.PENDING_UNVERIFIED ||
            status == RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED ||
            status == RealPaymentAttemptStatus.SUCCESS_UNVERIFIED ||
            status == RealPaymentAttemptStatus.INITIATED

    val userObservationSummary: String?
        get() {
            val parts = buildList {
                if (userCheckedUpiApp) add("I checked my UPI app.")
                if (userCheckedBankStatement) add("I checked my bank statement.")
                if (userReportedStatus != null) add(userReportedStatus.displayLabel)
            }
            return parts.joinToString(" · ").ifEmpty { null }
        }
}
