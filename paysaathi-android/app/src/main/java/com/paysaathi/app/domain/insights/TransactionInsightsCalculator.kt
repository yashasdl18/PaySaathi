package com.paysaathi.app.domain.insights

import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.safety.QrRiskLevel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class InsightsTimePeriod(val label: String) {
    ALL_TIME("All Time"),
    LAST_7_DAYS("Last 7 Days"),
    LAST_30_DAYS("Last 30 Days"),
    THIS_MONTH("This Month"),
}

data class DailyInsightPoint(
    val dayLabel: String,
    val dayStartMillis: Long,
    val totalCount: Int,
    val successCount: Int,
    val failedCount: Int,
    val successfulAmountPaise: Long,
)

data class TransactionInsights(
    val period: InsightsTimePeriod = InsightsTimePeriod.ALL_TIME,
    val totalCount: Int = 0,
    val successCount: Int = 0,
    val failedCount: Int = 0,
    val totalSimulatedAmountPaise: Long = 0L,
    val averageSimulatedAmountPaise: Long = 0L,
    val successPercentage: Float = 0f,
    val failurePercentage: Float = 0f,
    val highRiskCount: Int = 0,
    val cautionRiskCount: Int = 0,
    val lowRiskCount: Int = 0,
    val unclassifiedRiskCount: Int = 0,
    val dailySeries: List<DailyInsightPoint> = emptyList(),
)

/**
 * Pure-Kotlin aggregator computing offline insights directly from stored Room transactions.
 * Never fabricates data points; empty periods return zeroes and an empty dailySeries.
 */
object TransactionInsightsCalculator {

    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    private val DAY_FORMATTER = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM", Locale.ENGLISH)
    }

    fun filterByPeriod(
        transactions: List<SimulatedTransaction>,
        period: InsightsTimePeriod,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<SimulatedTransaction> {
        val cutoffMillis = cutoffMillisFor(period, nowMillis) ?: return transactions
        return transactions.filter { it.timestampMillis in cutoffMillis..nowMillis + DAY_MILLIS }
    }

    fun cutoffMillisFor(
        period: InsightsTimePeriod,
        nowMillis: Long = System.currentTimeMillis(),
    ): Long? {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return when (period) {
            InsightsTimePeriod.ALL_TIME -> null
            InsightsTimePeriod.LAST_7_DAYS -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis
            }
            InsightsTimePeriod.LAST_30_DAYS -> {
                cal.add(Calendar.DAY_OF_YEAR, -29)
                cal.timeInMillis
            }
            InsightsTimePeriod.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis
            }
        }
    }

    fun calculate(
        allTransactions: List<SimulatedTransaction>,
        period: InsightsTimePeriod,
        nowMillis: Long = System.currentTimeMillis(),
    ): TransactionInsights {
        val scoped = filterByPeriod(allTransactions, period, nowMillis)
        if (scoped.isEmpty()) {
            return TransactionInsights(period = period)
        }

        val successfulTxns = scoped.filter {
            it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS && it.amountPaise > 0L
        }
        val failedCount = scoped.count {
            it.status == SimulatedTransactionStatus.SIMULATED_FAILED
        }
        val totalCount = scoped.size
        val successCount = successfulTxns.size
        val totalSuccessPaise = successfulTxns.sumOf { it.amountPaise }
        val avgPaise = if (successCount > 0) totalSuccessPaise / successCount else 0L

        val successPct = (successCount.toFloat() / totalCount.toFloat()) * 100f
        val failurePct = (failedCount.toFloat() / totalCount.toFloat()) * 100f

        val highRiskCount = scoped.count { it.safetyRiskLevel == QrRiskLevel.HIGH_RISK }
        val cautionRiskCount = scoped.count { it.safetyRiskLevel == QrRiskLevel.CAUTION }
        val lowRiskCount = scoped.count { it.safetyRiskLevel == QrRiskLevel.LOW_RISK_INDICATORS }
        val unclassifiedCount = scoped.count { it.safetyRiskLevel == null }

        val dayFormatter = DAY_FORMATTER.get() ?: SimpleDateFormat("dd MMM", Locale.ENGLISH)
        val dailySeries = scoped
            .groupBy { dayStartMillis(it.timestampMillis) }
            .toSortedMap()
            .map { (dayStart, txns) ->
                val daySuccess = txns.filter {
                    it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS && it.amountPaise > 0L
                }
                val dayFailed = txns.count {
                    it.status == SimulatedTransactionStatus.SIMULATED_FAILED
                }
                DailyInsightPoint(
                    dayLabel = dayFormatter.format(Date(dayStart)),
                    dayStartMillis = dayStart,
                    totalCount = txns.size,
                    successCount = daySuccess.size,
                    failedCount = dayFailed,
                    successfulAmountPaise = daySuccess.sumOf { it.amountPaise },
                )
            }

        return TransactionInsights(
            period = period,
            totalCount = totalCount,
            successCount = successCount,
            failedCount = failedCount,
            totalSimulatedAmountPaise = totalSuccessPaise,
            averageSimulatedAmountPaise = avgPaise,
            successPercentage = successPct,
            failurePercentage = failurePct,
            highRiskCount = highRiskCount,
            cautionRiskCount = cautionRiskCount,
            lowRiskCount = lowRiskCount,
            unclassifiedRiskCount = unclassifiedCount,
            dailySeries = dailySeries,
        )
    }

    private fun dayStartMillis(timestampMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestampMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
