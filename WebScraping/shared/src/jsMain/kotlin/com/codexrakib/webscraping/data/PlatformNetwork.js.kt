package com.codexrakib.webscraping.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import web.navigator.navigator

actual fun defaultScraperBaseUrl(): String {
    val host = runCatching {
        js("(typeof window !== 'undefined' && window.location && window.location.hostname) ? window.location.hostname : 'localhost'") as String
    }.getOrDefault("localhost").ifBlank { "localhost" }
    val protocol = runCatching {
        js("(typeof window !== 'undefined' && window.location && window.location.protocol) ? window.location.protocol : 'http:'") as String
    }.getOrDefault("http:")
    return if (protocol.equals("https:", ignoreCase = true)) {
        "https://$host"
    } else {
        "http://$host:8088"
    }
}

actual fun resolvePlatformImageUrl(rawImageUrl: String?, serverBaseUrl: String): String? =
    buildProxiedImageUrl(rawImageUrl, serverBaseUrl)

actual fun createPlatformHttpClient(): HttpClient = HttpClient(Js) {
    configureScraperClient()
}

@Composable
actual fun rememberNetworkStatusProvider(): NetworkStatusProvider = remember {
    NetworkStatusProvider { runCatching { navigator.onLine }.getOrDefault(true) }
}

@Composable
actual fun rememberIsNetworkOnline(): State<Boolean> {
    val state = remember {
        mutableStateOf(runCatching { navigator.onLine }.getOrDefault(true))
    }
    LaunchedEffect(Unit) {
        while (isActive) {
            val onlineNow = runCatching { navigator.onLine }.getOrDefault(true)
            if (state.value != onlineNow) {
                state.value = onlineNow
            }
            delay(1_500L)
        }
    }
    return state
}
