package com.huseyindev.framesafe.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.huseyindev.framesafe.AppContainer
import com.huseyindev.framesafe.BuildConfig
import com.huseyindev.framesafe.data.catalog.CatalogRepository
import com.huseyindev.framesafe.data.catalog.CatalogSource
import com.huseyindev.framesafe.data.catalog.CatalogUpdateResult
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.hardware.HardwareScanner
import com.huseyindev.framesafe.data.hardware.InstalledGamesChecker
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.ProfileCatalog
import com.huseyindev.framesafe.data.prefs.AppLanguage
import com.huseyindev.framesafe.data.prefs.UserPreferencesRepository
import com.huseyindev.framesafe.data.prefs.UserPreferencesSnapshot
import com.huseyindev.framesafe.data.system.DndController
import com.huseyindev.framesafe.data.system.DndStatus
import com.huseyindev.framesafe.data.voting.CommunityVoteRepository
import com.huseyindev.framesafe.data.voting.DeviceVoteBucketer
import com.huseyindev.framesafe.data.voting.VoteChoice
import com.huseyindev.framesafe.data.voting.VoteSubmitOutcome
import com.huseyindev.framesafe.data.voting.VoteSummaryDto
import com.huseyindev.framesafe.domain.resolver.DeviceClassification
import com.huseyindev.framesafe.domain.resolver.ProfileResolver
import com.huseyindev.framesafe.domain.resolver.ResolvedGameProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BottomNavTab {
    GAMES,
    DEVICE_HEALTH,
    SETTINGS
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
    val preferences: UserPreferencesSnapshot = UserPreferencesSnapshot(),
    val dndStatus: DndStatus = DndStatus(),
    val updateState: CatalogUpdateUiState = CatalogUpdateUiState.Idle,
    val communityVote: CommunityVoteUiState = CommunityVoteUiState(),
    val errorMessage: String? = null
) {
    val resolvedSelectedGame: ResolvedGameProfile?
        get() {
            val cat = catalog ?: return null
            val hw = hardwareScan ?: return null
            val gameId = selectedGameId ?: return null
            return ProfileResolver().resolveForGameId(cat, gameId, hw, selectedMode)
        }
}

