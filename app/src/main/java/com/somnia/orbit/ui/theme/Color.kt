package com.somnia.orbit.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Extended semantic color tokens supplementing Material 3 [androidx.compose.material3.ColorScheme].
 */
@Immutable
data class AppColors(
    val canvasBackground: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val elevatedSurface: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentSecondary: Color,
    val accentWarm: Color,
    val accentSoft: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
)

/**
 * Predefined cosmic dark, OLED pure-black, and serene dawn palettes with crisp contrast ratios.
 */
object AppPalette {
    val Light = AppColors(
        canvasBackground = Color(0xFFF3F7FC),
        cardSurface = Color(0xFFFFFFFF),
        cardBorder = Color(0xFFDCE5F2),
        elevatedSurface = Color(0xFFEAF1FB),
        inkPrimary = Color(0xFF0F172A),
        inkSecondary = Color(0xFF475569),
        inkMuted = Color(0xFF64748B),
        accent = Color(0xFF0284C7),
        accentSecondary = Color(0xFF7C3AED),
        accentWarm = Color(0xFFD97706),
        accentSoft = Color(0xFFE0F2FE),
        success = Color(0xFF059669),
        warning = Color(0xFFD97706),
        danger = Color(0xFFDC2626)
    )

    val Dark = AppColors(
        canvasBackground = Color(0xFF060A18),
        cardSurface = Color(0xFF0F162B),
        cardBorder = Color(0xFF1E2947),
        elevatedSurface = Color(0xFF17223F),
        inkPrimary = Color(0xFFF1F5F9),
        inkSecondary = Color(0xFF94A3B8),
        inkMuted = Color(0xFF64748B),
        accent = Color(0xFF5CE1E6),
        accentSecondary = Color(0xFFA78BFA),
        accentWarm = Color(0xFFF59E0B),
        accentSoft = Color(0xFF122B3B),
        success = Color(0xFF34D399),
        warning = Color(0xFFFBBF24),
        danger = Color(0xFFF87171)
    )

    val OledDark = Dark.copy(
        canvasBackground = Color(0xFF000000),
        cardSurface = Color(0xFF070A12),
        cardBorder = Color(0xFF161E33),
        elevatedSurface = Color(0xFF0E1424)
    )
}
