package com.example.deepseekbalance

import android.app.Application
import androidx.work.*
import com.example.deepseekbalance.data.local.ApiKeyHolder
import com.example.deepseekbalance.data.local.ApiKeyStorage
import com.example.deepseekbalance.data.local.BalanceHistoryStorage
import com.example.deepseekbalance.data.remote.DeepSeekApi
import com.example.deepseekbalance.data.repository.BalanceRepository
import com.example.deepseekbalance.data.repository.HistoryRepository
import com.example.deepseekbalance.worker.BalanceRecordWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class DeepSeekBalanceApp : Application() {

    lateinit var repository: BalanceRepository
        private set
    lateinit var historyRepository: HistoryRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        instance = this

        val apiKeyStorage = ApiKeyStorage(this)
        val historyStorage = BalanceHistoryStorage(this)
        historyRepository = HistoryRepository(historyStorage)

        // Eagerly load the saved API key into the in-memory holder
        // to prevent a race where HomeViewModel reads a null key
        // before the DataStore flow has emitted.
        appScope.launch {
            apiKeyStorage.apiKeyFlow.firstOrNull()
        }

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val builder = original.newBuilder()
                    .header("Accept", "application/json")
                // Inject Authorization header from in-memory cache
                ApiKeyHolder.currentKey?.let { key ->
                    builder.header("Authorization", "Bearer $key")
                }
                chain.proceed(builder.build())
            }
            // Logging interceptor — HEADERS level sufficient for debugging.
            // BODY level would leak the API key into logcat.
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.HEADERS
                // Redact Authorization header from logs
                redactHeader("Authorization")
            })
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.deepseek.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val api = retrofit.create(DeepSeekApi::class.java)
        repository = BalanceRepository(api, apiKeyStorage, historyRepository)

        // Schedule hourly background balance recording
        setupPeriodicRecording()
    }

    private fun setupPeriodicRecording() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<BalanceRecordWorker>(
            1, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                10,
                TimeUnit.MINUTES
            )
            .build()

        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork(
                "balance_record",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
    }

    companion object {
        lateinit var instance: DeepSeekBalanceApp
            private set
    }
}
