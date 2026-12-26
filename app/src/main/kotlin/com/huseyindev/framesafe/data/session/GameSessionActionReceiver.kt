package com.huseyindev.framesafe.data.session

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.huseyindev.framesafe.FrameSafeApp
import com.huseyindev.framesafe.data.analytics.SessionAnalytics
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.prefs.CockpitSyncStore
import com.huseyindev.framesafe.data.system.BatteryTempQuickReader
import com.huseyindev.framesafe.data.system.DndController
import com.huseyindev.framesafe.widget.FpsPalQuickLaunchWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles 1-tap comfort mode switches and session termination directly from the
 * status-bar notification shade without launching an activity (Android 12–16 trampoline-safe).
 */
class GameSessionActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val syncStore = CockpitSyncStore(appContext)

        when (intent?.action) {
            ACTION_SWITCH_MODE -> {
                val rawMode = intent.getStringExtra(EXTRA_TARGET_MODE) ?: return
                val targetMode = runCatching { ComfortMode.valueOf(rawMode) }.getOrNull() ?: return
                val current = syncStore.readActiveSession() ?: return
                val updated = current.withMode(targetMode)

                if (targetMode != current.mode) {
                    SessionAnalytics.comfortModeSelected(updated.gameId, targetMode, source = "notification")
                }
                syncStore.writeActiveSession(updated)
                syncStore.updateSavedModeForGame(updated.gameId, targetMode)
                GameSessionNotificationController.showOrUpdate(appContext, updated)
                refreshWidgetAndReconcileAsync(appContext)
            }

            ACTION_END_SESSION, ACTION_DISMISSED -> {
                val endedSession = syncStore.readActiveSession()
                if (endedSession != null) {
                    val endTemp = BatteryTempQuickReader.read(appContext).temperatureCelsius
                    val summary = SessionReportLogic.buildReport(
                        session = endedSession,
                        nowMs = System.currentTimeMillis(),
                        endTempCelsius = endTemp
                    )
                    syncStore.writeLastThermalSummary(summary)
                    if (summary != null) {
                        SessionAnalytics.sessionEnded(
                            summary,
                            source = if (intent.action == ACTION_END_SESSION) "notification" else "notification_dismissed"
                        )
                        SharedPrefsSessionHistoryStore(appContext).upsert(summary)
                        if (intent.action == ACTION_END_SESSION) {
                            GameSessionNotificationController.showSessionReport(appContext, summary)
                        }
                    }
                }
                syncStore.writeActiveSession(null)
                if (intent.action == ACTION_END_SESSION) {
                    GameSessionNotificationController.cancel(appContext)
                }
                if (syncStore.isDndEnabledByApp()) {
                    DndController(appContext).setDndEnabled(false)
                    syncStore.writeDndEnabledByApp(false)
                }
                refreshWidgetAndReconcileAsync(appContext)
            }
        }
    }

    private fun refreshWidgetAndReconcileAsync(appContext: Context) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                FpsPalQuickLaunchWidgetProvider.refreshAllNow(appContext)
                (appContext as? FrameSafeApp)?.container?.userPreferences?.reconcileFromCockpitSync()
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        const val ACTION_SWITCH_MODE = "com.huseyindev.framesafe.ACTION_SWITCH_MODE"
        const val ACTION_END_SESSION = "com.huseyindev.framesafe.ACTION_END_SESSION"
        const val ACTION_DISMISSED = "com.huseyindev.framesafe.ACTION_SESSION_DISMISSED"
        const val EXTRA_TARGET_MODE = "com.huseyindev.framesafe.EXTRA_TARGET_MODE"
    }
}
