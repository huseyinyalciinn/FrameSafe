package com.huseyindev.framesafe.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.huseyindev.framesafe.MainActivity
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.hardware.InstalledGamesChecker
import com.huseyindev.framesafe.data.hardware.ThermalSeverity
import com.huseyindev.framesafe.data.model.CatalogJsonParser
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.GameCatalogEntry
import com.huseyindev.framesafe.data.prefs.CockpitSyncStore
import com.huseyindev.framesafe.data.session.CockpitLogic
import com.huseyindev.framesafe.data.session.GameSessionNotificationController
import com.huseyindev.framesafe.data.system.BatteryTempQuickReader
import com.huseyindev.framesafe.ui.common.withAppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicLong

internal interface PendingBroadcastToken {
    fun finish()
}

/**
 * 4x2 Home Screen Quick-Launch Game Dock Widget.
 *
 * Displays live device temperature + thermal readiness, up to 3 installed games with their
 * real app icons for 1-tap instant launch (ordered by most-recently-played first), and a
 * direct "Choose Game" button opening FpsPal's Quick-Launch Deck.
 */
class FpsPalQuickLaunchWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_REFRESH_WIDGET) {
            val appContext = context.applicationContext
            val pendingResult = goAsync()
            launchBackgroundWork(
                pendingToken = pendingResult.toToken(),
                dispatcher = Dispatchers.IO
            ) {
                refreshAllNow(appContext)
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext
        val idsCopy = appWidgetIds.copyOf()
        val pendingResult = goAsync()
        launchBackgroundWork(
            pendingToken = pendingResult.toToken(),
            dispatcher = Dispatchers.IO
        ) {
            val views = buildRemoteViews(appContext)
            for (widgetId in idsCopy) {
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }

    private fun PendingResult?.toToken(): PendingBroadcastToken? = this?.let { result ->
        object : PendingBroadcastToken {
            override fun finish() {
                result.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.huseyindev.framesafe.ACTION_REFRESH_WIDGET"

        private val SLOT_CONTAINER_IDS = intArrayOf(
            R.id.widget_slot_1,
            R.id.widget_slot_2,
            R.id.widget_slot_3
        )
        private val SLOT_ICON_IDS = intArrayOf(
            R.id.widget_slot_1_icon,
            R.id.widget_slot_2_icon,
            R.id.widget_slot_3_icon
        )
        private val SLOT_TITLE_IDS = intArrayOf(
            R.id.widget_slot_1_title,
            R.id.widget_slot_2_title,
            R.id.widget_slot_3_title
        )
        private val SLOT_MODE_IDS = intArrayOf(
            R.id.widget_slot_1_mode,
            R.id.widget_slot_2_mode,
            R.id.widget_slot_3_mode
        )

        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val cacheGeneration = AtomicLong(0L)

        @Volatile
        private var cachedGames: List<GameCatalogEntry>? = null

        internal fun launchBackgroundWork(
            pendingToken: PendingBroadcastToken?,
            dispatcher: CoroutineDispatcher = Dispatchers.IO,
            block: suspend () -> Unit
        ): Job {
            val scope = if (dispatcher === Dispatchers.IO) widgetScope else CoroutineScope(SupervisorJob() + dispatcher)
            return scope.launch {
                try {
                    try {
                        block()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        // Prevent transient AppWidget/PackageManager binder failures from crashing receiver
                    }
                } finally {
                    pendingToken?.finish()
                }
            }
        }

        fun invalidateCatalogCache() {
            cacheGeneration.incrementAndGet()
            cachedGames = null
        }

        internal fun hasCachedGamesForTest(): Boolean = cachedGames != null

        internal fun seedCachedGamesForTest(games: List<GameCatalogEntry>) {
            cachedGames = games
        }

        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            widgetScope.launch {
                refreshAllNow(appContext)
            }
        }

        suspend fun refreshAllNow(context: Context) = withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, FpsPalQuickLaunchWidgetProvider::class.java)
            val ids = runCatching { manager.getAppWidgetIds(component) }.getOrNull() ?: return@withContext
            if (ids.isEmpty()) return@withContext
            val views = buildRemoteViews(appContext)
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }

        private fun buildRemoteViews(appContext: Context): RemoteViews {
            val syncStore = CockpitSyncStore(appContext)
            val localized = appContext.withAppLanguage(syncStore.readLanguage())
            val views = RemoteViews(appContext.packageName, R.layout.widget_fpspal_quick_launch)

            // 1. Header & Active Session / Quick-Launch Subtitle (Elite skin aware)
            val activeSession = syncStore.readActiveSession()
            val tier = syncStore.readMembershipTier()
            val eliteTheme = syncStore.readEliteTheme()
            val headerTitle = when {
                tier.isBeast -> "${localized.getString(R.string.app_name)} ${localized.getString(R.string.icon_label_beast).uppercase()}"
                tier.isPaidTier -> "${localized.getString(R.string.app_name)} PRO"
                else -> localized.getString(R.string.app_name)
            }
            views.setTextViewText(R.id.widget_title, headerTitle)
            val widgetAccentColor = if (tier.isPaidTier) {
                when (eliteTheme) {
                    com.huseyindev.framesafe.domain.pro.EliteTheme.BEAST_CRIMSON -> 0xFFFF8A2B.toInt()
                    com.huseyindev.framesafe.domain.pro.EliteTheme.CYBER_EMERALD -> 0xFF00E5A3.toInt()
                    com.huseyindev.framesafe.domain.pro.EliteTheme.ELITE_GOLD -> 0xFFF5B82E.toInt()
                    else -> 0xFF3FB950.toInt()
                }
            } else {
                0xFF3FB950.toInt()
            }
            val widgetBgRes = if (tier.isPaidTier) {
                when (eliteTheme) {
                    com.huseyindev.framesafe.domain.pro.EliteTheme.BEAST_CRIMSON -> R.drawable.widget_cockpit_bg_beast
                    com.huseyindev.framesafe.domain.pro.EliteTheme.CYBER_EMERALD -> R.drawable.widget_cockpit_bg_cyber
                    com.huseyindev.framesafe.domain.pro.EliteTheme.ELITE_GOLD -> R.drawable.widget_cockpit_bg_gold
                    else -> R.drawable.widget_cockpit_bg
                }
            } else {
                R.drawable.widget_cockpit_bg
            }
            views.setInt(android.R.id.background, "setBackgroundResource", widgetBgRes)
            views.setInt(R.id.widget_brand_icon, "setColorFilter", widgetAccentColor)
            views.setTextColor(R.id.widget_pick_game_label, widgetAccentColor)
            if (tier.isPaidTier) {
                views.setTextColor(R.id.widget_title, widgetAccentColor)
            } else {
                views.setTextColor(R.id.widget_title, 0xFFE6EDF3.toInt())
            }
            val subtitleText = if (activeSession != null) {
                val shortMode = GameSessionNotificationController.shortModeLabel(localized, activeSession.mode)
                localized.getString(
                    R.string.notif_session_title_plain,
                    activeSession.gameTitle,
                    shortMode
                )
            } else {
                localized.getString(R.string.quick_launch_headline)
            }
            views.setTextViewText(R.id.widget_subtitle, subtitleText)
            views.setTextViewText(
                R.id.widget_pick_game_label,
                localized.getString(R.string.widget_pick_game)
            )
            views.setTextViewText(
                R.id.widget_empty_text,
                localized.getString(R.string.widget_empty_hint)
            )

            // 2. Live Thermal Pill (tapping refreshes temperature & installed games)
            val thermal = BatteryTempQuickReader.read(appContext)
            val isWarm = thermal.severity.level >= ThermalSeverity.MODERATE.level ||
                (thermal.temperatureCelsius != null && thermal.temperatureCelsius >= 39f)
            val tempLabel = thermal.temperatureCelsius?.let {
                localized.getString(R.string.hw_temp_format, it)
            } ?: localized.getString(R.string.thermal_none)

            views.setTextViewText(R.id.widget_temp_pill, tempLabel)
            views.setInt(
                R.id.widget_temp_pill,
                "setBackgroundResource",
                if (isWarm) R.drawable.widget_temp_warm_bg else R.drawable.widget_temp_cool_bg
            )
            views.setTextColor(
                R.id.widget_temp_pill,
                if (isWarm) 0xFFFFD580.toInt() else 0xFF7EE787.toInt()
            )

            val refreshIntent = Intent(appContext, FpsPalQuickLaunchWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                appContext,
                REQUEST_REFRESH,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_temp_pill, refreshPending)

            // 3. Open "Choose Game" Quick-Launch Deck intent
            val openPickerIntent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(GameSessionNotificationController.EXTRA_OPEN_QUICK_PICKER, true)
            }
            val openPickerPending = PendingIntent.getActivity(
                appContext,
                REQUEST_OPEN_PICKER,
                openPickerIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_header_row, openPickerPending)
            views.setOnClickPendingIntent(R.id.widget_pick_game_btn, openPickerPending)
            views.setOnClickPendingIntent(R.id.widget_empty_text, openPickerPending)

            // 4. Installed Games Quick-Launch Slots (ordered by most recently launched first)
            val catalogGames = loadCatalogGames(appContext)
            val checker = InstalledGamesChecker(appContext)
            val installedPkgById = buildMap {
                for (game in catalogGames) {
                    val pkg = checker.findInstalledPackage(game.packageNames)
                    if (pkg != null) put(game.id, pkg)
                }
            }
            val orderedInstalledIds = CockpitLogic.orderInstalledGameIds(
                catalogOrderIds = catalogGames.map { it.id },
                installedGameIds = installedPkgById.keys,
                recentGameIds = syncStore.readRecentGameIds()
            ).take(SLOT_CONTAINER_IDS.size)

            val gameById = catalogGames.associateBy { it.id }
            val savedModes = syncStore.readSavedModes()
            val defaultMode = if (isWarm) ComfortMode.COOL_BATTERY else ComfortMode.BALANCED

            if (orderedInstalledIds.isEmpty()) {
                for (slotViewId in SLOT_CONTAINER_IDS) {
                    views.setViewVisibility(slotViewId, View.GONE)
                }
                views.setViewVisibility(R.id.widget_empty_text, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_empty_text, View.GONE)
                for (i in SLOT_CONTAINER_IDS.indices) {
                    val slotId = SLOT_CONTAINER_IDS[i]
                    if (i < orderedInstalledIds.size) {
                        val gameId = orderedInstalledIds[i]
                        val game = gameById[gameId]
                        val pkg = installedPkgById[gameId]
                        if (game != null && pkg != null) {
                            views.setViewVisibility(slotId, View.VISIBLE)
                            views.setTextViewText(SLOT_TITLE_IDS[i], compactGameTitle(game.title))
                            val mode = savedModes[gameId] ?: defaultMode
                            views.setTextViewText(
                                SLOT_MODE_IDS[i],
                                GameSessionNotificationController.shortModeLabel(localized, mode)
                            )
                            val iconBitmap = checker.loadAppIconBitmap(pkg, sizePx = 96)
                            if (iconBitmap != null) {
                                views.setImageViewBitmap(SLOT_ICON_IDS[i], iconBitmap)
                            } else {
                                views.setImageViewResource(SLOT_ICON_IDS[i], R.drawable.ic_stat_fpspal)
                            }

                            val directLaunchIntent = Intent(appContext, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(
                                    GameSessionNotificationController.EXTRA_DIRECT_LAUNCH_GAME_ID,
                                    gameId
                                )
                            }
                            val directLaunchPending = PendingIntent.getActivity(
                                appContext,
                                REQUEST_SLOT_BASE + i,
                                directLaunchIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            views.setOnClickPendingIntent(slotId, directLaunchPending)
                        } else {
                            views.setViewVisibility(slotId, View.GONE)
                        }
                    } else {
                        views.setViewVisibility(slotId, View.GONE)
                    }
                }
            }

            return views
        }

        private fun compactGameTitle(fullTitle: String): String {
            return fullTitle
                .substringBefore(':')
                .replace("Mobile", "")
                .replace("EA SPORTS ", "")
                .trim()
                .ifBlank { fullTitle }
        }

        private fun loadCatalogGames(appContext: Context): List<GameCatalogEntry> {
            cachedGames?.let { return it }
            val genAtStart = cacheGeneration.get()
            val loaded = runCatching {
                val cachedFile = File(appContext.filesDir, "catalog_cache/profiles_cached.json")
                val rawJson = if (cachedFile.isFile && cachedFile.canRead()) {
                    cachedFile.readText(Charsets.UTF_8)
                } else {
                    appContext.assets.open("profiles_v1.json").bufferedReader(Charsets.UTF_8).use { reader ->
                        reader.readText()
                    }
                }
                CatalogJsonParser.decodeCatalog(rawJson).games
            }.getOrDefault(emptyList())
            if (loaded.isNotEmpty() && cacheGeneration.get() == genAtStart) {
                cachedGames = loaded
            }
            return loaded
        }

        private const val REQUEST_OPEN_PICKER = 6100
        private const val REQUEST_REFRESH = 6101
        private const val REQUEST_SLOT_BASE = 6110
    }
}
