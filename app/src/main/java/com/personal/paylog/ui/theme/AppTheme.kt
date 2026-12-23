package com.personal.paylog.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 60.sp,
        fontWeight = FontWeight.W300,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.W500,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.W500,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.W400,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.W500,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.W500,
    ),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Palette.Background,
            surface = Palette.Surface,
            onBackground = Palette.TextPrimary,
            onSurface = Palette.TextPrimary,
            primary = Palette.Lime,
            onPrimary = Palette.OnPastel,
            primaryContainer = Palette.Lime,
            onPrimaryContainer = Palette.OnPastel,
            secondaryContainer = Palette.Outline,
            onSecondaryContainer = Palette.TextPrimary,
            tertiaryContainer = Palette.Lime,
            onTertiaryContainer = Palette.OnPastel,
            surfaceVariant = Palette.SurfaceRaised,
            surfaceContainer = Palette.SurfaceRaised,
            surfaceContainerHigh = Palette.SurfaceRaised,
            surfaceContainerHighest = Palette.Outline,
            surfaceContainerLow = Palette.Surface,
            onSurfaceVariant = Palette.TextSecondary,
            outline = Palette.Outline,
            outlineVariant = Palette.Outline,
            error = Color(0xFFFF8A80),
        ),
        typography = AppTypography,
        content = content,
    )
}
