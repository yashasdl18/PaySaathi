package com.paysaathi.app.domain.upi

import java.math.BigDecimal
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class UpiPaymentDetails(
    val payeeUpiId: String,
    val payeeName: String?,
    val amount: String?,
    val currency: String,
    val transactionNote: String?,
    val merchantCode: String?,
    val transactionRef: String?,
)

sealed interface UpiParseResult {
    data class Valid(val details: UpiPaymentDetails) : UpiParseResult
    data class Unsupported(val reason: String) : UpiParseResult
    data class Invalid(val reason: String) : UpiParseResult
}

/**
 * Pure-Kotlin, UI-independent parser and validator for standard UPI payment QR URIs.
 * Treats all QR payloads as untrusted input, never executes external URLs, and never logs values.
 */
object UpiQrParser {

    private val UPI_ID_REGEX = Regex(
        "^[a-zA-Z0-9](?:[a-zA-Z0-9._+-]{0,254}[a-zA-Z0-9])?@[a-zA-Z0-9](?:[a-zA-Z0-9.-]{0,62}[a-zA-Z0-9])?$"
    )
    private val AMOUNT_SYNTAX_REGEX = Regex("^-?\\d+(?:\\.\\d+)?$")
    private val CURRENCY_REGEX = Regex("^[A-Za-z]{3}$")
    private val CONTROL_CHARS_REGEX = Regex("[\\p{Cntrl}]")

    fun parse(rawContent: String?): UpiParseResult {
        val trimmed = rawContent?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            return UpiParseResult.Invalid("Empty QR code. Place a valid UPI payment QR inside the frame.")
        }

        if (trimmed.any { it == '\n' || it == '\r' }) {
            val firstLineCheck = trimmed.lowercase()
            if (!firstLineCheck.startsWith("upi://")) {
                return UpiParseResult.Unsupported(
                    "Unrecognized QR text. PaySathi only previews standard UPI payment QR codes."
                )
            }
        }

        val schemeDelimiterIndex = trimmed.indexOf("://")
        if (schemeDelimiterIndex == -1) {
            return UpiParseResult.Unsupported(
                "This QR code contains plain text or an unsupported format, not a UPI payment code."
            )
        }

        val scheme = trimmed.substring(0, schemeDelimiterIndex).lowercase()
        if (scheme == "http" || scheme == "https") {
            return UpiParseResult.Unsupported(
                "Website links are not supported here. For your safety, PaySathi does not open links from QR codes."
            )
        }
        if (scheme != "upi") {
            return UpiParseResult.Unsupported(
                "Unsupported QR scheme. Only standard UPI payment QR codes are supported."
            )
        }

        val afterScheme = trimmed.substring(schemeDelimiterIndex + 3)
        if (afterScheme.isBlank()) {
            return UpiParseResult.Invalid("Malformed UPI payment URI.")
        }

        // Strip optional fragment and split authority/path from query
        val withoutFragment = afterScheme.substringBefore('#')
        val queryStart = withoutFragment.indexOf('?')
        val targetAction = if (queryStart == -1) withoutFragment else withoutFragment.substring(0, queryStart)

        if (targetAction.isBlank() || !targetAction.all { it in 'a'..'z' || it in 'A'..'Z' }) {
            return UpiParseResult.Invalid("Malformed UPI payment link.")
        }

        if (!targetAction.equals("pay", ignoreCase = true)) {
            return UpiParseResult.Unsupported(
                "Unsupported UPI QR action. Only standard 'upi://pay' QR codes are supported."
            )
        }

        if (queryStart == -1 || queryStart == withoutFragment.lastIndex) {
            return UpiParseResult.Invalid("Payee UPI ID is missing from this QR code.")
        }

        val rawQuery = withoutFragment.substring(queryStart + 1)
        val params = try {
            parseQueryParameters(rawQuery)
        } catch (_: IllegalArgumentException) {
            return UpiParseResult.Invalid("Malformed or unreadable payment parameters in QR code.")
        }

