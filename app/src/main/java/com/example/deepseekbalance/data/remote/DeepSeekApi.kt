package com.example.deepseekbalance.data.remote

import retrofit2.http.GET

interface DeepSeekApi {
    @GET("user/balance")
    suspend fun getBalance(): BalanceResponse
}
