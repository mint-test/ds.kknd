package com.example.deepseekbalance.data.repository

import com.example.deepseekbalance.data.local.BalanceHistoryStorage
import com.example.deepseekbalance.data.local.BalanceSnapshot
import com.example.deepseekbalance.data.remote.BalanceInfo

class HistoryRepository(
    private val storage: BalanceHistoryStorage
) {
    suspend fun recordSnapshot(balanceInfos: List<BalanceInfo>) {
        storage.recordBalance(balanceInfos)
    }

    suspend fun getHistory(currency: String, days: Int = 7): List<BalanceSnapshot> {
        return storage.getByCurrency(currency, days)
    }

    suspend fun getAvailableCurrencies(): Set<String> {
        return storage.getAvailableCurrencies()
    }
}
