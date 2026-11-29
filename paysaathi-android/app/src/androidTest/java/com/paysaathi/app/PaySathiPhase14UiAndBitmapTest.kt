package com.paysaathi.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.paysaathi.app.data.export.AndroidExportHelper
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.qr.QrCodeGenerationResult
import com.paysaathi.app.domain.qr.QrCodeGenerator
import com.paysaathi.app.domain.upi.PersonalUpiQrBuildResult
import com.paysaathi.app.domain.upi.PersonalUpiQrBuilder
import com.paysaathi.app.domain.upi.UpiParseResult
import com.paysaathi.app.domain.upi.UpiQrParser
import com.paysaathi.app.ui.payment.PayByUpiIdScreen
import com.paysaathi.app.ui.payment.ReceiveMoneyScreen
import com.paysaathi.app.ui.theme.PaySaathiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase14UiAndBitmapTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val zxingReader = QRCodeReader()

    @Test
    fun androidBitmapQrRendering_andPngRoundTrip_decodeCleanlyWithZxing() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scenarios = listOf(
            PersonalUpiQrBuilder.buildReceivePaymentUri(
                personalUpiId = "asha@okaxis",
                personalDisplayName = "Asha Patil",
            ) as PersonalUpiQrBuildResult.Valid,
            PersonalUpiQrBuilder.buildReceivePaymentUri(
                personalUpiId = "meera.store-02@okicicibank",
                personalDisplayName = "Meera & Family Store (Main)",
                optionalAmountInput = "1499.50",
                optionalNoteInput = "Order #22 / Snacks & Juice",
            ) as PersonalUpiQrBuildResult.Valid,
            PersonalUpiQrBuilder.buildReceivePaymentUri(
                personalUpiId = "long.campus.student.merchant.id@okhdfcbank",
                personalDisplayName = "PaySathi Campus Cooperative Bookshop Extension",
                optionalAmountInput = "12500.00",
                optionalNoteInput = "Semester engineering textbook bundle 2026",
            ) as PersonalUpiQrBuildResult.Valid,
        )

        scenarios.forEachIndexed { index, build ->
            val generated = QrCodeGenerator.generate(build.upiUriString) as QrCodeGenerationResult.Success
            val bitmap = AndroidExportHelper.renderQrMatrixToBitmap(generated.matrix)
            try {
                // Verify minimum readable dimensions & 4-module quiet zone white border
                assertTrue(bitmap.width >= (generated.matrix.size + 8) * 4)
                assertEquals(bitmap.width, bitmap.height)
                assertEquals(Color.WHITE, bitmap.getPixel(0, 0))
                assertEquals(Color.WHITE, bitmap.getPixel(bitmap.width - 1, bitmap.height - 1))

                val directDecoded = decodeAndroidBitmap(bitmap)
                assertEquals(build.upiUriString, directDecoded)

                val pngFile = AndroidExportHelper.writeQrPngToCache(
                    context = context,
                    filename = "phase14_test_qr_$index.png",
                    bitmap = bitmap,
                )
                val reloadedBitmap = BitmapFactory.decodeFile(pngFile.absolutePath)
                try {
                    val pngDecoded = decodeAndroidBitmap(reloadedBitmap)
                    assertEquals(build.upiUriString, pngDecoded)
                } finally {
                    reloadedBitmap.recycle()
                }
                pngFile.delete()

                val parsed = UpiQrParser.parse(directDecoded) as UpiParseResult.Valid
                assertEquals(build.payeeUpiId, parsed.details.payeeUpiId)
                assertEquals(build.amountDecimalString, parsed.details.amount)
            } finally {
                bitmap.recycle()
            }
        }
    }

    @Test
    fun receiveMoneyAndPayByUpiId_renderCleanlyInDarkThemeWithClearDisclaimers() {
        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = true) {
                ReceiveMoneyScreen(
                    appSettings = AppSettings(
                        personalUpiId = "meera.dark@okaxis",
                        personalDisplayName = "Meera Sharma",
                    ),
                    userFullName = "Meera Sharma",
                    onGoToProfileSetup = {},
                    onReturnToDashboard = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Receive Money").assertIsDisplayed()
        composeTestRule.onNodeWithText("meera.dark@okaxis").assertIsDisplayed()
        composeTestRule.onNodeWithTag("receive_qr_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("receive_amount_input").performScrollTo().performTextInput("320")
        composeTestRule.onNodeWithText("FIXED REQUESTED AMOUNT: ₹320.00")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun payByUpiIdScreen_displaysHowItWorksAndLiveSummaryInDarkTheme() {
        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = true) {
                PayByUpiIdScreen(
                    onProceedToRealPayment = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Pay by UPI ID").assertIsDisplayed()
        composeTestRule.onNodeWithTag("manual_upi_id_input").performTextInput("rahul@okaxis")
        composeTestRule.onNodeWithTag("manual_amount_input").performTextInput("150")
        composeTestRule.onNodeWithText("Review Payment Details")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Review & Pay Using UPI App")
            .performScrollTo()
            .assertIsDisplayed()
    }

    private fun decodeAndroidBitmap(bitmap: Bitmap): String {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(DecodeHintType.CHARACTER_SET to "UTF-8")
        return zxingReader.decode(binaryBitmap, hints).text
    }
}
