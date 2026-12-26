package com.huseyindev.framesafe.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huseyindev.framesafe.ui.theme.FrameSafeColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 240-degree OLED radial thermal tachometer dial drawn with pure Jetpack Compose Canvas
 * (0 KB extra SDKs). Displays live battery temperature, thermal sweep, and status pill.
 */
@Composable
fun FpsPalThermalArcGauge(
    tempCelsius: Float?,
    formattedTemp: String,
    statusLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp,
    subCaption: String? = null
) {
    // Map 24°C..46°C onto 0.06f..1.0f dial sweep
    val targetFraction = if (tempCelsius == null) {
        0.25f
    } else {
        ((tempCelsius - 24f) / 22f).coerceIn(0.08f, 1f)
    }
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "thermal_arc_sweep"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = 12.dp.toPx()
            val inset = strokePx + 6.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val startAngle = 150f
            val totalSweep = 240f

            // Subtle outer ticks
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerR = this.size.minDimension / 2f - 2.dp.toPx()
            val innerR = outerR - 5.dp.toPx()
            for (i in 0..16) {
                val deg = startAngle + (totalSweep * i / 16f)
                val rad = deg * (PI / 180.0)
                val p1 = Offset(cx + (cos(rad) * innerR).toFloat(), cy + (sin(rad) * innerR).toFloat())
                val p2 = Offset(cx + (cos(rad) * outerR).toFloat(), cy + (sin(rad) * outerR).toFloat())
                val tickActive = (i / 16f) <= animatedFraction
                drawLine(
                    color = if (tickActive) accentColor.copy(alpha = 0.85f) else FrameSafeColors.OutlineSubtle.copy(alpha = 0.55f),
                    start = p1,
                    end = p2,
                    strokeWidth = if (i % 4 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Background track arc
            drawArc(
                color = FrameSafeColors.OutlineSubtle.copy(alpha = 0.45f),
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active gradient arc
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to FrameSafeColors.Info,
                    0.35f to FrameSafeColors.Success,
                    0.70f to FrameSafeColors.Warning,
                    1.0f to FrameSafeColors.Danger
                ),
                startAngle = startAngle,
                sweepAngle = totalSweep * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            FpsPalAutoFitText(
                text = formattedTemp,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                textAlign = TextAlign.Center
            )
            Surface(
                color = accentColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(999.dp)
            ) {
                FpsPalAutoFitText(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            if (!subCaption.isNullOrBlank()) {
                Text(
                    text = subCaption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}
