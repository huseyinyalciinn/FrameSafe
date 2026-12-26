package com.huseyindev.framesafe.ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.analytics.SessionAnalytics
import com.huseyindev.framesafe.data.session.SessionThermalSummary
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.ui.common.formatTempDeltaCelsius
import com.posthog.PostHog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates and shares an OLED Post-Match Thermal Report PNG via Android's FileProvider
 * and system share sheet (ACTION_SEND + ClipData + FLAG_GRANT_READ_URI_PERMISSION).
 */
object SessionShareLauncher {

    private const val STORE_LINK = "https://play.google.com/store/apps/details?id=com.huseyindev.framesafe"

    suspend fun share(
        context: Context,
        localizedContext: Context,
        summary: SessionThermalSummary,
        deviceLabel: String,
        membershipTier: MembershipTier = MembershipTier.FREE
    ) {
        val shareFile = withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = SessionShareCardRenderer.render(
                    localizedContext = localizedContext,
                    summary = summary,
                    deviceLabel = deviceLabel,
                    membershipTier = membershipTier
                )
                try {
                    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                    dir.listFiles()?.forEach { runCatching { it.delete() } }
                    val file = File(dir, "fpspal_report_${summary.startedAtEpochMs}.png")
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                    }
                    file
                } finally {
                    bitmap.recycle()
                }
            }.getOrNull()
        }

        if (shareFile == null || !shareFile.exists()) {
            Toast.makeText(
                context,
                localizedContext.getString(R.string.session_report_share_error),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                shareFile
            )
            val locale = localizedContext.resources.configuration.locales[0]
            val summaryMetrics = if (
                summary.startTempCelsius != null &&
                summary.endTempCelsius != null &&
                summary.deltaTempCelsius != null
            ) {
                val startStr = localizedContext.getString(R.string.hw_temp_format, summary.startTempCelsius)
                val endStr = localizedContext.getString(R.string.hw_temp_format, summary.endTempCelsius)
                val base = localizedContext.getString(
                    R.string.session_report_notif_text_temp,
                    summary.durationMinutes,
                    startStr,
                    endStr
                )
                "$base (${formatTempDeltaCelsius(summary.deltaTempCelsius, locale)})"
            } else {
                localizedContext.getString(R.string.session_report_notif_text_plain, summary.durationMinutes)
            }
            val caption = localizedContext.getString(
                R.string.share_card_text,
                summary.gameTitle,
                summaryMetrics,
                STORE_LINK
            )

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                sendIntent,
                localizedContext.getString(R.string.share_chooser_title)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            PostHog.capture(
                event = "session_report_shared",
                properties = mapOf(
                    "game_id" to SessionAnalytics.gameId(summary.gameId),
                    "duration_minutes" to summary.durationMinutes,
                    "card_tier" to membershipTier.name
                )
            )
        }.onFailure {
            Toast.makeText(
                context,
                localizedContext.getString(R.string.session_report_share_error),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
