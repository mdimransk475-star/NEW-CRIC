package com.cricsquad.shared.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.cricsquad.shared.platform.createPreferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

class PreferencesManager(
    private val dataStore: DataStore<Preferences> = createPreferencesDataStore()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    companion object {
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        private val CART_JSON_KEY = stringPreferencesKey("cart_json")
        private val PENDING_REF_CODE_KEY = stringPreferencesKey("pending_ref_code")
    }

    val darkModeFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[DARK_MODE_KEY] ?: true
    }

    val cartFlow: Flow<List<CartItem>> = dataStore.data.map { prefs ->
        val raw = prefs[CART_JSON_KEY] ?: "[]"
        runCatching {
            json.decodeFromString<List<CartItem>>(raw)
        }.getOrDefault(emptyList())
    }

    val pendingRefCodeFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[PENDING_REF_CODE_KEY]?.takeIf { it.isNotBlank() }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { it[DARK_MODE_KEY] = enabled }
    }

    suspend fun saveCart(items: List<CartItem>) {
        val serialized = json.encodeToString(items)
        dataStore.edit { it[CART_JSON_KEY] = serialized }
    }

    suspend fun clearCart() {
        dataStore.edit { it[CART_JSON_KEY] = "[]" }
    }

    suspend fun setPendingRefCode(code: String?) {
        dataStore.edit { prefs ->
            if (code.isNullOrBlank()) prefs.remove(PENDING_REF_CODE_KEY)
            else prefs[PENDING_REF_CODE_KEY] = code.trim().uppercase()
        }
    }
}
