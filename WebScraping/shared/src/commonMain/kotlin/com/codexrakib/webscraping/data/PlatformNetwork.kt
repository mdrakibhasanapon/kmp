package com.codexrakib.webscraping.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

internal val ScraperJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
}

internal fun HttpClientConfig<*>.configureScraperClient() {
    install(ContentNegotiation) {
        json(ScraperJson)
    }
    install(HttpTimeout) {
        requestTimeoutMillis = 25_000
        connectTimeoutMillis = 4_500
        socketTimeoutMillis = 25_000
    }
}

fun interface NetworkStatusProvider {
    fun isOnline(): Boolean
}

expect fun defaultScraperBaseUrl(): String

expect fun resolvePlatformImageUrl(rawImageUrl: String?, serverBaseUrl: String): String?

internal fun encodeUrlQueryParam(value: String): String {
    val hex = "0123456789ABCDEF"
    val sb = StringBuilder(value.length * 2)
    for (byte in value.encodeToByteArray()) {
        val b = byte.toInt() and 0xFF
        val c = b.toChar()
        if (c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c == '-' || c == '_' || c == '.' || c == '~') {
            sb.append(c)
        } else {
            sb.append('%')
            sb.append(hex[(b ushr 4) and 0x0F])
            sb.append(hex[b and 0x0F])
        }
    }
    return sb.toString()
}

internal fun buildProxiedImageUrl(rawImageUrl: String?, serverBaseUrl: String): String? {
    val clean = rawImageUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
    if (!clean.startsWith("http://", ignoreCase = true) &&
        !clean.startsWith("https://", ignoreCase = true)
    ) {
        return clean
    }
    val base = serverBaseUrl.trim().trimEnd('/')
    if (base.isBlank() || clean.startsWith(base, ignoreCase = true)) {
        return clean
    }
    return "$base/api/image?url=${encodeUrlQueryParam(clean)}"
}

expect fun createPlatformHttpClient(): HttpClient

@Composable
expect fun rememberNetworkStatusProvider(): NetworkStatusProvider

@Composable
expect fun rememberIsNetworkOnline(): State<Boolean>
