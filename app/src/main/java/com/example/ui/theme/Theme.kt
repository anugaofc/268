package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TradeRidersDarkScheme = darkColorScheme(
    primary = ElectricGreen,
    onPrimary = DeepNavy,
    primaryContainer = ElectricGreenDim,
    onPrimaryContainer = ElectricGreen,
    secondary = NeonBlue,
    onSecondary = DeepNavy,
    secondaryContainer = NeonBlueDim,
    onSecondaryContainer = NeonBlue,
    tertiary = CyberPurple,
    onTertiary = TextPrimary,
    tertiaryContainer = CyberPurpleDim,
    onTertiaryContainer = CyberPurple,
    background = DeepNavy,
    onBackground = TextPrimary,
    surface = DarkCharcoal,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCharcoal,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceBorder,
    error = CrimsonLoss,
    onError = TextPrimary,
    errorContainer = CrimsonLossDim,
    onErrorContainer = CrimsonLoss
)

private val TradeRidersShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TradeRidersTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TradeRidersDarkScheme,
        typography = TradeRidersTypography,
        shapes = TradeRidersShapes,
        content = content
    )
}
