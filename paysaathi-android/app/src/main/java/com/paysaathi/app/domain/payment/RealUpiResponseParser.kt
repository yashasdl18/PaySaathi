package com.paysaathi.app.domain.payment

import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

data class RealUpiReturnOutcome(
    val status: RealPaymentAttemptStatus,
    val headline: String,
    val explanation: String,
    val externalTxnRef: String?,
    val rawResponseSummary: String?,
)

/**
 * Parses optional `ActivityResult` data returned by external UPI apps defensively and conservatively.
 *
 * CRITICAL HONESTY & SECURITY RULES:
 * - PaySathi cannot independently verify bank settlement.
 * - Empty, cancelled, missing, conflicting, or malformed responses are NEVER marked successful.
 * - Even an explicit `Status=SUCCESS` string from the external app is labeled unverified.
 * - Sensitive credential keys (PIN, OTP, MPIN, CVV, password, token) are never extracted or stored.
 * - Never throws on malformed percent-encoding or unexpected response shapes.
 */
object RealUpiResponseParser {

    const val ANDROID_RESULT_OK = -1
    const val ANDROID_RESULT_CANCELED = 0

    private const val MAX_PAYLOAD_LENGTH = 2048
    private const val MAX_SUMMARY_LENGTH = 160
    private val CONTROL_CHARS_REGEX = Regex("[\\p{Cntrl}]")
    private val SEPARATORS_REGEX = Regex("[&;\\n\\r]+")
    private val SENSITIVE_KEYS = setOf(
        "pin",
        "mpin",
        "upipin",
        "otp",
        "password",
        "passcode",
        "pwd",
        "cvv",
        "secret",
        "token",
        "accesstoken",
        "auth",
    )

    private enum class NormalizedStatusBucket {
        SUCCESS,
        FAILURE,
        CANCELLED,
        PENDING,
        UNKNOWN,
    }

