package com.paysaathi.app.domain.payment

import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.domain.upi.UpiQrParser
import java.nio.charset.StandardCharsets
import java.util.UUID

enum class RealPaymentValidationField {
    UPI_ID,
    CURRENCY,
    AMOUNT,
    QR_DETAILS,
}

data class RealPaymentRequest(
    val payeeUpiId: String,
    val payeeName: String?,
    val amountPaise: Long,
    val amountDecimalString: String,
    val currency: String,
    val transactionNote: String?,
    val merchantCode: String?,
    val transactionRef: String,
    val paySathiRef: String,
    val safetyRiskLevel: QrRiskLevel? = null,
    val safetyRiskScore: Int? = null,
    val safetyWarningSummary: String? = null,
)

sealed interface RealPaymentRequestResult {
    data class Valid(
        val request: RealPaymentRequest,
        val upiUriString: String,
    ) : RealPaymentRequestResult

    data class Invalid(
        val message: String,
        val field: RealPaymentValidationField,
    ) : RealPaymentRequestResult
}

/**
 * Pure-Kotlin validator, sanitizer, and safe RFC-3986 UPI payment URI builder
 * for initiating real payments via Android `upi://pay` Intents.
 *
 * Security guarantees:
 * - Never manually concatenates unescaped values.
 * - Rejects invalid UPI IDs, non-INR currencies, zero/negative/excessive amounts.
 * - Strips control characters and omits blank optional parameters.
 * - Never embeds credentials, PINs, OTPs, bank account numbers, or tokens.
 */
object RealPaymentIntentBuilder {

    private const val MAX_NAME_LENGTH = 80
    private const val MAX_NOTE_LENGTH = 80
    private const val MAX_REF_LENGTH = 35
    private val CONTROL_CHARS_REGEX = Regex("[\\p{Cntrl}]")
    private val MULTIPLE_SPACES_REGEX = Regex("\\s+")
    private val SAFE_REF_REGEX = Regex("^[A-Za-z0-9._-]{1,35}$")
    private val SAFE_MC_REGEX = Regex("^\\d{4}$")

    fun prepareRequest(
        details: UpiPaymentDetails?,
        amountInput: String?,
        paySathiRef: String,
        safetyRiskLevel: QrRiskLevel? = null,
        safetyRiskScore: Int? = null,
        safetyWarningSummary: String? = null,
    ): RealPaymentRequestResult {
        if (details == null) {
            return RealPaymentRequestResult.Invalid(
                message = "Payment details are missing. Please scan the UPI QR code again.",
                field = RealPaymentValidationField.QR_DETAILS,
            )
        }

        val trimmedPa = details.payeeUpiId.trim()
        if (!UpiQrParser.isValidUpiId(trimmedPa)) {
            return RealPaymentRequestResult.Invalid(
                message = "Invalid recipient UPI ID. Real UPI payment cannot be initiated.",
                field = RealPaymentValidationField.UPI_ID,
            )
        }

        val normalizedCurrency = details.currency.trim().uppercase()
        if (normalizedCurrency != "INR") {
            return RealPaymentRequestResult.Invalid(
                message = "Real UPI payments only support INR currency (found $normalizedCurrency).",
                field = RealPaymentValidationField.CURRENCY,
            )
        }

        val amountValidation = PaymentAmountValidator.parseAndValidate(amountInput)
        if (amountValidation is AmountValidationResult.Invalid) {
            val message = if (amountValidation.message.startsWith("Simulated payment amount cannot exceed")) {
                "UPI payment amount cannot exceed ₹1,00,000.00."
            } else {
                amountValidation.message
            }
            return RealPaymentRequestResult.Invalid(
                message = message,
                field = RealPaymentValidationField.AMOUNT,
            )
        }
        val validAmount = amountValidation as AmountValidationResult.Valid

        val sanitizedName = sanitizeText(details.payeeName, MAX_NAME_LENGTH)
        val sanitizedNote = sanitizeText(details.transactionNote, MAX_NOTE_LENGTH)
        val sanitizedMc = details.merchantCode?.trim()?.takeIf { SAFE_MC_REGEX.matches(it) }
        val cleanPaySathiRef = sanitizeRef(paySathiRef)
            ?: "PSUPI${UUID.randomUUID().toString().replace("-", "").take(8).uppercase()}"
        val sanitizedTr = sanitizeRef(details.transactionRef) ?: cleanPaySathiRef

        val request = RealPaymentRequest(
            payeeUpiId = trimmedPa,
            payeeName = sanitizedName,
            amountPaise = validAmount.amountPaise,
            amountDecimalString = validAmount.decimalString,
            currency = "INR",
            transactionNote = sanitizedNote,
            merchantCode = sanitizedMc,
            transactionRef = sanitizedTr,
            paySathiRef = cleanPaySathiRef,
            safetyRiskLevel = safetyRiskLevel,
            safetyRiskScore = safetyRiskScore,
            safetyWarningSummary = safetyWarningSummary,
        )

        return RealPaymentRequestResult.Valid(
            request = request,
            upiUriString = buildUriString(request),
        )
    }

