package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NeonPremiumColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color(0xFF002430),
    primaryContainer = CobaltContainer,
    onPrimaryContainer = OnCobaltContainer,
    secondary = NeonCobalt,
    onSecondary = Color.White,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = OnCyanContainer,
    tertiary = NeonEmerald,
    onTertiary = Color(0xFF00291B),
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    background = NeonBg,
    onBackground = NeonTextPrimary,
    surface = NeonSurface,
    onSurface = NeonTextPrimary,
    surfaceVariant = NeonSurfaceElevated,
    onSurfaceVariant = NeonTextSecondary,
    outline = NeonOutline,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFD6DE)
)

@Composable
fun UzbGramTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeonPremiumColorScheme,
        typography = UzbGramTypography,
        content = content
    )
}
