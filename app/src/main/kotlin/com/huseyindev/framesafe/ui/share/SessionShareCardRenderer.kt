package com.huseyindev.framesafe.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.session.GameSessionNotificationController
import com.huseyindev.framesafe.data.session.SessionReportLogic
import com.huseyindev.framesafe.data.session.SessionThermalSummary
import com.huseyindev.framesafe.data.session.ThermalVerdict
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.ui.common.formatTempDeltaCelsius

/**
 * Renders a 1080x1350 OLED-black Post-Match Thermal Report PNG bitmap on-device using
 * standard Android Canvas APIs (0 KB extra SDKs).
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
        val accentColor = when {
            membershipTier.isBeast -> 0xFFFF8A2B.toInt()
            membershipTier.isPaidTier -> 0xFFF5B82E.toInt()
            verdict == ThermalVerdict.COOL -> 0xFF3FB950.toInt()
            verdict == ThermalVerdict.WARM -> 0xFFF59E0B.toInt()
            verdict == ThermalVerdict.HOT -> 0xFFEF4444.toInt()
            else -> 0xFF38BDF8.toInt()
        }
        val verdictText = when (verdict) {
            ThermalVerdict.COOL -> localizedContext.getString(R.string.session_verdict_cool)
            ThermalVerdict.WARM -> localizedContext.getString(R.string.session_verdict_warm)
            ThermalVerdict.HOT -> localizedContext.getString(R.string.session_verdict_hot)
            ThermalVerdict.UNKNOWN -> localizedContext.getString(R.string.session_verdict_unknown)
        }

        // Pure OLED black background
        canvas.drawColor(0xFF000000.toInt())

        // Outer card container
        val cardRect = RectF(56f, 56f, WIDTH - 56f, HEIGHT - 56f)
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0D1117.toInt()
            style = Paint.Style.FILL
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = 180
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardFillPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, cardBorderPaint)

        // Top accent bar
        val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(112f, 112f, 232f, 124f), 6f, 6f, accentBarPaint)

        // Brand wordmark
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("FpsPal", 112f, 196f, brandPaint)

        if (membershipTier.isPaidTier) {
            val crestText = if (membershipTier.isBeast) "CANAVAR PRO" else "ELITE PRO"
            val crestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val cw = crestPaint.measureText(crestText)
            val crestRect = RectF(WIDTH - 112f - cw - 48f, 144f, WIDTH - 112f, 206f)
            val crestBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                alpha = 40
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(crestRect, 30f, 30f, crestBg)
            canvas.drawText(crestText, crestRect.left + 24f, 186f, crestPaint)
        }

        // Header subtitle
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(
            localizedContext.getString(R.string.share_card_header),
            112f,
            246f,
            headerPaint
        )

        // Game title (ellipsized)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val ellipsizedTitle = TextUtils.ellipsize(
            summary.gameTitle,
            titlePaint,
            WIDTH - 224f,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(ellipsizedTitle, 112f, 368f, titlePaint)

        // Verdict pill
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillTextWidth = pillTextPaint.measureText(verdictText)
        val pillRect = RectF(112f, 410f, 112f + pillTextWidth + 64f, 486f)
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = 45
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(pillRect, 38f, 38f, pillBgPaint)
        canvas.drawText(verdictText, 144f, 460f, pillTextPaint)

        // Big temperature panel
        val tempPanelRect = RectF(112f, 540f, WIDTH - 112f, 820f)
        val tempPanelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF161B22.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(tempPanelRect, 36f, 36f, tempPanelPaint)

        val tempMainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 84f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val tempLine = if (summary.startTempCelsius != null && summary.endTempCelsius != null) {
            val startStr = localizedContext.getString(R.string.hw_temp_format, summary.startTempCelsius)
            val endStr = localizedContext.getString(R.string.hw_temp_format, summary.endTempCelsius)
            "$startStr → $endStr"
        } else {
            localizedContext.getString(R.string.session_verdict_unknown)
        }
        canvas.drawText(tempLine, 156f, 668f, tempMainPaint)

        // Delta + duration + mode line
        val modeLabel = GameSessionNotificationController.shortModeLabel(localizedContext, summary.mode)
        val locale = localizedContext.resources.configuration.locales[0]
        val durationLabel = localizedContext.getString(R.string.session_report_notif_text_plain, summary.durationMinutes)
        val deltaPart = summary.deltaTempCelsius?.let { " · ${formatTempDeltaCelsius(it, locale)}" }.orEmpty()
        val metaText = "$durationLabel · $modeLabel$deltaPart"
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(metaText, 156f, 756f, metaPaint)

        // Device / SoC label (non-identifying)
        if (deviceLabel.isNotBlank()) {
            val devicePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFCBD5E1.toInt()
                textSize = 36f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val safeDevice = TextUtils.ellipsize(
                deviceLabel,
                devicePaint,
                WIDTH - 224f,
                TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(safeDevice, 112f, 920f, devicePaint)
        }

        // Sensor honesty note
        val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF64748B.toInt()
            textSize = 28f
        }
        val noteText = TextUtils.ellipsize(
            localizedContext.getString(R.string.session_report_temp_source),
            notePaint,
            WIDTH - 224f,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(noteText, 112f, 978f, notePaint)

        // Divider
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1E293B.toInt()
            strokeWidth = 2f
        }
        canvas.drawLine(112f, 1100f, WIDTH - 112f, 1100f, dividerPaint)

        // Footer CTA + Play Store URL
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            localizedContext.getString(R.string.share_card_footer),
            112f,
            1168f,
            footerPaint
        )

        val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = 26f
        }
        canvas.drawText(STORE_URL, 112f, 1216f, urlPaint)

        return bitmap
    }
}
