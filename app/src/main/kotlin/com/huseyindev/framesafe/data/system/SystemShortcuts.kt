package com.huseyindev.framesafe.data.system

import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.huseyindev.framesafe.data.hardware.InstalledGamesChecker
import com.huseyindev.framesafe.widget.FpsPalQuickLaunchWidgetProvider

/**
 * Safe Android intent helpers for launching games, Play Store pages, widget pinning,
 * and official system settings.
 */
object SystemShortcuts {

    /** Public privacy policy (EN + TR) required by Google Play User Data policy. */
    const val PRIVACY_POLICY_URL =
        "https://huseyinyalciinn.github.io/FrameSafe/privacy/"

    fun launchInstalledGame(
        context: Context,
        checker: InstalledGamesChecker,
        packageName: String
    ): Boolean {
        val intent = checker.buildLaunchIntent(packageName) ?: return false
        return safeStartActivity(context, intent)
    }

    fun openPlayStore(
        context: Context,
        checker: InstalledGamesChecker,
        packageName: String
    ): Boolean {
        if (safeStartActivity(context, checker.buildPlayStoreIntent(packageName, preferGooglePlay = true))) {
            return true
        }
        if (safeStartActivity(context, checker.buildPlayStoreIntent(packageName, preferGooglePlay = false))) {
            return true
        }
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return safeStartActivity(context, webIntent)
    }

    fun hasInstalledQuickLaunchWidget(context: Context): Boolean {
        return runCatching {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, FpsPalQuickLaunchWidgetProvider::class.java)
            manager.getAppWidgetIds(component).isNotEmpty()
        }.getOrDefault(false)
    }

    fun requestPinQuickLaunchWidget(context: Context): Boolean {
        return runCatching {
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val component = ComponentName(context, FpsPalQuickLaunchWidgetProvider::class.java)
            manager.requestPinAppWidget(component, null, null)
        }.getOrDefault(false)
    }

    fun openDisplaySettings(context: Context): Boolean {
        return safeStartActivity(
            context,
            Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openBatterySettings(context: Context): Boolean {
        val powerIntent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (safeStartActivity(context, powerIntent)) return true
        return safeStartActivity(
            context,
            Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openPrivacyPolicy(context: Context): Boolean = openWebPage(context, PRIVACY_POLICY_URL)

    private fun openWebPage(context: Context, url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return safeStartActivity(context, intent)
    }

    fun safeStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