        // Validate Payee UPI ID ("pa")
        val rawPa = params["pa"]?.trim().orEmpty()
        if (rawPa.isEmpty()) {
            return UpiParseResult.Invalid("Payee UPI ID is missing from this QR code.")
        }
        if (!isValidUpiId(rawPa)) {
            return UpiParseResult.Invalid("Invalid UPI ID format in QR code.")
        }

        // Validate optional Amount ("am")
        val hasExplicitAmountKey = params.containsKey("am")
        val rawAmount = params["am"]?.trim()
        val validatedAmount: String? = if (!hasExplicitAmountKey || rawAmount.isNullOrEmpty()) {
            null
        } else {
            if (!AMOUNT_SYNTAX_REGEX.matches(rawAmount)) {
                return UpiParseResult.Invalid("Invalid payment amount in QR code.")
            }
            val numericAmount = try {
                BigDecimal(rawAmount)
            } catch (_: NumberFormatException) {
                return UpiParseResult.Invalid("Invalid payment amount in QR code.")
            }
            if (numericAmount <= BigDecimal.ZERO) {
                return UpiParseResult.Invalid("Payment amount in QR code must be greater than zero.")
            }
            if (numericAmount.scale() > 2) {
                return UpiParseResult.Invalid("Payment amount can have at most 2 decimal places.")
            }
            rawAmount
        }

        // Validate Currency ("cu"), defaulting to INR when omitted
        val rawCurrency = params["cu"]?.trim()
        val validatedCurrency = if (rawCurrency.isNullOrEmpty()) {
            "INR"
        } else {
            if (!CURRENCY_REGEX.matches(rawCurrency)) {
                return UpiParseResult.Invalid("Invalid currency code in QR code.")
            }
            rawCurrency.uppercase()
        }

        val payeeName = sanitizeOptionalField(params["pn"])
        val transactionNote = sanitizeOptionalField(params["tn"])
        val merchantCode = sanitizeOptionalField(params["mc"])
        val transactionRef = sanitizeOptionalField(params["tr"])

        return UpiParseResult.Valid(
            UpiPaymentDetails(
                payeeUpiId = rawPa,
                payeeName = payeeName,
                amount = validatedAmount,
                currency = validatedCurrency,
                transactionNote = transactionNote,
                merchantCode = merchantCode,
                transactionRef = transactionRef,
            )
        )
    }

    private fun parseQueryParameters(rawQuery: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val criticalSingleKeys = setOf("pa", "am", "cu")
        val pairs = rawQuery.split('&')
        for (pair in pairs) {
            if (pair.isEmpty()) continue
            val equalsIdx = pair.indexOf('=')
            if (equalsIdx <= 0) continue

            val rawKey = pair.substring(0, equalsIdx)
            val rawValue = pair.substring(equalsIdx + 1)
            val key = URLDecoder.decode(rawKey, StandardCharsets.UTF_8.name()).trim().lowercase()
            if (key.isEmpty()) continue

            val decodedValue = URLDecoder.decode(rawValue, StandardCharsets.UTF_8.name())
            val existing = result[key]
            if (existing == null) {
                result[key] = decodedValue
            } else if (key in criticalSingleKeys && !existing.trim().equals(decodedValue.trim(), ignoreCase = (key == "cu"))) {
                throw IllegalArgumentException("Conflicting duplicate parameter '$key'")
            }
        }
        return result
    }

    fun isValidUpiId(rawUpiId: String?): Boolean {
        val trimmed = rawUpiId?.trim().orEmpty()
        return trimmed.isNotEmpty() && UPI_ID_REGEX.matches(trimmed) && !trimmed.contains("..")
    }

    private fun sanitizeOptionalField(value: String?): String? {
        if (value == null) return null
        val cleaned = CONTROL_CHARS_REGEX.replace(value, " ").trim().take(120)
        return cleaned.ifEmpty { null }
    }
}
