package com.huseyindev.framesafe.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.huseyindev.framesafe.data.account.ConnectedGoogleAccount
import com.huseyindev.framesafe.data.beast.BeastRollbackLocalStore
import com.huseyindev.framesafe.data.custom.CustomDockGame
import com.huseyindev.framesafe.data.feedback.FeedbackLocalStore
import com.huseyindev.framesafe.data.feedback.PendingFeedbackEntry
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.session.ActiveGameSession
import com.huseyindev.framesafe.data.session.CockpitLogic
import com.huseyindev.framesafe.data.session.SessionThermalSummary
import com.huseyindev.framesafe.data.voting.CommunityVoteLocalStore
import com.huseyindev.framesafe.data.voting.PendingVoteEntry
import com.huseyindev.framesafe.data.voting.VoteChoice
import com.huseyindev.framesafe.domain.pro.AppLauncherIcon
import com.huseyindev.framesafe.domain.pro.EliteTheme
import com.huseyindev.framesafe.domain.pro.MembershipTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.util.Locale
import java.util.UUID

enum class AppLanguage(val code: String?) {
    SYSTEM(null),
    TURKISH("tr"),
    ENGLISH("en"),
    INDONESIAN("id"),
    PORTUGUESE_BR("pt-BR"),
    SPANISH("es");

    companion object {
        fun fromStored(value: String?): AppLanguage = when (value?.trim()?.lowercase(Locale.ROOT)) {
            "tr" -> TURKISH
            "en" -> ENGLISH
            "id", "in" -> INDONESIAN
            "pt-br", "pt_br", "pt" -> PORTUGUESE_BR
            "es", "es-419", "es_419" -> SPANISH
            else -> SYSTEM
        }
    }
}

data class UserPreferencesSnapshot(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val lastCatalogCheckEpochMs: Long = 0L,
    val checkedRecipeEntries: Set<String> = emptySet(),
    val dndEnabledByFrameSafe: Boolean = false,
    val recordedVotes: Map<String, VoteChoice> = emptyMap(),
    val savedModeByGameId: Map<String, ComfortMode> = emptyMap(),
    val recentGameIds: List<String> = emptyList(),
    val activeSession: ActiveGameSession? = null,
    val lastThermalSummary: SessionThermalSummary? = null,
    val widgetPromoDismissed: Boolean = false,
    val connectedAccount: ConnectedGoogleAccount? = null,
    val membershipTier: MembershipTier = MembershipTier.FREE,
    val activeSkuId: String = "",
    val activePurchaseToken: String = "",
    val isPreviewMembership: Boolean = false,
    val eliteTheme: EliteTheme = EliteTheme.CLASSIC,
    val appIcon: AppLauncherIcon = AppLauncherIcon.DEFAULT,
    val customDockGames: List<CustomDockGame> = emptyList(),
    val googlePromptDismissed: Boolean = false,
    val hasCompletedGuide: Boolean = false,
    val useFahrenheit: Boolean = false,
    val hapticsEnabled: Boolean = true
)

object RecipeChecklistCodec {
    private const val SEPARATOR = "::"

    fun encode(profileId: String, settingKey: String): String = "$profileId$SEPARATOR$settingKey"

    fun isChecked(checkedEntries: Set<String>, profileId: String, settingKey: String): Boolean {
        return encode(profileId, settingKey) in checkedEntries
    }

    fun checkedCountForProfile(
        checkedEntries: Set<String>,
        profileId: String,
        settingKeys: List<String>
    ): Int {
        return settingKeys.count { key -> isChecked(checkedEntries, profileId, key) }
    }

    fun toggle(
        checkedEntries: Set<String>,
        profileId: String,
        settingKey: String
    ): Set<String> {
        val token = encode(profileId, settingKey)
        return if (token in checkedEntries) {
            checkedEntries - token
        } else {
            checkedEntries + token
        }
    }

    fun clearForProfile(checkedEntries: Set<String>, profileId: String): Set<String> {
        val prefix = "$profileId$SEPARATOR"
        return checkedEntries.filterNot { it.startsWith(prefix) }.toSet()
    }
}

/**
 * Lightweight synchronous mirror used by Android [android.appwidget.AppWidgetProvider] and
 * notification action [android.content.BroadcastReceiver] so cold-process widget renders and
 * in-game notification mode switches complete in <10 ms without blocking on coroutine startup.
 */
class CockpitSyncStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun readLanguage(): AppLanguage = AppLanguage.fromStored(prefs.getString(KEY_LANGUAGE, null))

    fun writeLanguage(language: AppLanguage) {
        prefs.edit().apply {
            if (language.code == null) remove(KEY_LANGUAGE) else putString(KEY_LANGUAGE, language.code)
        }.apply()
    }

    fun readActiveSession(): ActiveGameSession? {
        val raw = prefs.getString(KEY_ACTIVE_SESSION, null) ?: return null
        return runCatching { json.decodeFromString(ActiveGameSession.serializer(), raw) }.getOrNull()
    }

    fun writeActiveSession(session: ActiveGameSession?) {
        prefs.edit().apply {
            if (session == null) {
                remove(KEY_ACTIVE_SESSION)
            } else {
                putString(KEY_ACTIVE_SESSION, json.encodeToString(ActiveGameSession.serializer(), session))
            }
        }.apply()
    }

    fun readSavedModes(): Map<String, ComfortMode> {
        val raw = prefs.getString(KEY_SAVED_MODES, null) ?: return emptyMap()
        return runCatching {
            json.decodeFromString(MapSerializer(String.serializer(), ComfortMode.serializer()), raw)
        }.getOrDefault(emptyMap())
    }

    fun writeSavedModes(modes: Map<String, ComfortMode>) {
        prefs.edit().putString(
            KEY_SAVED_MODES,
            json.encodeToString(MapSerializer(String.serializer(), ComfortMode.serializer()), modes)
        ).apply()
    }

    fun updateSavedModeForGame(gameId: String, mode: ComfortMode): Map<String, ComfortMode> {
        val updated = readSavedModes().toMutableMap().apply { put(gameId, mode) }
        writeSavedModes(updated)
        return updated
    }

    fun readRecentGameIds(): List<String> {
        val raw = prefs.getString(KEY_RECENT_GAMES, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun writeRecentGameIds(ids: List<String>) {
        prefs.edit().putString(KEY_RECENT_GAMES, ids.joinToString(",")).apply()
    }

    fun isDndEnabledByApp(): Boolean = prefs.getBoolean(KEY_DND_BY_APP, false)

    fun writeDndEnabledByApp(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DND_BY_APP, enabled).apply()
    }

    fun readLastThermalSummary(): SessionThermalSummary? {
        val raw = prefs.getString(KEY_LAST_THERMAL_SUMMARY, null) ?: return null
        return runCatching { json.decodeFromString(SessionThermalSummary.serializer(), raw) }.getOrNull()
    }

    fun writeLastThermalSummary(summary: SessionThermalSummary?) {
        prefs.edit().apply {
            if (summary == null) {
                remove(KEY_LAST_THERMAL_SUMMARY)
            } else {
                putString(
                    KEY_LAST_THERMAL_SUMMARY,
                    json.encodeToString(SessionThermalSummary.serializer(), summary)
                )
            }
        }.apply()
    }

    fun readMembershipTier(): MembershipTier {
        val raw = prefs.getString(KEY_MEMBERSHIP_TIER, null) ?: return MembershipTier.FREE
        return runCatching { MembershipTier.valueOf(raw) }.getOrDefault(MembershipTier.FREE)
    }

    fun writeMembershipTier(tier: MembershipTier) {
        prefs.edit().putString(KEY_MEMBERSHIP_TIER, tier.name).apply()
    }

    fun readEliteTheme(): EliteTheme {
        val raw = prefs.getString(KEY_ELITE_THEME, null) ?: return EliteTheme.CLASSIC
        return runCatching { EliteTheme.valueOf(raw) }.getOrDefault(EliteTheme.CLASSIC)
    }

    fun writeEliteTheme(theme: EliteTheme) {
        prefs.edit().putString(KEY_ELITE_THEME, theme.name).apply()
    }

    fun readCustomDockGames(): List<CustomDockGame> {
        val raw = prefs.getString(KEY_CUSTOM_GAMES, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(CustomDockGame.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    fun writeCustomDockGames(games: List<CustomDockGame>) {
        prefs.edit().putString(
            KEY_CUSTOM_GAMES,
            json.encodeToString(ListSerializer(CustomDockGame.serializer()), games)
        ).apply()
    }

    fun isFunNudgesEnabled(): Boolean = prefs.getBoolean(KEY_FUN_NUDGES_ENABLED, true)

    fun writeFunNudgesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FUN_NUDGES_ENABLED, enabled).apply()
    }

    fun readFunNudgeIndex(): Int = prefs.getInt(KEY_FUN_NUDGE_INDEX, 0)

    fun writeFunNudgeIndex(index: Int) {
        prefs.edit().putInt(KEY_FUN_NUDGE_INDEX, index).apply()
    }

    fun readLastFunNudgeEpochMs(): Long = prefs.getLong(KEY_LAST_FUN_NUDGE_MS, 0L)

    fun writeLastFunNudgeEpochMs(epochMs: Long) {
        prefs.edit().putLong(KEY_LAST_FUN_NUDGE_MS, epochMs).apply()
    }

    fun hasShownInitialNotifPrompt(): Boolean = prefs.getBoolean(KEY_INITIAL_NOTIF_PROMPT_SHOWN, false)

    fun markInitialNotifPromptShown() {
        prefs.edit().putBoolean(KEY_INITIAL_NOTIF_PROMPT_SHOWN, true).apply()
    }

    companion object {
        private const val PREFS_NAME = "fpspal_cockpit_sync"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_ACTIVE_SESSION = "active_session_json"
        private const val KEY_SAVED_MODES = "saved_modes_json"
        private const val KEY_RECENT_GAMES = "recent_games_csv"
        private const val KEY_DND_BY_APP = "dnd_enabled_by_app"
        private const val KEY_LAST_THERMAL_SUMMARY = "last_thermal_summary_json"
        private const val KEY_MEMBERSHIP_TIER = "membership_tier"
        private const val KEY_ELITE_THEME = "elite_theme"
        private const val KEY_CUSTOM_GAMES = "custom_games_json"
        private const val KEY_FUN_NUDGES_ENABLED = "fun_nudges_enabled"
        private const val KEY_FUN_NUDGE_INDEX = "fun_nudge_index"
        private const val KEY_LAST_FUN_NUDGE_MS = "last_fun_nudge_ms"
        private const val KEY_INITIAL_NOTIF_PROMPT_SHOWN = "initial_notif_prompt_shown"
    }
}

private val Context.frameSafeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "framesafe_prefs"
)

