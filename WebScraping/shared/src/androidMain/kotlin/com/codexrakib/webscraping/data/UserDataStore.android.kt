package com.codexrakib.webscraping.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.codexrakib.webscraping.ui.ThemePreference

private const val PREFS_NAME = "damcompare_user_data"
private const val KEY_SAVED_IDS = "saved_product_ids"
private const val KEY_CART_QUANTITIES = "cart_quantities"
private const val KEY_RECENT_SEARCHES = "recent_searches"
private const val KEY_TARGET_PRICES = "target_prices"
private const val KEY_THEME_PREF = "theme_preference"
private const val KEY_SERVER_URL = "server_url"

private class AndroidSharedPrefsUserDataStore(
    private val prefs: SharedPreferences,
) : UserDataStore {
    override fun loadSavedIds(): Set<String> =
        UserDataCodec.decodeSavedIds(prefs.getString(KEY_SAVED_IDS, null))

    override fun saveSavedIds(ids: Set<String>) {
        prefs.edit { putString(KEY_SAVED_IDS, UserDataCodec.encodeSavedIds(ids)) }
    }

    override fun loadCartQuantities(): Map<String, Int> =
        UserDataCodec.decodeCartQuantities(prefs.getString(KEY_CART_QUANTITIES, null))

    override fun saveCartQuantities(quantities: Map<String, Int>) {
        prefs.edit { putString(KEY_CART_QUANTITIES, UserDataCodec.encodeCartQuantities(quantities)) }
    }

    override fun loadRecentSearches(): List<String> =
        UserDataCodec.decodeRecentSearches(prefs.getString(KEY_RECENT_SEARCHES, null))

    override fun saveRecentSearches(queries: List<String>) {
        prefs.edit { putString(KEY_RECENT_SEARCHES, UserDataCodec.encodeRecentSearches(queries)) }
    }

    override fun loadTargetPrices(): Map<String, Int> =
        UserDataCodec.decodeIntMap(prefs.getString(KEY_TARGET_PRICES, null))

    override fun saveTargetPrices(targets: Map<String, Int>) {
        prefs.edit { putString(KEY_TARGET_PRICES, UserDataCodec.encodeIntMap(targets)) }
    }

    override fun loadThemePreference(): ThemePreference =
        UserDataCodec.decodeThemePreference(prefs.getString(KEY_THEME_PREF, null))

    override fun saveThemePreference(preference: ThemePreference) {
        prefs.edit { putString(KEY_THEME_PREF, UserDataCodec.encodeThemePreference(preference)) }
    }

    override fun loadServerUrl(): String? =
        prefs.getString(KEY_SERVER_URL, null)?.trim()?.takeIf { it.isNotEmpty() }

    override fun saveServerUrl(url: String) {
        val clean = url.trim().trimEnd('/')
        prefs.edit {
            if (clean.isEmpty()) remove(KEY_SERVER_URL) else putString(KEY_SERVER_URL, clean)
        }
    }
}

@Composable
actual fun rememberUserDataStore(): UserDataStore {
    val appContext = LocalContext.current.applicationContext
    return remember(appContext) {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        AndroidSharedPrefsUserDataStore(prefs)
    }
}
