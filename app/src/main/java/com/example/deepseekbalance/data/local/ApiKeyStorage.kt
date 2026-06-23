package com.example.deepseekbalance.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "deepseek_settings")

class ApiKeyStorage(private val context: Context) {

    companion object {
        private val API_KEY = stringPreferencesKey("api_key")
    }

    val apiKeyFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[API_KEY].also { ApiKeyHolder.currentKey = it }
    }

    suspend fun saveApiKey(apiKey: String) {
        ApiKeyHolder.currentKey = apiKey
        context.dataStore.edit { preferences ->
            preferences[API_KEY] = apiKey
        }
    }

    suspend fun clearApiKey() {
        ApiKeyHolder.currentKey = null
        context.dataStore.edit { preferences ->
            preferences.remove(API_KEY)
        }
    }
}
