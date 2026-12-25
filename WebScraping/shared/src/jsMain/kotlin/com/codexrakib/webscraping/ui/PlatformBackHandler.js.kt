package com.codexrakib.webscraping.ui

import androidx.compose.runtime.Composable

actual val supportsPlatformBackExitPrompt: Boolean = false

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) = Unit

@Composable
actual fun SystemBarsAppearanceEffect(isDark: Boolean) = Unit
