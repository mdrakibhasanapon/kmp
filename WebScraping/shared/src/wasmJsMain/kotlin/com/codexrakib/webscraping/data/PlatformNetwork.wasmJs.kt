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

@OptIn(ExperimentalWasmJsInterop::class)
private fun wasmIsNavigatorOnline(): Boolean = js("window.navigator.onLine")

@OptIn(ExperimentalWasmJsInterop::class)
private fun wasmWindowHostname(): String =
    js("(typeof window !== 'undefined' && window.location && window.location.hostname) ? window.location.hostname : 'localhost'")

@OptIn(ExperimentalWasmJsInterop::class)
private fun wasmWindowProtocol(): String =
    js("(typeof window !== 'undefined' && window.location && window.location.protocol) ? window.location.protocol : 'http:'")

actual fun defaultScraperBaseUrl(): String {
    val host = runCatching { wasmWindowHostname() }.getOrDefault("localhost").ifBlank { "localhost" }
    val protocol = runCatching { wasmWindowProtocol() }.getOrDefault("http:")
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
    NetworkStatusProvider { runCatching { wasmIsNavigatorOnline() }.getOrDefault(true) }
}

@Composable
actual fun rememberIsNetworkOnline(): State<Boolean> {
    val state = remember {
        mutableStateOf(runCatching { wasmIsNavigatorOnline() }.getOrDefault(true))
    }
    LaunchedEffect(Unit) {
        while (isActive) {
            val onlineNow = runCatching { wasmIsNavigatorOnline() }.getOrDefault(true)
            if (state.value != onlineNow) {
                state.value = onlineNow
            }
            delay(1_500L)
        }
    }
    return state
}
