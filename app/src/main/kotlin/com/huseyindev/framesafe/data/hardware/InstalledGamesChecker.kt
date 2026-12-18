package com.huseyindev.framesafe.data.hardware

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build

interface InstalledGamesLocator {
    fun findInstalledPackage(packageNames: List<String>): String?
}

/**
 * Checks whether catalog games declared in `<queries>` are installed, loads their real
 * launcher icons for the Quick-Launch Deck & Widget, and resolves safe launch / Play Store intents
 * without requiring `QUERY_ALL_PACKAGES`.
 */
class InstalledGamesChecker(private val context: Context) : InstalledGamesLocator {

    override fun findInstalledPackage(packageNames: List<String>): String? {
        val pm = context.packageManager
        for (pkg in packageNames) {
            if (isPackageInstalled(pm, pkg)) return pkg
        }
        return null
    }

    fun buildLaunchIntent(packageName: String): Intent? {
        return context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildPlayStoreIntent(packageName: String, preferGooglePlay: Boolean = true): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            if (preferGooglePlay) {
                setPackage(GOOGLE_PLAY_PACKAGE)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun loadAppIconBitmap(packageName: String, sizePx: Int = 96): Bitmap? {
        return try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val safeSize = sizePx.coerceIn(32, 256)
            val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, safeSize, safeSize)
            drawable.draw(canvas)
            bitmap
        } catch (_: Throwable) {
            null
        }
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    companion object {
        private const val GOOGLE_PLAY_PACKAGE = "com.android.vending"
    }
}
