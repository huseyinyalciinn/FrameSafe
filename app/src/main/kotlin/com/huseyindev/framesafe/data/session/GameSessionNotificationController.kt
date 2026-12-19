package com.huseyindev.framesafe.data.session

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.huseyindev.framesafe.MainActivity
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.prefs.CockpitSyncStore
import com.huseyindev.framesafe.data.system.BatteryTempQuickReader
import com.huseyindev.framesafe.data.system.DndController
import com.huseyindev.framesafe.ui.common.withAppLanguage

/**
 * Posts and updates FpsPal's anti-cheat-safe Status-Bar Active Game Cockpit notification.
 *
 * Uses official Android [NotificationCompat] actions instead of `SYSTEM_ALERT_WINDOW` overlays
 * so players can switch between Cool, Balanced, and Max FPS modes from the notification shade
 * during gameplay with 0% ban risk and 0 background service drain.
 */
object GameSessionNotificationController {

    const val CHANNEL_ID = "fpspal_active_cockpit_v2"
    private const val LEGACY_CHANNEL_ID = "fpspal_active_session"
    const val NOTIFICATION_ID = 4101
    const val REPORT_NOTIFICATION_ID = NOTIFICATION_ID + 1

    const val EXTRA_OPEN_GAME_ID = "com.huseyindev.framesafe.EXTRA_OPEN_GAME_ID"
    const val EXTRA_OPEN_MODE = "com.huseyindev.framesafe.EXTRA_OPEN_MODE"
    const val EXTRA_DIRECT_LAUNCH_GAME_ID = "com.huseyindev.framesafe.EXTRA_DIRECT_LAUNCH_GAME_ID"
    const val EXTRA_OPEN_QUICK_PICKER = "com.huseyindev.framesafe.EXTRA_OPEN_QUICK_PICKER"
    const val EXTRA_OPEN_SESSION_REPORT = "com.huseyindev.framesafe.EXTRA_OPEN_SESSION_REPORT"

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun ensureChannel(localizedContext: Context) {
        val nm = localizedContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        runCatching { nm.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
        val channel = NotificationChannel(
            CHANNEL_ID,
            localizedContext.getString(R.string.notif_channel_session_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = localizedContext.getString(R.string.notif_channel_session_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(channel)
    }

    fun showOrUpdate(context: Context, session: ActiveGameSession): Boolean {
        val appContext = context.applicationContext
        if (!canPostNotifications(appContext)) return false

        val syncStore = CockpitSyncStore(appContext)
        val localized = appContext.withAppLanguage(syncStore.readLanguage())
        ensureChannel(localized)

        val reading = BatteryTempQuickReader.read(appContext)
        val tempText = reading.temperatureCelsius?.let {
            localized.getString(R.string.hw_temp_format, it)
        } ?: localized.getString(R.string.hw_unknown)

        val dndActive = DndController(appContext).readStatus().isDndEnabled
        val dndLabel = if (dndActive) {
            localized.getString(R.string.notif_dnd_on)
        } else {
            localized.getString(R.string.notif_dnd_off)
        }

        val activeModeShort = shortModeLabel(localized, session.mode)
        val title = if (session.targetFps != null && session.targetFps > 0) {
            localized.getString(
                R.string.notif_session_title_fps,
                session.gameTitle,
                activeModeShort,
                session.targetFps
            )
        } else {
            localized.getString(
                R.string.notif_session_title_plain,
                session.gameTitle,
                activeModeShort
            )
        }
        val body = localized.getString(R.string.notif_session_body, tempText, dndLabel)

        val openRecipeIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_GAME_ID, session.gameId)
            putExtra(EXTRA_OPEN_MODE, session.mode.name)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            REQUEST_CONTENT_OPEN,
            openRecipeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(appContext, GameSessionActionReceiver::class.java).apply {
            action = GameSessionActionReceiver.ACTION_DISMISSED
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_DISMISS,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(localized, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_fpspal)
            .setColor(0xFF3FB950.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(deletePendingIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setAutoCancel(false)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        val altModes = CockpitLogic.alternativeModesFor(session.mode)
        altModes.forEachIndexed { idx, targetMode ->
            val switchIntent = Intent(appContext, GameSessionActionReceiver::class.java).apply {
                action = GameSessionActionReceiver.ACTION_SWITCH_MODE
                putExtra(GameSessionActionReceiver.EXTRA_TARGET_MODE, targetMode.name)
            }
            val switchPending = PendingIntent.getBroadcast(
                appContext,
                REQUEST_SWITCH_BASE + idx,
                switchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                0,
                shortModeLabel(localized, targetMode),
                switchPending
            )
        }

        val endIntent = Intent(appContext, GameSessionActionReceiver::class.java).apply {
            action = GameSessionActionReceiver.ACTION_END_SESSION
        }
        val endPending = PendingIntent.getBroadcast(
            appContext,
            REQUEST_END_SESSION,
            endIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(
            0,
            localized.getString(R.string.notif_action_end_session),
            endPending
        )

        return try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
    }

    fun showSessionReport(context: Context, summary: SessionThermalSummary): Boolean {
        val appContext = context.applicationContext
        if (!canPostNotifications(appContext)) return false

        val syncStore = CockpitSyncStore(appContext)
        val localized = appContext.withAppLanguage(syncStore.readLanguage())
        ensureChannel(localized)

        val title = localized.getString(R.string.session_report_notif_title, summary.gameTitle)
        val body = if (summary.startTempCelsius != null && summary.endTempCelsius != null) {
            localized.getString(
                R.string.session_report_notif_text_temp,
                summary.durationMinutes,
                localized.getString(R.string.hw_temp_format, summary.startTempCelsius),
                localized.getString(R.string.hw_temp_format, summary.endTempCelsius)
            )
        } else {
            localized.getString(R.string.session_report_notif_text_plain, summary.durationMinutes)
        }

        val openReportIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SESSION_REPORT, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            REQUEST_OPEN_REPORT,
            openReportIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(localized, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_fpspal)
            .setColor(0xFF3FB950.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setSilent(true)
            .setTimeoutAfter(30L * 60L * 1000L)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        return try {
            NotificationManagerCompat.from(appContext).notify(REPORT_NOTIFICATION_ID, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelSessionReport(context: Context) {
        NotificationManagerCompat.from(context.applicationContext).cancel(REPORT_NOTIFICATION_ID)
    }

    fun showEliteWelcomeNotification(
        context: Context,
        tier: com.huseyindev.framesafe.domain.pro.MembershipTier,
        displayName: String?
    ) {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val localized = appContext.withAppLanguage(
            com.huseyindev.framesafe.data.prefs.CockpitSyncStore(appContext).readLanguage()
        )
        ensureChannel(localized)
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            appContext,
            5199,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val name = displayName?.takeIf { it.isNotBlank() }
            ?: localized.getString(R.string.elite_default_member_name)
        val title = localized.getString(R.string.elite_welcome_title, name)
        val body = localized.getString(
            if (tier.isBeast) R.string.elite_welcome_body_beast else R.string.elite_welcome_body_pro
        )
        val notification = NotificationCompat.Builder(localized, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_fpspal)
            .setColor(0xFFF5B82E.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        runCatching {
            NotificationManagerCompat.from(appContext).notify(ELITE_WELCOME_NOTIFICATION_ID, notification)
        }
    }

    private const val ELITE_WELCOME_NOTIFICATION_ID = 4109

    fun shortModeLabel(localizedContext: Context, mode: ComfortMode): String = when (mode) {
        ComfortMode.COOL_BATTERY -> localizedContext.getString(R.string.mode_short_cool)
        ComfortMode.BALANCED -> localizedContext.getString(R.string.mode_short_balanced)
        ComfortMode.MAX_STABLE -> localizedContext.getString(R.string.mode_short_max)
    }

    private const val REQUEST_CONTENT_OPEN = 5100
    private const val REQUEST_SWITCH_BASE = 5110
    private const val REQUEST_END_SESSION = 5120
    private const val REQUEST_DISMISS = 5121
    private const val REQUEST_OPEN_REPORT = 5122
}
