package com.example.deepseekbalance.data.local

import android.content.Context
import com.example.deepseekbalance.data.remote.BalanceInfo
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class BalanceHistoryStorage(private val context: Context) {

    private val gson = Gson()
    private val file: File get() = File(context.filesDir, "balance_history.json")

    /**
     * Read all snapshots from the JSON file.
     * Returns empty list if file doesn't exist or is corrupted.
     */
    suspend fun readAll(): List<BalanceSnapshot> = withContext(Dispatchers.IO) {
        try {
            if (!file.exists()) return@withContext emptyList()
            val json = file.readText()
            if (json.isBlank()) return@withContext emptyList()
            val type = object : TypeToken<List<BalanceSnapshot>>() {}.type
            gson.fromJson<List<BalanceSnapshot>>(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Record a new snapshot. Creates a snapshot for each currency in the balance info.
     */
    suspend fun recordBalance(balanceInfos: List<BalanceInfo>) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val newSnapshots = balanceInfos.map { info ->
            BalanceSnapshot(
                timestamp = now,
                currency = info.currency,
                totalBalance = info.totalBalance.toDoubleOrNull() ?: 0.0,
                grantedBalance = info.grantedBalance.toDoubleOrNull() ?: 0.0,
                toppedUpBalance = info.toppedUpBalance.toDoubleOrNull() ?: 0.0
            )
        }
        val all = readAll().toMutableList()
        all.addAll(newSnapshots)
        writeAll(all)
    }

    /**
     * Get snapshots for a specific currency within the last N days.
     */
    suspend fun getByCurrency(currency: String, days: Int = 7): List<BalanceSnapshot> =
        withContext(Dispatchers.IO) {
            val cutoff = System.currentTimeMillis() - days * 24 * 60 * 60 * 1000L
            readAll()
                .filter { it.currency == currency && it.timestamp >= cutoff }
                .sortedBy { it.timestamp }
        }

    /**
     * Get the set of unique currencies present in the history.
     */
    suspend fun getAvailableCurrencies(): Set<String> = withContext(Dispatchers.IO) {
        readAll().map { it.currency }.toSet()
    }

    private suspend fun writeAll(snapshots: List<BalanceSnapshot>) = withContext(Dispatchers.IO) {
        try {
            file.writeText(gson.toJson(snapshots))
        } catch (e: Exception) {
            // Silently fail — history is non-critical
        }
    }
}
