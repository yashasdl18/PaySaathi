package com.paysaathi.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.paysaathi.app.data.repository.RealPaymentRepository
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.model.UserReportedPaymentStatus
import com.paysaathi.app.domain.safety.QrRiskLevel
import java.util.Calendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TransactionStatusFilter(val label: String) {
    ALL("All"),
    SUCCESS("Simulated Success"),
    FAILED("Simulated Failed"),
}

enum class TransactionRiskFilter(val label: String) {
    ALL("All Risks"),
    LOW_RISK("Low Risk"),
    CAUTION("Caution"),
    HIGH_RISK("High Risk"),
}

enum class TransactionDateFilter(val label: String) {
    ALL("All Dates"),
    TODAY("Today"),
    LAST_7_DAYS("Last 7 Days"),
    LAST_30_DAYS("Last 30 Days"),
    THIS_MONTH("This Month"),
}

enum class TransactionAmountFilter(val label: String) {
    ALL("All Amounts"),
    UP_TO_500("Up to ₹500"),
    FROM_501_TO_10000("₹501 – ₹10,000"),
    ABOVE_10000("Above ₹10,000"),
}

enum class TransactionSortOrder(val label: String) {
    NEWEST("Newest First"),
    OLDEST("Oldest First"),
    AMOUNT_HIGH("Amount: High–Low"),
    AMOUNT_LOW("Amount: Low–High"),
}

enum class RealAttemptStatusFilter(
    val label: String,
    val targetStatus: RealPaymentAttemptStatus?,
) {
    ALL("All Statuses", null),
    INTERRUPTED("Interrupted", RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION),
    PENDING("Pending / Unknown", RealPaymentAttemptStatus.PENDING_UNVERIFIED),
    RETURNED("Returned", RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED),
    SUCCESS_UNVERIFIED("Success (Unverified)", RealPaymentAttemptStatus.SUCCESS_UNVERIFIED),
    FAILED_UNVERIFIED("Failed (Unverified)", RealPaymentAttemptStatus.FAILED_UNVERIFIED),
    INITIATED("Initiated", RealPaymentAttemptStatus.INITIATED),
    LAUNCH_FAILED("Launch Failed", RealPaymentAttemptStatus.LAUNCH_FAILED),
}

enum class RealAttemptSortOrder(val label: String) {
    NEWEST("Newest First"),
    OLDEST("Oldest First"),
    AMOUNT_HIGH("Amount: High–Low"),
    AMOUNT_LOW("Amount: Low–High"),
}

private data class HistoryFilterParams(
    val query: String,
    val statusFilter: TransactionStatusFilter,
    val riskFilter: TransactionRiskFilter,
    val dateFilter: TransactionDateFilter,
    val amountFilter: TransactionAmountFilter,
    val sortOrder: TransactionSortOrder,
    val realStatusFilter: RealAttemptStatusFilter,
    val realSortOrder: RealAttemptSortOrder,
    val refreshing: Boolean,
)

data class HistoryUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val searchQuery: String = "",
    val statusFilter: TransactionStatusFilter = TransactionStatusFilter.ALL,
    val riskFilter: TransactionRiskFilter = TransactionRiskFilter.ALL,
    val dateFilter: TransactionDateFilter = TransactionDateFilter.ALL,
    val amountFilter: TransactionAmountFilter = TransactionAmountFilter.ALL,
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST,
    val realStatusFilter: RealAttemptStatusFilter = RealAttemptStatusFilter.ALL,
    val realSortOrder: RealAttemptSortOrder = RealAttemptSortOrder.NEWEST,
    val totalTransactionCount: Int = 0,
    val successTransactionCount: Int = 0,
    val failedTransactionCount: Int = 0,
    val validTotalPaise: Long = 0L,
    val allTransactions: List<SimulatedTransaction> = emptyList(),
    val transactions: List<SimulatedTransaction> = emptyList(),
    val allRealAttempts: List<RealPaymentAttempt> = emptyList(),
    val realAttempts: List<RealPaymentAttempt> = emptyList(),
    val unreviewedInterruptedCount: Int = 0,
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            statusFilter != TransactionStatusFilter.ALL ||
            riskFilter != TransactionRiskFilter.ALL ||
            dateFilter != TransactionDateFilter.ALL ||
            amountFilter != TransactionAmountFilter.ALL ||
            sortOrder != TransactionSortOrder.NEWEST

    val hasActiveRealFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            realStatusFilter != RealAttemptStatusFilter.ALL ||
            realSortOrder != RealAttemptSortOrder.NEWEST
}

