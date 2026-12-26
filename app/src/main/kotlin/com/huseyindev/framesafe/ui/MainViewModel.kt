package com.huseyindev.framesafe.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.huseyindev.framesafe.AppContainer
import com.huseyindev.framesafe.BuildConfig
import com.huseyindev.framesafe.data.account.AccountRepository
import com.huseyindev.framesafe.data.account.ConnectedGoogleAccount
import com.huseyindev.framesafe.data.analytics.SessionAnalytics
import com.huseyindev.framesafe.data.beast.BeastDiagnosticSnapshot
import com.huseyindev.framesafe.data.beast.BeastDiagnosticsProvider
import com.huseyindev.framesafe.data.custom.CustomDockGame
import com.huseyindev.framesafe.data.catalog.CatalogRepository
import com.huseyindev.framesafe.data.catalog.CatalogSource
import com.huseyindev.framesafe.data.catalog.CatalogUpdateResult
import com.huseyindev.framesafe.data.feedback.FeedbackCategory
import com.huseyindev.framesafe.data.feedback.FeedbackRepository
import com.huseyindev.framesafe.data.feedback.FeedbackSubmitOutcome
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.hardware.HardwareScanner
import com.huseyindev.framesafe.data.hardware.InstalledGamesLocator
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.ComfortTier
import com.huseyindev.framesafe.data.model.ProfileCatalog
import com.huseyindev.framesafe.data.prefs.AppLanguage
import com.huseyindev.framesafe.data.prefs.UserPreferencesSnapshot
import com.huseyindev.framesafe.data.prefs.UserPreferencesStore
import com.huseyindev.framesafe.data.session.ActiveGameSession
import com.huseyindev.framesafe.data.session.CockpitLogic
import com.huseyindev.framesafe.data.session.GameThermalStats
import com.huseyindev.framesafe.data.session.InMemorySessionHistoryStore
import com.huseyindev.framesafe.data.session.SessionHistoryLogic
import com.huseyindev.framesafe.data.session.SessionHistoryStore
import com.huseyindev.framesafe.data.session.SessionReportLogic
import com.huseyindev.framesafe.data.session.SessionThermalSummary
import com.huseyindev.framesafe.domain.pro.AppLauncherIcon
import com.huseyindev.framesafe.domain.pro.EliteTheme
import com.huseyindev.framesafe.domain.pro.EntitlementProvider
import com.huseyindev.framesafe.domain.pro.FreeTierEntitlementProvider
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog
import com.huseyindev.framesafe.domain.pro.ProPolicy
import com.huseyindev.framesafe.domain.pro.TierEntitlementProvider
import com.huseyindev.framesafe.data.system.DndGateway
import com.huseyindev.framesafe.data.system.DndStatus
import com.huseyindev.framesafe.data.voting.CommunityVoteRepository
import com.huseyindev.framesafe.data.voting.DeviceVoteBucketer
import com.huseyindev.framesafe.data.voting.VoteChoice
import com.huseyindev.framesafe.data.voting.VoteSubmitOutcome
import com.huseyindev.framesafe.data.voting.VoteSummaryDto
import com.huseyindev.framesafe.domain.resolver.DeviceClassification
import com.huseyindev.framesafe.domain.resolver.ProfileResolver
import com.huseyindev.framesafe.domain.resolver.ResolvedGameProfile
import com.posthog.PostHog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

enum class BottomNavTab {
    GAMES,
    DEVICE_HEALTH,
    ELITE_CLUB,
    SETTINGS
}

sealed interface ExternalLaunchCommand {
    val id: Long

    data class DirectLaunchGame(
        override val id: Long,
        val gameId: String
    ) : ExternalLaunchCommand

    data class OpenGameRecipe(
        override val id: Long,
        val gameId: String,
        val modeOverride: ComfortMode? = null
    ) : ExternalLaunchCommand

    data class OpenQuickPicker(
        override val id: Long
    ) : ExternalLaunchCommand

    data class OpenSessionReport(
        override val id: Long
    ) : ExternalLaunchCommand
}

sealed interface CatalogUpdateUiState {
    data object Idle : CatalogUpdateUiState
    data object Checking : CatalogUpdateUiState
    data class Updated(val newVersion: String) : CatalogUpdateUiState
    data class UpToDate(val currentVersion: String) : CatalogUpdateUiState
    data class Failed(val reason: String) : CatalogUpdateUiState
}

data class CommunityVoteUiState(
    val isLoadingSummary: Boolean = false,
    val isSubmitting: Boolean = false,
    val summary: VoteSummaryDto? = null,
    val userVote: VoteChoice? = null,
    val isQueuedOffline: Boolean = false
)

data class FeedbackSheetUiState(
    val isOpen: Boolean = false,
    val initialCategory: FeedbackCategory = FeedbackCategory.IDEA,
    val contextGameId: String? = null,
    val contextGameTitle: String? = null,
    val isSubmitting: Boolean = false,
    val showTooShortError: Boolean = false
)

enum class FeedbackToastEvent {
    SENT_ONLINE,
    QUEUED_OFFLINE
}

data class SessionHistoryUiState(
    val visible: List<SessionThermalSummary> = emptyList(),
    val stats: List<GameThermalStats> = emptyList(),
    val windowDays: Int = ProPolicy.FREE_HISTORY_DAYS,
    val isPro: Boolean = false
)

data class FrameSafeUiState(
    val isLoading: Boolean = true,
    val hardwareScan: HardwareScanResult? = null,
    val catalog: ProfileCatalog? = null,
    val catalogSource: CatalogSource = CatalogSource.BUNDLED,
    val classification: DeviceClassification? = null,
    val installedPackageByGameId: Map<String, String> = emptyMap(),
    val selectedTab: BottomNavTab = BottomNavTab.GAMES,
    val selectedGameId: String? = null,
    val selectedMode: ComfortMode = ComfortMode.BALANCED,
    val resolvedSelectedGame: ResolvedGameProfile? = null,
    val preferences: UserPreferencesSnapshot = UserPreferencesSnapshot(),
    val dndStatus: DndStatus = DndStatus(),
    val updateState: CatalogUpdateUiState = CatalogUpdateUiState.Idle,
    val communityVote: CommunityVoteUiState = CommunityVoteUiState(),
    val feedbackSheet: FeedbackSheetUiState = FeedbackSheetUiState(),
    val feedbackToast: FeedbackToastEvent? = null,
    val showSessionEndPrompt: Boolean = false,
    val sessionHistory: SessionHistoryUiState = SessionHistoryUiState(),
    val beastDiagnostics: BeastDiagnosticSnapshot? = null,
    val isUpgradeSheetOpen: Boolean = false,
    val pendingEarlyAccessPlan: ProPlanCatalog? = null,
    val showEliteCelebration: Boolean = false,
    val showInteractiveGuide: Boolean = false,
    val isAccountSyncing: Boolean = false,
    val errorMessage: String? = null
)

