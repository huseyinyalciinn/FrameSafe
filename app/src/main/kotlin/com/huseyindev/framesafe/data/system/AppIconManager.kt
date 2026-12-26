package com.huseyindev.framesafe.data.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.huseyindev.framesafe.domain.pro.AppLauncherIcon
import com.huseyindev.framesafe.domain.pro.MembershipTier

/**
 * Safely switches the Android Home Screen / App Drawer launcher icon via official
 * `<activity-alias>` components while keeping `MainActivity` permanently enabled so
 * widget, notification, and deep-link PendingIntents never fail.
 *
 * Always enables the target alias FIRST before disabling the other aliases (with
 * `DONT_KILL_APP`) so there is never a window with zero enabled launcher icons.
 */
object AppIconManager {
    private const val MANIFEST_NAMESPACE = "com.huseyindev.framesafe"

    fun componentNameFor(packageName: String, icon: AppLauncherIcon): ComponentName {
        return ComponentName(packageName, "$MANIFEST_NAMESPACE.${icon.aliasShortName}")
    }

    fun readActiveIcon(context: Context): AppLauncherIcon {
        val pm = context.packageManager
        val pkg = context.packageName
        for (icon in AppLauncherIcon.entries) {
            val state = runCatching {
                pm.getComponentEnabledSetting(componentNameFor(pkg, icon))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return icon
            }
        }
        return AppLauncherIcon.DEFAULT
    }

    fun applyIcon(
        context: Context,
        desired: AppLauncherIcon,
        tier: MembershipTier
    ): AppLauncherIcon {
        val effective = AppLauncherIcon.coerceForTier(desired, tier)
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val pkg = appContext.packageName

        if (readActiveIcon(appContext) == effective && hasSingleEnabledAlias(pm, pkg, effective)) {
            return effective
        }

        // Step 1: Enable the target alias FIRST and verify success before disabling any other alias.
        val enabledOk = runCatching {
            pm.setComponentEnabledSetting(
                componentNameFor(pkg, effective),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }.isSuccess
        if (!enabledOk) {
            return readActiveIcon(appContext)
        }

        // Step 2: Disable all other aliases only after the target alias is enabled.
        for (other in AppLauncherIcon.entries) {
            if (other == effective) continue
            runCatching {
                pm.setComponentEnabledSetting(
                    componentNameFor(pkg, other),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
        return effective
    }

    private fun hasSingleEnabledAlias(
        pm: PackageManager,
        pkg: String,
        target: AppLauncherIcon
    ): Boolean {
        for (icon in AppLauncherIcon.entries) {
            val state = runCatching {
                pm.getComponentEnabledSetting(componentNameFor(pkg, icon))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            val isEnabled = state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && icon == AppLauncherIcon.DEFAULT)
            if (icon == target && !isEnabled) return false
            if (icon != target && isEnabled) return false
        }
        return true
    }
}
