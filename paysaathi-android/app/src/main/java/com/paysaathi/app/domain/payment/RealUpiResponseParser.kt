package com.paysaathi.app.domain.payment

import com.paysaathi.app.domain.model.RealPaymentAttemptStatus

data class RealUpiReturnOutcome(
    val status: RealPaymentAttemptStatus,
    val headline: String,
    val explanation: String,
    val externalTxnRef: String?,
    val rawResponseSummary: String?,
)

/**
 * Parses optional `ActivityResult` data returned by external UPI apps safely and conservatively.
 *
 * CRITICAL HONESTY RULES:
 * - PaySathi cannot independently verify bank settlement.
 * - Empty, cancelled, missing, or malformed responses are NEVER marked successful.
 * - Even an explicit `Status=SUCCESS` string from the external app is labeled unverified.
 */
object RealUpiResponseParser {

    const val ANDROID_RESULT_OK = -1
    const val ANDROID_RESULT_CANCELED = 0

    private val CONTROL_CHARS_REGEX = Regex("[\\p{Cntrl}]")

    fun parse(
        resultCode: Int?,
        responsePayload: String? = null,
        statusExtra: String? = null,
        txnRefExtra: String? = null,
        txnIdExtra: String? = null,
        approvalRefExtra: String? = null,
    ): RealUpiReturnOutcome {
        val parsedMap = parseKeyValueResponse(responsePayload)

        val rawStatus = (statusExtra?.takeIf { it.isNotBlank() }
            ?: parsedMap["status"])
            ?.let { sanitizeValue(it, 40) }
            ?.uppercase()

        val externalRef = sanitizeValue(
            txnIdExtra?.takeIf { it.isNotBlank() }
                ?: parsedMap["txnid"]
                ?: approvalRefExtra?.takeIf { it.isNotBlank() }
                ?: parsedMap["approvalrefno"]
                ?: txnRefExtra?.takeIf { it.isNotBlank() }
                ?: parsedMap["txnref"],
            maxLen = 64,
        )

        val responseCode = sanitizeValue(parsedMap["responsecode"], 24)
        val hasAnyResponseText = !responsePayload.isNullOrBlank() ||
            !statusExtra.isNullOrBlank() ||
            externalRef != null

        val summaryParts = buildList {
            if (rawStatus != null) add("Status=$rawStatus")
            if (responseCode != null) add("Code=$responseCode")
            if (externalRef != null) add("Ref=$externalRef")
        }
        val summary = summaryParts.joinToString(" · ").ifEmpty {
            if (resultCode == ANDROID_RESULT_CANCELED) {
                "Returned without confirmation response"
            } else {
                "External app returned without standard UPI status"
            }
        }

        return when (rawStatus) {
            "SUCCESS" -> RealUpiReturnOutcome(
                status = RealPaymentAttemptStatus.SUCCESS_UNVERIFIED,
                headline = "Success response received (unverified)",
                explanation = "The external UPI app returned a success response, but PaySathi cannot independently verify bank settlement. Check your UPI app or bank statement to confirm.",
                externalTxnRef = externalRef,
                rawResponseSummary = summary,
            )

            "FAILURE", "FAILED" -> RealUpiReturnOutcome(
                status = RealPaymentAttemptStatus.FAILED_UNVERIFIED,
                headline = "Failure response received (unverified)",
                explanation = "The external UPI app reported that the payment failed or was declined. Verify your UPI app or bank statement before trying again.",
                externalTxnRef = externalRef,
                rawResponseSummary = summary,
            )

            "SUBMITTED", "PENDING" -> RealUpiReturnOutcome(
                status = RealPaymentAttemptStatus.PENDING_UNVERIFIED,
                headline = "Pending / unknown status (not verified)",
                explanation = "The external UPI app returned a pending or submitted status. Do not automatically retry; check your UPI app or bank statement first to avoid duplicate debit.",
                externalTxnRef = externalRef,
                rawResponseSummary = summary,
            )

            else -> {
                if (resultCode == ANDROID_RESULT_CANCELED && !hasAnyResponseText) {
                    RealUpiReturnOutcome(
                        status = RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED,
                        headline = "User returned from UPI app",
                        explanation = "No payment confirmation was received from the UPI app. If you cancelled before entering your UPI PIN, no debit occurred. Check your UPI app or bank statement if unsure.",
                        externalTxnRef = externalRef,
                        rawResponseSummary = summary,
                    )
                } else {
                    RealUpiReturnOutcome(
                        status = RealPaymentAttemptStatus.PENDING_UNVERIFIED,
                        headline = "Pending / unknown status (not verified)",
                        explanation = "The external UPI app did not return a definitive UPI status. Payment status is not independently verified; check your UPI app or bank statement before retrying.",
                        externalTxnRef = externalRef,
                        rawResponseSummary = summary,
                    )
                }
            }
        }
    }

    private fun parseKeyValueResponse(rawResponse: String?): Map<String, String> {
        val trimmed = rawResponse?.trim().orEmpty()
        if (trimmed.isEmpty()) return emptyMap()
        val result = linkedMapOf<String, String>()
        trimmed.split('&').forEach { pair ->
            val eqIdx = pair.indexOf('=')
            if (eqIdx > 0) {
                val key = sanitizeValue(pair.substring(0, eqIdx), 40)?.lowercase() ?: return@forEach
                val value = sanitizeValue(pair.substring(eqIdx + 1), 120) ?: ""
                result.putIfAbsent(key, value)
            }
        }
        return result
    }

    private fun sanitizeValue(raw: String?, maxLen: Int): String? {
        if (raw == null) return null
        val cleaned = CONTROL_CHARS_REGEX.replace(raw, " ").trim().take(maxLen)
        return cleaned.ifEmpty { null }
    }
}
