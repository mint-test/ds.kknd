package com.example.deepseekbalance.data.local

/**
 * Thread-safe in-memory holder for the current API key.
 * Updated by ApiKeyStorage when keys are saved/loaded.
 * Read synchronously by OkHttp interceptors.
 */
object ApiKeyHolder {
    @Volatile
    var currentKey: String? = null
}
