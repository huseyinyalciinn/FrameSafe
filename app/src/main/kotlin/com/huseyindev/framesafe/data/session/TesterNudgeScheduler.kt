package com.huseyindev.framesafe.data.session

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.huseyindev.framesafe.MainActivity
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.prefs.CockpitSyncStore
import com.huseyindev.framesafe.data.system.BatteryTempQuickReader
import com.huseyindev.framesafe.data.system.DndController
import com.huseyindev.framesafe.ui.common.withAppLanguage
import java.util.Calendar
import java.util.TimeZone

/**
 * Schedules and delivers lightweight, 100% offline-first Duolingo-style funny gamer & tester
 * notifications twice daily at 13:30 and 21:00 local time.
 *
 * Uses inexact [AlarmManager.setWindow] (zero extra permissions, zero background services) and
 * includes a 1-tap Mute action + Settings toggle for full user control.
 */
object TesterNudgeScheduler {

    const val CHANNEL_ID = "fpspal_fun_nudges_v1"
    const val NOTIFICATION_ID = 4199
    const val ACTION_FIRE_FUN_NUDGE = "com.huseyindev.framesafe.ACTION_FIRE_FUN_NUDGE"
    const val ACTION_MUTE_FUN_NUDGES = "com.huseyindev.framesafe.ACTION_MUTE_FUN_NUDGES"

    private const val ALARM_REQUEST_CODE = 41991
    private const val MUTE_REQUEST_CODE = 41992
    private const val OPEN_REQUEST_CODE = 41993
    private const val WINDOW_MS = 15L * 60L * 1000L
    private const val MIN_COOLDOWN_MS = 3L * 60L * 60L * 1000L

    private val DAILY_SLOTS = listOf(
        13 to 30,
        21 to 0
    )

    fun computeNextSlotEpochMs(
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowEpochMs }
        for ((hour, minute) in DAILY_SLOTS) {
            val candidate = (cal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (candidate.timeInMillis > nowEpochMs + 60_000L) {
                return candidate.timeInMillis
            }
        }
        val tomorrowFirst = (cal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, DAILY_SLOTS.first().first)
            set(Calendar.MINUTE, DAILY_SLOTS.first().second)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return tomorrowFirst.timeInMillis
    }

    fun ensureNextSlotScheduled(context: Context, nowEpochMs: Long = System.currentTimeMillis()) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pending = buildAlarmPendingIntent(appContext)
        val store = CockpitSyncStore(appContext)
        if (!store.isFunNudgesEnabled()) {
            runCatching { alarmManager.cancel(pending) }
            return
        }
        val nextSlotMs = computeNextSlotEpochMs(nowEpochMs)
        runCatching {
            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                nextSlotMs,
                WINDOW_MS,
                pending
            )
        }
    }

    fun showNextFunNudge(
        context: Context,
        force: Boolean = false,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Boolean {
        val appContext = context.applicationContext
        if (!GameSessionNotificationController.canPostNotifications(appContext)) return false

        val store = CockpitSyncStore(appContext)
        if (!force) {
            if (!store.isFunNudgesEnabled()) return false
            if (store.readActiveSession() != null) return false
            if (DndController(appContext).readStatus().isDndEnabled) return false
            val last = store.readLastFunNudgeEpochMs()
            if (last > 0L && (nowEpochMs - last) < MIN_COOLDOWN_MS) return false
        }

        val localized = appContext.withAppLanguage(store.readLanguage())
        ensureChannel(localized)

        val idx = Math.floorMod(store.readFunNudgeIndex(), 8)
        store.writeFunNudgeIndex((idx + 1) % 8)
        store.writeLastFunNudgeEpochMs(nowEpochMs)

        val tempReading = BatteryTempQuickReader.read(appContext)
        val tempText = tempReading.temperatureCelsius?.let {
            localized.getString(R.string.hw_temp_format, it)
        } ?: localized.getString(R.string.hw_unknown)

        val (title, body) = when (idx) {
            0 -> localized.getString(R.string.fun_nudge_1_title) to localized.getString(R.string.fun_nudge_1_body, tempText)
            1 -> localized.getString(R.string.fun_nudge_2_title) to localized.getString(R.string.fun_nudge_2_body)
            2 -> localized.getString(R.string.fun_nudge_3_title) to localized.getString(R.string.fun_nudge_3_body)
            3 -> localized.getString(R.string.fun_nudge_4_title) to localized.getString(R.string.fun_nudge_4_body)
            4 -> localized.getString(R.string.fun_nudge_5_title) to localized.getString(R.string.fun_nudge_5_body)
            5 -> localized.getString(R.string.fun_nudge_6_title) to localized.getString(R.string.fun_nudge_6_body)
            6 -> localized.getString(R.string.fun_nudge_7_title) to localized.getString(R.string.fun_nudge_7_body)
            else -> localized.getString(R.string.fun_nudge_8_title) to localized.getString(R.string.fun_nudge_8_body)
        }

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            appContext,
            OPEN_REQUEST_CODE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val muteIntent = Intent(appContext, TesterNudgeAlarmReceiver::class.java).apply {
            action = ACTION_MUTE_FUN_NUDGES
        }
        val mutePending = PendingIntent.getBroadcast(
            appContext,
            MUTE_REQUEST_CODE,
            muteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_fpspal)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, localized.getString(R.string.notif_fun_mute_action), mutePending)
            .build()

        return try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun dismiss(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
        }
    }

    private fun ensureChannel(localizedContext: Context) {
        val nm = localizedContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            localizedContext.getString(R.string.notif_channel_fun_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = localizedContext.getString(R.string.notif_channel_fun_desc)
            setShowBadge(true)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildAlarmPendingIntent(appContext: Context): PendingIntent {
        val intent = Intent(appContext, TesterNudgeAlarmReceiver::class.java).apply {
            action = ACTION_FIRE_FUN_NUDGE
        }
        return PendingIntent.getBroadcast(
            appContext,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class TesterNudgeAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        when (intent?.action) {
            TesterNudgeScheduler.ACTION_MUTE_FUN_NUDGES -> {
                CockpitSyncStore(appContext).writeFunNudgesEnabled(false)
                TesterNudgeScheduler.ensureNextSlotScheduled(appContext)
                TesterNudgeScheduler.dismiss(appContext)
            }
            else -> {
                TesterNudgeScheduler.showNextFunNudge(appContext, force = false)
                TesterNudgeScheduler.ensureNextSlotScheduled(appContext)
            }
        }
    }
}
