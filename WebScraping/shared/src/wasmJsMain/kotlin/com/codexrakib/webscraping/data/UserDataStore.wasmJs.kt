package com.codexrakib.webscraping.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.codexrakib.webscraping.ui.ThemePreference

private const val KEY_SAVED_IDS = "damcompare_saved_product_ids"
private const val KEY_CART_QUANTITIES = "damcompare_cart_quantities"
private const val KEY_RECENT_SEARCHES = "damcompare_recent_searches"
private const val KEY_TARGET_PRICES = "damcompare_target_prices"
private const val KEY_THEME_PREF = "damcompare_theme_preference"
private const val KEY_SERVER_URL = "damcompare_server_url"

@OptIn(ExperimentalWasmJsInterop::class)
private fun wasmGetStorageItem(key: String): String? =
    js("window.localStorage.getItem(key)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun wasmSetStorageItem(key: String, value: String) {
    js("window.localStorage.setItem(key, value)")
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun wasmRemoveStorageItem(key: String) {
    js("window.localStorage.removeItem(key)")
}

private class WasmJsUserDataStore : UserDataStore {
    override fun loadSavedIds(): Set<String> = runCatching {
        UserDataCodec.decodeSavedIds(wasmGetStorageItem(KEY_SAVED_IDS))
    }.getOrDefault(emptySet())

    override fun saveSavedIds(ids: Set<String>) {
        runCatching { wasmSetStorageItem(KEY_SAVED_IDS, UserDataCodec.encodeSavedIds(ids)) }
    }

    override fun loadCartQuantities(): Map<String, Int> = runCatching {
        UserDataCodec.decodeCartQuantities(wasmGetStorageItem(KEY_CART_QUANTITIES))
    }.getOrDefault(emptyMap())

    override fun saveCartQuantities(quantities: Map<String, Int>) {
        runCatching { wasmSetStorageItem(KEY_CART_QUANTITIES, UserDataCodec.encodeCartQuantities(quantities)) }
    }

    override fun loadRecentSearches(): List<String> = runCatching {
        UserDataCodec.decodeRecentSearches(wasmGetStorageItem(KEY_RECENT_SEARCHES))
    }.getOrDefault(emptyList())

    override fun saveRecentSearches(queries: List<String>) {
        runCatching { wasmSetStorageItem(KEY_RECENT_SEARCHES, UserDataCodec.encodeRecentSearches(queries)) }
    }

    override fun loadTargetPrices(): Map<String, Int> = runCatching {
        UserDataCodec.decodeIntMap(wasmGetStorageItem(KEY_TARGET_PRICES))
    }.getOrDefault(emptyMap())

    override fun saveTargetPrices(targets: Map<String, Int>) {
        runCatching { wasmSetStorageItem(KEY_TARGET_PRICES, UserDataCodec.encodeIntMap(targets)) }
    }

    override fun loadThemePreference(): ThemePreference = runCatching {
        UserDataCodec.decodeThemePreference(wasmGetStorageItem(KEY_THEME_PREF))
    }.getOrDefault(ThemePreference.LIGHT)

    override fun saveThemePreference(preference: ThemePreference) {
        runCatching { wasmSetStorageItem(KEY_THEME_PREF, UserDataCodec.encodeThemePreference(preference)) }
    }

    override fun loadServerUrl(): String? = runCatching {
        wasmGetStorageItem(KEY_SERVER_URL)?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    override fun saveServerUrl(url: String) {
        val clean = url.trim().trimEnd('/')
        runCatching {
            if (clean.isEmpty()) wasmRemoveStorageItem(KEY_SERVER_URL) else wasmSetStorageItem(KEY_SERVER_URL, clean)
        }
    }
}

@Composable
actual fun rememberUserDataStore(): UserDataStore = remember { WasmJsUserDataStore() }
