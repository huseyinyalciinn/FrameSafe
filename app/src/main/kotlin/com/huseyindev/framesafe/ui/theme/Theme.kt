package com.huseyindev.framesafe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object FrameSafeColors {
    val Success = Color(0xFF3FB950)
    val Warning = Color(0xFFD29922)
    val Danger = Color(0xFFF85149)
    val Info = Color(0xFF58A6FF)
    val SurfaceElevated = Color(0xFF1C2128)
    val OutlineSubtle = Color(0xFF30363D)
}

private val FrameSafeDarkColors = darkColorScheme(
    primary = Color(0xFF3FB950),
    onPrimary = Color(0xFF041D0B),
    primaryContainer = Color(0xFF12331A),
    onPrimaryContainer = Color(0xFF7EE787),
    secondary = Color(0xFF58A6FF),
    onSecondary = Color(0xFF061B33),
    secondaryContainer = Color(0xFF122845),
    onSecondaryContainer = Color(0xFFA5D6FF),
    tertiary = Color(0xFFD29922),
    onTertiary = Color(0xFF2B1D00),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF161B22),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF21262D),
    onSurfaceVariant = Color(0xFF8B949E),
    outline = Color(0xFF30363D),
    error = Color(0xFFF85149),
    onError = Color(0xFF2C0706),
    errorContainer = Color(0xFF3D1112),
    onErrorContainer = Color(0xFFFFB4AB)
)

@Composable
fun FrameSafeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FrameSafeDarkColors,
        content = content
    )
}
