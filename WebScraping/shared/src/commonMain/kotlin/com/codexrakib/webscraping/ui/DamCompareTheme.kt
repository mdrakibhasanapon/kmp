package com.codexrakib.webscraping.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ThemePreference(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
}

@Immutable
data class AppColorPalette(
    val background: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val surfaceMuted: Color,
    val imageStage: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val emerald: Color,
    val emeraldText: Color,
    val emeraldSoft: Color,
    val emeraldDark: Color,
    val amber: Color,
    val amberCta: Color,
    val amberSoft: Color,
    val crimson: Color,
    val crimsonSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val borderStrong: Color,
    val isDark: Boolean,
)

private val LightPalette = AppColorPalette(
    background = Color(0xFFF6F8FA),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF8FAFC),
    surfaceMuted = Color(0xFFEEF2F6),
    imageStage = Color(0xFFF1F5F9),
    primary = Color(0xFF1E293B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE2E8F0),
    onPrimaryContainer = Color(0xFF0F172A),
    emerald = Color(0xFF047857),
    emeraldText = Color(0xFF047857),
    emeraldSoft = Color(0xFFD1FAE5),
    emeraldDark = Color(0xFF064E3B),
    amber = Color(0xFFB45309),
    amberCta = Color(0xFFB45309),
    amberSoft = Color(0xFFFEF3C7),
    crimson = Color(0xFFDC2626),
    crimsonSoft = Color(0xFFFEE2E2),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    border = Color(0xFFE2E8F0),
    borderStrong = Color(0xFFCBD5E1),
    isDark = false,
)

private val DarkPalette = AppColorPalette(
    background = Color(0xFF0B1120),
    surface = Color(0xFF111827),
    surfaceSubtle = Color(0xFF182234),
    surfaceMuted = Color(0xFF1E293B),
    imageStage = Color(0xFF1A2436),
    primary = Color(0xFFE2E8F0),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF1E293B),
    onPrimaryContainer = Color(0xFFF1F5F9),
    emerald = Color(0xFF047857),
    emeraldText = Color(0xFF34D399),
    emeraldSoft = Color(0xFF064E3B),
    emeraldDark = Color(0xFF6EE7B7),
    amber = Color(0xFFFBBF24),
    amberCta = Color(0xFFB45309),
    amberSoft = Color(0xFF451A03),
    crimson = Color(0xFFF87171),
    crimsonSoft = Color(0xFF450A0A),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    border = Color(0xFF1E293B),
    borderStrong = Color(0xFF334155),
    isDark = true,
)

private val LocalAppColors = staticCompositionLocalOf { LightPalette }

object AppColors {
    val Background: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.background
    val Surface: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.surface
    val SurfaceSubtle: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.surfaceSubtle
    val SurfaceMuted: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.surfaceMuted
    val ImageStage: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.imageStage
    val Primary: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.primary
    val OnPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.onPrimary
    val PrimaryContainer: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.primaryContainer
    val OnPrimaryContainer: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.onPrimaryContainer
    val Emerald: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.emerald
    val EmeraldText: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.emeraldText
    val EmeraldSoft: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.emeraldSoft
    val EmeraldDark: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.emeraldDark
    val Amber: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.amber
    val AmberCta: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.amberCta
    val AmberSoft: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.amberSoft
    val Crimson: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.crimson
    val CrimsonSoft: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.crimsonSoft
    val TextPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.textPrimary
    val TextSecondary: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.textSecondary
    val Border: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.border
    val BorderStrong: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.borderStrong
    val IsDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.isDark
}

private val LightColorScheme = lightColorScheme(
    primary = LightPalette.primary,
    onPrimary = LightPalette.onPrimary,
    primaryContainer = LightPalette.primaryContainer,
    onPrimaryContainer = LightPalette.onPrimaryContainer,
    secondary = LightPalette.emerald,
    onSecondary = Color.White,
    secondaryContainer = LightPalette.emeraldSoft,
    onSecondaryContainer = LightPalette.emeraldDark,
    background = LightPalette.background,
    onBackground = LightPalette.textPrimary,
    surface = LightPalette.surface,
    onSurface = LightPalette.textPrimary,
    surfaceVariant = LightPalette.surfaceMuted,
    onSurfaceVariant = LightPalette.textSecondary,
    error = LightPalette.crimson,
    onError = Color.White,
    errorContainer = LightPalette.crimsonSoft,
    onErrorContainer = Color(0xFF7F1D1D),
    outline = LightPalette.border,
    outlineVariant = LightPalette.borderStrong,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPalette.primary,
    onPrimary = DarkPalette.onPrimary,
    primaryContainer = DarkPalette.primaryContainer,
    onPrimaryContainer = DarkPalette.onPrimaryContainer,
    secondary = DarkPalette.emerald,
    onSecondary = Color.White,
    secondaryContainer = DarkPalette.emeraldSoft,
    onSecondaryContainer = DarkPalette.emeraldDark,
    background = DarkPalette.background,
    onBackground = DarkPalette.textPrimary,
    surface = DarkPalette.surface,
    onSurface = DarkPalette.textPrimary,
    surfaceVariant = DarkPalette.surfaceMuted,
    onSurfaceVariant = DarkPalette.textSecondary,
    error = DarkPalette.crimson,
    onError = Color(0xFF450A0A),
    errorContainer = DarkPalette.crimsonSoft,
    onErrorContainer = Color(0xFFFECACA),
    outline = DarkPalette.border,
    outlineVariant = DarkPalette.borderStrong,
)

@Composable
fun DamCompareTheme(
    themePreference: ThemePreference = ThemePreference.LIGHT,
    content: @Composable () -> Unit,
) {
    val useDark = themePreference == ThemePreference.DARK
    val palette = if (useDark) DarkPalette else LightPalette
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalAppColors provides palette) {
        SystemBarsAppearanceEffect(isDark = useDark)
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
