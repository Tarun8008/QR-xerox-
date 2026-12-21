package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core White & Light Yellow Brand Palette
val PureWhite = Color(0xFFFFFFFF)
val SoftCream = Color(0xFFFFFDF4)
val CreamSurface = Color(0xFFFFFBEA)
val LightYellow = Color(0xFFFEF9C3)
val ButterYellow = Color(0xFFFEF08A)
val SunYellow = Color(0xFFFDE047)
val GoldYellow = Color(0xFFFACC15)
val GoldPrimary = Color(0xFFB45309)      // High-contrast amber-gold for text/icons on white
val AmberGold = Color(0xFFCA8A04)        // Rich warm gold accent
val BronzeDeep = Color(0xFF92400E)       // Deep bronze accent for secondary tags
val LightYellowBorder = Color(0xFFF3E29A)

// Warm Neutral Ink Palette (High Contrast on White & Light Yellow)
val EspressoInk = Color(0xFF1C1917)
val WarmSlate = Color(0xFF44403C)
val StoneSecondary = Color(0xFF57534E)
val StoneMuted = Color(0xFF78716C)

// Optional Warm Dark Mode Surfaces
val DeepNavy = Color(0xFF16130D)
val AbyssalNavy = Color(0xFF1F1B12)
val MidnightSlate = Color(0xFF2B2518)

// Remapped Brand Accent Aliases so all screens align seamlessly to White & Light Yellow
val ElectricBlue = GoldPrimary           // Primary readable amber-gold on white
val ElectricBlueBright = GoldYellow      // Bright sunlit yellow highlight
val NeonCyan = AmberGold                 // Secondary golden accent
val CyanGlow = AmberGold                 // Crisp gold highlight for icons/borders
val HyperViolet = BronzeDeep             // Deep warm bronze tertiary
val SoftViolet = Color(0xFFD97706)

// Semantic Status Accents (Tuned for high contrast on white & light yellow)
val EmeraldReady = Color(0xFF047857)
val AmberPending = Color(0xFFB45309)
val RoseRejected = Color(0xFFBE123C)
val SkyPrinting = Color(0xFF1D4ED8)

// Light Mode Paper Palette
val PorcelainBg = SoftCream
val PorcelainSurface = PureWhite
val PorcelainSurfaceAlt = LightYellow
val InkPrimary = EspressoInk
val InkSecondary = StoneSecondary
val InkMuted = StoneMuted

// Dark Mode Text Palette
val FrostWhite = Color(0xFFFEFCE8)
val FrostSecondary = Color(0xFFE7E5D8)
val FrostMuted = Color(0xFFA8A29E)
