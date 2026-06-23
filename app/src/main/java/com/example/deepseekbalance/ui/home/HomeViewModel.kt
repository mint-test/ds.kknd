package com.example.deepseekbalance.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.deepseekbalance.data.remote.BalanceInfo
import com.example.deepseekbalance.data.repository.BalanceRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class BalanceUiState {
    data object Loading : BalanceUiState()
    data class Success(val balanceInfos: List<BalanceInfo>) : BalanceUiState()
    data class Error(val message: String) : BalanceUiState()
    data object NoApiKey : BalanceUiState()
}

class HomeViewModel(
    private val repository: BalanceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<BalanceUiState>(BalanceUiState.Loading)
    val uiState: StateFlow<BalanceUiState> = _uiState.asStateFlow()

    init {
        checkAndLoadBalance()
    }

    fun checkAndLoadBalance() {
        viewModelScope.launch {
            _uiState.value = BalanceUiState.Loading
            val hasKey = repository.hasApiKey()
            if (!hasKey) {
                _uiState.value = BalanceUiState.NoApiKey
                return@launch
            }
            loadBalance()
        }
    }

    fun refresh() {
        checkAndLoadBalance()
    }

    private suspend fun loadBalance() {
        repository.getBalance().fold(
            onSuccess = { balance ->
                _uiState.value = BalanceUiState.Success(balance)
            },
            onFailure = { error ->
                _uiState.value = BalanceUiState.Error(error.message ?: "未知错误")
            }
        )
    }

    class Factory(private val repository: BalanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