interface UserPreferencesStore {
    val preferencesFlow: Flow<UserPreferencesSnapshot>
    suspend fun reconcileFromCockpitSync()
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setLastCatalogCheckEpochMs(epochMs: Long)
    suspend fun toggleRecipeItem(profileId: String, settingKey: String)
    suspend fun clearRecipeChecklist(profileId: String)
    suspend fun setDndEnabledByFrameSafe(enabled: Boolean)
    suspend fun saveGameMode(gameId: String, mode: ComfortMode)
    suspend fun startActiveGameSession(session: ActiveGameSession)
    suspend fun clearActiveGameSession()
    suspend fun saveLastThermalSummary(summary: SessionThermalSummary?)
    suspend fun setWidgetPromoDismissed(dismissed: Boolean)
    suspend fun saveConnectedAccount(account: ConnectedGoogleAccount?) {}
    suspend fun saveMembership(
        tier: MembershipTier,
        skuId: String,
        theme: EliteTheme,
        purchaseToken: String = "",
        isPreview: Boolean = false
    ) {}
    suspend fun saveEliteTheme(theme: EliteTheme) {}
    suspend fun saveAppIcon(icon: AppLauncherIcon) {}
    suspend fun saveCustomDockGames(games: List<CustomDockGame>) {}
    suspend fun saveSavedModesMap(modes: Map<String, ComfortMode>) {}
    suspend fun setGooglePromptDismissed(dismissed: Boolean) {}
    suspend fun setHasCompletedGuide(completed: Boolean) {}
    suspend fun setUseFahrenheit(useFahrenheit: Boolean) {}
    suspend fun setHapticsEnabled(enabled: Boolean) {}
    suspend fun clearRecordedVotes() {}
    suspend fun getOrCreateLocalAccountSalt(): String = "test_salt"
}

