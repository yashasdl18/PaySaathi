package com.paysaathi.app

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.paysaathi.app.domain.qr.QrCodeGenerationResult
import com.paysaathi.app.domain.qr.QrCodeGenerator
import com.paysaathi.app.domain.qr.QrCodeMatrix
import com.paysaathi.app.domain.qr.RenderedQrImage
import com.paysaathi.app.domain.upi.PersonalUpiQrBuildResult
import com.paysaathi.app.domain.upi.PersonalUpiQrBuilder
import com.paysaathi.app.domain.upi.UpiParseResult
import com.paysaathi.app.domain.upi.UpiQrParser
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 14 ISO/IEC 18004 QR Interoperability & Reliability Tests.
 *
 * Uses an independent, trusted third-party QR decoder (`com.google.zxing.qrcode.QRCodeReader`)
 * to verify every generated QR matrix and rendered quiet-zone image decodes cleanly back to the
 * exact original payload and round-trips through [UpiQrParser].
 */
class Phase14QrInteroperabilityTest {

    private val zxingReader = QRCodeReader()

    @Test
    fun zxingDecoder_verifiesSimpleAmountFreeFixedAmountAndNoteUpiQrs() {
        val simpleUri = "upi://pay?pa=meera%40okaxis&cu=INR"
        decodeAndVerifyUpiQr(
            payload = simpleUri,
            expectedUpiId = "meera@okaxis",
            expectedName = null,
            expectedAmount = null,
            expectedNote = null,
        )

        val amountFreeBuild = PersonalUpiQrBuilder.buildReceivePaymentUri(
            personalUpiId = "asha.patil@okaxis",
            personalDisplayName = "Asha Patil",
            optionalAmountInput = "",
            optionalNoteInput = "",
        ) as PersonalUpiQrBuildResult.Valid
        decodeAndVerifyUpiQr(
            payload = amountFreeBuild.upiUriString,
            expectedUpiId = "asha.patil@okaxis",
            expectedName = "Asha Patil",
            expectedAmount = null,
            expectedNote = null,
        )

        val fixedAmountBuild = PersonalUpiQrBuilder.buildReceivePaymentUri(
            personalUpiId = "shop.counter@ybl",
            personalDisplayName = "Ramesh General Store",
            optionalAmountInput = "499.50",
            optionalNoteInput = "Monthly Ration Bill",
        ) as PersonalUpiQrBuildResult.Valid
        decodeAndVerifyUpiQr(
            payload = fixedAmountBuild.upiUriString,
            expectedUpiId = "shop.counter@ybl",
            expectedName = "Ramesh General Store",
            expectedAmount = "499.50",
            expectedNote = "Monthly Ration Bill",
        )
    }

    @Test
    fun zxingDecoder_verifiesEncodedSpacesAndValidSpecialCharacters() {
        val build = PersonalUpiQrBuilder.buildReceivePaymentUri(
            personalUpiId = "care_desk-01.india@okhdfcbank",
            personalDisplayName = "Meera & Sons (Unit-2) Co.",
            optionalAmountInput = "1250.75",
            optionalNoteInput = "Order #45 / Tea, Snacks & Milk",
        ) as PersonalUpiQrBuildResult.Valid

        // Strict RFC-3986 space encoding (%20, never '+')
        assertTrue(build.upiUriString.contains("%20"))

        val decoded = decodeMatrixWithZxing(build.upiUriString).decodedText
        assertEquals(build.upiUriString, decoded)

        val parsed = UpiQrParser.parse(decoded) as UpiParseResult.Valid
        assertEquals("care_desk-01.india@okhdfcbank", parsed.details.payeeUpiId)
        assertEquals("Meera & Sons (Unit-2) Co.", parsed.details.payeeName)
        assertEquals("1250.75", parsed.details.amount)
        assertEquals("Order #45 / Tea, Snacks & Milk", parsed.details.transactionNote)
        assertEquals("INR", parsed.details.currency)
    }

