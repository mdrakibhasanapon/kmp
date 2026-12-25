package com.codexrakib.webscraping.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

actual fun defaultScraperBaseUrl(): String = "http://localhost:8088"

actual fun resolvePlatformImageUrl(rawImageUrl: String?, serverBaseUrl: String): String? =
    rawImageUrl

actual fun createPlatformHttpClient(): HttpClient = HttpClient(OkHttp) {
    configureScraperClient()
}

@Composable
actual fun rememberNetworkStatusProvider(): NetworkStatusProvider =
    remember { NetworkStatusProvider { true } }

@Composable
actual fun rememberIsNetworkOnline(): State<Boolean> =
    remember { mutableStateOf(true) }
