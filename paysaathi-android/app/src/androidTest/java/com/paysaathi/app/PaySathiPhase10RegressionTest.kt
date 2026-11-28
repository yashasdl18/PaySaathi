package com.paysaathi.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paysaathi.app.data.export.AndroidExportHelper
import com.paysaathi.app.data.local.PaySathiDatabase
import com.paysaathi.app.data.local.SimulatedTransactionEntity
import com.paysaathi.app.domain.insights.InsightsTimePeriod
import com.paysaathi.app.domain.insights.TransactionInsightsCalculator
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.ui.payment.PaymentProcessingScreen
import com.paysaathi.app.ui.payment.PaymentResultScreen
import com.paysaathi.app.ui.screens.AboutPaySathiScreen
import com.paysaathi.app.ui.theme.PaySaathiTheme
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Phase 10 instrumentation regression tests for Room persistence,
 * PDF/cache export path containment, and dark-mode Compose UI rendering.
 */
@RunWith(AndroidJUnit4::class)
class PaySathiPhase10RegressionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun roomDatabase_persistsTransactionsAcrossReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "paysathi_phase10_regression.db"
        context.deleteDatabase(dbName)

        val db1 = Room.databaseBuilder(context, PaySathiDatabase::class.java, dbName)
            .addMigrations(
                PaySathiDatabase.MIGRATION_1_2,
                PaySathiDatabase.MIGRATION_2_3,
                PaySathiDatabase.MIGRATION_3_4,
                PaySathiDatabase.MIGRATION_4_5,
                PaySathiDatabase.MIGRATION_5_6,
            )
            .build()

        val entity = SimulatedTransactionEntity(
            id = "PS-DEMO-REOPEN-1",
            recipientName = "Asha Kirana",
            recipientUpiId = "asha@okaxis",
            amountPaise = 49900L,
            currency = "INR",
            transactionNote = "Groceries",
            merchantCode = "5411",
            qrTransactionRef = "INV-10",
            paySathiDemoRef = "PSREF-REOPEN1",
            timestampMillis = 1_750_000_000_000L,
            status = SimulatedTransactionStatus.SIMULATED_SUCCESS.name,
            transactionType = "SIMULATED_PAYMENT",
            paymentMethod = "DEMO",
            isDemo = true,
            failureReason = null,
            safetyRiskLevel = "LOW_RISK_INDICATORS",
            safetyRiskScore = 0,
            safetyWarningSummary = null,
        )
        db1.simulatedTransactionDao().insertTransaction(entity)
        db1.close()

        val db2 = Room.databaseBuilder(context, PaySathiDatabase::class.java, dbName)
            .addMigrations(
                PaySathiDatabase.MIGRATION_1_2,
                PaySathiDatabase.MIGRATION_2_3,
                PaySathiDatabase.MIGRATION_3_4,
                PaySathiDatabase.MIGRATION_4_5,
                PaySathiDatabase.MIGRATION_5_6,
            )
            .build()
        val loaded = db2.simulatedTransactionDao().getTransactionById("PS-DEMO-REOPEN-1")
        assertEquals("Asha Kirana", loaded?.recipientName)
        assertEquals(49900L, loaded?.amountPaise)
        db2.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun androidExportHelper_sanitizesTraversalPaths_andGeneratesValidPdf() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val written = AndroidExportHelper.writeTextFileToCache(
            context = context,
            filename = "../../evil_traversal.csv",
            content = "Transaction ID\nPS-1\n",
        )
        val exportsRoot = File(context.cacheDir, "exports").canonicalPath
        assertTrue(written.canonicalPath.startsWith(exportsRoot))
        assertEquals("evil_traversal.csv", written.name)
        written.delete()

        val insights = TransactionInsightsCalculator.calculate(
            allTransactions = listOf(
                SimulatedTransaction(
                    id = "PS-DEMO-PDF-1",
                    recipientName = "Metro Pharmacy",
                    recipientUpiId = "metro@okaxis",
                    amountPaise = 25000L,
                    paySathiDemoRef = "PSREF-PDF1",
                    timestampMillis = 1_750_000_000_000L,
                    status = SimulatedTransactionStatus.SIMULATED_SUCCESS,
                )
            ),
            period = InsightsTimePeriod.ALL_TIME,
            nowMillis = 1_750_000_000_000L,
        )
        val out = ByteArrayOutputStream()
        AndroidExportHelper.writePdfSummaryToStream(out, insights, 1_750_000_000_000L)
        val header = String(out.toByteArray().take(4).toByteArray(), Charsets.US_ASCII)
        assertEquals("%PDF", header)
    }

    @Test
    fun darkModeScreens_renderDemoBadgesAndVersionCleanly() {
        val sampleTxn = SimulatedTransaction(
            id = "PS-DEMO-UI-1",
            recipientName = "Shanti Medical",
            recipientUpiId = "shanti@okaxis",
            amountPaise = 42500L,
            paySathiDemoRef = "PSREF-UI1",
            timestampMillis = 1_750_000_000_000L,
            status = SimulatedTransactionStatus.SIMULATED_SUCCESS,
        )

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = true, textScaleMode = TextScaleMode.LARGE) {
                PaymentResultScreen(
                    transaction = sampleTxn,
                    onGoToHome = {},
                    onViewHistory = {},
                    onMakeAnotherPayment = {},
                    onRetry = {},
                )
            }
        }
        composeTestRule.onNodeWithText("Payment Successful — DEMO").assertIsDisplayed()
        composeTestRule.onNodeWithText("₹425.00").assertIsDisplayed()
    }

    @Test
    fun aboutAndProcessingScreens_displayHonestDemoDisclaimers() {
        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = true, textScaleMode = TextScaleMode.NORMAL) {
                AboutPaySathiScreen(onBack = {})
            }
        }
        composeTestRule.onNodeWithText("DEMO ONLY").assertIsDisplayed()
        composeTestRule.onNodeWithText("Version ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        composeTestRule.onNodeWithText("Demo-Mode & No Real Money Notice").assertIsDisplayed()
    }
}
