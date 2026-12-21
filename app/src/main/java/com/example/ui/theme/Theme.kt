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

private val LightGlassTokens = GlassTokens(
    isDark = false,
    glassSurface = Color(0xF5FFFFFF),
    glassSurfaceStrong = Color(0xFFFFFDF0),
    glassBorder = Color(0xFFEAD98B),
    glassHighlight = Color(0xFFFFFBE6),
    backdropTop = Color(0xFFFFFFFF),
    backdropBottom = Color(0xFFFFF9DB),
    orbBlue = Color(0x55FEF08A),
    orbViolet = Color(0x40FDE68A),
    orbCyan = Color(0x48FEF9C3),
    textMuted = StoneMuted,
    positive = EmeraldReady,
    warning = AmberPending,
    danger = RoseRejected,
    info = SkyPrinting
)

private val DarkGlassTokens = GlassTokens(
    isDark = true,
    glassSurface = Color(0xD9231F16),
    glassSurfaceStrong = Color(0xF02B2518),
    glassBorder = Color(0x4DFACC15),
    glassHighlight = Color(0x1FFEF08A),
    backdropTop = Color(0xFF14110B),
    backdropBottom = Color(0xFF1E1910),
    orbBlue = Color(0x2EFACC15),
    orbViolet = Color(0x22D97706),
    orbCyan = Color(0x20FEF08A),
    textMuted = FrostMuted,
    positive = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFB7185),
    info = Color(0xFF60A5FA)
)

val LocalGlassTokens = staticCompositionLocalOf { LightGlassTokens }

private val LightColors = lightColorScheme(
    primary = GoldYellow,
    onPrimary = EspressoInk,
    primaryContainer = LightYellow,
    onPrimaryContainer = EspressoInk,
    secondary = GoldPrimary,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = BronzeDeep,
    tertiary = BronzeDeep,
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFFDE68A),
    onTertiaryContainer = EspressoInk,
    background = PureWhite,
    onBackground = EspressoInk,
    surface = PureWhite,
    onSurface = EspressoInk,
    surfaceVariant = CreamSurface,
    onSurfaceVariant = StoneSecondary,
    outline = Color(0xFFD6C36B),
    outlineVariant = Color(0xFFEDE2AE),
    error = RoseRejected,
    onError = PureWhite
)

private val DarkColors = darkColorScheme(
    primary = GoldYellow,
    onPrimary = EspressoInk,
    primaryContainer = Color(0xFF423611),
    onPrimaryContainer = LightYellow,
    secondary = Color(0xFFF59E0B),
    onSecondary = EspressoInk,
    secondaryContainer = Color(0xFF3E2D0F),
    onSecondaryContainer = ButterYellow,
    tertiary = Color(0xFFFDE047),
    onTertiary = EspressoInk,
    tertiaryContainer = Color(0xFF3A3114),
    onTertiaryContainer = LightYellow,
    background = DeepNavy,
    onBackground = FrostWhite,
    surface = AbyssalNavy,
    onSurface = FrostWhite,
    surfaceVariant = MidnightSlate,
    onSurfaceVariant = FrostSecondary,
    outline = Color(0x66FACC15),
    outlineVariant = Color(0x33FDE047),
    error = Color(0xFFFB7185),
    onError = EspressoInk
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun QRXeroxTheme(
    darkTheme: Boolean = false,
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