    fun parse(
        resultCode: Int?,
        responsePayload: String? = null,
        statusExtra: String? = null,
        txnRefExtra: String? = null,
        txnIdExtra: String? = null,
        approvalRefExtra: String? = null,
        responseCodeExtra: String? = null,
    ): RealUpiReturnOutcome {
        val parsed = parseResponsePayload(responsePayload)

        val statusCandidates = buildList {
            statusExtra?.let { clean -> sanitizeValue(safePercentDecode(clean), 40)?.let(::add) }
            addAll(parsed.statusValues)
        }

        val normalizedBuckets = statusCandidates
            .map { candidate -> candidate.uppercase() to classifyStatusToken(candidate) }

        val nonEmptyStatusTokens = normalizedBuckets.map { it.first }.distinct()
        val distinctMeaningfulBuckets = normalizedBuckets
            .map { it.second }
            .filter { it != NormalizedStatusBucket.UNKNOWN }
            .toSet()

        val hasConflictingStatus = distinctMeaningfulBuckets.size > 1
        val resolvedBucket = when {
            hasConflictingStatus -> NormalizedStatusBucket.PENDING
            distinctMeaningfulBuckets.size == 1 -> distinctMeaningfulBuckets.first()
            nonEmptyStatusTokens.isNotEmpty() -> NormalizedStatusBucket.UNKNOWN
            else -> null
        }

        val rawStatusLabel = when {
            hasConflictingStatus -> "CONFLICTING"
            nonEmptyStatusTokens.isNotEmpty() -> nonEmptyStatusTokens.first()
            else -> null
        }

        val externalRef = sanitizeRef(
            txnIdExtra?.takeIf { it.isNotBlank() }?.let(::safePercentDecode)
                ?: parsed.firstValue("txnid")
                ?: approvalRefExtra?.takeIf { it.isNotBlank() }?.let(::safePercentDecode)
                ?: parsed.firstValue("approvalrefno")
                ?: txnRefExtra?.takeIf { it.isNotBlank() }?.let(::safePercentDecode)
                ?: parsed.firstValue("txnref")
        )

        val responseCode = sanitizeValue(
            responseCodeExtra?.takeIf { it.isNotBlank() }?.let { safePercentDecode(it) }
                ?: parsed.firstValue("responsecode"),
            maxLen = 24,
        )

        val hasAnyResponseText = !responsePayload.isNullOrBlank() ||
            !statusExtra.isNullOrBlank() ||
            !responseCodeExtra.isNullOrBlank() ||
            externalRef != null

        val summary = buildList {
            if (rawStatusLabel != null) add("Status=$rawStatusLabel")
            if (responseCode != null) add("Code=$responseCode")
            if (externalRef != null) add("Ref=$externalRef")
        }.joinToString(" · ").take(MAX_SUMMARY_LENGTH).ifEmpty {
            if (resultCode == ANDROID_RESULT_CANCELED) {
                "Returned without confirmation response"
            } else {
                "External app returned without standard UPI status"
            }
        }

        return when (resolvedBucket) {
            NormalizedStatusBucket.SUCCESS -> RealUpiReturnOutcome(
                status = RealPaymentAttemptStatus.SUCCESS_UNVERIFIED,
                headline = "Success Response (Unverified)",
                explanation = "The external UPI app returned a success response, but PaySathi cannot independently verify bank settlement. Check your UPI app or bank statement to confirm.",
                externalTxnRef = externalRef,
                rawResponseSummary = summary,
            )

            NormalizedStatusBucket.FAILURE -> RealUpiReturnOutcome(
                status = RealPaymentAttemptStatus.FAILED_UNVERIFIED,
                headline = "Failure Response (Unverified)",
                explanation = "The external UPI app reported that the payment failed or was declined. Verify your UPI app or bank statement before attempting another payment.",
                externalTxnRef = externalRef,
                rawResponseSummary = summary,
            )

            NormalizedStatusBucket.PENDING -> RealUpiReturnOutcome(
                status = RealPaymentAttemptStatus.PENDING_UNVERIFIED,
                headline = "Pending / Unknown",
                explanation = if (hasConflictingStatus) {
                    "The external UPI app returned conflicting status fields. Do not assume success or retry automatically; check your UPI app or bank statement first."
                } else {
                    "The external UPI app returned a pending or submitted status. Do not automatically retry; check your UPI app or bank statement first to avoid duplicate debit."
                },
                externalTxnRef = externalRef,
                rawResponseSummary = summary,
            )

            NormalizedStatusBucket.CANCELLED -> RealUpiReturnOutcome(
                status = RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED,
                headline = "Returned Without Confirmation",
                explanation = "The external UPI app indicated that the payment was cancelled or you returned without confirming. Do not assume no debit occurred; verify your UPI app or bank statement if unsure.",
                externalTxnRef = externalRef,
                rawResponseSummary = summary,
            )

            NormalizedStatusBucket.UNKNOWN, null -> {
                if (resultCode == ANDROID_RESULT_CANCELED && !hasAnyResponseText) {
                    RealUpiReturnOutcome(
                        status = RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED,
                        headline = "Returned Without Confirmation",
                        explanation = "You returned from the UPI app without confirmation. Do not assume cancellation means no debit occurred; verify your UPI app or bank statement if unsure.",
                        externalTxnRef = externalRef,
                        rawResponseSummary = summary,
                    )
                } else {
                    RealUpiReturnOutcome(
                        status = RealPaymentAttemptStatus.PENDING_UNVERIFIED,
                        headline = "Pending / Unknown",
                        explanation = "The external UPI app did not return a definitive UPI status. Payment status is not independently verified; check your UPI app or bank statement before retrying.",
                        externalTxnRef = externalRef,
                        rawResponseSummary = summary,
                    )
                }
            }
        }
    }

    private fun classifyStatusToken(rawStatus: String): NormalizedStatusBucket {
        val normalized = rawStatus.trim().uppercase()
        return when (normalized) {
            "SUCCESS", "SUCCESSFUL", "COMPLETED", "TXN_SUCCESS" -> NormalizedStatusBucket.SUCCESS
            "FAILURE", "FAILED", "FAIL", "DECLINED", "REJECTED", "ERROR", "TXN_FAILURE" -> NormalizedStatusBucket.FAILURE
            "CANCELLED", "CANCELED", "USER_CANCELLED", "USER_CANCELED", "ABORTED" -> NormalizedStatusBucket.CANCELLED
            "SUBMITTED", "PENDING", "IN_PROGRESS", "PROCESSING", "INITIATED", "UNKNOWN" -> NormalizedStatusBucket.PENDING
            else -> NormalizedStatusBucket.UNKNOWN
        }
    }

