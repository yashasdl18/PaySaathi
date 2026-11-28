package com.paysaathi.app.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.insights.InsightsTimePeriod
import com.paysaathi.app.domain.insights.TransactionInsights
import com.paysaathi.app.domain.insights.TransactionInsightsCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class InsightsUiState(
    val isLoading: Boolean = true,
    val selectedPeriod: InsightsTimePeriod = InsightsTimePeriod.ALL_TIME,
    val insights: TransactionInsights = TransactionInsights(),
)

class InsightsViewModel(
    transactionRepository: TransactionRepository,
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

    private val selectedPeriodFlow = MutableStateFlow(InsightsTimePeriod.ALL_TIME)

    val uiState: StateFlow<InsightsUiState> = combine(
        transactionRepository.observeAllTransactions(),
        selectedPeriodFlow,
    ) { transactions, period ->
        InsightsUiState(
            isLoading = false,
            selectedPeriod = period,
            insights = TransactionInsightsCalculator.calculate(
                allTransactions = transactions,
                period = period,
                nowMillis = timeProvider(),
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = InsightsUiState(),
    )

    fun selectPeriod(period: InsightsTimePeriod) {
        selectedPeriodFlow.value = period
    }

    companion object {
        fun provideFactory(transactionRepository: TransactionRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return InsightsViewModel(transactionRepository = transactionRepository) as T
                }
            }
        }
    }
}
