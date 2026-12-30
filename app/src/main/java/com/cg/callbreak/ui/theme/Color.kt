package com.cg.callbreak.ui.theme

import androidx.compose.ui.graphics.Color

// Core CG Callbreak Palette: Royal Emerald Felt & Champagne Gold
val EmeraldDeep = Color(0xFF06251C)
val EmeraldSurface = Color(0xFF0B3D2E)
val EmeraldElevated = Color(0xFF114F3C)
val EmeraldHighlight = Color(0xFF1B6950)
val EmeraldBorder = Color(0xFF28755C)

val ChampagneGold = Color(0xFFD4AF37)
val GoldBright = Color(0xFFF0CF65)
val GoldSoft = Color(0xFFE7D392)
val GoldContainer = Color(0xFF3E3310)
val OnGold = Color(0xFF1E1702)

val IvoryText = Color(0xFFFAF6EC)
val IvoryMuted = Color(0xFFC2D4CC)
val IvoryCardStock = Color(0xFFFAF8F2)
val ParchmentCardStock = Color(0xFFF4ECDA)

val SuitCrimson = Color(0xFFC62828)
val SuitObsidian = Color(0xFF141920)
val SuitBlueHighContrast = Color(0xFF1565C0)
val SuitGreenHighContrast = Color(0xFF1B5E20)

val ErrorCoral = Color(0xFFFF6B6B)
val SuccessMint = Color(0xFF4ADE80)
val InfoSky = Color(0xFF60A5FA)
val SurfaceScrim = Color(0xB8041A13)

// Table Theme Palettes
data class TablePalette(
    val outer: Color,
    val center: Color,
    val rim: Color,
    val accent: Color,
    val panel: Color,
    val isLight: Boolean = false,
    val textPrimary: Color = IvoryText,
    val textMuted: Color = IvoryMuted,
    val accentBright: Color = GoldBright,
    val glassHighlight: Color = Color.White.copy(alpha = 0.14f),
    val glassBorder: Color = Color.White.copy(alpha = 0.28f)
)

val LightDayPalette = TablePalette(
    outer = Color(0xFFD5E4DA),
    center = Color(0xFFF2F7F4),
    rim = Color(0xFF8AA896),
    accent = Color(0xFF9C721A),
    panel = Color(0xFFEAF2ED),
    isLight = true,
    textPrimary = Color(0xFF10241B),
    textMuted = Color(0xFF3E5A4C),
    accentBright = Color(0xFF8A630E),
    glassHighlight = Color.White.copy(alpha = 0.62f),
    glassBorder = Color.White.copy(alpha = 0.85f)
)

val PitchBlackPalette = TablePalette(
    outer = Color(0xFF000000),
    center = Color(0xFF0A0F0D),
    rim = Color(0xFF282828),
    accent = ChampagneGold,
    panel = Color(0xFF0A0C0B),
    isLight = false,
    textPrimary = Color(0xFFF5F3EE),
    textMuted = Color(0xFF9BA8A1),
    accentBright = GoldBright,
    glassHighlight = Color.White.copy(alpha = 0.08f),
    glassBorder = Color.White.copy(alpha = 0.18f)
)

val WarmEyeFilterPalette = TablePalette(
    outer = Color(0xFF16100A),
    center = Color(0xFF2E2216),
    rim = Color(0xFF5D462E),
    accent = Color(0xFFD8AB60),
    panel = Color(0xFF211810),
    isLight = false,
    textPrimary = Color(0xFFF0E1C6),
    textMuted = Color(0xFFC1AA89),
    accentBright = Color(0xFFECC67E),
    glassHighlight = Color(0xFFFFE1B0).copy(alpha = 0.11f),
    glassBorder = Color(0xFFFFDC9E).copy(alpha = 0.24f)
)

val GreenFeltPalette = TablePalette(
    outer = Color(0xFF05241A),
    center = Color(0xFF0E533E),
    rim = Color(0xFF5D4422),
    accent = ChampagneGold,
    panel = Color(0xFF083125)
)

val BlueFeltPalette = TablePalette(
    outer = Color(0xFF081B33),
    center = Color(0xFF123F73),
    rim = Color(0xFF3F4C5D),
    accent = Color(0xFFE5C158),
    panel = Color(0xFF0D2746)
)

val BurgundyFeltPalette = TablePalette(
    outer = Color(0xFF280910),
    center = Color(0xFF63192A),
    rim = Color(0xFF5E4121),
    accent = Color(0xFFE7C568),
    panel = Color(0xFF3D0F1A)
)

val DarkPremiumPalette = TablePalette(
    outer = Color(0xFF0D0F12),
    center = Color(0xFF22262E),
    rim = Color(0xFF715C28),
    accent = GoldBright,
    panel = Color(0xFF171A20)
)

val WoodenTablePalette = TablePalette(
    outer = Color(0xFF2D1A0E),
    center = Color(0xFF164A35),
    rim = Color(0xFF7C4A22),
    accent = Color(0xFFE7C268),
    panel = Color(0xFF3A2213)
)
