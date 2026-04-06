package com.remodex.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0A84FF).copy(alpha = 0.12f),
    onPrimaryContainer = Color(0xFF0A84FF),
    secondary = Color(0xFF30D158),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF30D158).copy(alpha = 0.12f),
    onSecondaryContainer = Color(0xFF30D158),
    tertiary = Color(0xFFFF9F0A),
    onTertiary = Color.Black,
    background = Color(0xFF000000),
    onBackground = Color.White,
    surface = Color(0xFF1C1C1E),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF8E8E93),
    error = Color(0xFFFF453A),
    onError = Color.White,
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF3A3A3C)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF007AFF).copy(alpha = 0.12f),
    onPrimaryContainer = Color(0xFF007AFF),
    secondary = Color(0xFF34C759),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF34C759).copy(alpha = 0.12f),
    onSecondaryContainer = Color(0xFF34C759),
    tertiary = Color(0xFFFF9500),
    onTertiary = Color.Black,
    background = Color(0xFFF2F2F7),
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFF8E8E93),
    error = Color(0xFFFF3B30),
    onError = Color.White,
    outline = Color(0xFFC7C7CC),
    outlineVariant = Color(0xFFE5E5EA)
)

@Composable
fun RemodexTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RemodexTypography,
        content = content
    )
}
