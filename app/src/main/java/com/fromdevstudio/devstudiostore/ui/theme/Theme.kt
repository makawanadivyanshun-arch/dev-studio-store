package com.fromdevstudio.devstudiostore.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalGlassEnabled = staticCompositionLocalOf { true }
private val darkScheme = darkColorScheme(
    primary = HudCyan,
    background = HudNavy,
    surface = HudNavy,
    onPrimary = HudNavy,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun WaterGlassTheme(glassEnabled: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalGlassEnabled provides glassEnabled) {
        MaterialTheme(colorScheme = darkScheme, typography = WaterTypography, content = content)
    }
}