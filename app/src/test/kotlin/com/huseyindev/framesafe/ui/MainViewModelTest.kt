package com.huseyindev.framesafe.ui

import com.huseyindev.framesafe.data.catalog.CatalogHttpClient
import com.huseyindev.framesafe.data.catalog.CatalogLocalStore
import com.huseyindev.framesafe.data.catalog.CatalogRepository
import com.huseyindev.framesafe.data.feedback.FeedbackApiClient
import com.huseyindev.framesafe.data.feedback.FeedbackLocalStore
import com.huseyindev.framesafe.data.feedback.FeedbackRepository
import com.huseyindev.framesafe.data.feedback.FeedbackSubmitRequestDto
import com.huseyindev.framesafe.data.feedback.FeedbackSubmitResponseDto
import com.huseyindev.framesafe.data.feedback.PendingFeedbackEntry
import com.huseyindev.framesafe.data.hardware.BatterySnapshot
import com.huseyindev.framesafe.data.hardware.DeviceIdentity
import com.huseyindev.framesafe.data.hardware.DisplaySnapshot
import com.huseyindev.framesafe.data.hardware.GpuInfo
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.hardware.HardwareScanner
import com.huseyindev.framesafe.data.hardware.InstalledGamesLocator
import com.huseyindev.framesafe.data.hardware.MemorySnapshot
import com.huseyindev.framesafe.data.hardware.PreFlightAssessment
import com.huseyindev.framesafe.data.hardware.SocDetectionSource
import com.huseyindev.framesafe.data.hardware.SocInfo
import com.huseyindev.framesafe.data.hardware.ThermalSeverity
import com.huseyindev.framesafe.data.hardware.ThermalSnapshot
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.ComfortTier
import com.huseyindev.framesafe.data.prefs.AppLanguage
import com.huseyindev.framesafe.data.prefs.UserPreferencesSnapshot
import com.huseyindev.framesafe.data.prefs.UserPreferencesStore
import com.huseyindev.framesafe.data.session.ActiveGameSession
import com.huseyindev.framesafe.data.session.SessionThermalSummary
import com.huseyindev.framesafe.data.system.DndGateway
import com.huseyindev.framesafe.data.system.DndStatus
import com.huseyindev.framesafe.data.voting.CommunityVoteApiClient
import com.huseyindev.framesafe.data.voting.CommunityVoteLocalStore
import com.huseyindev.framesafe.data.voting.CommunityVoteRepository
import com.huseyindev.framesafe.data.voting.PendingVoteEntry
import com.huseyindev.framesafe.data.voting.VoteChoice
import com.huseyindev.framesafe.data.voting.VoteSubmitRequestDto
import com.huseyindev.framesafe.data.voting.VoteSummaryDto
import com.huseyindev.framesafe.domain.resolver.ProfileResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun sampleCatalogJson(version: String): String = """
        {
          "schemaVersion": 1,
          "catalogVersion": "$version",
          "games": [
            {
              "id": "pubg_mobile",
              "packageNames": ["com.tencent.ig"],
              "title": "PUBG Mobile",
              "genre": "Battle Royale",
              "profilesByTier": {
                "TIER_B": {
                  "cool_battery": {
                    "profileId": "pubg_b_cool",
                    "targetFps": 40,
                    "summary": { "tr": "Serin", "en": "Cool" },
                    "settings": []
                  },
                  "balanced": {
                    "profileId": "pubg_b_bal",
                    "targetFps": 60,
                    "summary": { "tr": "Dengeli", "en": "Balanced" },
                    "settings": []
                  },
                  "max_stable": {
                    "profileId": "pubg_b_max",
                    "targetFps": 60,
                    "summary": { "tr": "Maks", "en": "Max" },
                    "settings": []
                  }
                }
              }
            }
          ],
          "socCatalog": [
            {
              "id": "exynos_9820",
              "displayName": "Exynos 9820",
              "socModels": ["Exynos 9820"],
              "gpuPatterns": ["Mali-G76"],
              "tier": "TIER_B"
            }
          ]
        }
    """.trimIndent()

    private fun sampleHardware(tempCelsius: Float = 33.5f): HardwareScanResult = HardwareScanResult(
        identity = DeviceIdentity("Samsung", "samsung", "SM-G975F", "beyond2", "12", 31),
        soc = SocInfo("Exynos 9820", "Samsung", "", "", "", SocDetectionSource.BUILD_SOC_MODEL),
        gpu = GpuInfo("Mali-G76 MP12", "ARM", true),
        memory = MemorySnapshot(8L * 1024 * 1024 * 1024, 4L * 1024 * 1024 * 1024, false),
        display = DisplaySnapshot(60, listOf(60), 1080, 2280),
        battery = BatterySnapshot(85, tempCelsius, false),
        thermal = ThermalSnapshot(ThermalSeverity.NONE, 10, 0.7f),
        preFlight = PreFlightAssessment(false, false, false, false),
        scannedAtEpochMs = 1_700_000_000_000L
    )

    private class FakePreferencesStore(
        private val eventLog: MutableList<String>,
        private val writeDelayMs: Long = 50L
    ) : UserPreferencesStore, CommunityVoteLocalStore, FeedbackLocalStore {

        private val stateFlow = MutableStateFlow(UserPreferencesSnapshot())
        override val preferencesFlow: Flow<UserPreferencesSnapshot> = stateFlow

        override suspend fun reconcileFromCockpitSync() {
            eventLog += "prefs:reconcile"
        }

        override suspend fun setLanguage(language: AppLanguage) {
            delay(writeDelayMs)
            stateFlow.update { it.copy(language = language) }
            eventLog += "sync:language:${language.name}"
        }

        override suspend fun setLastCatalogCheckEpochMs(epochMs: Long) {
            stateFlow.update { it.copy(lastCatalogCheckEpochMs = epochMs) }
        }

        override suspend fun toggleRecipeItem(profileId: String, settingKey: String) = Unit

        override suspend fun clearRecipeChecklist(profileId: String) = Unit

        override suspend fun clearRecordedVotes() {
            stateFlow.update { it.copy(recordedVotes = emptyMap()) }
        }

        override suspend fun setDndEnabledByFrameSafe(enabled: Boolean) {
            delay(writeDelayMs)
            stateFlow.update { it.copy(dndEnabledByFrameSafe = enabled) }
            eventLog += "sync:dnd:$enabled"
        }

        override suspend fun saveGameMode(gameId: String, mode: ComfortMode) {
            delay(writeDelayMs)
            stateFlow.update { cur ->
                val updatedSession = cur.activeSession?.let { active ->
                    if (active.gameId == gameId && active.mode != mode) {
                        active.withMode(mode)
                    } else {
                        active
                    }
                }
                cur.copy(
                    savedModeByGameId = cur.savedModeByGameId + (gameId to mode),
                    activeSession = updatedSession
                )
            }
            eventLog += "sync:mode:$gameId:$mode"
        }

        override suspend fun startActiveGameSession(session: ActiveGameSession) {
            delay(writeDelayMs)
            stateFlow.update { cur ->
                cur.copy(
                    activeSession = session,
                    lastThermalSummary = null,
                    savedModeByGameId = cur.savedModeByGameId + (session.gameId to session.mode)
                )
            }
            eventLog += "sync:startSession:${session.gameId}:${session.mode}"
        }

        override suspend fun clearActiveGameSession() {
            delay(writeDelayMs)
            stateFlow.update { it.copy(activeSession = null) }
            eventLog += "sync:clearSession"
        }

        override suspend fun saveLastThermalSummary(summary: SessionThermalSummary?) {
            stateFlow.update { it.copy(lastThermalSummary = summary) }
        }

        override suspend fun setWidgetPromoDismissed(dismissed: Boolean) {
            stateFlow.update { it.copy(widgetPromoDismissed = dismissed) }
        }

        override suspend fun getOrCreateVoterSalt(): String = "salt"
        override suspend fun getRecordedVotes(): Map<String, VoteChoice> =
            stateFlow.value.recordedVotes
        override suspend fun saveRecordedVote(entryKey: String, choice: VoteChoice) {
            stateFlow.update { it.copy(recordedVotes = it.recordedVotes + (entryKey to choice)) }
        }
        override suspend fun getPendingVotes(): List<PendingVoteEntry> = emptyList()
        override suspend fun savePendingVotes(entries: List<PendingVoteEntry>) = Unit
        override suspend fun getPendingFeedback(): List<PendingFeedbackEntry> = emptyList()
        override suspend fun savePendingFeedback(entries: List<PendingFeedbackEntry>) = Unit
    }

    private fun createHarness(
        v2Json: String? = null,
        tempProvider: () -> Float = { 33.5f },
        nowProvider: () -> Long = { System.currentTimeMillis() },
        submittedVotes: MutableList<VoteSubmitRequestDto> = mutableListOf()
    ): Triple<MainViewModel, MutableList<String>, MutableList<Boolean>> {
        val events = mutableListOf<String>()
        val widgetRefreshInvalidations = mutableListOf<Boolean>()
        val prefs = FakePreferencesStore(events)
        val v1Json = sampleCatalogJson("2026.12.16.1")
        val httpResponses = mutableMapOf<String, String>()
        if (v2Json != null) {
            val sha = MessageDigest.getInstance("SHA-256")
                .digest(v2Json.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            httpResponses["https://framesafe-api.huseyinyalciinn.workers.dev/v1/catalog/manifest.json"] =
                """{"schemaVersion":1,"catalogVersion":"2026.12.19.1","profilesUrl":"https://cdn.test/p2.json","sha256":"$sha"}"""
            httpResponses["https://cdn.test/p2.json"] = v2Json
        }
        val catalogRepo = CatalogRepository(
            localStore = object : CatalogLocalStore {
                var cached: String? = null
                override suspend fun readBundledCatalogJson() = v1Json
                override suspend fun readCachedCatalogJson() = cached
                override suspend fun writeCachedCatalogJson(rawJson: String) {
                    cached = rawJson
                    events += "catalog:cached"
                }
                override suspend fun clearCachedCatalog() {
                    cached = null
                }
            },
            httpClient = object : CatalogHttpClient {
                override suspend fun getText(url: String): String =
                    httpResponses[url] ?: throw IOException("offline")
            }
        )
        val voteRepo = CommunityVoteRepository(
            apiClient = object : CommunityVoteApiClient {
                override suspend fun fetchSummary(profileId: String, socKey: String, tier: ComfortTier) =
                    VoteSummaryDto(profileId, socKey, tier)
                override suspend fun submitVote(request: VoteSubmitRequestDto): VoteSummaryDto {
                    submittedVotes += request
                    return VoteSummaryDto(request.profileId, request.socKey, request.tier)
                }
            },
            localStore = prefs
        )
        val feedbackRepo = FeedbackRepository(
            apiClient = object : FeedbackApiClient {
                override suspend fun submitFeedback(request: FeedbackSubmitRequestDto) =
                    FeedbackSubmitResponseDto("accepted", "fb_1")
            },
            localStore = prefs
        )
        val vm = MainViewModel(
            hardwareScanner = object : HardwareScanner {
                override suspend fun scan(): HardwareScanResult = sampleHardware(tempProvider())
            },
            installedGamesChecker = object : InstalledGamesLocator {
                override fun findInstalledPackage(packageNames: List<String>) =
                    packageNames.firstOrNull { it == "com.tencent.ig" }
            },
            catalogRepository = catalogRepo,
            profileResolver = ProfileResolver(),
            userPreferences = prefs,
            dndController = object : DndGateway {
                override fun readStatus() = DndStatus()
                override fun setDndEnabled(enable: Boolean) = false
            },
            communityVoteRepository = voteRepo,
            feedbackRepository = feedbackRepo,
            onWidgetRefresh = { invalidateCache ->
                events += "widget:refresh:$invalidateCache"
                widgetRefreshInvalidations += invalidateCache
            },
            ioDispatcher = testDispatcher,
            nowProvider = nowProvider
        )
        return Triple(vm, events, widgetRefreshInvalidations)
    }

    @Test
    fun `widget refresh runs strictly after CockpitSyncStore persistence finishes across actions`() = runTest(testDispatcher) {
        val (vm, events, _) = createHarness()
        advanceUntilIdle()
        events.clear()

        // 1. prepareGameLaunchSession must finish startActiveGameSession before refreshing widget
        vm.prepareGameLaunchSession("pubg_mobile", ComfortMode.COOL_BATTERY)
        runCurrent()
        assertTrue("Widget refresh must not fire before sync write completes", events.isEmpty())
        advanceTimeBy(60)
        runCurrent()
        assertEquals(
            listOf("sync:startSession:pubg_mobile:COOL_BATTERY", "widget:refresh:false"),
            events
        )

        // 2. cycleModeForInstalledGame must wait for saveGameMode
        events.clear()
        vm.cycleModeForInstalledGame("pubg_mobile")
        runCurrent()
        assertTrue(events.isEmpty())
        advanceUntilIdle()
        assertEquals(
            listOf("sync:mode:pubg_mobile:BALANCED", "widget:refresh:false"),
            events
        )

        // 3. endActiveSession must wait for clearActiveGameSession
        events.clear()
        vm.endActiveSession()
        runCurrent()
        assertTrue(events.isEmpty())
        advanceUntilIdle()
        assertEquals(
            listOf("sync:clearSession", "widget:refresh:false"),
            events
        )
    }

    @Test
    fun `resolvedSelectedGame is memoized across unrelated UI updates and updates when mode changes`() = runTest(testDispatcher) {
        val (vm, _, _) = createHarness()
        advanceUntilIdle()

        vm.openGame("pubg_mobile")
        advanceUntilIdle()

        val initialResolved = vm.uiState.value.resolvedSelectedGame
        assertNotNull(initialResolved)
        assertEquals("pubg_b_bal", initialResolved!!.profile.profileId)

        // Unrelated state mutations must keep exact same resolvedSelectedGame instance
        vm.openFeedbackSheet()
        vm.dismissFeedbackSheet()
        vm.dismissWidgetPromo()
        advanceUntilIdle()
        assertSame(initialResolved, vm.uiState.value.resolvedSelectedGame)

        // Changing mode recomputes resolvedSelectedGame cleanly
        vm.selectComfortMode(ComfortMode.COOL_BATTERY)
        advanceUntilIdle()
        val updatedResolved = vm.uiState.value.resolvedSelectedGame
        assertNotNull(updatedResolved)
        assertNotSame(initialResolved, updatedResolved)
        assertEquals("pubg_b_cool", updatedResolved!!.profile.profileId)
    }

    @Test
    fun `OTA catalog update triggers widget refresh with cache invalidation flag`() = runTest(testDispatcher) {
        val v2Json = sampleCatalogJson("2026.12.19.1")
        val (vm, events, invalidations) = createHarness(v2Json = v2Json)
        advanceUntilIdle()

        assertEquals("2026.12.19.1", vm.uiState.value.catalog?.catalogVersion)
        assertTrue(events.contains("catalog:cached"))
        assertTrue(invalidations.contains(true))
    }

    @Test
    fun `EXP-05 endActiveSession captures live thermal delta and tracks mode switch voting`() = runTest(testDispatcher) {
        var nowMs = 1_700_000_000_000L
        var tempC = 33.5f
        val submittedVotes = mutableListOf<VoteSubmitRequestDto>()
        val (vm, _, _) = createHarness(
            tempProvider = { tempC },
            nowProvider = { nowMs },
            submittedVotes = submittedVotes
        )
        advanceUntilIdle()

        // Launch in BALANCED at 33.5 C
        vm.prepareGameLaunchSession("pubg_mobile", ComfortMode.BALANCED)
        advanceUntilIdle()

        // Mid-match mode switch to COOL_BATTERY updates profileId cleanly
        vm.switchActiveSessionMode(ComfortMode.COOL_BATTERY)
        advanceUntilIdle()

        // 18 minutes later, device warmed up to 38.2 C
        nowMs += 18 * 60_000L
        tempC = 38.2f
        vm.endActiveSession()
        advanceUntilIdle()

        val summary = vm.uiState.value.preferences.lastThermalSummary
        assertNotNull(summary)
        summary!!
        assertEquals("pubg_mobile", summary.gameId)
        assertEquals(ComfortMode.COOL_BATTERY, summary.mode)
        assertEquals("pubg_b_cool", summary.profileId)
        assertEquals("exynos_9820", summary.socKey)
        assertEquals(18, summary.durationMinutes)
        assertEquals(33.5f, summary.startTempCelsius!!, 0.01f)
        assertEquals(38.2f, summary.endTempCelsius!!, 0.01f)
        assertEquals(4.7f, summary.deltaTempCelsius!!, 0.01f)
        assertNull(summary.votedChoice)

        // 1-tap vote casts on exact switched session profile and records locally
        vm.voteCompletedSession(VoteChoice.STABLE)
        advanceUntilIdle()

        assertEquals(VoteChoice.STABLE, vm.uiState.value.preferences.lastThermalSummary?.votedChoice)
        assertEquals(1, submittedVotes.size)
        assertEquals("pubg_b_cool", submittedVotes.first().profileId)
        assertEquals(VoteChoice.STABLE, submittedVotes.first().vote)

        // Dismiss removes card cleanly
        vm.dismissLastThermalSummary()
        advanceUntilIdle()
        assertNull(vm.uiState.value.preferences.lastThermalSummary)
    }

    @Test
    fun endActiveSession_recordsInSessionHistoryAndUiState() = runTest(testDispatcher) {
        var nowMs = 1_760_000_000_000L
        var tempC = 33.0f
        val (vm, _, _) = createHarness(
            tempProvider = { tempC },
            nowProvider = { nowMs }
        )
        advanceUntilIdle()

        vm.prepareGameLaunchSession("pubg_mobile", ComfortMode.BALANCED)
        advanceUntilIdle()

        nowMs += 5 * 60_000L
        tempC = 36.2f
        vm.endActiveSession()
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.sessionHistory.visible.size)
        assertEquals("pubg_mobile", vm.uiState.value.sessionHistory.visible.first().gameId)
        assertEquals(1, vm.uiState.value.sessionHistory.stats.size)
        assertEquals(7, vm.uiState.value.sessionHistory.windowDays)
    }

    @Test
    fun reconcileOnResume_promptsSessionEndAfterBackgroundMatch() = runTest(testDispatcher) {
        var nowMs = 1_760_000_000_000L
        val (vm, _, _) = createHarness(nowProvider = { nowMs })
        advanceUntilIdle()

        vm.prepareGameLaunchSession("pubg_mobile", ComfortMode.BALANCED)
        advanceUntilIdle()

        // App goes to background 3 minutes into match
        nowMs += 3 * 60_000L
        vm.onAppBackgrounded()

        // User returns 60 seconds later (4 minutes total elapsed)
        nowMs += 60_000L
        vm.reconcileOnResume()
        advanceUntilIdle()

        assertEquals(true, vm.uiState.value.showSessionEndPrompt)

        vm.dismissSessionEndPrompt()
        assertEquals(false, vm.uiState.value.showSessionEndPrompt)
    }
}