class HistoryViewModel(
    private val transactionRepository: TransactionRepository,
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val realPaymentRepository: RealPaymentRepository? = null,
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val statusFilterFlow = MutableStateFlow(TransactionStatusFilter.ALL)
    private val riskFilterFlow = MutableStateFlow(TransactionRiskFilter.ALL)
    private val dateFilterFlow = MutableStateFlow(TransactionDateFilter.ALL)
    private val amountFilterFlow = MutableStateFlow(TransactionAmountFilter.ALL)
    private val sortOrderFlow = MutableStateFlow(TransactionSortOrder.NEWEST)
    private val realStatusFilterFlow = MutableStateFlow(RealAttemptStatusFilter.ALL)
    private val realSortOrderFlow = MutableStateFlow(RealAttemptSortOrder.NEWEST)
    private val refreshingFlow = MutableStateFlow(false)

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val demoFilterFlow = combine(
                searchQueryFlow,
                statusFilterFlow,
                riskFilterFlow,
                dateFilterFlow,
                amountFilterFlow,
            ) { query, status, risk, date, amount ->
                HistoryFilterParams(
                    query = query,
                    statusFilter = status,
                    riskFilter = risk,
                    dateFilter = date,
                    amountFilter = amount,
                    sortOrder = TransactionSortOrder.NEWEST,
                    realStatusFilter = RealAttemptStatusFilter.ALL,
                    realSortOrder = RealAttemptSortOrder.NEWEST,
                    refreshing = false,
                )
            }.combine(sortOrderFlow) { params, sort ->
                params.copy(sortOrder = sort)
            }

            val filtersFlow = combine(
                demoFilterFlow,
                realStatusFilterFlow,
                realSortOrderFlow,
                refreshingFlow,
            ) { params, realStatus, realSort, refreshing ->
                params.copy(
                    realStatusFilter = realStatus,
                    realSortOrder = realSort,
                    refreshing = refreshing,
                )
            }

            val realAttemptsSource: Flow<List<RealPaymentAttempt>> =
                realPaymentRepository?.observeAllAttempts() ?: flowOf(emptyList())

            combine(
                transactionRepository.observeAllTransactions(),
                transactionRepository.observeValidTotalPaise(),
                realAttemptsSource,
                filtersFlow,
            ) { allTransactions, validTotalPaise, allRealAttempts, params ->
                val sortedAll = allTransactions.sortedByDescending { it.timestampMillis }
                val filtered = filterAndSortTransactions(
                    transactions = sortedAll,
                    params = params,
                    nowMillis = timeProvider(),
                )
                val sortedReal = allRealAttempts.sortedByDescending { it.timestampMillis }
                val filteredReal = filterAndSortRealAttempts(
                    attempts = sortedReal,
                    rawQuery = params.query,
                    statusFilter = params.realStatusFilter,
                    sortOrder = params.realSortOrder,
                )
                HistoryUiState(
                    isLoading = false,
                    isRefreshing = params.refreshing,
                    searchQuery = params.query,
                    statusFilter = params.statusFilter,
                    riskFilter = params.riskFilter,
                    dateFilter = params.dateFilter,
                    amountFilter = params.amountFilter,
                    sortOrder = params.sortOrder,
                    realStatusFilter = params.realStatusFilter,
                    realSortOrder = params.realSortOrder,
                    totalTransactionCount = sortedAll.size,
                    successTransactionCount = sortedAll.count {
                        it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS
                    },
                    failedTransactionCount = sortedAll.count {
                        it.status == SimulatedTransactionStatus.SIMULATED_FAILED
                    },
                    validTotalPaise = validTotalPaise,
                    allTransactions = sortedAll,
                    transactions = filtered,
                    allRealAttempts = sortedReal,
                    realAttempts = filteredReal,
                    unreviewedInterruptedCount = sortedReal.count {
                        it.status == RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION &&
                            !it.hasUserObservation
                    },
                )
            }.collect { nextState ->
                _uiState.value = nextState
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
    }

    fun onStatusFilterChange(filter: TransactionStatusFilter) {
        statusFilterFlow.value = filter
    }

    fun onRiskFilterChange(filter: TransactionRiskFilter) {
        riskFilterFlow.value = filter
    }

    fun onDateFilterChange(filter: TransactionDateFilter) {
        dateFilterFlow.value = filter
    }

    fun onAmountFilterChange(filter: TransactionAmountFilter) {
        amountFilterFlow.value = filter
    }

    fun onSortOrderChange(sortOrder: TransactionSortOrder) {
        sortOrderFlow.value = sortOrder
    }

    fun onRealStatusFilterChange(filter: RealAttemptStatusFilter) {
        realStatusFilterFlow.value = filter
    }

    fun onRealSortOrderChange(sortOrder: RealAttemptSortOrder) {
        realSortOrderFlow.value = sortOrder
    }

    fun clearFilters() {
        searchQueryFlow.value = ""
        statusFilterFlow.value = TransactionStatusFilter.ALL
        riskFilterFlow.value = TransactionRiskFilter.ALL
        dateFilterFlow.value = TransactionDateFilter.ALL
        amountFilterFlow.value = TransactionAmountFilter.ALL
        sortOrderFlow.value = TransactionSortOrder.NEWEST
    }

    fun clearRealFilters() {
        searchQueryFlow.value = ""
        realStatusFilterFlow.value = RealAttemptStatusFilter.ALL
        realSortOrderFlow.value = RealAttemptSortOrder.NEWEST
    }

    fun recordUserObservation(
        attemptId: String,
        checkedUpiApp: Boolean,
        checkedBankStatement: Boolean,
        userReportedStatus: UserReportedPaymentStatus?,
    ) {
        val repo = realPaymentRepository ?: return
        viewModelScope.launch {
            repo.recordUserReportedObservation(
                attemptId = attemptId,
                checkedUpiApp = checkedUpiApp,
                checkedBankStatement = checkedBankStatement,
                userReportedStatus = userReportedStatus,
            )
        }
    }

    fun refresh() {
        if (refreshingFlow.value) return
        viewModelScope.launch {
            refreshingFlow.value = true
            try {
                val latest = transactionRepository.getAllTransactionsOnce()
                    .sortedByDescending { it.timestampMillis }
                val validTotal = transactionRepository.getValidTotalPaise()
                val params = HistoryFilterParams(
                    query = searchQueryFlow.value,
                    statusFilter = statusFilterFlow.value,
                    riskFilter = riskFilterFlow.value,
                    dateFilter = dateFilterFlow.value,
                    amountFilter = amountFilterFlow.value,
                    sortOrder = sortOrderFlow.value,
                    realStatusFilter = realStatusFilterFlow.value,
                    realSortOrder = realSortOrderFlow.value,
                    refreshing = false,
                )
                val filtered = filterAndSortTransactions(
                    transactions = latest,
                    params = params,
                    nowMillis = timeProvider(),
                )
                val latestReal = realPaymentRepository?.getAllAttemptsOnce()
                    ?.sortedByDescending { it.timestampMillis }
                    ?: emptyList()
                val filteredReal = filterAndSortRealAttempts(
                    attempts = latestReal,
                    rawQuery = searchQueryFlow.value,
                    statusFilter = realStatusFilterFlow.value,
                    sortOrder = realSortOrderFlow.value,
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        totalTransactionCount = latest.size,
                        successTransactionCount = latest.count { txn ->
                            txn.status == SimulatedTransactionStatus.SIMULATED_SUCCESS
                        },
                        failedTransactionCount = latest.count { txn ->
                            txn.status == SimulatedTransactionStatus.SIMULATED_FAILED
                        },
                        validTotalPaise = validTotal,
                        allTransactions = latest,
                        transactions = filtered,
                        allRealAttempts = latestReal,
                        realAttempts = filteredReal,
                        unreviewedInterruptedCount = latestReal.count { attempt ->
                            attempt.status == RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION &&
                                !attempt.hasUserObservation
                        },
                    )
                }
            } finally {
                refreshingFlow.value = false
            }
        }
    }

    fun observeTransactionById(transactionId: String): Flow<SimulatedTransaction?> =
        transactionRepository.observeTransactionById(transactionId)

    fun observeRealAttemptById(attemptId: String): Flow<RealPaymentAttempt?> =
        realPaymentRepository?.observeAttemptById(attemptId) ?: flowOf(null)

    private fun filterAndSortRealAttempts(
        attempts: List<RealPaymentAttempt>,
        rawQuery: String,
        statusFilter: RealAttemptStatusFilter,
        sortOrder: RealAttemptSortOrder,
    ): List<RealPaymentAttempt> {
        val trimmedQuery = rawQuery.trim().lowercase()
        val filtered = attempts.filter { attempt ->
            val matchesStatus = statusFilter.targetStatus == null ||
                attempt.status == statusFilter.targetStatus

            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                (attempt.recipientName?.lowercase()?.contains(trimmedQuery) == true) ||
                    attempt.recipientUpiId.lowercase().contains(trimmedQuery) ||
                    attempt.id.lowercase().contains(trimmedQuery) ||
                    attempt.paySathiRef.lowercase().contains(trimmedQuery) ||
                    (attempt.externalTxnRef?.lowercase()?.contains(trimmedQuery) == true) ||
                    (attempt.transactionNote?.lowercase()?.contains(trimmedQuery) == true)
            }

            matchesStatus && matchesQuery
        }

        return when (sortOrder) {
            RealAttemptSortOrder.NEWEST -> filtered.sortedByDescending { it.timestampMillis }
            RealAttemptSortOrder.OLDEST -> filtered.sortedBy { it.timestampMillis }
            RealAttemptSortOrder.AMOUNT_HIGH -> filtered.sortedWith(
                compareByDescending<RealPaymentAttempt> { it.amountPaise }
                    .thenByDescending { it.timestampMillis }
            )
            RealAttemptSortOrder.AMOUNT_LOW -> filtered.sortedWith(
                compareBy<RealPaymentAttempt> { it.amountPaise }
                    .thenByDescending { it.timestampMillis }
            )
        }
    }

    private fun filterAndSortTransactions(
        transactions: List<SimulatedTransaction>,
        params: HistoryFilterParams,
        nowMillis: Long,
    ): List<SimulatedTransaction> {
        val trimmedQuery = params.query.trim().lowercase()
        val dateCutoff = dateCutoffMillis(params.dateFilter, nowMillis)
        val dayEndTolerance = nowMillis + 24L * 60L * 60L * 1000L

        val filtered = transactions.filter { txn ->
            val matchesStatus = when (params.statusFilter) {
                TransactionStatusFilter.ALL -> true
                TransactionStatusFilter.SUCCESS ->
                    txn.status == SimulatedTransactionStatus.SIMULATED_SUCCESS
                TransactionStatusFilter.FAILED ->
                    txn.status == SimulatedTransactionStatus.SIMULATED_FAILED
            }

            val matchesRisk = when (params.riskFilter) {
                TransactionRiskFilter.ALL -> true
                TransactionRiskFilter.LOW_RISK ->
                    txn.safetyRiskLevel == QrRiskLevel.LOW_RISK_INDICATORS
                TransactionRiskFilter.CAUTION ->
                    txn.safetyRiskLevel == QrRiskLevel.CAUTION
                TransactionRiskFilter.HIGH_RISK ->
                    txn.safetyRiskLevel == QrRiskLevel.HIGH_RISK
            }

            val matchesDate = if (dateCutoff == null) {
                true
            } else {
                txn.timestampMillis in dateCutoff..dayEndTolerance
            }

            val matchesAmount = when (params.amountFilter) {
                TransactionAmountFilter.ALL -> true
                TransactionAmountFilter.UP_TO_500 -> txn.amountPaise <= 50_000L
                TransactionAmountFilter.FROM_501_TO_10000 -> txn.amountPaise in 50_001L..1_000_000L
                TransactionAmountFilter.ABOVE_10000 -> txn.amountPaise > 1_000_000L
            }

            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                (txn.recipientName?.lowercase()?.contains(trimmedQuery) == true) ||
                    txn.recipientUpiId.lowercase().contains(trimmedQuery) ||
                    txn.id.lowercase().contains(trimmedQuery) ||
                    txn.paySathiDemoRef.lowercase().contains(trimmedQuery) ||
                    (txn.transactionNote?.lowercase()?.contains(trimmedQuery) == true)
            }

            matchesStatus && matchesRisk && matchesDate && matchesAmount && matchesQuery
        }

        return when (params.sortOrder) {
            TransactionSortOrder.NEWEST -> filtered.sortedByDescending { it.timestampMillis }
            TransactionSortOrder.OLDEST -> filtered.sortedBy { it.timestampMillis }
            TransactionSortOrder.AMOUNT_HIGH -> filtered.sortedWith(
                compareByDescending<SimulatedTransaction> { it.amountPaise }
                    .thenByDescending { it.timestampMillis }
            )
            TransactionSortOrder.AMOUNT_LOW -> filtered.sortedWith(
                compareBy<SimulatedTransaction> { it.amountPaise }
                    .thenByDescending { it.timestampMillis }
            )
        }
    }

    private fun dateCutoffMillis(filter: TransactionDateFilter, nowMillis: Long): Long? {
        if (filter == TransactionDateFilter.ALL) return null
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return when (filter) {
            TransactionDateFilter.ALL -> null
            TransactionDateFilter.TODAY -> cal.timeInMillis
            TransactionDateFilter.LAST_7_DAYS -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis
            }
            TransactionDateFilter.LAST_30_DAYS -> {
                cal.add(Calendar.DAY_OF_YEAR, -29)
                cal.timeInMillis
            }
            TransactionDateFilter.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis
            }
        }
    }

    companion object {
        fun provideFactory(
            transactionRepository: TransactionRepository,
            realPaymentRepository: RealPaymentRepository? = null,
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HistoryViewModel(
                        transactionRepository = transactionRepository,
                        realPaymentRepository = realPaymentRepository,
                    ) as T
                }
            }
        }
    }
}