class MainViewModel(
    private val hardwareScanner: HardwareScanner,
    private val installedGamesChecker: InstalledGamesChecker,
    private val catalogRepository: CatalogRepository,
    private val profileResolver: ProfileResolver,
    private val userPreferences: UserPreferencesRepository,
    private val dndController: DndController,
    private val communityVoteRepository: CommunityVoteRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FrameSafeUiState())
    val uiState: StateFlow<FrameSafeUiState> = _uiState.asStateFlow()

    init {
        observePreferences()
        bootstrap()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            userPreferences.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
    }

    private fun bootstrap() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val hardwareDeferred = async { hardwareScanner.scan() }
                val catalogDeferred = async { catalogRepository.loadOfflineFirst() }
                val prefs = userPreferences.preferencesFlow.first()

                val hardware = hardwareDeferred.await()
                val loadedCatalog = catalogDeferred.await()
                val classification = profileResolver.classifyDevice(loadedCatalog.catalog, hardware)
                val installedMap = scanInstalledGames(loadedCatalog.catalog)
                val dndStatus = dndController.readStatus()

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hardwareScan = hardware,
                        catalog = loadedCatalog.catalog,
                        catalogSource = loadedCatalog.source,
                        classification = classification,
                        installedPackageByGameId = installedMap,
                        preferences = prefs,
                        dndStatus = dndStatus
                    )
                }

                // Silent 24h-throttled CDN catalog check & pending offline vote flush in background
                checkForCatalogUpdates(force = false)
                launch {
                    runCatching {
                        communityVoteRepository.flushPendingVotes(BuildConfig.VERSION_NAME)
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Initialization failed"
                    )
                }
            }
        }
    }

    fun refreshHardwareAndStatus() {
        viewModelScope.launch {
            val hardware = hardwareScanner.scan()
            val catalog = _uiState.value.catalog
            val classification = catalog?.let { profileResolver.classifyDevice(it, hardware) }
            val installedMap = catalog?.let { scanInstalledGames(it) } ?: emptyMap()
            val dndStatus = dndController.readStatus()

            _uiState.update {
                it.copy(
                    hardwareScan = hardware,
                    classification = classification ?: it.classification,
                    installedPackageByGameId = if (catalog != null) installedMap else it.installedPackageByGameId,
                    dndStatus = dndStatus
                )
            }
        }
    }

    fun refreshDndStatus() {
        val status = dndController.readStatus()
        _uiState.update { it.copy(dndStatus = status) }
        if (!status.isDndEnabled && _uiState.value.preferences.dndEnabledByFrameSafe) {
            viewModelScope.launch {
                userPreferences.setDndEnabledByFrameSafe(false)
            }
        }
    }

    fun selectTab(tab: BottomNavTab) {
        _uiState.update { it.copy(selectedTab = tab, selectedGameId = null) }
    }

    fun openGame(gameId: String) {
        val hw = _uiState.value.hardwareScan
        val defaultMode = if (hw?.preFlight?.recommendCoolMode == true || hw?.preFlight?.hasHeatWarning == true) {
            ComfortMode.COOL_BATTERY
        } else {
            ComfortMode.BALANCED
        }
        _uiState.update {
            it.copy(
                selectedGameId = gameId,
                selectedMode = defaultMode,
                dndStatus = dndController.readStatus(),
                communityVote = CommunityVoteUiState(isLoadingSummary = true)
            )
        }
        loadCommunityVotesForSelectedProfile()
    }

    fun closeGame() {
        _uiState.update {
            it.copy(
                selectedGameId = null,
                communityVote = CommunityVoteUiState()
            )
        }
    }

    fun selectComfortMode(mode: ComfortMode) {
        _uiState.update {
            it.copy(
                selectedMode = mode,
                communityVote = CommunityVoteUiState(isLoadingSummary = true)
            )
        }
        loadCommunityVotesForSelectedProfile()
    }

    fun submitProfileVote(choice: VoteChoice) {
        val state = _uiState.value
        val resolved = state.resolvedSelectedGame ?: return
        val hardware = state.hardwareScan ?: return
        if (state.communityVote.isSubmitting) return

        val profileId = resolved.profile.profileId
        val socKey = DeviceVoteBucketer.resolveSocKey(hardware, resolved.classification)
        val tier = resolved.classification.effectiveTier

        _uiState.update {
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
            // Only apply if user is still viewing the same profile
            val currentResolved = _uiState.value.resolvedSelectedGame
            if (currentResolved?.profile?.profileId == profileId) {
                _uiState.update { current ->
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

    private fun loadCommunityVotesForSelectedProfile() {
        val state = _uiState.value
        val resolved = state.resolvedSelectedGame ?: return
        val hardware = state.hardwareScan ?: return

        val profileId = resolved.profile.profileId
        val socKey = DeviceVoteBucketer.resolveSocKey(hardware, resolved.classification)
        val tier = resolved.classification.effectiveTier
        val entryKey = DeviceVoteBucketer.voteEntryKey(profileId, socKey)
        val savedChoice = state.preferences.recordedVotes[entryKey]

        _uiState.update {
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
                _uiState.update {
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
        _uiState.update { it.copy(dndStatus = status) }
        if (applied) {
            viewModelScope.launch {
                userPreferences.setDndEnabledByFrameSafe(enable)
            }
        }
        return applied
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            userPreferences.setLanguage(language)
        }
    }

    fun checkForCatalogUpdates(force: Boolean) {
        val currentCatalog = _uiState.value.catalog ?: return
        if (_uiState.value.updateState is CatalogUpdateUiState.Checking) return

        viewModelScope.launch {
            if (force) {
                _uiState.update { it.copy(updateState = CatalogUpdateUiState.Checking) }
            }

            val lastCheck = _uiState.value.preferences.lastCatalogCheckEpochMs
            val result = catalogRepository.checkAndUpdate(
                currentCatalog = currentCatalog,
                lastCheckEpochMs = lastCheck,
                force = force
            )

            val now = System.currentTimeMillis()
            when (result) {
                is CatalogUpdateResult.Updated -> {
                    userPreferences.setLastCatalogCheckEpochMs(now)
                    val hw = _uiState.value.hardwareScan
                    val newClassification = hw?.let { profileResolver.classifyDevice(result.catalog, it) }
                    val newInstalled = scanInstalledGames(result.catalog)
                    _uiState.update {
                        it.copy(
                            catalog = result.catalog,
                            catalogSource = CatalogSource.CACHED_CDN,
                            classification = newClassification ?: it.classification,
                            installedPackageByGameId = newInstalled,
                            updateState = CatalogUpdateUiState.Updated(result.catalog.catalogVersion)
                        )
                    }
                }

                is CatalogUpdateResult.UpToDate -> {
                    userPreferences.setLastCatalogCheckEpochMs(now)
                    _uiState.update {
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
                        _uiState.update {
                            it.copy(updateState = CatalogUpdateUiState.UpToDate(result.currentVersion))
                        }
                    }
                }

                is CatalogUpdateResult.IncompatibleSchema -> {
                    _uiState.update {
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
                    _uiState.update {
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
                    _uiState.update {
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
                    _uiState.update {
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
        withContext(Dispatchers.IO) {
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
                        communityVoteRepository = container.communityVoteRepository
                    ) as T
                }
            }
    }
}
