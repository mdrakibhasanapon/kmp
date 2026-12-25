package com.codexrakib.webscraping.ui

import androidx.compose.runtime.Composable

expect val supportsPlatformBackExitPrompt: Boolean

@Composable
expect fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
)

@Composable
expect fun SystemBarsAppearanceEffect(isDark: Boolean)
