package com.paysaathi.app

import com.paysaathi.app.domain.payment.AmountValidationResult
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentAmountValidatorTest {

    @Test
    fun parseAndValidate_validAmounts_returnExactPaiseAndFormattedInr() {
        val whole = PaymentAmountValidator.parseAndValidate("250")
        assertTrue(whole is AmountValidationResult.Valid)
        whole as AmountValidationResult.Valid
        assertEquals(25000L, whole.amountPaise)
        assertEquals("250.00", whole.decimalString)
        assertEquals("₹250.00", whole.formattedInr)

        val decimal = PaymentAmountValidator.parseAndValidate("1250.5")
        assertTrue(decimal is AmountValidationResult.Valid)
        decimal as AmountValidationResult.Valid
        assertEquals(125050L, decimal.amountPaise)
        assertEquals("1250.50", decimal.decimalString)
        assertEquals("₹1,250.50", decimal.formattedInr)

        val cap = PaymentAmountValidator.parseAndValidate("100000.00")
        assertTrue(cap is AmountValidationResult.Valid)
        cap as AmountValidationResult.Valid
        assertEquals(10_000_000L, cap.amountPaise)
        assertEquals("₹1,00,000.00", cap.formattedInr)
    }

    @Test
    fun parseAndValidate_invalidAmounts_areRejected() {
        val invalidInputs = listOf(
            null,
            "",
            "   ",
            "0",
            "0.00",
            "-10",
            "-0.50",
            "abc",
            "12.345",
            "1,000",
            "100000.01",
            "9999999",
            "12..34",
        )

        invalidInputs.forEach { input ->
            val result = PaymentAmountValidator.parseAndValidate(input)
            assertTrue("Expected Invalid for '$input'", result is AmountValidationResult.Invalid)
        }
    }
}
