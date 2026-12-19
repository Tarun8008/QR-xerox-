package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class GlassTokens(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val backdropTop: Color,
    val backdropBottom: Color,
    val orbBlue: Color,
    val orbViolet: Color,
    val orbCyan: Color,
    val textMuted: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color,
    val info: Color
)

private val DarkGlassTokens = GlassTokens(
    isDark = true,
    glassSurface = Color(0x9E101B38),
    glassSurfaceStrong = Color(0xCC132042),
    glassBorder = Color(0x3D93C5FD),
    glassHighlight = Color(0x28FFFFFF),
    backdropTop = Color(0xFF050A18),
    backdropBottom = Color(0xFF0A142D),
    orbBlue = Color(0x443B82F6),
    orbViolet = Color(0x407C3AED),
    orbCyan = Color(0x3806B6D4),
    textMuted = FrostMuted,
    positive = EmeraldReady,
    warning = AmberPending,
    danger = RoseRejected,
    info = SkyPrinting
)

private val LightGlassTokens = GlassTokens(
    isDark = false,
    glassSurface = Color(0xC9FFFFFF),
    glassSurfaceStrong = Color(0xEAFFFFFF),
    glassBorder = Color(0x443B82F6),
    glassHighlight = Color(0xBBFFFFFF),
    backdropTop = Color(0xFFEEF4FF),
    backdropBottom = Color(0xFFE4EEFC),
    orbBlue = Color(0x293B82F6),
    orbViolet = Color(0x227C3AED),
    orbCyan = Color(0x2406B6D4),
    textMuted = InkMuted,
    positive = Color(0xFF059669),
    warning = Color(0xFFD97706),
    danger = Color(0xFFE11D48),
    info = Color(0xFF0284C7)
)

val LocalGlassTokens = staticCompositionLocalOf { DarkGlassTokens }

private val DarkColors = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = NeonCyan,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF0E3A4A),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = HyperViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF3B1D7A),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = DeepNavy,
    onBackground = FrostWhite,
    surface = AbyssalNavy,
    onSurface = FrostWhite,
    surfaceVariant = MidnightSlate,
    onSurfaceVariant = FrostSecondary,
    outline = Color(0x4460A5FA),
    outlineVariant = Color(0x2693C5FD),
    error = RoseRejected,
    onError = Color.White
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF4C1D95),
    background = PorcelainBg,
    onBackground = InkPrimary,
    surface = PorcelainSurface,
    onSurface = InkPrimary,
    surfaceVariant = PorcelainSurfaceAlt,
    onSurfaceVariant = InkSecondary,
    outline = Color(0x553B82F6),
    outlineVariant = Color(0x2A3B82F6),
    error = Color(0xFFE11D48),
    onError = Color.White
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun QRXeroxTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val glassTokens = if (darkTheme) DarkGlassTokens else LightGlassTokens

    CompositionLocalProvider(LocalGlassTokens provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
