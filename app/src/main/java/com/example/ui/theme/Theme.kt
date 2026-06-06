package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Light Mode Premium fintech palette
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB),        // Modern Blue
    onPrimary = Color.White,
    secondary = Color(0xFF64748B),      // Text Secondary (slate)
    onSecondary = Color.White,
    background = Color(0xFFFFFFFF),     // Pristine white
    onBackground = Color(0xFF0F172A),   // Slate 900
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF8FAFC), // Card Bg
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFE2E8F0),        // Border
    error = Color(0xFFDC2626)           // Error / Debit
)

// Dark Mode Premium midnight palette
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),        // Accent Blue
    onPrimary = Color.White,
    secondary = Color(0xFFCBD5E1),      // Gray
    onSecondary = Color(0xFF0F172A),
    background = Color(0xFF0F172A),     // Cozy dark background
    onBackground = Color(0xFFF8FAFC),   // Slate 50
    surface = Color(0xFF1E293B),        // Slate 800
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B), // Card Bg (Slate 800)
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),        // Dark border
    error = Color(0xFFDC2626)
)

@Composable
fun MyApplicationTheme(
    themePref: String = "system",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePref) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
