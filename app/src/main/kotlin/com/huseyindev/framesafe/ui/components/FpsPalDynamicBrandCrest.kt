package com.huseyindev.framesafe.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huseyindev.framesafe.domain.pro.AppLauncherIcon

/**
 * Renders the live in-app FpsPal shield crest matching the user's selected
 * Classic, Champion Gold, Beast Crimson, or Sub-Zero Cyber launcher icon.
 */
@Composable
fun FpsPalDynamicBrandCrest(
    icon: AppLauncherIcon,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val (bgStart, bgEnd, shieldFill, strokeColor, accentColor) = when (icon) {
        AppLauncherIcon.DEFAULT -> CrestPalette(
            bgStart = Color(0xFF10201A),
            bgEnd = Color(0xFF0A1216),
            shieldFill = Color(0xFF12331A),
            strokeColor = Color(0xFF3FB950),
            accentColor = Color(0xFF7EE787)
        )
        AppLauncherIcon.ELITE_GOLD -> CrestPalette(
            bgStart = Color(0xFF281D08),
            bgEnd = Color(0xFF110D05),
            shieldFill = Color(0xFF332508),
            strokeColor = Color(0xFFF5B82E),
            accentColor = Color(0xFFFFE082)
        )
        AppLauncherIcon.BEAST_CRIMSON -> CrestPalette(
            bgStart = Color(0xFF2B110D),
            bgEnd = Color(0xFF130709),
            shieldFill = Color(0xFF38140B),
            strokeColor = Color(0xFFFF8A2B),
            accentColor = Color(0xFFFF5252)
        )
        AppLauncherIcon.CYBER_EMERALD -> CrestPalette(
            bgStart = Color(0xFF072330),
            bgEnd = Color(0xFF040E16),
            shieldFill = Color(0xFF082E30),
            strokeColor = Color(0xFF38BDF8),
            accentColor = Color(0xFF00E5A3)
        )
    }

    val shape = RoundedCornerShape(size * 0.26f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
            .border(1.2.dp, strokeColor.copy(alpha = 0.65f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.78f)) {
            val w = this.size.width
            val h = this.size.height

            // Optional crown / flame crest above shield
            if (icon == AppLauncherIcon.ELITE_GOLD) {
                val crown = Path().apply {
                    moveTo(w * 0.34f, h * 0.18f)
                    lineTo(w * 0.40f, h * 0.06f)
                    lineTo(w * 0.50f, h * 0.13f)
                    lineTo(w * 0.60f, h * 0.06f)
                    lineTo(w * 0.66f, h * 0.18f)
                    close()
                }
                drawPath(crown, color = accentColor)
            } else if (icon == AppLauncherIcon.BEAST_CRIMSON) {
                val flame = Path().apply {
                    moveTo(w * 0.50f, h * 0.04f)
                    lineTo(w * 0.60f, h * 0.18f)
                    lineTo(w * 0.50f, h * 0.15f)
                    lineTo(w * 0.40f, h * 0.18f)
                    close()
                }
                drawPath(flame, color = accentColor)
            }

            // Shield outline & fill
            val shield = Path().apply {
                moveTo(w * 0.50f, h * 0.18f)
                lineTo(w * 0.82f, h * 0.29f)
                lineTo(w * 0.82f, h * 0.55f)
                cubicTo(w * 0.82f, h * 0.74f, w * 0.68f, h * 0.88f, w * 0.50f, h * 0.94f)
                cubicTo(w * 0.32f, h * 0.88f, w * 0.18f, h * 0.74f, w * 0.18f, h * 0.55f)
                lineTo(w * 0.18f, h * 0.29f)
                close()
            }
            drawPath(shield, color = shieldFill)
            drawPath(
                shield,
                color = strokeColor,
                style = Stroke(width = w * 0.065f, join = StrokeJoin.Round)
            )

            // Play / FPS triangle
            val play = Path().apply {
                moveTo(w * 0.41f, h * 0.40f)
                lineTo(w * 0.67f, h * 0.54f)
                lineTo(w * 0.41f, h * 0.68f)
                close()
            }
            drawPath(play, color = accentColor)
        }
    }
}

private data class CrestPalette(
    val bgStart: Color,
    val bgEnd: Color,
    val shieldFill: Color,
    val strokeColor: Color,
    val accentColor: Color
)
