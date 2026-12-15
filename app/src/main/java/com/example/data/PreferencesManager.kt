package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.cricSquadDataStore by preferencesDataStore(name = "cricsquad_prefs")

class PreferencesManager(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val cartJsonKey = stringPreferencesKey("shopping_cart_json")
    private val pendingRefCodeKey = stringPreferencesKey("pending_ref_code")

    val darkModeFlow: Flow<Boolean> = context.cricSquadDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: true
    }

    val pendingRefCodeFlow: Flow<String> = context.cricSquadDataStore.data.map { prefs ->
        prefs[pendingRefCodeKey] ?: ""
    }

    val cartItemsFlow: Flow<List<CartItem>> = context.cricSquadDataStore.data.map { prefs ->
        val raw = prefs[cartJsonKey] ?: return@map emptyList()
        parseCartJson(raw)
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.cricSquadDataStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }

    suspend fun setPendingRefCode(code: String) {
        context.cricSquadDataStore.edit { prefs ->
            prefs[pendingRefCodeKey] = code.trim().uppercase()
        }
    }

    suspend fun saveCart(items: List<CartItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("productId", item.productId)
                    put("productName", item.productName)
                    put("category", item.category)
                    put("regularPrice", item.regularPrice)
                    put("discountedPrice", item.discountedPrice)
                    put("stock", item.stock)
                    put("quantity", item.quantity)
                    put("photoBase64", item.photoBase64)
                }
            )
        }
        context.cricSquadDataStore.edit { prefs ->
            prefs[cartJsonKey] = array.toString()
        }
    }

    suspend fun clearCart() {
        context.cricSquadDataStore.edit { prefs ->
            prefs.remove(cartJsonKey)
        }
    }

    private fun parseCartJson(raw: String): List<CartItem> {
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        CartItem(
                            productId = obj.optString("productId"),
                            productName = obj.optString("productName"),
                            category = obj.optString("category"),
                            regularPrice = obj.optInt("regularPrice"),
                            discountedPrice = obj.optInt("discountedPrice"),
                            stock = obj.optInt("stock"),
                            quantity = obj.optInt("quantity", 1),
                            photoBase64 = obj.optString("photoBase64")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
