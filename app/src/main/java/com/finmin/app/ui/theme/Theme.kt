package com.finmin.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary             = FinMinGreen,
    onPrimary           = Color.White,
    primaryContainer    = FinMinGreenLight,
    onPrimaryContainer  = Color(0xFF002204),
    secondary           = FinMinTeal,
    onSecondary         = Color.White,
    secondaryContainer  = Color(0xFFB2DFDB),
    onSecondaryContainer= Color(0xFF002018),
    error               = NegativeRed,
    onError             = Color.White,
    background          = BackgroundLight,
    onBackground        = Color(0xFF1A1C1E),
    surface             = SurfaceLight,
    onSurface           = Color(0xFF1A1C1E),
    surfaceVariant      = Color(0xFFE8F5E9),
    onSurfaceVariant    = Color(0xFF424242),
    outline             = Color(0xFFBDBDBD)
)

private val DarkColors = darkColorScheme(
    primary             = FinMinGreenLight,
    onPrimary           = Color(0xFF002204),
    primaryContainer    = FinMinGreenDark,
    onPrimaryContainer  = FinMinGreenLight,
    secondary           = Color(0xFF80CBC4),
    onSecondary         = Color(0xFF002018),
    secondaryContainer  = FinMinTealDark,
    onSecondaryContainer= Color(0xFF80CBC4),
    background          = BackgroundDark,
    onBackground        = Color(0xFFE1E2E6),
    surface             = SurfaceDark,
    onSurface           = Color(0xFFE1E2E6),
    surfaceVariant      = Color(0xFF1A2733),
    onSurfaceVariant    = Color(0xFFC3C7CF),
    error               = Color(0xFFFF6B6B),
    onError             = Color(0xFF690005)
)

@Composable
fun FinMinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography  = FinMinTypography,
        content     = content
    )
}
