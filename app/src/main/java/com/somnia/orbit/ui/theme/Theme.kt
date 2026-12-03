package com.somnia.orbit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.somnia.orbit.domain.model.ThemeMode

val LocalAppColors = staticCompositionLocalOf { AppPalette.Dark }

private val LightMaterialScheme = lightColorScheme(
    primary = AppPalette.Light.accent,
    onPrimary = AppPalette.Light.cardSurface,
    secondary = AppPalette.Light.accentSecondary,
    background = AppPalette.Light.canvasBackground,
    onBackground = AppPalette.Light.inkPrimary,
    surface = AppPalette.Light.cardSurface,
    onSurface = AppPalette.Light.inkPrimary,
    surfaceVariant = AppPalette.Light.elevatedSurface,
    onSurfaceVariant = AppPalette.Light.inkSecondary,
    outline = AppPalette.Light.cardBorder,
    error = AppPalette.Light.danger
)

private val DarkMaterialScheme = darkColorScheme(
    primary = AppPalette.Dark.accent,
    onPrimary = AppPalette.Dark.canvasBackground,
    secondary = AppPalette.Dark.accentSecondary,
    background = AppPalette.Dark.canvasBackground,
    onBackground = AppPalette.Dark.inkPrimary,
    surface = AppPalette.Dark.cardSurface,
    onSurface = AppPalette.Dark.inkPrimary,
    surfaceVariant = AppPalette.Dark.elevatedSurface,
    onSurfaceVariant = AppPalette.Dark.inkSecondary,
    outline = AppPalette.Dark.cardBorder,
    error = AppPalette.Dark.danger
)

private val OledMaterialScheme = darkColorScheme(
    primary = AppPalette.OledDark.accent,
    onPrimary = AppPalette.OledDark.canvasBackground,
    secondary = AppPalette.OledDark.accentSecondary,
    background = AppPalette.OledDark.canvasBackground,
    onBackground = AppPalette.OledDark.inkPrimary,
    surface = AppPalette.OledDark.cardSurface,
    onSurface = AppPalette.OledDark.inkPrimary,
    surfaceVariant = AppPalette.OledDark.elevatedSurface,
    onSurfaceVariant = AppPalette.OledDark.inkSecondary,
    outline = AppPalette.OledDark.cardBorder,
    error = AppPalette.OledDark.danger
)

/**
 * Resolves whether dark mode should be active for a given [ThemeMode].
 */
@Composable
fun rememberIsDarkTheme(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

/**
 * Root Compose theme providing Material 3 colors, typography, and [LocalAppColors].
 */
@Composable
fun AppTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    isOledBlackEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDarkTheme = rememberIsDarkTheme(themeMode)
    val extendedColors = when {
        !isDarkTheme -> AppPalette.Light
        isOledBlackEnabled -> AppPalette.OledDark
        else -> AppPalette.Dark
    }
    val materialScheme = when {
        !isDarkTheme -> LightMaterialScheme
        isOledBlackEnabled -> OledMaterialScheme
        else -> DarkMaterialScheme
    }

    CompositionLocalProvider(LocalAppColors provides extendedColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = AppTypography,
            content = content
        )
    }
}
