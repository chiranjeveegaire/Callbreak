package com.cg.callbreak.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cg.callbreak.domain.model.DisplayMode
import com.cg.callbreak.domain.model.TableThemeStyle

private val CallbreakDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = OnGold,
    primaryContainer = GoldContainer,
    onPrimaryContainer = GoldSoft,
    secondary = EmeraldHighlight,
    onSecondary = IvoryText,
    secondaryContainer = EmeraldElevated,
    onSecondaryContainer = IvoryText,
    tertiary = SuccessMint,
    onTertiary = EmeraldDeep,
    background = EmeraldDeep,
    onBackground = IvoryText,
    surface = EmeraldSurface,
    onSurface = IvoryText,
    surfaceVariant = EmeraldElevated,
    onSurfaceVariant = IvoryMuted,
    outline = EmeraldBorder,
    outlineVariant = EmeraldHighlight,
    error = ErrorCoral,
    onError = EmeraldDeep
)

private val CallbreakLightColorScheme = lightColorScheme(
    primary = Color(0xFF9C721A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E4BA),
    onPrimaryContainer = Color(0xFF2E2103),
    secondary = Color(0xFF2B6F52),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7EAE0),
    onSecondaryContainer = Color(0xFF10241B),
    tertiary = Color(0xFF1C7A46),
    onTertiary = Color.White,
    background = Color(0xFFEAF2ED),
    onBackground = Color(0xFF10241B),
    surface = Color(0xFFF7FBF8),
    onSurface = Color(0xFF10241B),
    surfaceVariant = Color(0xFFDDEAE2),
    onSurfaceVariant = Color(0xFF3E5A4C),
    outline = Color(0xFF8AA896),
    outlineVariant = Color(0xFFB5CABE),
    error = Color(0xFFC62828),
    onError = Color.White
)

private val CallbreakShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LocalTablePalette = staticCompositionLocalOf { GreenFeltPalette }
val LocalDisplayMode = staticCompositionLocalOf { DisplayMode.DARK }

fun paletteFor(
    style: TableThemeStyle,
    displayMode: DisplayMode = DisplayMode.DARK
): TablePalette = when (displayMode) {
    DisplayMode.LIGHT -> LightDayPalette
    DisplayMode.PITCH_BLACK -> PitchBlackPalette
    DisplayMode.EYE_FILTER -> WarmEyeFilterPalette
    DisplayMode.DARK -> when (style) {
        TableThemeStyle.GREEN_FELT -> GreenFeltPalette
        TableThemeStyle.BLUE_FELT -> BlueFeltPalette
        TableThemeStyle.BURGUNDY -> BurgundyFeltPalette
        TableThemeStyle.DARK_PREMIUM -> DarkPremiumPalette
        TableThemeStyle.WOODEN_TABLE -> WoodenTablePalette
    }
}

@Composable
fun CallbreakTheme(
    tableThemeStyle: TableThemeStyle = TableThemeStyle.GREEN_FELT,
    displayMode: DisplayMode = DisplayMode.DARK,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(tableThemeStyle, displayMode)
    val colorScheme = if (palette.isLight) {
        CallbreakLightColorScheme.copy(
            background = palette.outer,
            surface = palette.panel,
            primary = palette.accent,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        CallbreakDarkColorScheme.copy(
            background = palette.outer,
            surface = palette.panel,
            primary = palette.accent,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }

    CompositionLocalProvider(
        LocalTablePalette provides palette,
        LocalDisplayMode provides displayMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CallbreakTypography,
            shapes = CallbreakShapes,
            content = content
        )
    }
}
