package com.example.deepseekbalance.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.deepseekbalance.data.local.BalanceSnapshot
import com.example.deepseekbalance.data.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class HistoryUiState {
    data object Loading : HistoryUiState()
    data object Empty : HistoryUiState()
    data class DataAvailable(
        val currencies: List<String>,
        val snapshots: Map<String, List<BalanceSnapshot>>,
        val selectedCurrency: String,
        val lastUpdateTime: Long?
    ) : HistoryUiState()
}

class HistoryViewModel(
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<HistoryUiState>(HistoryUiState.Loading)
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            _uiState.value = HistoryUiState.Loading
            val currencies = historyRepository.getAvailableCurrencies()
            if (currencies.isEmpty()) {
                _uiState.value = HistoryUiState.Empty
                return@launch
            }
            val sortedCurrencies = currencies.sorted()
            val snapshots = mutableMapOf<String, List<BalanceSnapshot>>()
            for (currency in sortedCurrencies) {
                snapshots[currency] = historyRepository.getHistory(currency)
            }
            val lastUpdate = snapshots.values.flatten().maxOfOrNull { it.timestamp }
            _uiState.value = HistoryUiState.DataAvailable(
                currencies = sortedCurrencies,
                snapshots = snapshots,
                selectedCurrency = sortedCurrencies.first(),
                lastUpdateTime = lastUpdate
            )
        }
    }

    fun selectCurrency(currency: String) {
        val current = _uiState.value
        if (current is HistoryUiState.DataAvailable) {
            _uiState.value = current.copy(selectedCurrency = currency)
        }
    }

    class Factory(private val historyRepository: HistoryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(historyRepository) as T
        }
    }
}
