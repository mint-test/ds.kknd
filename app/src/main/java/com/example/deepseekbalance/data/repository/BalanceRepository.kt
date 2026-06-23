package com.example.deepseekbalance.data.repository

import com.example.deepseekbalance.data.local.ApiKeyHolder
import com.example.deepseekbalance.data.local.ApiKeyStorage
import com.example.deepseekbalance.data.remote.BalanceInfo
import com.example.deepseekbalance.data.remote.BalanceResponse
import com.example.deepseekbalance.data.remote.DeepSeekApi
import com.example.deepseekbalance.data.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow

class BalanceRepository(
    private val api: DeepSeekApi,
    private val apiKeyStorage: ApiKeyStorage,
    private val historyRepository: HistoryRepository? = null
) {

    val apiKeyFlow: Flow<String?> = apiKeyStorage.apiKeyFlow

    suspend fun getBalance(): Result<List<BalanceInfo>> {
        return try {
            if (ApiKeyHolder.currentKey.isNullOrBlank()) {
                return Result.failure(NoApiKeyException())
            }
            val response: BalanceResponse = api.getBalance()
            // Auto-record snapshot on every successful fetch
            historyRepository?.recordSnapshot(response.balanceInfos)
            Result.success(response.balanceInfos)
        } catch (e: NoApiKeyException) {
            Result.failure(e)
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 401) {
                Result.failure(InvalidApiKeyException())
            } else {
                Result.failure(ApiException("服务器错误: ${e.code()} ${e.message()}"))
            }
        } catch (e: java.net.UnknownHostException) {
            Result.failure(NetworkException("无法连接服务器，请检查网络"))
        } catch (e: java.net.SocketTimeoutException) {
            Result.failure(NetworkException("连接超时，请重试"))
        } catch (e: Exception) {
            Result.failure(ApiException(e.message ?: "未知错误"))
        }
    }

    suspend fun saveApiKey(apiKey: String) {
        apiKeyStorage.saveApiKey(apiKey)
    }

    suspend fun clearApiKey() {
        apiKeyStorage.clearApiKey()
    }

    fun hasApiKey(): Boolean {
        return !ApiKeyHolder.currentKey.isNullOrBlank()
    }
}

class NoApiKeyException : Exception("未设置 API Key")
class InvalidApiKeyException : Exception("API Key 无效，请检查后重试")
class NetworkException(message: String) : Exception(message)
class ApiException(message: String) : Exception(message)
