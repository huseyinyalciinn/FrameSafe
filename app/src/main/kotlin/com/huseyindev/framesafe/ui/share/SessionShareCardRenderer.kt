package com.huseyindev.framesafe.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.session.GameSessionNotificationController
import com.huseyindev.framesafe.data.session.SessionReportLogic
import com.huseyindev.framesafe.data.session.SessionThermalSummary
import com.huseyindev.framesafe.data.session.ThermalVerdict
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.domain.pro.ThermalFpsStaminaEstimator
import com.huseyindev.framesafe.ui.common.formatTempDeltaCelsius

/**
 * Renders a 1080x1350 luxury Esports OLED Post-Match FPS & Thermal Scorecard PNG on-device
 * using standard Android Canvas APIs (0 KB extra SDKs).
 */
object SessionShareCardRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350
    private const val STORE_URL = "play.google.com/store/apps/details?id=com.huseyindev.framesafe"

    fun render(
        localizedContext: Context,
        summary: SessionThermalSummary,
        deviceLabel: String,
        membershipTier: MembershipTier = MembershipTier.FREE
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val verdict = SessionReportLogic.verdict(summary)
        val grade = ThermalFpsStaminaEstimator.stabilityGrade(verdict, summary.deltaTempCelsius)

        val (accentStart, accentEnd, bgTop, bgBottom, crestLabel) = when (membershipTier) {
            MembershipTier.BEAST_PRO -> TierVisuals(
                accentStart = 0xFF38BDF8.toInt(),
                accentEnd = 0xFFFF8A2B.toInt(),
                bgTop = 0xFF190B12.toInt(),
                bgBottom = 0xFF070A12.toInt(),
                crestLabel = localizedContext.getString(R.string.share_card_crest_beast)
            )
            MembershipTier.PRO -> TierVisuals(
                accentStart = 0xFFFDE68A.toInt(),
                accentEnd = 0xFFD97706.toInt(),
                bgTop = 0xFF1A1407.toInt(),
                bgBottom = 0xFF090C12.toInt(),
                crestLabel = localizedContext.getString(R.string.share_card_crest_pro)
            )
            MembershipTier.FREE -> TierVisuals(
                accentStart = 0xFF38BDF8.toInt(),
                accentEnd = 0xFF3FB950.toInt(),
                bgTop = 0xFF0A1622.toInt(),
                bgBottom = 0xFF070B11.toInt(),
                crestLabel = localizedContext.getString(R.string.share_card_crest_free)
            )
        }

        val verdictText = when (verdict) {
            ThermalVerdict.COOL -> localizedContext.getString(R.string.session_verdict_cool)
            ThermalVerdict.WARM -> localizedContext.getString(R.string.session_verdict_warm)
            ThermalVerdict.HOT -> localizedContext.getString(R.string.session_verdict_hot)
            ThermalVerdict.UNKNOWN -> localizedContext.getString(R.string.session_verdict_unknown)
        }

        // Pure OLED black backdrop
        canvas.drawColor(0xFF030508.toInt())

        // Outer card container with rich vertical gradient
        val cardRect = RectF(48f, 48f, WIDTH - 48f, HEIGHT - 48f)
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, cardRect.top, WIDTH.toFloat(), cardRect.bottom,
                bgTop, bgBottom, Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(cardRect, 52f, 52f, cardFillPaint)

        // Metallic / holographic outer border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                accentStart, accentEnd, Shader.TileMode.CLAMP
            )
            style = Paint.Style.STROKE
            strokeWidth = if (membershipTier.isPaidTier) 6f else 4f
        }
        canvas.drawRoundRect(cardRect, 52f, 52f, borderPaint)

        // Subtle inner bevel for paid tiers
        if (membershipTier.isPaidTier) {
            val innerRect = RectF(66f, 66f, WIDTH - 66f, HEIGHT - 66f)
            val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentStart
                alpha = 65
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRoundRect(innerRect, 40f, 40f, innerBorder)
        }

        // Top tactical accent strip
        val topStripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(112f, 0f, 340f, 0f, accentStart, accentEnd, Shader.TileMode.CLAMP)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(108f, 108f, 320f, 118f), 5f, 5f, topStripPaint)

        // Vector FpsPal Shield logo
        drawShieldLogo(canvas, 108f, 146f, 68f, accentStart, accentEnd)

        // Brand wordmark
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 50f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("FpsPal", 192f, 198f, brandPaint)

        // Tier Crest Pill (top right)
        val crestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentStart
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cw = crestPaint.measureText(crestLabel)
        val crestRect = RectF(WIDTH - 108f - cw - 48f, 148f, WIDTH - 108f, 206f)
        val crestBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentEnd
            alpha = 46
            style = Paint.Style.FILL
        }
        val crestStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentStart
            alpha = 180
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(crestRect, 28f, 28f, crestBg)
        canvas.drawRoundRect(crestRect, 28f, 28f, crestStroke)
        canvas.drawText(crestLabel, crestRect.left + 24f, 186f, crestPaint)

        // Header subtitle
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(localizedContext.getString(R.string.share_card_header), 108f, 260f, headerPaint)

        // Game title (ellipsized)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 66f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val ellipsizedTitle = TextUtils.ellipsize(
            summary.gameTitle,
            titlePaint,
            WIDTH - 216f,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(ellipsizedTitle, 108f, 356f, titlePaint)

        // Verdict pill
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentStart
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillTextWidth = pillTextPaint.measureText(verdictText)
        val pillRect = RectF(108f, 386f, 108f + pillTextWidth + 56f, 452f)
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentEnd
            alpha = 42
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(pillRect, 33f, 33f, pillBgPaint)
        canvas.drawText(verdictText, 136f, 430f, pillTextPaint)

        // Dual Hero Telemetry Boxes: Target FPS (left) & Thermal Stability Grade (right)
        val boxTop = 492f
        val boxBottom = 696f
        val leftBox = RectF(108f, boxTop, 526f, boxBottom)
        val rightBox = RectF(554f, boxTop, WIDTH - 108f, boxBottom)
        val panelFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF121926.toInt()
            style = Paint.Style.FILL
        }
        val panelStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentStart
            alpha = 90
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(leftBox, 32f, 32f, panelFill)
        canvas.drawRoundRect(leftBox, 32f, 32f, panelStroke)
        canvas.drawRoundRect(rightBox, 32f, 32f, panelFill)
        canvas.drawRoundRect(rightBox, 32f, 32f, panelStroke)

        val hudLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val hudValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(108f, boxTop, 960f, boxBottom, accentStart, accentEnd, Shader.TileMode.CLAMP)
            textSize = 78f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val modeLabel = GameSessionNotificationController.shortModeLabel(localizedContext, summary.mode)
        val fpsText = summary.targetFps?.let { "$it FPS" } ?: modeLabel
        canvas.drawText(localizedContext.getString(R.string.share_card_fps_label), leftBox.left + 32f, boxTop + 56f, hudLabelPaint)
        canvas.drawText(fpsText, leftBox.left + 32f, boxTop + 154f, hudValuePaint)

        canvas.drawText(localizedContext.getString(R.string.share_card_grade_label), rightBox.left + 32f, boxTop + 56f, hudLabelPaint)
        canvas.drawText(grade, rightBox.left + 32f, boxTop + 154f, hudValuePaint)

        // Thermal Telemetry & Visual Gradient Bar Panel
        val tempPanelRect = RectF(108f, 728f, WIDTH - 108f, 968f)
        canvas.drawRoundRect(tempPanelRect, 34f, 34f, panelFill)
        canvas.drawRoundRect(tempPanelRect, 34f, 34f, panelStroke)

        val tempMainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 72f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val tempLine = if (summary.startTempCelsius != null && summary.endTempCelsius != null) {
            val startStr = localizedContext.getString(R.string.hw_temp_format, summary.startTempCelsius)
            val endStr = localizedContext.getString(R.string.hw_temp_format, summary.endTempCelsius)
            "$startStr → $endStr"
        } else {
            localizedContext.getString(R.string.session_verdict_unknown)
        }
        canvas.drawText(tempLine, 148f, 824f, tempMainPaint)

        // Visual thermal comfort bar
        val barTrack = RectF(148f, 854f, WIDTH - 148f, 874f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1E293B.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(barTrack, 10f, 10f, trackPaint)
        val fillFrac = when (verdict) {
            ThermalVerdict.COOL -> 0.88f
            ThermalVerdict.WARM -> 0.64f
            ThermalVerdict.HOT -> 0.36f
            ThermalVerdict.UNKNOWN -> 0.0f
        }
        val barFill = RectF(148f, 854f, 148f + (barTrack.width() * fillFrac), 874f)
        val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(barTrack.left, 0f, barTrack.right, 0f, accentStart, accentEnd, Shader.TileMode.CLAMP)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(barFill, 10f, 10f, barFillPaint)

        // Delta + duration + mode line
        val locale = localizedContext.resources.configuration.locales[0]
        val durationLabel = localizedContext.getString(R.string.session_report_notif_text_plain, summary.durationMinutes)
        val deltaPart = summary.deltaTempCelsius?.let { " · ${formatTempDeltaCelsius(it, locale)}" }.orEmpty()
        val metaText = "$durationLabel · $modeLabel$deltaPart"
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentStart
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(metaText, 148f, 932f, metaPaint)

        // Device / SoC label (non-identifying)
        if (deviceLabel.isNotBlank()) {
            val devicePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFE2E8F0.toInt()
                textSize = 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val safeDevice = TextUtils.ellipsize(
                deviceLabel,
                devicePaint,
                WIDTH - 216f,
                TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(safeDevice, 108f, 1044f, devicePaint)
        }

        // Sensor honesty note
        val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF64748B.toInt()
            textSize = 26f
        }
        val noteText = TextUtils.ellipsize(
            localizedContext.getString(R.string.session_report_temp_source),
            notePaint,
            WIDTH - 216f,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(noteText, 108f, 1094f, notePaint)

        // Divider
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1E293B.toInt()
            strokeWidth = 2f
        }
        canvas.drawLine(108f, 1138f, WIDTH - 108f, 1138f, dividerPaint)

        // Footer CTA + Play Store URL
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(localizedContext.getString(R.string.share_card_footer), 108f, 1196f, footerPaint)

        val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = 24f
        }
        canvas.drawText(STORE_URL, 108f, 1240f, urlPaint)

        return bitmap
    }

    private fun drawShieldLogo(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        accentStart: Int,
        accentEnd: Int
    ) {
        val cx = left + size / 2f
        val shield = Path().apply {
            moveTo(cx, top)
            lineTo(left + size * 0.9f, top + size * 0.16f)
            lineTo(left + size * 0.9f, top + size * 0.56f)
            cubicTo(
                left + size * 0.9f, top + size * 0.80f,
                left + size * 0.70f, top + size * 0.94f,
                cx, top + size
            )
            cubicTo(
                left + size * 0.30f, top + size * 0.94f,
                left + size * 0.10f, top + size * 0.80f,
                left + size * 0.10f, top + size * 0.56f
            )
            lineTo(left + size * 0.10f, top + size * 0.16f)
            close()
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0E2420.toInt()
            style = Paint.Style.FILL
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(left, top, left + size, top + size, accentStart, accentEnd, Shader.TileMode.CLAMP)
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawPath(shield, fill)
        canvas.drawPath(shield, stroke)

        val play = Path().apply {
            moveTo(left + size * 0.40f, top + size * 0.34f)
            lineTo(left + size * 0.70f, top + size * 0.52f)
            lineTo(left + size * 0.40f, top + size * 0.70f)
            close()
        }
        val playPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(left, top, left + size, top + size, accentStart, accentEnd, Shader.TileMode.CLAMP)
            style = Paint.Style.FILL
        }
        canvas.drawPath(play, playPaint)
    }

    private data class TierVisuals(
        val accentStart: Int,
        val accentEnd: Int,
        val bgTop: Int,
        val bgBottom: Int,
        val crestLabel: String
    )
}
