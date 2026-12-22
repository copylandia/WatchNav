package com.watchnav.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class Appearance(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark")
}

private val lightPalette = lightColorScheme(
    primary = Color(0xFF006B60), onPrimary = Color.White,
    primaryContainer = Color(0xFFB2F2DF), onPrimaryContainer = Color(0xFF00382F),
    background = Color(0xFFF3F6F5), onBackground = Color(0xFF142C35),
    surface = Color.White, onSurface = Color(0xFF142C35),
    surfaceVariant = Color(0xFFE3ECE9), onSurfaceVariant = Color(0xFF47615F),
    outline = Color(0xFF708784), outlineVariant = Color(0xFFD4E0DD),
    secondary = Color(0xFF48636C)
)
private val darkPalette = darkColorScheme(
    primary = Color(0xFF65DEC3), onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF005047), onPrimaryContainer = Color(0xFFADFAE4),
    background = Color(0xFF0D191F), onBackground = Color(0xFFE1EDEB),
    surface = Color(0xFF17282F), onSurface = Color(0xFFE1EDEB),
    surfaceVariant = Color(0xFF253B42), onSurfaceVariant = Color(0xFFABC3C1),
    outline = Color(0xFF819996), outlineVariant = Color(0xFF30464C),
    secondary = Color(0xFFADCAD0)
)

@Composable
fun WatchNavTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val dark = when (appearance) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) darkPalette else lightPalette, content = content)
}
