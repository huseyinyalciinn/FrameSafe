package com.huseyindev.framesafe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.huseyindev.framesafe.domain.pro.EliteTheme

object FrameSafeColors {
    val Success = Color(0xFF3FB950)
    val Warning = Color(0xFFD29922)
    val Danger = Color(0xFFF85149)
    val Info = Color(0xFF58A6FF)
    val SurfaceElevated = Color(0xFF1C2128)
    val OutlineSubtle = Color(0xFF30363D)
    val EliteGold = Color(0xFFF5B82E)
    val BeastOrange = Color(0xFFFF8A2B)
    val CyberEmerald = Color(0xFF00E5A3)
}

val LocalEliteTheme = staticCompositionLocalOf { EliteTheme.CLASSIC }

private val ClassicDarkColors = darkColorScheme(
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

private val EliteGoldDarkColors = darkColorScheme(
    primary = Color(0xFFF5B82E),
    onPrimary = Color(0xFF231800),
    primaryContainer = Color(0xFF3A2C0A),
    onPrimaryContainer = Color(0xFFFFE082),
    secondary = Color(0xFFFFD54F),
    onSecondary = Color(0xFF231800),
    secondaryContainer = Color(0xFF2A2412),
    onSecondaryContainer = Color(0xFFFFECB3),
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF04220E),
    background = Color(0xFF090C12),
    onBackground = Color(0xFFF4F6FA),
    surface = Color(0xFF131824),
    onSurface = Color(0xFFF4F6FA),
    surfaceVariant = Color(0xFF1E2536),
    onSurfaceVariant = Color(0xFFA6B0C3),
    outline = Color(0xFF463818),
    error = Color(0xFFF85149),
    onError = Color(0xFF2C0706),
    errorContainer = Color(0xFF3D1112),
    onErrorContainer = Color(0xFFFFB4AB)
)

private val BeastCrimsonDarkColors = darkColorScheme(
    primary = Color(0xFFFF8A2B),
    onPrimary = Color(0xFF240D00),
    primaryContainer = Color(0xFF3D1E0B),
    onPrimaryContainer = Color(0xFFFFCC80),
    secondary = Color(0xFFFFC83D),
    onSecondary = Color(0xFF241900),
    secondaryContainer = Color(0xFF332609),
    onSecondaryContainer = Color(0xFFFFE57F),
    tertiary = Color(0xFF3FB950),
    onTertiary = Color(0xFF041D0B),
    background = Color(0xFF09070B),
    onBackground = Color(0xFFF8F4F0),
    surface = Color(0xFF141018),
    onSurface = Color(0xFFF8F4F0),
    surfaceVariant = Color(0xFF221A26),
    onSurfaceVariant = Color(0xFFB5A8BA),
    outline = Color(0xFF4A2E1B),
    error = Color(0xFFF85149),
    onError = Color(0xFF2C0706),
    errorContainer = Color(0xFF3D1112),
    onErrorContainer = Color(0xFFFFB4AB)
)

private val CyberEmeraldDarkColors = darkColorScheme(
    primary = Color(0xFF00E5A3),
    onPrimary = Color(0xFF002418),
    primaryContainer = Color(0xFF063829),
    onPrimaryContainer = Color(0xFF80FFDB),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF031F2E),
    secondaryContainer = Color(0xFF0A2A3B),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = Color(0xFFF5B82E),
    onTertiary = Color(0xFF231800),
    background = Color(0xFF030606),
    onBackground = Color(0xFFEAF7F3),
    surface = Color(0xFF0C1413),
    onSurface = Color(0xFFEAF7F3),
    surfaceVariant = Color(0xFF162422),
    onSurfaceVariant = Color(0xFF8CB3A8),
    outline = Color(0xFF1F423B),
    error = Color(0xFFF85149),
    onError = Color(0xFF2C0706),
    errorContainer = Color(0xFF3D1112),
    onErrorContainer = Color(0xFFFFB4AB)
)

@Composable
fun FrameSafeTheme(
    eliteTheme: EliteTheme = EliteTheme.CLASSIC,
    content: @Composable () -> Unit
) {
    val scheme = when (eliteTheme) {
        EliteTheme.CLASSIC -> ClassicDarkColors
        EliteTheme.ELITE_GOLD -> EliteGoldDarkColors
        EliteTheme.BEAST_CRIMSON -> BeastCrimsonDarkColors
        EliteTheme.CYBER_EMERALD -> CyberEmeraldDarkColors
    }
    CompositionLocalProvider(LocalEliteTheme provides eliteTheme) {
        MaterialTheme(
            colorScheme = scheme,
            content = content
        )
    }
}