class UserPreferencesRepository(
    private val context: Context
) : UserPreferencesStore, CommunityVoteLocalStore, FeedbackLocalStore, BeastRollbackLocalStore {

    val cockpitSyncStore = CockpitSyncStore(context)

    private val voteJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val LAST_CATALOG_CHECK_MS = longPreferencesKey("last_catalog_check_ms")
        val CHECKED_RECIPE_ENTRIES = stringSetPreferencesKey("checked_recipe_entries")
        val DND_ENABLED_BY_APP = booleanPreferencesKey("dnd_enabled_by_app")
        val LOCAL_VOTE_SALT = stringPreferencesKey("local_vote_salt")
        val LOCAL_ACCOUNT_SALT = stringPreferencesKey("local_account_salt")
        val RECORDED_VOTES_JSON = stringPreferencesKey("recorded_votes_json")
        val PENDING_VOTES_JSON = stringPreferencesKey("pending_votes_json")
        val PENDING_FEEDBACK_JSON = stringPreferencesKey("pending_feedback_json")
        val SAVED_MODES_JSON = stringPreferencesKey("saved_modes_by_game_json")
        val RECENT_GAME_IDS_CSV = stringPreferencesKey("recent_game_ids_csv")
        val ACTIVE_SESSION_JSON = stringPreferencesKey("active_game_session_json")
        val LAST_THERMAL_SUMMARY_JSON = stringPreferencesKey("last_thermal_summary_json")
        val WIDGET_PROMO_DISMISSED = booleanPreferencesKey("widget_promo_dismissed")
        val BEAST_ROLLBACK_SNAPSHOT_JSON = stringPreferencesKey("beast_rollback_snapshot_json")
        val CONNECTED_ACCOUNT_JSON = stringPreferencesKey("connected_account_json")
        val MEMBERSHIP_TIER = stringPreferencesKey("membership_tier")
        val ACTIVE_SKU_ID = stringPreferencesKey("active_sku_id")
        val ACTIVE_PURCHASE_TOKEN = stringPreferencesKey("active_purchase_token")
        val IS_PREVIEW_MEMBERSHIP = booleanPreferencesKey("is_preview_membership")
        val ELITE_THEME = stringPreferencesKey("elite_theme")
        val APP_ICON = stringPreferencesKey("app_icon")
        val CUSTOM_DOCK_GAMES_JSON = stringPreferencesKey("custom_dock_games_json")
        val GOOGLE_PROMPT_DISMISSED = booleanPreferencesKey("google_prompt_dismissed")
        val HAS_COMPLETED_GUIDE = booleanPreferencesKey("has_completed_guide")
        val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    override val preferencesFlow: Flow<UserPreferencesSnapshot> = context.frameSafeDataStore.data.map { prefs ->
        val language = AppLanguage.fromStored(prefs[Keys.LANGUAGE])
        val savedModes = decodeSavedModes(prefs[Keys.SAVED_MODES_JSON])
        val recentGames = decodeCsvList(prefs[Keys.RECENT_GAME_IDS_CSV])
        val activeSession = decodeActiveSession(prefs[Keys.ACTIVE_SESSION_JSON])
        val lastThermalSummary = decodeLastThermalSummary(prefs[Keys.LAST_THERMAL_SUMMARY_JSON])
        val dndByApp = prefs[Keys.DND_ENABLED_BY_APP] ?: false
        val connectedAccount = decodeConnectedAccount(prefs[Keys.CONNECTED_ACCOUNT_JSON])
        val membershipTier = prefs[Keys.MEMBERSHIP_TIER]?.let {
            runCatching { MembershipTier.valueOf(it) }.getOrNull()
        } ?: MembershipTier.FREE
        val eliteTheme = prefs[Keys.ELITE_THEME]?.let {
            runCatching { EliteTheme.valueOf(it) }.getOrNull()
        } ?: EliteTheme.CLASSIC
        val appIcon = prefs[Keys.APP_ICON]?.let {
            runCatching { AppLauncherIcon.valueOf(it) }.getOrNull()
        } ?: AppLauncherIcon.DEFAULT
        val customGames = decodeCustomGames(prefs[Keys.CUSTOM_DOCK_GAMES_JSON])

        UserPreferencesSnapshot(
            language = language,
            lastCatalogCheckEpochMs = prefs[Keys.LAST_CATALOG_CHECK_MS] ?: 0L,
            checkedRecipeEntries = prefs[Keys.CHECKED_RECIPE_ENTRIES] ?: emptySet(),
            dndEnabledByFrameSafe = dndByApp,
            recordedVotes = decodeRecordedVotes(prefs[Keys.RECORDED_VOTES_JSON]),
            savedModeByGameId = savedModes,
            recentGameIds = recentGames,
            activeSession = activeSession,
            lastThermalSummary = lastThermalSummary,
            widgetPromoDismissed = prefs[Keys.WIDGET_PROMO_DISMISSED] ?: false,
            connectedAccount = connectedAccount,
            membershipTier = membershipTier,
            activeSkuId = prefs[Keys.ACTIVE_SKU_ID].orEmpty(),
            activePurchaseToken = prefs[Keys.ACTIVE_PURCHASE_TOKEN].orEmpty(),
            isPreviewMembership = prefs[Keys.IS_PREVIEW_MEMBERSHIP] ?: false,
            eliteTheme = eliteTheme,
            appIcon = appIcon,
            customDockGames = customGames,
            googlePromptDismissed = prefs[Keys.GOOGLE_PROMPT_DISMISSED] ?: false,
            hasCompletedGuide = prefs[Keys.HAS_COMPLETED_GUIDE] ?: false,
            useFahrenheit = prefs[Keys.USE_FAHRENHEIT] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    /**
     * Pulls any mode switches or session endings triggered from the status-bar notification
     * BroadcastReceiver while the UI process was backgrounded back into DataStore.
     */
    override suspend fun reconcileFromCockpitSync() {
        val syncSession = cockpitSyncStore.readActiveSession()
        val syncSummary = cockpitSyncStore.readLastThermalSummary()
        val syncModes = cockpitSyncStore.readSavedModes()
        val syncRecent = cockpitSyncStore.readRecentGameIds()
        val syncDnd = cockpitSyncStore.isDndEnabledByApp()

        context.frameSafeDataStore.edit { prefs ->
            if (syncSession == null) {
                prefs.remove(Keys.ACTIVE_SESSION_JSON)
            } else {
                prefs[Keys.ACTIVE_SESSION_JSON] =
                    voteJson.encodeToString(ActiveGameSession.serializer(), syncSession)
            }
            if (syncSession != null || syncSummary == null) {
                prefs.remove(Keys.LAST_THERMAL_SUMMARY_JSON)
            } else {
                val existingSummary = decodeLastThermalSummary(prefs[Keys.LAST_THERMAL_SUMMARY_JSON])
                val resolvedSummary = if (
                    existingSummary != null &&
                    existingSummary.startedAtEpochMs == syncSummary.startedAtEpochMs &&
                    existingSummary.votedChoice != null &&
                    syncSummary.votedChoice == null
                ) {
                    existingSummary
                } else {
                    syncSummary
                }
                prefs[Keys.LAST_THERMAL_SUMMARY_JSON] =
                    voteJson.encodeToString(SessionThermalSummary.serializer(), resolvedSummary)
            }
            if (syncModes.isNotEmpty()) {
                val merged = decodeSavedModes(prefs[Keys.SAVED_MODES_JSON]).toMutableMap()
                merged.putAll(syncModes)
                prefs[Keys.SAVED_MODES_JSON] = voteJson.encodeToString(
                    MapSerializer(String.serializer(), ComfortMode.serializer()),
                    merged
                )
            }
            if (syncRecent.isNotEmpty()) {
                prefs[Keys.RECENT_GAME_IDS_CSV] = syncRecent.joinToString(",")
            }
            prefs[Keys.DND_ENABLED_BY_APP] = syncDnd
        }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        cockpitSyncStore.writeLanguage(language)
        context.frameSafeDataStore.edit { prefs ->
            val code = language.code
            if (code == null) {
                prefs.remove(Keys.LANGUAGE)
            } else {
                prefs[Keys.LANGUAGE] = code
            }
        }
    }

    override suspend fun setLastCatalogCheckEpochMs(epochMs: Long) {
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.LAST_CATALOG_CHECK_MS] = epochMs
        }
    }

    override suspend fun toggleRecipeItem(profileId: String, settingKey: String) {
        context.frameSafeDataStore.edit { prefs ->
            val current = prefs[Keys.CHECKED_RECIPE_ENTRIES] ?: emptySet()
            prefs[Keys.CHECKED_RECIPE_ENTRIES] =
                RecipeChecklistCodec.toggle(current, profileId, settingKey)
        }
    }

    override suspend fun clearRecipeChecklist(profileId: String) {
        context.frameSafeDataStore.edit { prefs ->
            val current = prefs[Keys.CHECKED_RECIPE_ENTRIES] ?: emptySet()
            prefs[Keys.CHECKED_RECIPE_ENTRIES] =
                RecipeChecklistCodec.clearForProfile(current, profileId)
        }
    }

    override suspend fun setDndEnabledByFrameSafe(enabled: Boolean) {
        cockpitSyncStore.writeDndEnabledByApp(enabled)
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.DND_ENABLED_BY_APP] = enabled
        }
    }

    override suspend fun saveGameMode(gameId: String, mode: ComfortMode) {
        context.frameSafeDataStore.edit { prefs ->
            val updated = decodeSavedModes(prefs[Keys.SAVED_MODES_JSON]).toMutableMap()
            updated[gameId] = mode
            cockpitSyncStore.writeSavedModes(updated)
            prefs[Keys.SAVED_MODES_JSON] = voteJson.encodeToString(
                MapSerializer(String.serializer(), ComfortMode.serializer()),
                updated
            )

            val active = decodeActiveSession(prefs[Keys.ACTIVE_SESSION_JSON])
            if (active != null && active.gameId == gameId && active.mode != mode) {
                val updatedSession = active.withMode(mode)
                cockpitSyncStore.writeActiveSession(updatedSession)
                prefs[Keys.ACTIVE_SESSION_JSON] =
                    voteJson.encodeToString(ActiveGameSession.serializer(), updatedSession)
            }
        }
    }

    override suspend fun startActiveGameSession(session: ActiveGameSession) {
        context.frameSafeDataStore.edit { prefs ->
            val updatedRecent = CockpitLogic.recordRecentGame(
                existingRecentIds = decodeCsvList(prefs[Keys.RECENT_GAME_IDS_CSV]),
                launchedGameId = session.gameId
            )
            val updatedModes = decodeSavedModes(prefs[Keys.SAVED_MODES_JSON]).toMutableMap().apply {
                put(session.gameId, session.mode)
            }

            cockpitSyncStore.writeRecentGameIds(updatedRecent)
            cockpitSyncStore.writeSavedModes(updatedModes)
            cockpitSyncStore.writeActiveSession(session)
            cockpitSyncStore.writeLastThermalSummary(null)

            prefs[Keys.RECENT_GAME_IDS_CSV] = updatedRecent.joinToString(",")
            prefs[Keys.SAVED_MODES_JSON] = voteJson.encodeToString(
                MapSerializer(String.serializer(), ComfortMode.serializer()),
                updatedModes
            )
            prefs[Keys.ACTIVE_SESSION_JSON] =
                voteJson.encodeToString(ActiveGameSession.serializer(), session)
            prefs.remove(Keys.LAST_THERMAL_SUMMARY_JSON)
        }
    }

    override suspend fun clearActiveGameSession() {
        cockpitSyncStore.writeActiveSession(null)
        context.frameSafeDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_SESSION_JSON)
        }
    }

    override suspend fun saveLastThermalSummary(summary: SessionThermalSummary?) {
        cockpitSyncStore.writeLastThermalSummary(summary)
        context.frameSafeDataStore.edit { prefs ->
            if (summary == null) {
                prefs.remove(Keys.LAST_THERMAL_SUMMARY_JSON)
            } else {
                prefs[Keys.LAST_THERMAL_SUMMARY_JSON] =
                    voteJson.encodeToString(SessionThermalSummary.serializer(), summary)
            }
        }
    }

    override suspend fun setWidgetPromoDismissed(dismissed: Boolean) {
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.WIDGET_PROMO_DISMISSED] = dismissed
        }
    }

    override suspend fun saveConnectedAccount(account: ConnectedGoogleAccount?) {
        context.frameSafeDataStore.edit { prefs ->
            if (account == null) {
                prefs.remove(Keys.CONNECTED_ACCOUNT_JSON)
            } else {
                prefs[Keys.CONNECTED_ACCOUNT_JSON] =
                    voteJson.encodeToString(ConnectedGoogleAccount.serializer(), account)
            }
        }
    }

    override suspend fun saveMembership(
        tier: MembershipTier,
        skuId: String,
        theme: EliteTheme,
        purchaseToken: String,
        isPreview: Boolean
    ) {
        cockpitSyncStore.writeMembershipTier(tier)
        cockpitSyncStore.writeEliteTheme(theme)
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.MEMBERSHIP_TIER] = tier.name
            prefs[Keys.ACTIVE_SKU_ID] = if (tier == MembershipTier.FREE) "" else skuId
            prefs[Keys.ELITE_THEME] = theme.name
            if (tier == MembershipTier.FREE || isPreview || purchaseToken.isBlank()) {
                prefs.remove(Keys.ACTIVE_PURCHASE_TOKEN)
            } else {
                prefs[Keys.ACTIVE_PURCHASE_TOKEN] = purchaseToken
            }
            prefs[Keys.IS_PREVIEW_MEMBERSHIP] = tier != MembershipTier.FREE && isPreview
        }
    }

    override suspend fun saveEliteTheme(theme: EliteTheme) {
        cockpitSyncStore.writeEliteTheme(theme)
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.ELITE_THEME] = theme.name
        }
    }

    override suspend fun saveCustomDockGames(games: List<CustomDockGame>) {
        cockpitSyncStore.writeCustomDockGames(games)
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_DOCK_GAMES_JSON] = voteJson.encodeToString(
                ListSerializer(CustomDockGame.serializer()),
                games
            )
        }
    }

    override suspend fun setGooglePromptDismissed(dismissed: Boolean) {
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_PROMPT_DISMISSED] = dismissed
        }
    }

    override suspend fun getOrCreateLocalAccountSalt(): String {
        val existing = context.frameSafeDataStore.data.first()[Keys.LOCAL_ACCOUNT_SALT]
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        context.frameSafeDataStore.edit { prefs ->
            if (prefs[Keys.LOCAL_ACCOUNT_SALT].isNullOrBlank()) {
                prefs[Keys.LOCAL_ACCOUNT_SALT] = generated
            }
        }
        return context.frameSafeDataStore.data.first()[Keys.LOCAL_ACCOUNT_SALT] ?: generated
    }

    override suspend fun getOrCreateVoterSalt(): String {
        val existing = context.frameSafeDataStore.data.first()[Keys.LOCAL_VOTE_SALT]
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        context.frameSafeDataStore.edit { prefs ->
            if (prefs[Keys.LOCAL_VOTE_SALT].isNullOrBlank()) {
                prefs[Keys.LOCAL_VOTE_SALT] = generated
            }
        }
        return context.frameSafeDataStore.data.first()[Keys.LOCAL_VOTE_SALT] ?: generated
    }

    override suspend fun getRecordedVotes(): Map<String, VoteChoice> {
        val raw = context.frameSafeDataStore.data.first()[Keys.RECORDED_VOTES_JSON]
        return decodeRecordedVotes(raw)
    }

    override suspend fun saveRecordedVote(entryKey: String, choice: VoteChoice) {
        context.frameSafeDataStore.edit { prefs ->
            val updated = decodeRecordedVotes(prefs[Keys.RECORDED_VOTES_JSON]).toMutableMap()
            updated[entryKey] = choice
            prefs[Keys.RECORDED_VOTES_JSON] = voteJson.encodeToString(
                MapSerializer(String.serializer(), VoteChoice.serializer()),
                updated
            )
        }
    }

    override suspend fun getPendingVotes(): List<PendingVoteEntry> {
        val raw = context.frameSafeDataStore.data.first()[Keys.PENDING_VOTES_JSON]
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            voteJson.decodeFromString(ListSerializer(PendingVoteEntry.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    override suspend fun savePendingVotes(entries: List<PendingVoteEntry>) {
        context.frameSafeDataStore.edit { prefs ->
            if (entries.isEmpty()) {
                prefs.remove(Keys.PENDING_VOTES_JSON)
            } else {
                prefs[Keys.PENDING_VOTES_JSON] = voteJson.encodeToString(
                    ListSerializer(PendingVoteEntry.serializer()),
                    entries
                )
            }
        }
    }

    override suspend fun getPendingFeedback(): List<PendingFeedbackEntry> {
        val raw = context.frameSafeDataStore.data.first()[Keys.PENDING_FEEDBACK_JSON]
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            voteJson.decodeFromString(ListSerializer(PendingFeedbackEntry.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    override suspend fun savePendingFeedback(entries: List<PendingFeedbackEntry>) {
        context.frameSafeDataStore.edit { prefs ->
            if (entries.isEmpty()) {
                prefs.remove(Keys.PENDING_FEEDBACK_JSON)
            } else {
                prefs[Keys.PENDING_FEEDBACK_JSON] = voteJson.encodeToString(
                    ListSerializer(PendingFeedbackEntry.serializer()),
                    entries
                )
            }
        }
    }

    override suspend fun getBeastRollbackSnapshotJson(): String? {
        return context.frameSafeDataStore.data.first()[Keys.BEAST_ROLLBACK_SNAPSHOT_JSON]
    }

    override suspend fun saveBeastRollbackSnapshotJson(rawJson: String?) {
        context.frameSafeDataStore.edit { prefs ->
            if (rawJson.isNullOrBlank()) {
                prefs.remove(Keys.BEAST_ROLLBACK_SNAPSHOT_JSON)
            } else {
                prefs[Keys.BEAST_ROLLBACK_SNAPSHOT_JSON] = rawJson
            }
        }
    }

    override suspend fun updateBeastRollbackSnapshotAtomically(
        transform: (currentRaw: String?) -> String?
    ) {
        context.frameSafeDataStore.edit { prefs ->
            val current = prefs[Keys.BEAST_ROLLBACK_SNAPSHOT_JSON]
            val updated = transform(current)
            if (updated.isNullOrBlank()) {
                prefs.remove(Keys.BEAST_ROLLBACK_SNAPSHOT_JSON)
            } else {
                prefs[Keys.BEAST_ROLLBACK_SNAPSHOT_JSON] = updated
            }
        }
    }

    override suspend fun saveAppIcon(icon: AppLauncherIcon) {
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.APP_ICON] = icon.name
        }
    }

    override suspend fun saveSavedModesMap(modes: Map<String, ComfortMode>) {
        cockpitSyncStore.writeSavedModes(modes)
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.SAVED_MODES_JSON] = voteJson.encodeToString(
                MapSerializer(String.serializer(), ComfortMode.serializer()),
                modes
            )
        }
    }

    override suspend fun setHasCompletedGuide(completed: Boolean) {
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_GUIDE] = completed
        }
    }

    override suspend fun setUseFahrenheit(useFahrenheit: Boolean) {
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.USE_FAHRENHEIT] = useFahrenheit
        }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    override suspend fun clearRecordedVotes() {
        context.frameSafeDataStore.edit { prefs ->
            prefs.remove(Keys.RECORDED_VOTES_JSON)
            prefs.remove(Keys.PENDING_VOTES_JSON)
        }
    }

    private fun decodeRecordedVotes(raw: String?): Map<String, VoteChoice> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            voteJson.decodeFromString(
                MapSerializer(String.serializer(), VoteChoice.serializer()),
                raw
            )
        }.getOrDefault(emptyMap())
    }

    private fun decodeSavedModes(raw: String?): Map<String, ComfortMode> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            voteJson.decodeFromString(
                MapSerializer(String.serializer(), ComfortMode.serializer()),
                raw
            )
        }.getOrDefault(emptyMap())
    }

    private fun decodeActiveSession(raw: String?): ActiveGameSession? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            voteJson.decodeFromString(ActiveGameSession.serializer(), raw)
        }.getOrNull()
    }

    private fun decodeLastThermalSummary(raw: String?): SessionThermalSummary? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            voteJson.decodeFromString(SessionThermalSummary.serializer(), raw)
        }.getOrNull()
    }

    private fun decodeConnectedAccount(raw: String?): ConnectedGoogleAccount? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            voteJson.decodeFromString(ConnectedGoogleAccount.serializer(), raw)
        }.getOrNull()
    }

    private fun decodeCustomGames(raw: String?): List<CustomDockGame> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            voteJson.decodeFromString(ListSerializer(CustomDockGame.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    private fun decodeCsvList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    }
}
