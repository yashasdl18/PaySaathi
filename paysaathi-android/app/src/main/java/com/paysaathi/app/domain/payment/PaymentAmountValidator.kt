package com.paysaathi.app.domain.payment

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface AmountValidationResult {
    data class Valid(
        val amountPaise: Long,
        val decimalString: String,
        val formattedInr: String,
    ) : AmountValidationResult

    data class Invalid(val message: String) : AmountValidationResult
}

/**
 * Pure-Kotlin validator and INR formatter for Phase 5 simulated UPI payments.
 */
object PaymentAmountValidator {

    const val MAX_SIMULATED_AMOUNT_PAISE: Long = 10_000_000L // ₹1,00,000.00
    private val AMOUNT_SYNTAX_REGEX = Regex("^\\d+(?:\\.\\d+)?$")
    private val MAX_AMOUNT_DECIMAL = BigDecimal("100000.00")
    private val TIMESTAMP_FORMATTER = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    }

    fun parseAndValidate(rawInput: String?): AmountValidationResult {
        val trimmed = rawInput?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            return AmountValidationResult.Invalid("Please enter a payment amount.")
        }

        if (trimmed.startsWith("-")) {
            return AmountValidationResult.Invalid("Amount must be greater than ₹0.")
        }

        if (!AMOUNT_SYNTAX_REGEX.matches(trimmed)) {
            return AmountValidationResult.Invalid("Please enter a valid numeric amount.")
        }

        val decimal = try {
            BigDecimal(trimmed)
        } catch (_: NumberFormatException) {
            return AmountValidationResult.Invalid("Please enter a valid numeric amount.")
        }

        if (decimal.scale() > 2) {
            return AmountValidationResult.Invalid("Amount can have at most 2 decimal places.")
        }

        if (decimal <= BigDecimal.ZERO) {
            return AmountValidationResult.Invalid("Amount must be greater than ₹0.")
        }

        if (decimal > MAX_AMOUNT_DECIMAL) {
            return AmountValidationResult.Invalid(
                "Simulated payment amount cannot exceed ₹1,00,000.00."
            )
        }

        val normalized = decimal.setScale(2, RoundingMode.UNNECESSARY)
        val paise = normalized.movePointRight(2).longValueExact()

        return AmountValidationResult.Valid(
            amountPaise = paise,
            decimalString = normalized.toPlainString(),
            formattedInr = formatInr(paise),
        )
    }

    fun formatInr(amountPaise: Long): String {
        val isNegative = amountPaise < 0L
        val absPaise = kotlin.math.abs(amountPaise)
        val rupees = absPaise / 100L
        val paisePart = (absPaise % 100L).toString().padStart(2, '0')
        val groupedRupees = formatIndianGrouping(rupees)
        val sign = if (isNegative) "-" else ""
        return "${sign}₹$groupedRupees.$paisePart"
    }

    private fun formatIndianGrouping(rupees: Long): String {
        val digits = rupees.toString()
        if (digits.length <= 3) return digits

        val lastThree = digits.takeLast(3)
        var remaining = digits.dropLast(3)
        val groups = mutableListOf<String>()
        while (remaining.length > 2) {
            groups.add(0, remaining.takeLast(2))
            remaining = remaining.dropLast(2)
        }
        if (remaining.isNotEmpty()) {
            groups.add(0, remaining)
        }
        return groups.joinToString(",") + "," + lastThree
    }

    fun formatTimestamp(timestampMillis: Long): String {
        val formatter = TIMESTAMP_FORMATTER.get()
            ?: SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
        return formatter.format(Date(timestampMillis))
    }
}
