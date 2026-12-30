package com.mobiliflexy.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val MobiliEmerald = Color(0xFF00B86B)
val MobiliEmeraldDark = Color(0xFF047857)
val ObsidianBg = Color(0xFF070C17)
val ObsidianSurface = Color(0xFF0F172A)
val MistBg = Color(0xFFF3F7F6)

private val LightColors = lightColorScheme(
    primary = MobiliEmeraldDark,
    onPrimary = Color.White,
    secondary = Color(0xFF06B6D4),
    background = MistBg,
    surface = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A)
)

private val DarkColors = darkColorScheme(
    primary = MobiliEmerald,
    onPrimary = ObsidianBg,
    secondary = Color(0xFF38BDF8),
    background = ObsidianBg,
    surface = ObsidianSurface,
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC)
)

@Composable
fun MobiliFlexyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
