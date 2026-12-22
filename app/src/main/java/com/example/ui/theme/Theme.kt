package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

private val BeastDarkColorScheme = darkColorScheme(
    primary = NeonOrange,
    onPrimary = PureWhite,
    primaryContainer = NeonOrangeMuted,
    onPrimaryContainer = NeonOrangeBright,
    secondary = ElectricRed,
    onSecondary = PureWhite,
    secondaryContainer = ElectricRedMuted,
    onSecondaryContainer = ElectricRedSoft,
    tertiary = InfoCyan,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = DeepCharcoal,
    onSurface = PureWhite,
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = SteelLight,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = DeepCharcoal,
    surfaceContainer = CharcoalCard,
    surfaceContainerHigh = CharcoalElevated,
    surfaceContainerHighest = CharcoalBorder,
    outline = CharcoalBorder,
    outlineVariant = CharcoalElevated,
    error = ElectricRed,
    onError = PureWhite,
)

val BeastShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val BeastAccentGradient = Brush.linearGradient(listOf(NeonOrange, ElectricRed))
val BeastSurfaceGradient = Brush.verticalGradient(listOf(CharcoalElevated, CharcoalCard, DeepCharcoal))
val BeastHeroOverlayGradient = Brush.verticalGradient(
    listOf(
        ObsidianBlack.copy(alpha = 0.25f),
        ObsidianBlack.copy(alpha = 0.72f),
        ObsidianBlack
    )
)

@Composable
fun BeastModeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BeastDarkColorScheme,
        typography = BeastTypography,
        shapes = BeastShapes,
        content = content
    )
}
