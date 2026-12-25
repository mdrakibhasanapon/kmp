package com.codexrakib.webscraping.data

import androidx.compose.runtime.Composable
import com.codexrakib.webscraping.ui.ThemePreference

interface UserDataStore {
    fun loadSavedIds(): Set<String>
    fun saveSavedIds(ids: Set<String>)
    fun loadCartQuantities(): Map<String, Int>
    fun saveCartQuantities(quantities: Map<String, Int>)
    fun loadRecentSearches(): List<String>
    fun saveRecentSearches(queries: List<String>)
    fun loadTargetPrices(): Map<String, Int>
    fun saveTargetPrices(targets: Map<String, Int>)
    fun loadThemePreference(): ThemePreference
    fun saveThemePreference(preference: ThemePreference)
    fun loadServerUrl(): String? = null
    fun saveServerUrl(url: String) = Unit
}

class InMemoryUserDataStore(
    initialSavedIds: Set<String> = emptySet(),
    initialCartQuantities: Map<String, Int> = emptyMap(),
    initialRecentSearches: List<String> = emptyList(),
    initialTargetPrices: Map<String, Int> = emptyMap(),
    initialThemePreference: ThemePreference = ThemePreference.LIGHT,
    initialServerUrl: String? = null,
) : UserDataStore {
    private var savedIds: Set<String> = initialSavedIds
    private var cartQuantities: Map<String, Int> = initialCartQuantities
    private var recentSearches: List<String> = initialRecentSearches
    private var targetPrices: Map<String, Int> = initialTargetPrices
    private var themePreference: ThemePreference = initialThemePreference
    private var serverUrl: String? = initialServerUrl

    override fun loadSavedIds(): Set<String> = savedIds
    override fun saveSavedIds(ids: Set<String>) {
        savedIds = ids
    }

    override fun loadCartQuantities(): Map<String, Int> = cartQuantities
    override fun saveCartQuantities(quantities: Map<String, Int>) {
        cartQuantities = quantities
    }

    override fun loadRecentSearches(): List<String> = recentSearches
    override fun saveRecentSearches(queries: List<String>) {
        recentSearches = queries
    }

    override fun loadTargetPrices(): Map<String, Int> = targetPrices
    override fun saveTargetPrices(targets: Map<String, Int>) {
        targetPrices = targets
    }

    override fun loadThemePreference(): ThemePreference = themePreference
    override fun saveThemePreference(preference: ThemePreference) {
        themePreference = preference
    }

    override fun loadServerUrl(): String? = serverUrl
    override fun saveServerUrl(url: String) {
        serverUrl = url.trim().trimEnd('/').takeIf { it.isNotEmpty() }
    }
}

@Composable
expect fun rememberUserDataStore(): UserDataStore

internal object UserDataCodec {
    fun encodeSavedIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.joinToString(separator = "\n")

    fun decodeSavedIds(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun encodeIntMap(values: Map<String, Int>): String =
        values.entries
            .filter { (id, num) -> id.isNotBlank() && num > 0 }
            .joinToString(separator = "\n") { (id, num) -> "$id=$num" }

    fun decodeIntMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, Int>()
        raw.split('\n').forEach { line ->
            val separatorIndex = line.lastIndexOf('=')
            if (separatorIndex > 0) {
                val id = line.substring(0, separatorIndex).trim()
                val num = line.substring(separatorIndex + 1).trim().toIntOrNull()
                if (id.isNotEmpty() && num != null && num > 0) {
                    result[id] = num
                }
            }
        }
        return result
    }

    fun encodeCartQuantities(quantities: Map<String, Int>): String = encodeIntMap(quantities)
    fun decodeCartQuantities(raw: String?): Map<String, Int> = decodeIntMap(raw)

    fun encodeRecentSearches(queries: List<String>): String =
        queries.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(6)
            .joinToString(separator = "\n")

    fun decodeRecentSearches(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(6)
    }

    fun encodeThemePreference(preference: ThemePreference): String = preference.name

    fun decodeThemePreference(raw: String?): ThemePreference =
        ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.LIGHT
}
