package com.huseyindev.framesafe.data.system

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

data class DndStatus(
    val hasPolicyAccess: Boolean = false,
    val isDndEnabled: Boolean = false
)

interface DndGateway {
    fun readStatus(): DndStatus
    fun setDndEnabled(enable: Boolean): Boolean
}

/**
 * Optional, user-initiated Do Not Disturb (DND) helper for the Pre-Flight check.
 * Uses only the standard Android NotificationManager API without any privileged permissions.
 */
class DndController(private val context: Context) : DndGateway {

    private val notificationManager: NotificationManager?
        get() = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    override fun readStatus(): DndStatus {
        val nm = notificationManager ?: return DndStatus()
        val hasAccess = nm.isNotificationPolicyAccessGranted
        val filter = nm.currentInterruptionFilter
        val isActive = filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        return DndStatus(
            hasPolicyAccess = hasAccess,
            isDndEnabled = isActive
        )
    }

    /**
     * Attempts to enable or disable DND. Returns true if applied, or false if the user
     * still needs to grant Notification Policy Access in system settings.
     */
    override fun setDndEnabled(enable: Boolean): Boolean {
        val nm = notificationManager ?: return false
        if (!nm.isNotificationPolicyAccessGranted) {
            return false
        }
        return try {
            val targetFilter = if (enable) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            nm.setInterruptionFilter(targetFilter)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun buildAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
