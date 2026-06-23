package com.example.deepseekbalance.ui.apikey

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.deepseekbalance.data.repository.BalanceRepository
import com.example.deepseekbalance.data.repository.InvalidApiKeyException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class ApiKeyUiState {
    data object Idle : ApiKeyUiState()
    data object Validating : ApiKeyUiState()
    data object ValidationSuccess : ApiKeyUiState()
    data class ValidationError(val message: String) : ApiKeyUiState()
}

class ApiKeyViewModel(
    private val repository: BalanceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ApiKeyUiState>(ApiKeyUiState.Idle)
    val uiState: StateFlow<ApiKeyUiState> = _uiState.asStateFlow()

    private val _savedKey = MutableStateFlow("")
    val savedKey: StateFlow<String> = _savedKey.asStateFlow()

    init {
        viewModelScope.launch {
            repository.apiKeyFlow.firstOrNull()?.let { key ->
                _savedKey.value = key
            }
        }
    }

    fun saveAndValidateKey(apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isBlank()) {
            _uiState.value = ApiKeyUiState.ValidationError("API Key 不能为空")
            return
        }

        viewModelScope.launch {
            _uiState.value = ApiKeyUiState.Validating
            // Save first so the API call uses it
            repository.saveApiKey(trimmed)
            repository.getBalance().fold(
                onSuccess = {
                    _savedKey.value = trimmed
                    _uiState.value = ApiKeyUiState.ValidationSuccess
                },
                onFailure = { error ->
                    // If key is invalid, clear it
                    if (error is InvalidApiKeyException) {
                        repository.clearApiKey()
                    }
                    _uiState.value = ApiKeyUiState.ValidationError(error.message ?: "验证失败")
                }
            )
        }
    }

    fun clearKey() {
        viewModelScope.launch {
            repository.clearApiKey()
            _savedKey.value = ""
            _uiState.value = ApiKeyUiState.Idle
        }
    }

    class Factory(private val repository: BalanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ApiKeyViewModel(repository) as T
        }
    }
}
