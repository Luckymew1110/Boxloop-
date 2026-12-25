package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BoxloopDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = TextPrimary,
    primaryContainer = DeepIndigo,
    onPrimaryContainer = SoftLavender,
    secondary = NeonViolet,
    onSecondary = PitchBlack,
    secondaryContainer = GlassSurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = RoyalGold,
    onTertiary = PitchBlack,
    background = PitchBlack,
    onBackground = TextPrimary,
    surface = GlassSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = GlassBorderSubtle,
    error = DangerRed,
    onError = TextPrimary
)

val BoxloopShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BoxloopTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BoxloopDarkColorScheme,
        typography = Typography,
        shapes = BoxloopShapes,
        content = content
    )
}
