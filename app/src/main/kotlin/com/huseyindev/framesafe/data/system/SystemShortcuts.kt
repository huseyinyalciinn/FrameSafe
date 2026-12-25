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

    /** Public Terms of Use & 6502 Art. 52 subscription cancellation disclosure (EN + TR). */
    const val TERMS_OF_USE_URL =
        "https://huseyinyalciinn.github.io/FrameSafe/terms/"

    /** Public support & refund guidance page. */
    const val SUPPORT_URL =
        "https://huseyinyalciinn.github.io/FrameSafe/support/"

    /** Official Google Play subscription management & cancellation deep link. */
    const val MANAGE_SUBSCRIPTIONS_URL =
        "https://play.google.com/store/account/subscriptions?package=com.huseyindev.framesafe"

    /** Open-source multi-OEM PC Companion CLI & deep maintenance guide. */
    const val BEAST_COMPANION_URL =
        "https://huseyinyalciinn.github.io/FrameSafe/beast/"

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

    fun openTermsOfUse(context: Context): Boolean = openWebPage(context, TERMS_OF_USE_URL)

    fun openSupportPage(context: Context): Boolean = openWebPage(context, SUPPORT_URL)

    fun openManageSubscriptions(context: Context): Boolean =
        openWebPage(context, MANAGE_SUBSCRIPTIONS_URL)

    fun openBeastCompanionGuide(context: Context): Boolean = openWebPage(context, BEAST_COMPANION_URL)

    fun openStorageSettings(context: Context): Boolean {
        if (safeStartActivity(
                context,
                Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        ) {
            return true
        }
        if (safeStartActivity(
                context,
                Intent(Settings.ACTION_MEMORY_CARD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        ) {
            return true
        }
        return openGeneralSettings(context)
    }

    fun openDeveloperOrGeneralSettings(context: Context): Boolean {
        val devEnabled = runCatching {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                0
            ) == 1
        }.getOrDefault(false)
        if (devEnabled && safeStartActivity(
                context,
                Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        ) {
            return true
        }
        if (safeStartActivity(
                context,
                Intent(Settings.ACTION_DEVICE_INFO_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        ) {
            return true
        }
        return openGeneralSettings(context)
    }

    fun openGeneralSettings(context: Context): Boolean {
        return safeStartActivity(
            context,
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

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
