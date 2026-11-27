package com.paysaathi.app

import com.paysaathi.app.domain.upi.UpiParseResult
import com.paysaathi.app.domain.upi.UpiQrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiQrParserTest {

    // 1. Valid UPI QR with amount
    @Test
    fun parse_validUpiQrWithAmount_returnsValidDetails() {
        val result = UpiQrParser.parse(
            "upi://pay?pa=merchant.store@okaxis&pn=Shanti%20Medical&am=250.50&cu=INR"
        )

        assertTrue(result is UpiParseResult.Valid)
        val details = (result as UpiParseResult.Valid).details
        assertEquals("merchant.store@okaxis", details.payeeUpiId)
        assertEquals("Shanti Medical", details.payeeName)
        assertEquals("250.50", details.amount)
        assertEquals("INR", details.currency)
        assertNull(details.transactionNote)
    }

    // 2. Valid UPI QR without amount
    @Test
    fun parse_validUpiQrWithoutAmount_returnsNullAmountAndDefaultCurrency() {
        val result = UpiQrParser.parse(
            "upi://pay?pa=ramesh.kirana@ybl&pn=Ramesh%20Kirana"
        )

        assertTrue(result is UpiParseResult.Valid)
        val details = (result as UpiParseResult.Valid).details
        assertEquals("ramesh.kirana@ybl", details.payeeUpiId)
        assertEquals("Ramesh Kirana", details.payeeName)
        assertNull(details.amount)
        assertEquals("INR", details.currency)
    }

    // 3. URL-encoded payee name (both %20 and + encoding)
    @Test
    fun parse_urlEncodedPayeeName_decodesProperly() {
        val result = UpiQrParser.parse(
            "upi://pay?pa=bakery@hdfcbank&pn=Anand%20%26%20Sons+Bakery&am=100"
        )

        assertTrue(result is UpiParseResult.Valid)
        val details = (result as UpiParseResult.Valid).details
        assertEquals("Anand & Sons Bakery", details.payeeName)
        assertEquals("100", details.amount)
    }

    // 4. Optional transaction note (plus optional mc and tr)
    @Test
    fun parse_optionalTransactionNoteAndMerchantMetadata_extractsFields() {
        val result = UpiQrParser.parse(
            "upi://pay?pa=clinic@icici&pn=City%20Clinic&tn=Doctor%20Consultation&mc=8011&tr=TXN2026001&cu=inr"
        )

        assertTrue(result is UpiParseResult.Valid)
        val details = (result as UpiParseResult.Valid).details
        assertEquals("clinic@icici", details.payeeUpiId)
        assertEquals("City Clinic", details.payeeName)
        assertEquals("Doctor Consultation", details.transactionNote)
        assertEquals("8011", details.merchantCode)
        assertEquals("TXN2026001", details.transactionRef)
        assertEquals("INR", details.currency)
    }

    // 5. Missing UPI ID
    @Test
    fun parse_missingUpiId_returnsInvalid() {
        val result = UpiQrParser.parse(
            "upi://pay?pn=Unknown%20Payee&am=500&cu=INR"
        )

        assertTrue(result is UpiParseResult.Invalid)
    }

    // 6. Invalid UPI ID
    @Test
    fun parse_invalidUpiIdFormat_returnsInvalid() {
        val malformedIds = listOf(
            "upi://pay?pa=not_a_upi_id&am=50",
            "upi://pay?pa=@okicici&am=50",
            "upi://pay?pa=user@&am=50",
            "upi://pay?pa=user..name@okaxis&am=50",
            "upi://pay?pa=user+alias@okaxis&am=50",
            "upi://pay?pa=user@@okaxis&am=50",
        )

        malformedIds.forEach { uri ->
            val result = UpiQrParser.parse(uri)
            assertTrue("Expected Invalid for $uri", result is UpiParseResult.Invalid)
        }
    }

    // 7. Invalid amount (non-numeric, zero, excessive decimals)
    @Test
    fun parse_invalidAmount_returnsInvalid() {
        val badAmounts = listOf(
            "upi://pay?pa=shop@okicici&am=abc",
            "upi://pay?pa=shop@okicici&am=0",
            "upi://pay?pa=shop@okicici&am=0.00",
            "upi://pay?pa=shop@okicici&am=12.345",
            "upi://pay?pa=shop@okicici&am=1,000",
        )

        badAmounts.forEach { uri ->
            val result = UpiQrParser.parse(uri)
            assertTrue("Expected Invalid for $uri", result is UpiParseResult.Invalid)
        }
    }

    // 8. Negative amount
    @Test
    fun parse_negativeAmount_returnsInvalid() {
        val result = UpiQrParser.parse(
            "upi://pay?pa=shop@okicici&am=-150.00&cu=INR"
        )

        assertTrue(result is UpiParseResult.Invalid)
    }

    // 9. Malformed URI
    @Test
    fun parse_malformedUri_returnsInvalid() {
        val malformed = listOf(
            "upi://",
            "upi://pay",
            "upi://pay?",
            "upi://pay%20now?pa=shop@okicici",
            "upi://pay?pa=shop@okicici&pn=%ZZbad",
        )

        malformed.forEach { uri ->
            val result = UpiQrParser.parse(uri)
            assertTrue("Expected Invalid for $uri", result is UpiParseResult.Invalid)
        }
    }

    // 10. Unsupported URL (https://...)
    @Test
    fun parse_httpsUrl_returnsUnsupported() {
        val result = UpiQrParser.parse("https://malicious-example.com/claim-prize")

        assertTrue(result is UpiParseResult.Unsupported)
    }

    // 11. Unsupported URI scheme (tel:, intent://, upi://mandate)
    @Test
    fun parse_unsupportedSchemesAndActions_returnsUnsupported() {
        val unsupported = listOf(
            "tel:+919876543210",
            "intent://pay?pa=shop@ybl#Intent;end",
            "upi://mandate?pa=shop@ybl&am=500",
        )

        unsupported.forEach { uri ->
            val result = UpiQrParser.parse(uri)
            assertTrue("Expected Unsupported for $uri", result is UpiParseResult.Unsupported)
        }
    }

    // 12. Arbitrary text QR
    @Test
    fun parse_arbitraryTextQr_returnsUnsupported() {
        val result = UpiQrParser.parse("WIFI:S:HomeNetwork;T:WPA;P:secret123;;")

        assertTrue(result is UpiParseResult.Unsupported)
    }

    // 13. Empty QR result
    @Test
    fun parse_emptyOrNullQr_returnsInvalid() {
        assertTrue(UpiQrParser.parse(null) is UpiParseResult.Invalid)
        assertTrue(UpiQrParser.parse("") is UpiParseResult.Invalid)
        assertTrue(UpiQrParser.parse("   \n\t  ") is UpiParseResult.Invalid)
    }

    // 14. Unexpected query parameters (gracefully ignored)
    @Test
    fun parse_unexpectedQueryParameters_areIgnoredGracefully() {
        val result = UpiQrParser.parse(
            "upi://pay?pa=grocery@sbi&pn=Fresh%20Mart&am=75&mode=02&purpose=00&orgid=159002&sign=ABC123=="
        )

        assertTrue(result is UpiParseResult.Valid)
        val details = (result as UpiParseResult.Valid).details
        assertEquals("grocery@sbi", details.payeeUpiId)
        assertEquals("Fresh Mart", details.payeeName)
        assertEquals("75", details.amount)
        assertEquals("INR", details.currency)
    }
}