    @Test
    fun zxingDecoder_verifiesUtf8UnicodePayloadsAndLongUpiPayloads() {
        // Long valid UPI URI crossing into Version 7+ (version info + multi-alignment)
        val longUpiBuild = PersonalUpiQrBuilder.buildReceivePaymentUri(
            personalUpiId = "student.project.merchant.handle@okicicibank",
            personalDisplayName = "PaySathi Verified Student Store Unit Twelve Branch North",
            optionalAmountInput = "99999.99",
            optionalNoteInput = "Semester book bundle invoice 2026 ref AB-994210",
        ) as PersonalUpiQrBuildResult.Valid
        val longResult = decodeMatrixWithZxing(longUpiBuild.upiUriString)
        assertEquals(longUpiBuild.upiUriString, longResult.decodedText)
        assertTrue(longResult.version >= 7)

        // Direct UTF-8 payload with non-ASCII Devanagari characters
        val utf8Payload = "upi://pay?pa=asha%40okaxis&pn=आशा%20स्टोर&tn=चाय%20और%20नाश्ता&cu=INR"
        val utf8Decoded = decodeMatrixWithZxing(utf8Payload)
        assertEquals(utf8Payload, utf8Decoded.decodedText)

        // Direct non-percent-encoded UTF-8 string through QrCodeGenerator -> ZXing
        val directUnicode = "PaySathi · मीरा स्टोर ₹250.00 · धन्यवाद"
        assertTrue(directUnicode.toByteArray(StandardCharsets.UTF_8).size > directUnicode.length)
        assertEquals(directUnicode, decodeMatrixWithZxing(directUnicode).decodedText)
    }

    @Test
    fun zxingDecoder_verifiesAllSupportedQrVersionsFromV1ThroughV22() {
        // Test representative byte lengths covering Versions 1..22 (including boundaries:
        // V1->V2, V6->V7 version info, V9->V10 16-bit char count, V15->V16, V21->V22)
        val byteLengths = listOf(
            14,   // V1
            24,   // V2
            40,   // V3
            60,   // V4
            80,   // V5
            104,  // V6
            120,  // V7 (first version with version-info blocks & 3x3 alignment)
            150,  // V8 (2-group block interleaving begins)
            178,  // V9 (max 8-bit char count version)
            210,  // V10 (16-bit char count begins)
            250,  // V11
            286,  // V12
            330,  // V13
            361,  // V14 (4x4 alignment begins)
            410,  // V15
            449,  // V16
            500,  // V17 (exceeded old V15 412-byte limit)
            558,  // V18
            620,  // V19
            665,  // V20
            710,  // V21 (5x5 alignment begins)
            QrCodeGenerator.MAX_SUPPORTED_UTF8_BYTES, // V22 (779 bytes max)
        )

        val seenVersions = mutableSetOf<Int>()
        val alphabet = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz-_"
        for (len in byteLengths) {
            val payload = buildString(len) {
                val prefix = if (len <= 28) "upi://pay?pa=" else "upi://pay?pa=vtest@okaxis&tn="
                append(prefix)
                while (length < len) {
                    append(alphabet[(length * 17 + length / 7) % alphabet.length])
                }
            }
            assertEquals(len, payload.toByteArray(StandardCharsets.UTF_8).size)
            val result = decodeMatrixWithZxing(payload)
            assertEquals("Payload mismatch at byteLen=$len (V${result.version})", payload, result.decodedText)
            seenVersions.add(result.version)
        }

        // Confirm Versions 1..22 were genuinely exercised
        assertEquals((1..22).toSet(), seenVersions)

        // Confirm anything larger than MAX_SUPPORTED_UTF8_BYTES fails gracefully
        val tooLong = QrCodeGenerator.generate("X".repeat(QrCodeGenerator.MAX_SUPPORTED_UTF8_BYTES + 1))
        assertTrue(tooLong is QrCodeGenerationResult.Error)
    }

