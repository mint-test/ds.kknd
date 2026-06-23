package com.example.deepseekbalance.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.deepseekbalance.DeepSeekBalanceApp
import com.example.deepseekbalance.data.local.ApiKeyHolder

class BalanceRecordWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Skip if no API key is configured
        if (ApiKeyHolder.currentKey.isNullOrBlank()) {
            return Result.success()
        }

        return try {
            val app = applicationContext as DeepSeekBalanceApp
            app.repository.getBalance().fold(
                onSuccess = {
                    Result.success()
                },
                onFailure = { error ->
                    if (error is com.example.deepseekbalance.data.repository.InvalidApiKeyException) {
                        // Don't retry on invalid key
                        Result.success()
                    } else {
                        Result.retry()
                    }
                }
            )
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
