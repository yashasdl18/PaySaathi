package com.paysaathi.app.domain.export

import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports simulated PaySathi transactions into RFC-4180 compliant CSV strings.
 * Intentionally excludes any authentication, password, or user account metadata,
 * and marks all records explicitly as DEMO simulation data.
 */
object TransactionCsvExporter {

    private val CSV_HEADERS = listOf(
        "Transaction ID",
        "Recipient Name",
        "Recipient UPI ID",
        "Amount",
        "Currency",
        "Transaction Date",
        "Transaction Status",
        "Transaction Note",
        "Risk Level",
        "Risk Score",
        "Safety Warning Summary",
        "Demo Reference",
        "Mode",
    )

    fun buildSuggestedFilename(nowMillis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).format(Date(nowMillis))
        return "paysathi_demo_transactions_$stamp.csv"
    }

    fun exportToCsv(transactions: List<SimulatedTransaction>): String {
        val builder = StringBuilder()
        builder.appendLine(CSV_HEADERS.joinToString(",") { escapeCsvField(it) })

        for (txn in transactions) {
            val amountDecimal = BigDecimal(txn.amountPaise)
                .movePointLeft(2)
                .toPlainString()
            val formattedDate = PaymentAmountValidator.formatTimestamp(txn.timestampMillis)
            val statusWithDemo = "${txn.status.name} (DEMO)"
            val riskLevelLabel = txn.safetyRiskLevel?.displayLabel ?: "Not Recorded"
            val riskScoreLabel = txn.safetyRiskScore?.toString() ?: "N/A"

            val row = listOf(
                txn.id,
                txn.recipientName ?: "Not provided",
                txn.recipientUpiId,
                amountDecimal,
                txn.currency,
                formattedDate,
                statusWithDemo,
                txn.transactionNote ?: "",
                riskLevelLabel,
                riskScoreLabel,
                txn.safetyWarningSummary ?: "",
                txn.paySathiDemoRef,
                "DEMO_SIMULATION_ONLY",
            )
            builder.appendLine(row.joinToString(",") { escapeCsvField(it) })
        }

        return builder.toString()
    }

    fun escapeCsvField(raw: String): String {
        val neutralized = if (
            raw.isNotEmpty() &&
            raw[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')
        ) {
            "'$raw"
        } else {
            raw
        }
        val needsQuotes = neutralized.contains(',') ||
            neutralized.contains('"') ||
            neutralized.contains('\n') ||
            neutralized.contains('\r')
        if (!needsQuotes) return neutralized
        val escaped = neutralized.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
