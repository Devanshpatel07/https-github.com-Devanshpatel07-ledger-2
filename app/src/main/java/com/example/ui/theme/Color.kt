package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

val isDark: Boolean
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.background == Color(0xFF0F172A)

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isDark) Color(0xFFB09CFF) else Color(0xFF6750A4)

val PurpleGrey40 = Color(0xFF49454F) // Medium gray/purple
val Pink40 = Color(0xFF7D5260) // Secondary #7D5260

// Professional Polish Palette - Dynamically adapting to Dark Mode
val AppBackground: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isDark) Color(0xFF0F172A) else Color(0xFFFEF7FF)

val AppTextDark: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1D1B20)

val NetPositionBg: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isDark) Color(0xFF2D1B47) else Color(0xFFEADDFF)

val DeepPurpleText: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isDark) Color(0xFFD0BCFF) else Color(0xFF21005D)

val CreditGreen: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isDark) Color(0xFF4ADE80) else Color(0xFF1D6D34)

val DebitRed: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isDark) Color(0xFFF87171) else Color(0xFFB3261E)

val ItemBg: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isDark) Color(0xFF1E293B) else Color(0xFFF7F2FA)

val BorderColor: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isDark) Color(0xFF334155) else Color(0xFFCAC4D0)

val NavBg: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isDark) Color(0xFF323B4F) else Color(0xFFF3EDF7)

val AvatarBg: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isDark) Color(0xFF4A0072) else Color(0xFFE8DEF8)


