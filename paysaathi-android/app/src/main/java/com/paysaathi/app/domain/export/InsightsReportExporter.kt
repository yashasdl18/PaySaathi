package com.paysaathi.app.domain.export

import com.paysaathi.app.domain.insights.TransactionInsights
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates plain-text and structured lines for PaySathi Transaction Insights summary reports.
 * Always states clearly that all records are DEMO simulations with no real money transferred.
 */
object InsightsReportExporter {

    const val DEMO_REPORT_BANNER =
        "PaySathi Demo Report — No real money transactions were performed."

    const val DISCLAIMER_TEXT =
        "Disclaimer: PaySathi operates strictly in offline demo simulation mode. " +
            "All amounts, statuses, and offline QR risk scores shown above are simulated " +
            "for educational demonstration only and do not represent real banking or UPI transfers."

    fun buildSuggestedFilename(
        extension: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).format(Date(nowMillis))
        val cleanExt = extension.trimStart('.').lowercase(Locale.ENGLISH)
        return "paysathi_demo_insights_report_$stamp.$cleanExt"
    }

    fun buildReportLines(
        insights: TransactionInsights,
        exportedAtMillis: Long = System.currentTimeMillis(),
    ): List<String> {
        val exportDateText = PaymentAmountValidator.formatTimestamp(exportedAtMillis)
        val totalFormatted = PaymentAmountValidator.formatInr(insights.totalSimulatedAmountPaise)
        val averageFormatted = PaymentAmountValidator.formatInr(insights.averageSimulatedAmountPaise)
        val successPctText = String.format(Locale.ENGLISH, "%.1f%%", insights.successPercentage)
        val failurePctText = String.format(Locale.ENGLISH, "%.1f%%", insights.failurePercentage)

        return listOf(
            DEMO_REPORT_BANNER,
            "",
            "Export Date: $exportDateText",
            "Selected Reporting Period: ${insights.period.label}",
            "",
            "--- Simulated Transaction Summary ---",
            "Total Simulated Transactions: ${insights.totalCount}",
            "Simulated Successful Count: ${insights.successCount} ($successPctText)",
            "Simulated Failed Count: ${insights.failedCount} ($failurePctText)",
            "Total Simulated Amount (Successful): $totalFormatted",
            "Average Simulated Transaction Amount: $averageFormatted",
            "",
            "--- QR Safety Risk Distribution ---",
            "Low Risk Indicators: ${insights.lowRiskCount}",
            "Caution: ${insights.cautionRiskCount}",
            "High Risk: ${insights.highRiskCount}",
            "Unclassified / Earlier Demo Records: ${insights.unclassifiedRiskCount}",
            "",
            DISCLAIMER_TEXT,
        )
    }

    fun exportToPlainText(
        insights: TransactionInsights,
        exportedAtMillis: Long = System.currentTimeMillis(),
    ): String = buildReportLines(insights, exportedAtMillis).joinToString(separator = "\n")
}