    /**
     * Builds the `upi://pay?...` URI string using strict RFC-3986 percent-encoding on every query parameter.
     */
    fun buildUriString(request: RealPaymentRequest): String {
        val params = buildOrderedQueryParameters(request)
        val encodedQuery = params.joinToString("&") { (key, value) ->
            "${percentEncodeRfc3986(key)}=${percentEncodeRfc3986(value)}"
        }
        return "upi://pay?$encodedQuery"
    }

    /**
     * Returns the ordered, sanitized, non-empty UPI query parameter pairs.
     * Shared by both [buildUriString] and Android `Uri.Builder` to ensure identical parameter sets.
     */
    fun buildOrderedQueryParameters(request: RealPaymentRequest): List<Pair<String, String>> {
        val pairs = mutableListOf<Pair<String, String>>()
        pairs.add("pa" to request.payeeUpiId.trim())
        request.payeeName?.trim()?.takeIf { it.isNotBlank() }?.let { pairs.add("pn" to it) }
        request.merchantCode?.trim()?.takeIf { SAFE_MC_REGEX.matches(it) }?.let { pairs.add("mc" to it) }
        request.transactionRef.trim().takeIf { it.isNotBlank() }?.let { pairs.add("tr" to it) }
        request.transactionNote?.trim()?.takeIf { it.isNotBlank() }?.let { pairs.add("tn" to it) }
        pairs.add("am" to request.amountDecimalString.trim())
        pairs.add("cu" to request.currency.trim().uppercase())
        return pairs.distinctBy { it.first }
    }

    fun sanitizeText(raw: String?, maxLength: Int): String? {
        if (raw == null) return null
        val noControl = CONTROL_CHARS_REGEX.replace(raw, " ")
        val collapsed = MULTIPLE_SPACES_REGEX.replace(noControl, " ").trim()
        val capped = collapsed.take(maxLength).trim()
        return capped.ifEmpty { null }
    }

    private fun sanitizeRef(raw: String?): String? {
        if (raw == null) return null
        val cleaned = CONTROL_CHARS_REGEX.replace(raw, "").trim().take(MAX_REF_LENGTH)
        return cleaned.takeIf { SAFE_REF_REGEX.matches(it) }
    }

    /**
     * Strict RFC-3986 percent-encoding using `%20` for spaces (never `+`, and never raw unescaped chars).
     */
    fun percentEncodeRfc3986(value: String): String {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        val out = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val code = b.toInt() and 0xFF
            val isUnreserved = (code in 'A'.code..'Z'.code) ||
                (code in 'a'.code..'z'.code) ||
                (code in '0'.code..'9'.code) ||
                code == '-'.code ||
                code == '_'.code ||
                code == '.'.code ||
                code == '~'.code
            if (isUnreserved) {
                out.append(code.toChar())
            } else {
                out.append('%')
                out.append(HEX_DIGITS[(code ushr 4) and 0x0F])
                out.append(HEX_DIGITS[code and 0x0F])
            }
        }
        return out.toString()
    }

    private val HEX_DIGITS = "0123456789ABCDEF".toCharArray()
}