    private data class ParsedPayload(
        val valuesByKey: Map<String, List<String>>,
    ) {
        val statusValues: List<String>
            get() = valuesByKey["status"].orEmpty()

        fun firstValue(lowercaseKey: String): String? =
            valuesByKey[lowercaseKey]?.firstOrNull { it.isNotBlank() }
    }

    private fun parseResponsePayload(rawResponse: String?, depth: Int = 0): ParsedPayload {
        val bounded = rawResponse?.take(MAX_PAYLOAD_LENGTH)?.trim().orEmpty()
        if (bounded.isEmpty()) return ParsedPayload(emptyMap())

        // If an external app returns a full URI or ?query wrapper, inspect the query section
        val candidate = if (bounded.contains("://") && bounded.contains('?')) {
            bounded.substringAfter('?')
        } else if (bounded.startsWith('?')) {
            bounded.drop(1)
        } else {
            bounded
        }

        val map = linkedMapOf<String, MutableList<String>>()
        SEPARATORS_REGEX.split(candidate).forEach { pair ->
            val eqIdx = pair.indexOf('=')
            if (eqIdx <= 0) return@forEach

            val rawKey = pair.substring(0, eqIdx)
            val rawVal = pair.substring(eqIdx + 1)
            val key = sanitizeValue(safePercentDecode(rawKey), 40)?.lowercase() ?: return@forEach
            if (key in SENSITIVE_KEYS) return@forEach

            val decodedVal = safePercentDecode(rawVal)
            if (key == "response" && depth == 0 && decodedVal.contains('=')) {
                val nested = parseResponsePayload(decodedVal, depth = 1)
                nested.valuesByKey.forEach { (nestedKey, nestedVals) ->
                    map.getOrPut(nestedKey) { mutableListOf() }.addAll(nestedVals)
                }
            } else {
                val cleanVal = sanitizeValue(decodedVal, 120) ?: return@forEach
                map.getOrPut(key) { mutableListOf() }.add(cleanVal)
            }
        }
        return ParsedPayload(map)
    }

    /**
     * Defensively decodes `%XX` UTF-8 percent-encoded sequences and form-style `+` spaces
     * without ever throwing on malformed escape sequences like `%ZZ` or trailing `%`.
     */
    fun safePercentDecode(raw: String): String {
        if (raw.isEmpty() || (!raw.contains('%') && !raw.contains('+'))) {
            return raw
        }
        val out = ByteArrayOutputStream(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            when {
                ch == '%' && i + 2 < raw.length -> {
                    val hi = Character.digit(raw[i + 1], 16)
                    val lo = Character.digit(raw[i + 2], 16)
                    if (hi >= 0 && lo >= 0) {
                        out.write((hi shl 4) or lo)
                        i += 3
                    } else {
                        val bytes = ch.toString().toByteArray(StandardCharsets.UTF_8)
                        out.write(bytes, 0, bytes.size)
                        i += 1
                    }
                }
                ch == '+' -> {
                    out.write(' '.code)
                    i += 1
                }
                else -> {
                    val bytes = ch.toString().toByteArray(StandardCharsets.UTF_8)
                    out.write(bytes, 0, bytes.size)
                    i += 1
                }
            }
        }
        return String(out.toByteArray(), StandardCharsets.UTF_8)
    }

    private fun sanitizeRef(raw: String?): String? = sanitizeValue(raw, maxLen = 64)

    private fun sanitizeValue(raw: String?, maxLen: Int): String? {
        if (raw == null) return null
        val cleaned = CONTROL_CHARS_REGEX.replace(raw, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLen)
            .trim()
        return cleaned.ifEmpty { null }
    }
}
