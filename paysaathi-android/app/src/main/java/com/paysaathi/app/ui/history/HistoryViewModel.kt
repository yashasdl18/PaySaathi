package com.paysaathi.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.safety.QrRiskLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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

data class HistoryUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val searchQuery: String = "",
    val statusFilter: TransactionStatusFilter = TransactionStatusFilter.ALL,
    val riskFilter: TransactionRiskFilter = TransactionRiskFilter.ALL,
    val totalTransactionCount: Int = 0,
    val successTransactionCount: Int = 0,
    val failedTransactionCount: Int = 0,
    val validTotalPaise: Long = 0L,
    val transactions: List<SimulatedTransaction> = emptyList(),
)

class HistoryViewModel(
    private val transactionRepository: TransactionRepository,
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val statusFilterFlow = MutableStateFlow(TransactionStatusFilter.ALL)
    private val riskFilterFlow = MutableStateFlow(TransactionRiskFilter.ALL)
    private val refreshingFlow = MutableStateFlow(false)

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                transactionRepository.observeAllTransactions(),
                transactionRepository.observeValidTotalPaise(),
                searchQueryFlow,
                statusFilterFlow,
                riskFilterFlow,
                refreshingFlow,
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val allTransactions = values[0] as List<SimulatedTransaction>
                val validTotalPaise = values[1] as Long
                val query = values[2] as String
                val statusFilter = values[3] as TransactionStatusFilter
                val riskFilter = values[4] as TransactionRiskFilter
                val refreshing = values[5] as Boolean

                val sortedAll = allTransactions.sortedByDescending { it.timestampMillis }
                val filtered = filterTransactions(
                    transactions = sortedAll,
                    query = query,
                    statusFilter = statusFilter,
                    riskFilter = riskFilter,
                )
                HistoryUiState(
                    isLoading = false,
                    isRefreshing = refreshing,
                    searchQuery = query,
                    statusFilter = statusFilter,
                    riskFilter = riskFilter,
                    totalTransactionCount = sortedAll.size,
                    successTransactionCount = sortedAll.count {
                        it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS
                    },
                    failedTransactionCount = sortedAll.count {
                        it.status == SimulatedTransactionStatus.SIMULATED_FAILED
                    },
                    validTotalPaise = validTotalPaise,
                    transactions = filtered,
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

    fun clearFilters() {
        searchQueryFlow.value = ""
        statusFilterFlow.value = TransactionStatusFilter.ALL
        riskFilterFlow.value = TransactionRiskFilter.ALL
    }

    fun refresh() {
        if (refreshingFlow.value) return
        viewModelScope.launch {
            refreshingFlow.value = true
            try {
                val latest = transactionRepository.getAllTransactionsOnce()
                    .sortedByDescending { it.timestampMillis }
                val validTotal = transactionRepository.getValidTotalPaise()
                val filtered = filterTransactions(
                    transactions = latest,
                    query = searchQueryFlow.value,
                    statusFilter = statusFilterFlow.value,
                    riskFilter = riskFilterFlow.value,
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
                        transactions = filtered,
                    )
                }
            } finally {
                refreshingFlow.value = false
            }
        }
    }

    fun observeTransactionById(transactionId: String): Flow<SimulatedTransaction?> =
        transactionRepository.observeTransactionById(transactionId)

    private fun filterTransactions(
        transactions: List<SimulatedTransaction>,
        query: String,
        statusFilter: TransactionStatusFilter,
        riskFilter: TransactionRiskFilter,
    ): List<SimulatedTransaction> {
        val trimmedQuery = query.trim().lowercase()
        return transactions.filter { txn ->
            val matchesStatus = when (statusFilter) {
                TransactionStatusFilter.ALL -> true
                TransactionStatusFilter.SUCCESS ->
                    txn.status == SimulatedTransactionStatus.SIMULATED_SUCCESS
                TransactionStatusFilter.FAILED ->
                    txn.status == SimulatedTransactionStatus.SIMULATED_FAILED
            }
            val matchesRisk = when (riskFilter) {
                TransactionRiskFilter.ALL -> true
                TransactionRiskFilter.LOW_RISK ->
                    txn.safetyRiskLevel == QrRiskLevel.LOW_RISK_INDICATORS
                TransactionRiskFilter.CAUTION ->
                    txn.safetyRiskLevel == QrRiskLevel.CAUTION
                TransactionRiskFilter.HIGH_RISK ->
                    txn.safetyRiskLevel == QrRiskLevel.HIGH_RISK
            }
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                (txn.recipientName?.lowercase()?.contains(trimmedQuery) == true) ||
                    txn.recipientUpiId.lowercase().contains(trimmedQuery) ||
                    txn.id.lowercase().contains(trimmedQuery) ||
                    txn.paySathiDemoRef.lowercase().contains(trimmedQuery)
            }
            matchesStatus && matchesRisk && matchesQuery
        }.sortedByDescending { it.timestampMillis }
    }

    companion object {
        fun provideFactory(transactionRepository: TransactionRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HistoryViewModel(transactionRepository = transactionRepository) as T
                }
            }
        }
    }
}
