package com.example.deepseekbalance.data.remote

import com.google.gson.annotations.SerializedName

data class BalanceResponse(
    @SerializedName("is_available")
    val isAvailable: Boolean,
    @SerializedName("balance_infos")
    val balanceInfos: List<BalanceInfo>
)

data class BalanceInfo(
    val currency: String,
    @SerializedName("total_balance")
    val totalBalance: String,
    @SerializedName("granted_balance")
    val grantedBalance: String,
    @SerializedName("topped_up_balance")
    val toppedUpBalance: String
)
