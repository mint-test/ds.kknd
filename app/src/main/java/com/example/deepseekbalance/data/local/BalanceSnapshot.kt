package com.example.deepseekbalance.data.local

data class BalanceSnapshot(
    val timestamp: Long,
    val currency: String,
    val totalBalance: Double,
    val grantedBalance: Double,
    val toppedUpBalance: Double
)
