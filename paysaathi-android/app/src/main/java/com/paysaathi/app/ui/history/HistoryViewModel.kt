package com.paysaathi.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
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

data class HistoryUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val searchQuery: String = "",
    val statusFilter: TransactionStatusFilter = TransactionStatusFilter.ALL,
    val totalTransactionCount: Int = 0,
    val validTotalPaise: Long = 0L,
    val transactions: List<SimulatedTransaction> = emptyList(),
)

class HistoryViewModel(
    private val transactionRepository: TransactionRepository,
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val statusFilterFlow = MutableStateFlow(TransactionStatusFilter.ALL)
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
                refreshingFlow,
            ) { allTransactions, validTotalPaise, query, filter, refreshing ->
                val filtered = filterTransactions(
                    transactions = allTransactions,
                    query = query,
                    filter = filter,
                )
                HistoryUiState(
                    isLoading = false,
                    isRefreshing = refreshing,
                    searchQuery = query,
                    statusFilter = filter,
                    totalTransactionCount = allTransactions.size,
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

    fun clearFilters() {
        searchQueryFlow.value = ""
        statusFilterFlow.value = TransactionStatusFilter.ALL
    }

    fun refresh() {
        if (refreshingFlow.value) return
        viewModelScope.launch {
            refreshingFlow.value = true
            try {
                val latest = transactionRepository.getAllTransactionsOnce()
                val validTotal = transactionRepository.getValidTotalPaise()
                val filtered = filterTransactions(
                    transactions = latest,
                    query = searchQueryFlow.value,
                    filter = statusFilterFlow.value,
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        totalTransactionCount = latest.size,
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
        filter: TransactionStatusFilter,
    ): List<SimulatedTransaction> {
        val trimmedQuery = query.trim().lowercase()
        return transactions.filter { txn ->
            val matchesStatus = when (filter) {
                TransactionStatusFilter.ALL -> true
                TransactionStatusFilter.SUCCESS ->
                    txn.status == SimulatedTransactionStatus.SIMULATED_SUCCESS
                TransactionStatusFilter.FAILED ->
                    txn.status == SimulatedTransactionStatus.SIMULATED_FAILED
            }
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                (txn.recipientName?.lowercase()?.contains(trimmedQuery) == true) ||
                    txn.recipientUpiId.lowercase().contains(trimmedQuery) ||
                    txn.id.lowercase().contains(trimmedQuery) ||
                    txn.paySathiDemoRef.lowercase().contains(trimmedQuery)
            }
            matchesStatus && matchesQuery
        }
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
