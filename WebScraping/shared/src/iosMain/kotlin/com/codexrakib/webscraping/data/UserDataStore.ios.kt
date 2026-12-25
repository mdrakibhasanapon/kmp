package com.codexrakib.webscraping.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.codexrakib.webscraping.ui.ThemePreference
import platform.Foundation.NSUserDefaults

private const val KEY_SAVED_IDS = "damcompare_saved_product_ids"
private const val KEY_CART_QUANTITIES = "damcompare_cart_quantities"
private const val KEY_RECENT_SEARCHES = "damcompare_recent_searches"
private const val KEY_TARGET_PRICES = "damcompare_target_prices"
private const val KEY_THEME_PREF = "damcompare_theme_preference"
private const val KEY_SERVER_URL = "damcompare_server_url"

private class IosUserDataStore(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : UserDataStore {
    override fun loadSavedIds(): Set<String> =
        UserDataCodec.decodeSavedIds(defaults.stringForKey(KEY_SAVED_IDS))

    override fun saveSavedIds(ids: Set<String>) {
        defaults.setObject(UserDataCodec.encodeSavedIds(ids), forKey = KEY_SAVED_IDS)
    }

    override fun loadCartQuantities(): Map<String, Int> =
        UserDataCodec.decodeCartQuantities(defaults.stringForKey(KEY_CART_QUANTITIES))

    override fun saveCartQuantities(quantities: Map<String, Int>) {
        defaults.setObject(UserDataCodec.encodeCartQuantities(quantities), forKey = KEY_CART_QUANTITIES)
    }

    override fun loadRecentSearches(): List<String> =
        UserDataCodec.decodeRecentSearches(defaults.stringForKey(KEY_RECENT_SEARCHES))

    override fun saveRecentSearches(queries: List<String>) {
        defaults.setObject(UserDataCodec.encodeRecentSearches(queries), forKey = KEY_RECENT_SEARCHES)
    }

    override fun loadTargetPrices(): Map<String, Int> =
        UserDataCodec.decodeIntMap(defaults.stringForKey(KEY_TARGET_PRICES))

    override fun saveTargetPrices(targets: Map<String, Int>) {
        defaults.setObject(UserDataCodec.encodeIntMap(targets), forKey = KEY_TARGET_PRICES)
    }

    override fun loadThemePreference(): ThemePreference =
        UserDataCodec.decodeThemePreference(defaults.stringForKey(KEY_THEME_PREF))

    override fun saveThemePreference(preference: ThemePreference) {
        defaults.setObject(UserDataCodec.encodeThemePreference(preference), forKey = KEY_THEME_PREF)
    }

    override fun loadServerUrl(): String? =
        defaults.stringForKey(KEY_SERVER_URL)?.trim()?.takeIf { it.isNotEmpty() }

    override fun saveServerUrl(url: String) {
        val clean = url.trim().trimEnd('/')
        if (clean.isEmpty()) {
            defaults.removeObjectForKey(KEY_SERVER_URL)
        } else {
            defaults.setObject(clean, forKey = KEY_SERVER_URL)
        }
    }
}

@Composable
actual fun rememberUserDataStore(): UserDataStore = remember { IosUserDataStore() }
