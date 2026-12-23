package com.personal.paylog.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object Palette {
    val Background = Color(0xFF0B0B0C)
    val Surface = Color(0xFF1A1A1B)
    val SurfaceRaised = Color(0xFF242426)
    val Outline = Color(0xFF2E2E30)
    val GridLine = Color(0xFF2A2A2C)
    val TextPrimary = Color(0xFFF5F5F4)
    val TextSecondary = Color(0xFF8C8C8A)
    val OnPastel = Color(0xFF111111)
    val OnPastelSecondary = Color(0xFF5E5E52)
    val Lavender = Color(0xFFE4E9FF)
    val Lime = Color(0xFFEEF5C6)
    val Cream = Color(0xFFF8F7DA)
    val LimeDeep = Color(0xFFE6ECAE)
    val Pink = Color(0xFFF7D7E0)
    val Tooltip = Color(0xFFF5F5F4)
    val Paper = Color(0xFFFBFAF3)

    val HeroGradient: Brush = Brush.linearGradient(listOf(Cream, LimeDeep))
}

object Radii {
    val Hero = 28.dp
    val Card = 24.dp
    val Row = 16.dp
    val Square = 12.dp
    val Chip = 10.dp
}

object Spacing {
    val Screen = 20.dp
}
