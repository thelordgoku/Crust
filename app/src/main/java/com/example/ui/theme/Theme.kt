package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CrustDarkColorScheme = darkColorScheme(
    primary = CrustWhite,
    onPrimary = CrustBlack,
    primaryContainer = CrustSurfaceElevated,
    onPrimaryContainer = CrustWhite,
    secondary = CrustWhiteSoft,
    onSecondary = CrustBlack,
    secondaryContainer = CrustMutedGray,
    onSecondaryContainer = CrustWhite,
    tertiary = CrustReadyGreen,
    onTertiary = CrustBlack,
    background = CrustBlack,
    onBackground = CrustWhite,
    surface = CrustObsidian,
    onSurface = CrustWhite,
    surfaceVariant = CrustSurface,
    onSurfaceVariant = CrustTextSecondary,
    outline = CrustBorder,
    outlineVariant = CrustBorderSubtle,
    error = CrustStopRed,
    onError = CrustWhite
)

private val CrustShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun CrustTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CrustDarkColorScheme,
        typography = CrustTypography,
        shapes = CrustShapes,
        content = content
    )
}