class MainViewModel(
    private val hardwareScanner: HardwareScanner,
    private val installedGamesChecker: InstalledGamesLocator,
    private val catalogRepository: CatalogRepository,
    private val profileResolver: ProfileResolver,
    private val userPreferences: UserPreferencesStore,
    private val dndController: DndGateway,
    private val communityVoteRepository: CommunityVoteRepository,
    private val feedbackRepository: FeedbackRepository,
    private val onWidgetRefresh: (invalidateCatalogCache: Boolean) -> Unit = {},
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val sessionHistoryStore: SessionHistoryStore = InMemorySessionHistoryStore(),
    private val entitlementProvider: EntitlementProvider = FreeTierEntitlementProvider,
    private val beastDiagnosticScanner: BeastDiagnosticsProvider? = null,
    private val accountRepository: AccountRepository? = null,
    private val allowClosedTestPreview: Boolean = BuildConfig.ALLOW_CLOSED_TEST_PREVIEW
) : ViewModel() {

    private var backgroundedAtMs: Long? = null

    @Volatile
    private var cachedLocalAccountSalt: String? = null

    private val _uiState = MutableStateFlow(FrameSafeUiState())
    val uiState: StateFlow<FrameSafeUiState> = _uiState.asStateFlow()

    init {
        observePreferences()
        bootstrap()
    }

    private fun updateUiState(transform: (FrameSafeUiState) -> FrameSafeUiState) {
        _uiState.update { current ->
            val next = transform(current)
            val resolved = if (next.catalog != null && next.hardwareScan != null && next.selectedGameId != null) {
                val unchanged = current.catalog === next.catalog &&
                    current.hardwareScan == next.hardwareScan &&
                    current.selectedGameId == next.selectedGameId &&
                    current.selectedMode == next.selectedMode &&
                    current.resolvedSelectedGame != null
                if (unchanged) {
                    current.resolvedSelectedGame
                } else {
                    profileResolver.resolveForGameId(
                        next.catalog,
                        next.selectedGameId,
                        next.hardwareScan,
                        next.selectedMode
                    )
                }
            } else {
                null
            }
            next.copy(resolvedSelectedGame = resolved)
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            userPreferences.preferencesFlow.collect { prefs ->
                updateUiState { current ->
                    val activeGameId = current.selectedGameId
                    val syncedMode = if (
                        activeGameId != null &&
                        prefs.activeSession?.gameId == activeGameId
                    ) {
                        prefs.activeSession.mode
                    } else {
                        current.selectedMode
                    }
                    current.copy(
                        preferences = prefs,
                        selectedMode = syncedMode
                    )
                }
            }
        }
    }

    private fun bootstrap() {
        viewModelScope.launch {
            updateUiState { it.copy(isLoading = true, errorMessage = null) }
            try {
                userPreferences.reconcileFromCockpitSync()
                val hardwareDeferred = async { hardwareScanner.scan() }
                val catalogDeferred = async { catalogRepository.loadOfflineFirst() }
                val prefs = userPreferences.preferencesFlow.first()
                cachedLocalAccountSalt = runCatching { userPreferences.getOrCreateLocalAccountSalt() }.getOrDefault("local")
                // Covers accounts connected before analytics identification existed.
                prefs.connectedAccount?.let { identifyAccount(it, prefs.membershipTier) }

                val hardware = hardwareDeferred.await()
                val loadedCatalog = catalogDeferred.await()
                val classification = profileResolver.classifyDevice(loadedCatalog.catalog, hardware)
                val installedMap = scanInstalledGames(loadedCatalog.catalog)
                val dndStatus = dndController.readStatus()
                val beastDiag = beastDiagnosticScanner?.let { scanner ->
                    runCatching { scanner.scan(existingHardware = hardware) }.getOrNull()
                }

                updateUiState {
                    it.copy(
                        isLoading = false,
                        hardwareScan = hardware,
                        catalog = loadedCatalog.catalog,
                        catalogSource = loadedCatalog.source,
                        classification = classification,
                        installedPackageByGameId = installedMap,
                        preferences = prefs,
                        dndStatus = dndStatus,
                        beastDiagnostics = beastDiag,
                        showInteractiveGuide = !prefs.hasCompletedGuide
                    )
                }

                // Silent 24h-throttled CDN catalog check & pending offline vote/feedback flush
                refreshSessionHistory()
                checkForCatalogUpdates(force = false)
                launch {
                    runCatching {
                        communityVoteRepository.flushPendingVotes(BuildConfig.VERSION_NAME)
                    }
                    runCatching {
                        feedbackRepository.flushPendingFeedback()
                    }
                }
            } catch (e: Exception) {
                // The exception message is left out, as it can carry user or device data.
                PostHog.logger.error("app bootstrap failed", mapOf("error_type" to e.javaClass.name))
                updateUiState {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Initialization failed"
                    )
                }
            }
        }
    }

    fun onAppBackgrounded() {
        backgroundedAtMs = nowProvider()
    }

    fun dismissSessionEndPrompt() {
        updateUiState { it.copy(showSessionEndPrompt = false) }
    }

    fun clearSessionHistory() {
        viewModelScope.launch {
            withContext(ioDispatcher) {
                sessionHistoryStore.clear()
            }
            refreshSessionHistory()
        }
    }

    private fun refreshSessionHistory() {
        viewModelScope.launch {
            val all = withContext(ioDispatcher) { sessionHistoryStore.readAll() }
            val currentTier = _uiState.value.preferences.membershipTier
            val effectiveEntitlement = if (currentTier.isPaidTier) {
                TierEntitlementProvider { currentTier }
            } else {
                entitlementProvider
            }
            val windowDays = ProPolicy.historyWindowDays(effectiveEntitlement)
            val visible = SessionHistoryLogic.visible(all, nowProvider(), windowDays)
            val stats = SessionHistoryLogic.statsByGame(visible)
            updateUiState {
                it.copy(
                    sessionHistory = SessionHistoryUiState(
                        visible = visible,
                        stats = stats,
                        windowDays = windowDays,
                        isPro = effectiveEntitlement.hasPro()
                    )
                )
            }
        }
    }

    fun openUpgradeSheet(source: String = "app") {
        PostHog.capture(
            event = "upgrade_sheet_opened",
            properties = mapOf("source" to source)
        )
        updateUiState { it.copy(isUpgradeSheetOpen = true, pendingEarlyAccessPlan = null) }
    }

    fun dismissUpgradeSheet() {
        updateUiState { it.copy(isUpgradeSheetOpen = false, pendingEarlyAccessPlan = null) }
    }

    fun showEarlyAccessConfirmation(plan: ProPlanCatalog) {
        if (!allowClosedTestPreview) return
        updateUiState { it.copy(pendingEarlyAccessPlan = plan) }
    }

    fun clearEarlyAccessConfirmation() {
        updateUiState { it.copy(pendingEarlyAccessPlan = null) }
    }

    fun dismissEliteCelebration() {
        updateUiState { it.copy(showEliteCelebration = false) }
    }

    fun openInteractiveGuide() {
        updateUiState { it.copy(showInteractiveGuide = true) }
    }

    fun completeInteractiveGuide() {
        updateUiState {
            it.copy(
                showInteractiveGuide = false,
                preferences = it.preferences.copy(hasCompletedGuide = true)
            )
        }
        viewModelScope.launch {
            userPreferences.setHasCompletedGuide(true)
        }
    }

    fun selectAppIcon(icon: AppLauncherIcon): AppLauncherIcon {
        val effective = AppLauncherIcon.coerceForTier(icon, _uiState.value.preferences.membershipTier)
        updateUiState { current ->
            current.copy(preferences = current.preferences.copy(appIcon = effective))
        }
        viewModelScope.launch {
            userPreferences.saveAppIcon(effective)
            syncConnectedAccountInternal(explicitDowngrade = false)
        }
        return effective
    }

    fun setUseFahrenheit(enabled: Boolean) {
        updateUiState { current ->
            current.copy(preferences = current.preferences.copy(useFahrenheit = enabled))
        }
        viewModelScope.launch {
            userPreferences.setUseFahrenheit(enabled)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        updateUiState { current ->
            current.copy(preferences = current.preferences.copy(hapticsEnabled = enabled))
        }
        viewModelScope.launch {
            userPreferences.setHapticsEnabled(enabled)
        }
    }

    fun withdrawCommunityVotes(onResult: ((Boolean) -> Unit)? = null) {
        val fallbackTier = _uiState.value.classification?.effectiveTier ?: ComfortTier.TIER_B
        viewModelScope.launch {
            val repo = communityVoteRepository
            val success = if (repo != null) {
                repo.withdrawAllVotes(fallbackTier) is com.huseyindev.framesafe.data.voting.VoteWithdrawOutcome.Deleted
            } else {
                userPreferences.clearRecordedVotes()
                true
            }
            if (success) {
                updateUiState { current ->
                    current.copy(
                        preferences = current.preferences.copy(recordedVotes = emptyMap()),
                        communityVote = current.communityVote.copy(userVote = null, isQueuedOffline = false)
                    )
                }
            }
            onResult?.invoke(success)
        }
    }

    fun activatePlan(
        plan: ProPlanCatalog,
        purchaseToken: String = "",
        isPreview: Boolean = purchaseToken.isBlank(),
        showCelebration: Boolean = true
    ) {
        if (!allowClosedTestPreview && (isPreview || purchaseToken.isBlank())) {
            return
        }
        val cleanToken = if (isPreview) "" else purchaseToken.trim()
        val newTier = plan.targetTier
        val newTheme = plan.defaultTheme
        val newIcon = AppLauncherIcon.defaultForTier(newTier)
        updateUiState { current ->
            current.copy(
                isUpgradeSheetOpen = false,
                pendingEarlyAccessPlan = null,
                showEliteCelebration = showCelebration,
                preferences = current.preferences.copy(
                    membershipTier = newTier,
                    activeSkuId = plan.skuId,
                    activePurchaseToken = cleanToken,
                    isPreviewMembership = isPreview,
                    eliteTheme = newTheme,
                    appIcon = newIcon
                )
            )
        }
        viewModelScope.launch {
            userPreferences.saveMembership(
                tier = newTier,
                skuId = plan.skuId,
                theme = newTheme,
                purchaseToken = cleanToken,
                isPreview = isPreview
            )
            userPreferences.saveAppIcon(newIcon)
            refreshSessionHistory()
            onWidgetRefresh(false)
            syncConnectedAccountInternal(explicitDowngrade = false)
        }
    }

    fun resetToFreePreview() {
        updateUiState { current ->
            current.copy(
                showEliteCelebration = false,
                preferences = current.preferences.copy(
                    membershipTier = MembershipTier.FREE,
                    activeSkuId = "",
                    activePurchaseToken = "",
                    isPreviewMembership = false,
                    eliteTheme = EliteTheme.CLASSIC,
                    appIcon = AppLauncherIcon.DEFAULT
                )
            )
        }
        viewModelScope.launch {
            userPreferences.saveMembership(
                tier = MembershipTier.FREE,
                skuId = "",
                theme = EliteTheme.CLASSIC,
                purchaseToken = "",
                isPreview = false
            )
            userPreferences.saveAppIcon(AppLauncherIcon.DEFAULT)
            refreshSessionHistory()
            onWidgetRefresh(false)
            syncConnectedAccountInternal(explicitDowngrade = true)
        }
    }

    fun selectEliteTheme(theme: EliteTheme) {
        updateUiState { current ->
            current.copy(preferences = current.preferences.copy(eliteTheme = theme))
        }
        viewModelScope.launch {
            userPreferences.saveEliteTheme(theme)
            onWidgetRefresh(false)
            syncConnectedAccountInternal(explicitDowngrade = false)
        }
    }

    fun onGoogleAccountSelected(rawEmail: String) {
        val cleanEmail = rawEmail.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains('@')) return
        val account = ConnectedGoogleAccount(
            email = cleanEmail,
            displayName = ConnectedGoogleAccount.deriveDisplayName(cleanEmail),
            connectedAtEpochMs = nowProvider()
        )
        // Switching accounts: start a clean identity so the two users are not merged.
        val previousEmail = _uiState.value.preferences.connectedAccount?.email
        if (previousEmail != null && !previousEmail.equals(cleanEmail, ignoreCase = true)) {
            PostHog.reset()
        }
        updateUiState { current ->
            current.copy(
                preferences = current.preferences.copy(
                    connectedAccount = account,
                    googlePromptDismissed = true
                )
            )
        }
        viewModelScope.launch {
            if (cachedLocalAccountSalt == null) {
                cachedLocalAccountSalt = runCatching { userPreferences.getOrCreateLocalAccountSalt() }.getOrDefault("local")
            }
            identifyAccount(account, _uiState.value.preferences.membershipTier)
            if (!cleanEmail.equals(previousEmail, ignoreCase = true)) {
                PostHog.capture(event = "google_account_connected")
            }
            userPreferences.saveConnectedAccount(account)
            userPreferences.setGooglePromptDismissed(true)
            syncConnectedAccountInternal(explicitDowngrade = false)
        }
    }

    fun currentObfuscatedAccountId(): String? {
        val account = _uiState.value.preferences.connectedAccount ?: return null
        val repo = accountRepository ?: return null
        val salt = cachedLocalAccountSalt ?: return null
        return repo.buildTokenHash(salt, account.email)
    }

    /** Identifies by the account's salted hash, never by email or name. */
    private fun identifyAccount(account: ConnectedGoogleAccount, tier: MembershipTier) {
        val repo = accountRepository ?: return
        val salt = cachedLocalAccountSalt ?: return
        PostHog.identify(
            distinctId = repo.buildTokenHash(salt, account.email),
            userProperties = mapOf("membership_tier" to tier.name)
        )
    }

    fun dismissGoogleConnectPrompt() {
        updateUiState { current ->
            current.copy(preferences = current.preferences.copy(googlePromptDismissed = true))
        }
        viewModelScope.launch {
            userPreferences.setGooglePromptDismissed(true)
        }
    }

    fun syncConnectedAccountNow() {
        viewModelScope.launch {
            syncConnectedAccountInternal(explicitDowngrade = false)
        }
    }

    fun deleteConnectedAccount() {
        val currentAccount = _uiState.value.preferences.connectedAccount
        // Captured before reset so it is attributed to the account being removed.
        if (currentAccount != null) {
            PostHog.capture(event = "google_account_deleted")
        }
        PostHog.reset()
        updateUiState { current ->
            current.copy(
                preferences = current.preferences.copy(
                    connectedAccount = null,
                    membershipTier = MembershipTier.FREE,
                    activeSkuId = "",
                    activePurchaseToken = "",
                    isPreviewMembership = false,
                    eliteTheme = EliteTheme.CLASSIC
                )
            )
        }
        viewModelScope.launch {
            if (currentAccount != null && accountRepository != null) {
                val salt = runCatching { userPreferences.getOrCreateLocalAccountSalt() }.getOrDefault("local")
                runCatching { accountRepository.deleteFromCloud(currentAccount, salt) }
            }
            userPreferences.saveConnectedAccount(null)
            userPreferences.saveMembership(MembershipTier.FREE, "", EliteTheme.CLASSIC)
            refreshSessionHistory()
            onWidgetRefresh(false)
        }
    }

    fun addCustomDockGame(packageName: String, label: String): Boolean {
        val cleanPkg = packageName.trim()
        val cleanLabel = label.trim().ifBlank { cleanPkg }
        if (cleanPkg.isBlank()) return false
        val currentPrefs = _uiState.value.preferences
        val existing = currentPrefs.customDockGames
        if (existing.any { it.packageName == cleanPkg }) return true
        val limit = ProPolicy.customGameLimit(currentPrefs.membershipTier)
        if (existing.size >= limit) {
            openUpgradeSheet(source = "custom_game_limit")
            return false
        }
        val updated = existing + CustomDockGame(
            packageName = cleanPkg,
            label = cleanLabel,
            addedAtEpochMs = nowProvider()
        )
        PostHog.capture(
            event = "custom_game_added",
            properties = mapOf("custom_game_count" to updated.size)
        )
        updateUiState { current ->
            current.copy(preferences = current.preferences.copy(customDockGames = updated))
        }
        viewModelScope.launch {
            userPreferences.saveCustomDockGames(updated)
            onWidgetRefresh(false)
        }
        return true
    }

    fun removeCustomDockGame(packageName: String) {
        val updated = _uiState.value.preferences.customDockGames.filterNot { it.packageName == packageName }
        updateUiState { current ->
            current.copy(preferences = current.preferences.copy(customDockGames = updated))
        }
        viewModelScope.launch {
            userPreferences.saveCustomDockGames(updated)
            onWidgetRefresh(false)
        }
    }

    fun prepareCustomGameLaunchSession(customGame: CustomDockGame): ActiveGameSession {
        val hardware = _uiState.value.hardwareScan
        val mode = resolvePreferredModeForGame(customGame.syntheticGameId)
        val session = ActiveGameSession(
            gameId = customGame.syntheticGameId,
            gameTitle = customGame.label,
            packageName = customGame.packageName,
            mode = mode,
            targetFps = null,
            targetFpsByMode = emptyMap(),
            startedAtEpochMs = nowProvider(),
            startedTempCelsius = hardware?.battery?.temperatureCelsius
        )
        PostHog.capture(
            event = "game_session_started",
            properties = mapOf(
                "game_id" to SessionAnalytics.gameId(session.gameId),
                "comfort_mode" to mode.name,
                "is_custom_game" to true
            )
        )
        updateUiState { current ->
            current.copy(
                preferences = current.preferences.copy(
                    activeSession = session,
                    lastThermalSummary = null,
                    savedModeByGameId = current.preferences.savedModeByGameId + (customGame.syntheticGameId to mode)
                )
            )
        }
        viewModelScope.launch {
            userPreferences.startActiveGameSession(session)
            onWidgetRefresh(false)
        }
        return session
    }

    private suspend fun syncConnectedAccountInternal(explicitDowngrade: Boolean) {
        val repo = accountRepository ?: return
        val prefs = _uiState.value.preferences
        val account = prefs.connectedAccount ?: return
        updateUiState { it.copy(isAccountSyncing = true) }
        val salt = cachedLocalAccountSalt
            ?: runCatching { userPreferences.getOrCreateLocalAccountSalt() }.getOrDefault("local")
                .also { cachedLocalAccountSalt = it }
        val isLocalPreviewOnly = prefs.isPreviewMembership && prefs.activePurchaseToken.isBlank()
        val syncTier = if (isLocalPreviewOnly) MembershipTier.FREE else prefs.membershipTier
        val syncSku = if (isLocalPreviewOnly) "" else prefs.activeSkuId
        val syncToken = if (isLocalPreviewOnly) "" else prefs.activePurchaseToken
        val syncModesJson = runCatching {
            Json.encodeToString(
                MapSerializer(String.serializer(), ComfortMode.serializer()),
                prefs.savedModeByGameId
            )
        }.getOrDefault("{}")
        val syncCustomGamesJson = runCatching {
            Json.encodeToString(
                ListSerializer(CustomDockGame.serializer()),
                prefs.customDockGames
            )
        }.getOrDefault("[]")
        val response = runCatching {
            repo.syncWithCloud(
                account = account,
                localSalt = salt,
                tier = syncTier,
                activeSku = syncSku,
                eliteTheme = if (isLocalPreviewOnly) EliteTheme.CLASSIC else prefs.eliteTheme,
                appIcon = if (isLocalPreviewOnly) AppLauncherIcon.DEFAULT.name else prefs.appIcon.name,
                purchaseToken = syncToken,
                explicitDowngrade = explicitDowngrade,
                savedModesJson = syncModesJson,
                customGamesJson = syncCustomGamesJson
            )
        }.getOrNull()
        if (response != null) {
            val cloudTier = runCatching { MembershipTier.valueOf(response.tier) }.getOrDefault(MembershipTier.FREE)
            val cloudTheme = runCatching { EliteTheme.valueOf(response.eliteTheme) }.getOrDefault(EliteTheme.CLASSIC)
            val updatedAccount = account.copy(
                displayName = response.displayName.ifBlank { account.displayName },
                lastSyncedEpochMs = response.updatedAt.takeIf { it > 0L } ?: nowProvider(),
                welcomeReceiptId = response.welcomeReceiptId ?: account.welcomeReceiptId
            )
            userPreferences.saveConnectedAccount(updatedAccount)

            val preserveLocalPreview = isLocalPreviewOnly && allowClosedTestPreview && !response.purchaseVerified
            val resolvedTier = if (preserveLocalPreview) prefs.membershipTier else cloudTier
            val resolvedSku = if (preserveLocalPreview) prefs.activeSkuId else response.activeSku
            val resolvedTheme = if (preserveLocalPreview) prefs.eliteTheme else cloudTheme
            val cloudIcon = runCatching { AppLauncherIcon.valueOf(response.appIcon) }.getOrDefault(AppLauncherIcon.DEFAULT)
            val resolvedIcon = if (preserveLocalPreview) {
                AppLauncherIcon.coerceForTier(prefs.appIcon, resolvedTier)
            } else {
                AppLauncherIcon.coerceForTier(cloudIcon, resolvedTier)
            }
            val resolvedIsPreview = preserveLocalPreview
            val resolvedToken = if (resolvedTier == MembershipTier.FREE || resolvedIsPreview) "" else prefs.activePurchaseToken

            val restoredModes = if (prefs.savedModeByGameId.isEmpty() && response.savedModesJson.isNotBlank() && response.savedModesJson != "{}") {
                runCatching {
                    Json { ignoreUnknownKeys = true }.decodeFromString(
                        MapSerializer(String.serializer(), ComfortMode.serializer()),
                        response.savedModesJson
                    )
                }.getOrDefault(emptyMap())
            } else {
                prefs.savedModeByGameId
            }
            val restoredCustomGames = if (prefs.customDockGames.isEmpty() && response.customGamesJson.isNotBlank() && response.customGamesJson != "[]") {
                runCatching {
                    Json { ignoreUnknownKeys = true }.decodeFromString(
                        ListSerializer(CustomDockGame.serializer()),
                        response.customGamesJson
                    )
                }.getOrDefault(emptyList())
            } else {
                prefs.customDockGames
            }
            if (restoredModes != prefs.savedModeByGameId) {
                userPreferences.saveSavedModesMap(restoredModes)
            }
            if (restoredCustomGames != prefs.customDockGames) {
                userPreferences.saveCustomDockGames(restoredCustomGames)
            }
            if (resolvedIcon != prefs.appIcon) {
                userPreferences.saveAppIcon(resolvedIcon)
            }

            if (
                resolvedTier != prefs.membershipTier ||
                resolvedTheme != prefs.eliteTheme ||
                resolvedIsPreview != prefs.isPreviewMembership ||
                resolvedToken != prefs.activePurchaseToken
            ) {
                userPreferences.saveMembership(
                    tier = resolvedTier,
                    skuId = resolvedSku,
                    theme = resolvedTheme,
                    purchaseToken = resolvedToken,
                    isPreview = resolvedIsPreview
                )
            }
            updateUiState { current ->
                current.copy(
                    isAccountSyncing = false,
                    preferences = current.preferences.copy(
                        connectedAccount = updatedAccount,
                        membershipTier = resolvedTier,
                        activeSkuId = resolvedSku,
                        activePurchaseToken = resolvedToken,
                        isPreviewMembership = resolvedIsPreview,
                        eliteTheme = resolvedTheme,
                        appIcon = resolvedIcon,
                        savedModeByGameId = restoredModes,
                        customDockGames = restoredCustomGames
                    )
                )
            }
            // Refresh the tier only if this account is still the identified one (not reset meanwhile).
            if (PostHog.distinctId() == repo.buildTokenHash(salt, account.email)) {
                identifyAccount(account, resolvedTier)
            }
            PostHog.logger.info(
                "account sync completed",
                mapOf("membership_tier" to resolvedTier.name, "explicit_downgrade" to explicitDowngrade)
            )
            refreshSessionHistory()
        } else {
            PostHog.logger.warn("account sync failed", mapOf("explicit_downgrade" to explicitDowngrade))
            updateUiState { it.copy(isAccountSyncing = false) }
        }
    }

    fun reconcileOnResume() {
        val bgAt = backgroundedAtMs
        backgroundedAtMs = null
        viewModelScope.launch {
            runCatching { userPreferences.reconcileFromCockpitSync() }
            refreshSessionHistory()
            val activeSession = _uiState.value.preferences.activeSession
            val shouldPrompt = SessionReportLogic.shouldPromptEnd(
                session = activeSession,
                nowMs = nowProvider(),
                backgroundedAtMs = bgAt
            )
            if (shouldPrompt) {
                updateUiState { it.copy(showSessionEndPrompt = true) }
            }
            refreshDndStatus()
            if (!_uiState.value.isLoading) {
                refreshHardwareAndStatus()
            }
        }
    }

    fun refreshHardwareAndStatus(alsoRefreshWidget: Boolean = false) {
        viewModelScope.launch {
            val hardware = hardwareScanner.scan()
            val catalog = _uiState.value.catalog
            val classification = catalog?.let { profileResolver.classifyDevice(it, hardware) }
            val installedMap = catalog?.let { scanInstalledGames(it) } ?: emptyMap()
            val dndStatus = dndController.readStatus()
            val beastDiag = beastDiagnosticScanner?.let { scanner ->
                runCatching { scanner.scan(existingHardware = hardware) }.getOrNull()
            }

            updateUiState {
                it.copy(
                    hardwareScan = hardware,
                    classification = classification ?: it.classification,
                    installedPackageByGameId = if (catalog != null) installedMap else it.installedPackageByGameId,
                    dndStatus = dndStatus,
                    beastDiagnostics = beastDiag ?: it.beastDiagnostics
                )
            }
            if (alsoRefreshWidget) {
                onWidgetRefresh(false)
            }
        }
    }

    fun refreshDndStatus() {
        val status = dndController.readStatus()
        updateUiState { it.copy(dndStatus = status) }
        if (!status.isDndEnabled && _uiState.value.preferences.dndEnabledByFrameSafe) {
            viewModelScope.launch {
                userPreferences.setDndEnabledByFrameSafe(false)
            }
        }
    }

    fun selectTab(tab: BottomNavTab) {
        updateUiState { it.copy(selectedTab = tab, selectedGameId = null) }
    }

    fun defaultModeForHardware(hw: HardwareScanResult? = _uiState.value.hardwareScan): ComfortMode {
        return if (hw?.preFlight?.recommendCoolMode == true || hw?.preFlight?.hasHeatWarning == true) {
            ComfortMode.COOL_BATTERY
        } else {
            ComfortMode.BALANCED
        }
    }

    fun resolvePreferredModeForGame(gameId: String): ComfortMode {
        val prefs = _uiState.value.preferences
        if (prefs.activeSession?.gameId == gameId) {
            return prefs.activeSession.mode
        }
        return prefs.savedModeByGameId[gameId] ?: defaultModeForHardware()
    }

    fun openGame(gameId: String, modeOverride: ComfortMode? = null) {
        PostHog.capture(
            event = "game_profile_opened",
            properties = mapOf("game_id" to SessionAnalytics.gameId(gameId))
        )
        val initialMode = modeOverride ?: resolvePreferredModeForGame(gameId)
        updateUiState {
            it.copy(
                selectedTab = BottomNavTab.GAMES,
                selectedGameId = gameId,
                selectedMode = initialMode,
                dndStatus = dndController.readStatus(),
                communityVote = CommunityVoteUiState(isLoadingSummary = true)
            )
        }
        if (modeOverride != null) {
            viewModelScope.launch {
                userPreferences.saveGameMode(gameId, modeOverride)
                onWidgetRefresh(false)
            }
        }
        loadCommunityVotesForSelectedProfile()
    }

    fun closeGame() {
        updateUiState {
            it.copy(
                selectedGameId = null,
                communityVote = CommunityVoteUiState()
            )
        }
    }

    fun selectComfortMode(mode: ComfortMode) {
        val activeGameId = _uiState.value.selectedGameId
        if (activeGameId != null && mode != _uiState.value.selectedMode) {
            SessionAnalytics.comfortModeSelected(activeGameId, mode, source = "game_profile")
        }
        updateUiState {
            val updatedActive = it.preferences.activeSession?.let { session ->
                if (session.gameId == activeGameId) session.withMode(mode) else session
            }
            it.copy(
                selectedMode = mode,
                preferences = it.preferences.copy(
                    savedModeByGameId = if (activeGameId != null) {
                        it.preferences.savedModeByGameId + (activeGameId to mode)
                    } else {
                        it.preferences.savedModeByGameId
                    },
                    activeSession = updatedActive
                ),
                communityVote = CommunityVoteUiState(isLoadingSummary = true)
            )
        }
        if (activeGameId != null) {
            viewModelScope.launch {
                userPreferences.saveGameMode(activeGameId, mode)
                onWidgetRefresh(false)
            }
        }
        loadCommunityVotesForSelectedProfile()
    }

    fun cycleModeForInstalledGame(gameId: String): ActiveGameSession? {
        val current = resolvePreferredModeForGame(gameId)
        val next = when (current) {
            ComfortMode.COOL_BATTERY -> ComfortMode.BALANCED
            ComfortMode.BALANCED -> ComfortMode.MAX_STABLE
            ComfortMode.MAX_STABLE -> ComfortMode.COOL_BATTERY
        }
        SessionAnalytics.comfortModeSelected(gameId, next, source = "games_list")
        var updatedActiveSession: ActiveGameSession? = null
        updateUiState { state ->
            val maybeSession = state.preferences.activeSession?.let { session ->
                if (session.gameId == gameId) session.withMode(next).also { updatedActiveSession = it }
                else session
            }
            state.copy(
                preferences = state.preferences.copy(
                    savedModeByGameId = state.preferences.savedModeByGameId + (gameId to next),
                    activeSession = maybeSession
                )
            )
        }
        viewModelScope.launch {
            userPreferences.saveGameMode(gameId, next)
            onWidgetRefresh(false)
        }
        return updatedActiveSession
    }

    /**
     * Builds and persists an [ActiveGameSession] right as the user launches a game via FpsPal,
     * precomputing target FPS across all 3 modes so status-bar notification mode switches work
     * instantaneously in the background.
     */
    fun prepareGameLaunchSession(
        gameId: String,
        modeOverride: ComfortMode? = null
    ): ActiveGameSession? {
        val state = _uiState.value
        val catalog = state.catalog ?: return null
        val hardware = state.hardwareScan
        val game = catalog.games.firstOrNull { it.id == gameId } ?: return null
        val installedPkg = state.installedPackageByGameId[gameId] ?: return null

        val chosenMode = modeOverride ?: resolvePreferredModeForGame(gameId)
        val resolvedByMode = if (hardware != null) {
            ComfortMode.entries.mapNotNull { m ->
                profileResolver.resolveForGame(catalog, game, hardware, m)?.let { m to it }
            }.toMap()
        } else {
            emptyMap()
        }
        val fpsByMode = resolvedByMode.mapValues { (_, res) -> res.effectiveTargetFps }
        val profileIdsByMode = resolvedByMode.mapValues { (_, res) -> res.profile.profileId }
        val chosenResolved = resolvedByMode[chosenMode]
        val socKey = if (hardware != null && chosenResolved != null) {
            DeviceVoteBucketer.resolveSocKey(hardware, chosenResolved.classification)
        } else {
            null
        }

        val session = ActiveGameSession(
            gameId = game.id,
            gameTitle = game.title,
            packageName = installedPkg,
            mode = chosenMode,
            targetFps = fpsByMode[chosenMode],
            targetFpsByMode = fpsByMode,
            startedAtEpochMs = nowProvider(),
            startedTempCelsius = hardware?.battery?.temperatureCelsius,
            profileId = profileIdsByMode[chosenMode],
            profileIdsByMode = profileIdsByMode,
            socKey = socKey,
            effectiveTier = chosenResolved?.classification?.effectiveTier
        )
        PostHog.capture(
            event = "game_session_started",
            properties = buildMap<String, Any> {
                put("game_id", game.id)
                put("comfort_mode", chosenMode.name)
                put("is_custom_game", false)
                session.targetFps?.let { put("target_fps", it) }
            }
        )

        updateUiState { current ->
            val updatedRecent = CockpitLogic.recordRecentGame(
                existingRecentIds = current.preferences.recentGameIds,
                launchedGameId = game.id
            )
            current.copy(
                selectedMode = if (current.selectedGameId == game.id) chosenMode else current.selectedMode,
                preferences = current.preferences.copy(
                    activeSession = session,
                    lastThermalSummary = null,
                    recentGameIds = updatedRecent,
                    savedModeByGameId = current.preferences.savedModeByGameId + (game.id to chosenMode)
                )
            )
        }

        viewModelScope.launch {
            userPreferences.startActiveGameSession(session)
            onWidgetRefresh(false)
        }
        return session
    }

    fun switchActiveSessionMode(mode: ComfortMode): ActiveGameSession? {
        val currentSession = _uiState.value.preferences.activeSession ?: return null
        val updated = currentSession.withMode(mode)
        if (mode != currentSession.mode) {
            SessionAnalytics.comfortModeSelected(updated.gameId, mode, source = "active_session")
        }
        updateUiState { state ->
            state.copy(
                selectedMode = if (state.selectedGameId == updated.gameId) mode else state.selectedMode,
                preferences = state.preferences.copy(
                    activeSession = updated,
                    savedModeByGameId = state.preferences.savedModeByGameId + (updated.gameId to mode)
                )
            )
        }
        viewModelScope.launch {
            userPreferences.saveGameMode(updated.gameId, mode)
            onWidgetRefresh(false)
        }
        return updated
    }

    fun endActiveSession() {
        val currentSession = _uiState.value.preferences.activeSession
        val fallbackTemp = _uiState.value.hardwareScan?.battery?.temperatureCelsius
        val dndWasByApp = _uiState.value.preferences.dndEnabledByFrameSafe
        if (dndWasByApp) {
            dndController.setDndEnabled(false)
        }
        val newDndStatus = dndController.readStatus()
        updateUiState { state ->
            state.copy(
                dndStatus = newDndStatus,
                showSessionEndPrompt = false,
                preferences = state.preferences.copy(
                    activeSession = null,
                    dndEnabledByFrameSafe = false
                )
            )
        }
        viewModelScope.launch {
            val liveTemp = runCatching { hardwareScanner.scan().battery.temperatureCelsius }.getOrNull()
                ?: fallbackTemp
            val summary = currentSession?.let {
                SessionReportLogic.buildReport(
                    session = it,
                    nowMs = nowProvider(),
                    endTempCelsius = liveTemp
                )
            }
            userPreferences.clearActiveGameSession()
            if (summary != null) {
                SessionAnalytics.sessionEnded(summary, source = "app")
                userPreferences.saveLastThermalSummary(summary)
                withContext(ioDispatcher) {
                    sessionHistoryStore.upsert(summary)
                }
                refreshSessionHistory()
                updateUiState { state ->
                    if (state.preferences.activeSession == null) {
                        state.copy(preferences = state.preferences.copy(lastThermalSummary = summary))
                    } else {
                        state
                    }
                }
            }
            if (dndWasByApp) {
                userPreferences.setDndEnabledByFrameSafe(false)
            }
            onWidgetRefresh(false)
        }
    }

    fun voteCompletedSession(choice: VoteChoice) {
        val state = _uiState.value
        val summary = state.preferences.lastThermalSummary ?: return
        val hardware = state.hardwareScan
        val catalog = state.catalog

        val profileId: String
        val socKey: String
        val tier: ComfortTier

        if (summary.profileId != null && summary.socKey != null && summary.effectiveTier != null) {
            profileId = summary.profileId
            socKey = summary.socKey
            tier = summary.effectiveTier
        } else {
            val hw = hardware ?: return
            val cat = catalog ?: return
            val resolved = profileResolver.resolveForGameId(cat, summary.gameId, hw, summary.mode)
                ?: return
            profileId = resolved.profile.profileId
            socKey = DeviceVoteBucketer.resolveSocKey(hw, resolved.classification)
            tier = resolved.classification.effectiveTier
        }

        val updatedSummary = summary.copy(
            profileId = profileId,
            socKey = socKey,
            effectiveTier = tier,
            votedChoice = choice
        )
        updateUiState { current ->
            current.copy(
                preferences = current.preferences.copy(lastThermalSummary = updatedSummary)
            )
        }

        viewModelScope.launch {
            userPreferences.saveLastThermalSummary(updatedSummary)
            withContext(ioDispatcher) {
                sessionHistoryStore.upsert(updatedSummary)
            }
            refreshSessionHistory()
            val outcome = communityVoteRepository.castVote(
                profileId = profileId,
                socKey = socKey,
                tier = tier,
                vote = choice,
                appVersion = BuildConfig.VERSION_NAME
            )
            captureCommunityVote(summary.gameId, profileId, choice, outcome, source = "session_report")
        }
    }

    fun dismissLastThermalSummary() {
        updateUiState { current ->
            current.copy(preferences = current.preferences.copy(lastThermalSummary = null))
        }
        viewModelScope.launch {
            userPreferences.saveLastThermalSummary(null)
        }
    }

    fun dismissWidgetPromo() {
        updateUiState {
            it.copy(preferences = it.preferences.copy(widgetPromoDismissed = true))
        }
        viewModelScope.launch {
            userPreferences.setWidgetPromoDismissed(true)
        }
    }

    fun openFeedbackSheet(
        initialCategory: FeedbackCategory = FeedbackCategory.IDEA,
        contextGameId: String? = null,
        contextGameTitle: String? = null
    ) {
        updateUiState {
            it.copy(
                feedbackSheet = FeedbackSheetUiState(
                    isOpen = true,
                    initialCategory = initialCategory,
                    contextGameId = contextGameId,
                    contextGameTitle = contextGameTitle,
                    isSubmitting = false,
                    showTooShortError = false
                )
            )
        }
    }

    fun dismissFeedbackSheet() {
        updateUiState {
            it.copy(feedbackSheet = FeedbackSheetUiState(isOpen = false))
        }
    }

    fun consumeFeedbackToast() {
        updateUiState { it.copy(feedbackToast = null) }
    }

    fun submitFeedback(
        category: FeedbackCategory,
        message: String,
        languageCode: String
    ) {
        val state = _uiState.value
        if (state.feedbackSheet.isSubmitting) return

        val hw = state.hardwareScan
        val cls = state.classification
        val socKey = if (hw != null && cls != null) {
            DeviceVoteBucketer.resolveSocKey(hw, cls)
        } else {
            ""
        }
        val tierName = cls?.effectiveTier?.name.orEmpty()
        val deviceModel = hw?.identity?.displayTitle.orEmpty()
        val gameId = state.feedbackSheet.contextGameId.orEmpty()

        updateUiState {
            it.copy(
                feedbackSheet = it.feedbackSheet.copy(
                    isSubmitting = true,
                    showTooShortError = false
                )
            )
        }

        viewModelScope.launch {
            val outcome = feedbackRepository.submit(
                category = category,
                rawMessage = message,
                gameId = gameId,
                socKey = socKey,
                tier = tierName,
                deviceModel = deviceModel,
                appVersion = BuildConfig.VERSION_NAME,
                locale = languageCode
            )

            when (outcome) {
                is FeedbackSubmitOutcome.Sent -> {
                    captureFeedbackSubmitted(category, gameId, queuedOffline = false)
                    updateUiState {
                        it.copy(
                            feedbackSheet = FeedbackSheetUiState(isOpen = false),
                            feedbackToast = FeedbackToastEvent.SENT_ONLINE
                        )
                    }
                }

                FeedbackSubmitOutcome.QueuedOffline -> {
                    captureFeedbackSubmitted(category, gameId, queuedOffline = true)
                    updateUiState {
                        it.copy(
                            feedbackSheet = FeedbackSheetUiState(isOpen = false),
                            feedbackToast = FeedbackToastEvent.QUEUED_OFFLINE
                        )
                    }
                }

                FeedbackSubmitOutcome.TooShort -> {
                    updateUiState {
                        it.copy(
                            feedbackSheet = it.feedbackSheet.copy(
                                isSubmitting = false,
                                showTooShortError = true
                            )
                        )
                    }
                }
            }
        }
    }

    fun submitProfileVote(choice: VoteChoice) {
        val state = _uiState.value
        val resolved = state.resolvedSelectedGame ?: return
        val hardware = state.hardwareScan ?: return
        if (state.communityVote.isSubmitting) return

        val profileId = resolved.profile.profileId
        val socKey = DeviceVoteBucketer.resolveSocKey(hardware, resolved.classification)
        val tier = resolved.classification.effectiveTier

        updateUiState {
            it.copy(
                communityVote = it.communityVote.copy(
                    isSubmitting = true,
                    userVote = choice
                )
            )
        }

        viewModelScope.launch {
            val outcome = communityVoteRepository.castVote(
                profileId = profileId,
                socKey = socKey,
                tier = tier,
                vote = choice,
                appVersion = BuildConfig.VERSION_NAME
            )
            captureCommunityVote(resolved.game.id, profileId, choice, outcome, source = "game_profile")
            val currentResolved = _uiState.value.resolvedSelectedGame
            if (currentResolved?.profile?.profileId == profileId) {
                updateUiState { current ->
                    when (outcome) {
                        is VoteSubmitOutcome.Synced -> current.copy(
                            communityVote = CommunityVoteUiState(
                                isLoadingSummary = false,
                                isSubmitting = false,
                                summary = outcome.summary,
                                userVote = outcome.selectedVote,
                                isQueuedOffline = false
                            )
                        )

                        is VoteSubmitOutcome.QueuedOffline -> current.copy(
                            communityVote = CommunityVoteUiState(
                                isLoadingSummary = false,
                                isSubmitting = false,
                                summary = outcome.optimisticSummary,
                                userVote = outcome.selectedVote,
                                isQueuedOffline = true
                            )
                        )
                    }
                }
            }
        }
    }

    private fun captureCommunityVote(
        gameId: String,
        profileId: String,
        choice: VoteChoice,
        outcome: VoteSubmitOutcome,
        source: String
    ) {
        PostHog.capture(
            event = "community_vote_submitted",
            properties = mapOf(
                "game_id" to SessionAnalytics.gameId(gameId),
                "profile_id" to profileId,
                "vote_choice" to choice.name,
                "queued_offline" to (outcome is VoteSubmitOutcome.QueuedOffline),
                "source" to source
            )
        )
    }

    /** The message text is user-entered and is never sent to PostHog. */
    private fun captureFeedbackSubmitted(category: FeedbackCategory, gameId: String, queuedOffline: Boolean) {
        PostHog.capture(
            event = "feedback_submitted",
            properties = buildMap<String, Any> {
                put("category", category.name)
                put("queued_offline", queuedOffline)
                if (gameId.isNotBlank()) put("game_id", SessionAnalytics.gameId(gameId))
            }
        )
    }

    private fun loadCommunityVotesForSelectedProfile() {
        val state = _uiState.value
        val resolved = state.resolvedSelectedGame ?: return
        val hardware = state.hardwareScan ?: return

        val profileId = resolved.profile.profileId
        val socKey = DeviceVoteBucketer.resolveSocKey(hardware, resolved.classification)
        val tier = resolved.classification.effectiveTier
        val entryKey = DeviceVoteBucketer.voteEntryKey(profileId, socKey)
        val savedChoice = state.preferences.recordedVotes[entryKey]

        updateUiState {
            it.copy(
                communityVote = CommunityVoteUiState(
                    isLoadingSummary = true,
                    userVote = savedChoice
                )
            )
        }

        viewModelScope.launch {
            runCatching { communityVoteRepository.flushPendingVotes(BuildConfig.VERSION_NAME) }
            val summary = communityVoteRepository.loadSummary(profileId, socKey, tier)
            val currentResolved = _uiState.value.resolvedSelectedGame
            if (currentResolved?.profile?.profileId == profileId) {
                val latestChoice = _uiState.value.preferences.recordedVotes[entryKey] ?: savedChoice
                updateUiState {
                    it.copy(
                        communityVote = CommunityVoteUiState(
                            isLoadingSummary = false,
                            isSubmitting = false,
                            summary = summary,
                            userVote = latestChoice,
                            isQueuedOffline = false
                        )
                    )
                }
            }
        }
    }

    fun toggleChecklistItem(profileId: String, settingKey: String) {
        viewModelScope.launch {
            userPreferences.toggleRecipeItem(profileId, settingKey)
        }
    }

    fun markAllChecklistItems(profileId: String, settingKeys: List<String>) {
        val currentChecked = _uiState.value.preferences.checkedRecipeEntries
        val missing = settingKeys.filterNot { key ->
            com.huseyindev.framesafe.data.prefs.RecipeChecklistCodec.isChecked(
                checkedEntries = currentChecked,
                profileId = profileId,
                settingKey = key
            )
        }
        if (missing.isEmpty()) return
        viewModelScope.launch {
            missing.forEach { key ->
                userPreferences.toggleRecipeItem(profileId, key)
            }
        }
    }

    fun clearChecklist(profileId: String) {
        viewModelScope.launch {
            userPreferences.clearRecipeChecklist(profileId)
        }
    }

    /**
     * Toggles DND if permission is granted.
     * Returns `true` if applied, `false` if the UI should redirect the user to DND policy settings.
     */
    fun toggleDnd(enable: Boolean): Boolean {
        val applied = dndController.setDndEnabled(enable)
        val status = dndController.readStatus()
        updateUiState { it.copy(dndStatus = status) }
        if (applied) {
            viewModelScope.launch {
                userPreferences.setDndEnabledByFrameSafe(enable)
                onWidgetRefresh(false)
            }
        }
        return applied
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            userPreferences.setLanguage(language)
            onWidgetRefresh(false)
        }
    }

    /** Logs updates and failures only; fixed reason strings stay readable after minification. */
    private fun logCatalogCheck(result: CatalogUpdateResult, force: Boolean) {
        val failureReason = when (result) {
            is CatalogUpdateResult.Updated -> {
                PostHog.logger.info(
                    "catalog updated",
                    mapOf("catalog_version" to result.catalog.catalogVersion, "forced" to force)
                )
                return
            }
            is CatalogUpdateResult.IncompatibleSchema -> "incompatible_schema"
            is CatalogUpdateResult.ChecksumMismatch -> "checksum_mismatch"
            is CatalogUpdateResult.InvalidPayload -> "invalid_payload"
            is CatalogUpdateResult.NetworkError -> "network_error"
            else -> return
        }
        PostHog.logger.warn("catalog update failed", mapOf("reason" to failureReason, "forced" to force))
    }

    fun checkForCatalogUpdates(force: Boolean) {
        val currentCatalog = _uiState.value.catalog ?: return
        if (_uiState.value.updateState is CatalogUpdateUiState.Checking) return

        viewModelScope.launch {
            if (force) {
                updateUiState { it.copy(updateState = CatalogUpdateUiState.Checking) }
            }

            val lastCheck = _uiState.value.preferences.lastCatalogCheckEpochMs
            val result = catalogRepository.checkAndUpdate(
                currentCatalog = currentCatalog,
                lastCheckEpochMs = lastCheck,
                force = force
            )

            val now = System.currentTimeMillis()
            logCatalogCheck(result, force)
            when (result) {
                is CatalogUpdateResult.Updated -> {
                    userPreferences.setLastCatalogCheckEpochMs(now)
                    val hw = _uiState.value.hardwareScan
                    val newClassification = hw?.let { profileResolver.classifyDevice(result.catalog, it) }
                    val newInstalled = scanInstalledGames(result.catalog)
                    updateUiState {
                        it.copy(
                            catalog = result.catalog,
                            catalogSource = CatalogSource.CACHED_CDN,
                            classification = newClassification ?: it.classification,
                            installedPackageByGameId = newInstalled,
                            updateState = CatalogUpdateUiState.Updated(result.catalog.catalogVersion)
                        )
                    }
                    onWidgetRefresh(true)
                }

                is CatalogUpdateResult.UpToDate -> {
                    userPreferences.setLastCatalogCheckEpochMs(now)
                    updateUiState {
                        it.copy(
                            updateState = if (force) {
                                CatalogUpdateUiState.UpToDate(result.currentVersion)
                            } else {
                                CatalogUpdateUiState.Idle
                            }
                        )
                    }
                }

                is CatalogUpdateResult.Throttled -> {
                    if (force) {
                        updateUiState {
                            it.copy(updateState = CatalogUpdateUiState.UpToDate(result.currentVersion))
                        }
                    }
                }

                is CatalogUpdateResult.IncompatibleSchema -> {
                    updateUiState {
                        it.copy(
                            updateState = if (force) {
                                CatalogUpdateUiState.Failed("Schema v${result.remoteSchemaVersion} requires app update")
                            } else {
                                CatalogUpdateUiState.Idle
                            }
                        )
                    }
                }

                is CatalogUpdateResult.ChecksumMismatch -> {
                    updateUiState {
                        it.copy(
                            updateState = if (force) {
                                CatalogUpdateUiState.Failed("Checksum verification failed")
                            } else {
                                CatalogUpdateUiState.Idle
                            }
                        )
                    }
                }

                is CatalogUpdateResult.InvalidPayload -> {
                    updateUiState {
                        it.copy(
                            updateState = if (force) {
                                CatalogUpdateUiState.Failed(result.reason)
                            } else {
                                CatalogUpdateUiState.Idle
                            }
                        )
                    }
                }

                is CatalogUpdateResult.NetworkError -> {
                    updateUiState {
                        it.copy(
                            updateState = if (force) {
                                CatalogUpdateUiState.Failed(result.message)
                            } else {
                                CatalogUpdateUiState.Idle
                            }
                        )
                    }
                }
            }
        }
    }

    private suspend fun scanInstalledGames(catalog: ProfileCatalog): Map<String, String> =
        withContext(ioDispatcher) {
            buildMap {
                for (game in catalog.games) {
                    val pkg = installedGamesChecker.findInstalledPackage(game.packageNames)
                    if (pkg != null) {
                        put(game.id, pkg)
                    }
                }
            }
        }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(
                        hardwareScanner = container.hardwareScanner,
                        installedGamesChecker = container.installedGamesChecker,
                        catalogRepository = container.catalogRepository,
                        profileResolver = container.profileResolver,
                        userPreferences = container.userPreferences,
                        dndController = container.dndController,
                        communityVoteRepository = container.communityVoteRepository,
                        feedbackRepository = container.feedbackRepository,
                        onWidgetRefresh = container.widgetRefresher,
                        sessionHistoryStore = container.sessionHistoryStore,
                        beastDiagnosticScanner = container.beastDiagnosticScanner,
                        accountRepository = container.accountRepository
                    ) as T
                }
            }
    }
}
