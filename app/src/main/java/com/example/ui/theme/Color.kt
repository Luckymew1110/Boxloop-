package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Brand Palette — Pure Pitch Black & Deep Electric Purple
val PitchBlack = Color(0xFF000000)
val ObsidianBg = Color(0xFF06040D)
val GlassSurface = Color(0xFF120C20)
val GlassSurfaceElevated = Color(0xFF1C1330)
val GlassSurfaceHigh = Color(0xFF261A42)
val GlassOverlay = Color(0xCC0B0714)

// Electric Purple Accents
val ElectricPurple = Color(0xFF7C3AED)
val NeonViolet = Color(0xFFA855F7)
val SoftLavender = Color(0xFFC084FC)
val DeepIndigo = Color(0xFF2E1065)
val MagentaPulse = Color(0xFFD946EF)

// Luxury Gold & Status Accents
val RoyalGold = Color(0xFFF5C542)
val BrightGold = Color(0xFFFFE082)
val AmberGlow = Color(0xFFF59E0B)
val CpRose = Color(0xFFEC4899)
val LiveEmerald = Color(0xFF22C55E)
val CyanFrost = Color(0xFF38BDF8)
val DangerRed = Color(0xFFEF4444)

// Borders & Dividers
val GlassBorder = Color(0x33A855F7)
val GlassBorderSubtle = Color(0x1FFFFFFF)
val GoldBorder = Color(0x66F5C542)

// Text Colors
val TextPrimary = Color(0xFFF8F6FF)
val TextSecondary = Color(0xFFA99EC2)
val TextMuted = Color(0xFF6F6588)

// Reusable Brand Brushes
val PurplePrimaryBrush = Brush.linearGradient(
    colors = listOf(ElectricPurple, NeonViolet)
)

val PurpleGoldBrush = Brush.linearGradient(
    colors = listOf(ElectricPurple, NeonViolet, RoyalGold)
)

val GoldShimmerBrush = Brush.linearGradient(
    colors = listOf(AmberGlow, RoyalGold, BrightGold)
)

val GlassCardBrush = Brush.verticalGradient(
    colors = listOf(Color(0xE618102B), Color(0xD90D0819))
)

val HeroBannerBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF3B0764), Color(0xFF581C87), Color(0xFF1E1B4B))
)

val RosePurpleBrush = Brush.linearGradient(
    colors = listOf(CpRose, ElectricPurple)
)