    @Test
    fun renderedQrImage_enforcesFourModuleQuietZoneAndExactDimensions() {
        val build = PersonalUpiQrBuilder.buildReceivePaymentUri(
            personalUpiId = "asha@okaxis",
            personalDisplayName = "Asha Patil",
            optionalAmountInput = "100",
        ) as PersonalUpiQrBuildResult.Valid

        val gen = QrCodeGenerator.generate(build.upiUriString) as QrCodeGenerationResult.Success
        val rendered = gen.matrix.toGrayscaleLuminance(
            quietZoneModules = QrCodeGenerator.DEFAULT_QUIET_ZONE_MODULES,
            moduleSizePx = 8,
        )

        val expectedSizePx = (gen.matrix.size + 8) * 8
        assertEquals(expectedSizePx, rendered.width)
        assertEquals(expectedSizePx, rendered.height)
        assertEquals(4, rendered.quietZoneModules)
        assertEquals(expectedSizePx * expectedSizePx, rendered.grayscalePixels.size)

        // Verify all 4 quiet-zone margins (32px thick at 8px/module) are strictly pure white (0xFF)
        val marginPx = 4 * 8
        for (y in 0 until rendered.height) {
            for (x in 0 until rendered.width) {
                val inQuietBorder = x < marginPx ||
                    x >= rendered.width - marginPx ||
                    y < marginPx ||
                    y >= rendered.height - marginPx
                if (inQuietBorder) {
                    assertEquals(
                        "Quiet zone pixel ($x, $y) must be white",
                        0xFF.toByte(),
                        rendered.grayscalePixels[y * rendered.width + x],
                    )
                }
            }
        }

        // Verify rendered image decodes cleanly with ZXing
        val decoded = decodeRenderedImage(rendered)
        assertEquals(build.upiUriString, decoded)
    }

    private fun decodeAndVerifyUpiQr(
        payload: String,
        expectedUpiId: String,
        expectedName: String?,
        expectedAmount: String?,
        expectedNote: String?,
    ) {
        val decoded = decodeMatrixWithZxing(payload)
        assertEquals(payload, decoded.decodedText)

        val parsed = UpiQrParser.parse(decoded.decodedText)
        assertTrue("Decoded QR failed UpiQrParser validation", parsed is UpiParseResult.Valid)
        val details = (parsed as UpiParseResult.Valid).details
        assertEquals(expectedUpiId, details.payeeUpiId)
        assertEquals(expectedName, details.payeeName)
        assertEquals(expectedAmount, details.amount)
        assertEquals(expectedNote, details.transactionNote)
        assertEquals("INR", details.currency)
    }

    private data class DecodedQrOutcome(
        val version: Int,
        val decodedText: String,
    )

    private fun decodeMatrixWithZxing(payload: String): DecodedQrOutcome {
        val generated = QrCodeGenerator.generate(payload)
        assertTrue("Expected QR generation success for '$payload'", generated is QrCodeGenerationResult.Success)
        val success = generated as QrCodeGenerationResult.Success
        val rendered = success.matrix.toGrayscaleLuminance(
            quietZoneModules = QrCodeGenerator.DEFAULT_QUIET_ZONE_MODULES,
            moduleSizePx = 6,
        )
        val decoded = decodeRenderedImage(rendered)
        return DecodedQrOutcome(version = success.version, decodedText = decoded)
    }

    private fun decodeRenderedImage(rendered: RenderedQrImage): String {
        val source = GrayscaleLuminanceSource(
            width = rendered.width,
            height = rendered.height,
            pixels = rendered.grayscalePixels,
        )
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.CHARACTER_SET to "UTF-8",
        )
        return zxingReader.decode(bitmap, hints).text
    }

    private class GrayscaleLuminanceSource(
        width: Int,
        height: Int,
        private val pixels: ByteArray,
    ) : LuminanceSource(width, height) {

        override fun getRow(y: Int, row: ByteArray?): ByteArray {
            val out = if (row != null && row.size >= width) row else ByteArray(width)
            System.arraycopy(pixels, y * width, out, 0, width)
            return out
        }

        override fun getMatrix(): ByteArray = pixels.copyOf()
    }
}
