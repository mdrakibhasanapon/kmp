package com.codexrakib.webscraping.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

private fun isAndroidEmulator(): Boolean {
    return Build.FINGERPRINT.startsWith("generic") ||
        Build.FINGERPRINT.startsWith("unknown") ||
        Build.MODEL.contains("google_sdk") ||
        Build.MODEL.contains("Emulator") ||
        Build.MODEL.contains("Android SDK built for x86") ||
        Build.MANUFACTURER.contains("Genymotion") ||
        (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic")) ||
        "google_sdk" == Build.PRODUCT ||
        Build.HARDWARE.contains("goldfish") ||
        Build.HARDWARE.contains("ranchu")
}

private fun checkAndroidNetworkOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
}

actual fun defaultScraperBaseUrl(): String =
    if (isAndroidEmulator()) "http://10.0.2.2:8088" else "http://192.168.0.101:8088"

actual fun resolvePlatformImageUrl(rawImageUrl: String?, serverBaseUrl: String): String? =
    rawImageUrl

actual fun createPlatformHttpClient(): HttpClient = HttpClient(OkHttp) {
    configureScraperClient()
}

@Composable
actual fun rememberNetworkStatusProvider(): NetworkStatusProvider {
    val appContext = LocalContext.current.applicationContext
    return remember(appContext) {
        NetworkStatusProvider { checkAndroidNetworkOnline(appContext) }
    }
}

@Composable
actual fun rememberIsNetworkOnline(): State<Boolean> {
    val appContext = LocalContext.current.applicationContext
    val state = remember(appContext) { mutableStateOf(checkAndroidNetworkOnline(appContext)) }

    DisposableEffect(appContext) {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            onDispose { }
        } else {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    state.value = checkAndroidNetworkOnline(appContext)
                }

                override fun onLost(network: Network) {
                    state.value = checkAndroidNetworkOnline(appContext)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    state.value = checkAndroidNetworkOnline(appContext)
                }
            }
            val registered = runCatching { cm.registerDefaultNetworkCallback(callback) }.isSuccess
            onDispose {
                if (registered) {
                    runCatching { cm.unregisterNetworkCallback(callback) }
                }
            }
        }
    }

    return state
}
