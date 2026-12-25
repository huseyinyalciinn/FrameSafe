package com.huseyindev.framesafe.ui

import com.huseyindev.framesafe.data.account.AccountDeleteRequestDto
import com.huseyindev.framesafe.data.account.AccountRepository
import com.huseyindev.framesafe.data.account.AccountSyncApiClient
import com.huseyindev.framesafe.data.account.AccountSyncRequestDto
import com.huseyindev.framesafe.data.account.AccountSyncResponseDto
import com.huseyindev.framesafe.data.account.ConnectedGoogleAccount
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
import com.huseyindev.framesafe.domain.pro.EliteTheme
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog
import com.huseyindev.framesafe.domain.resolver.ProfileResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class BillingSecurityGateTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun productionModeBlocksUnverifiedPreviewUnlock() = runTest {
        val api = RecordingAccountSyncApi()
        val vm = createViewModel(api = api, allowClosedTestPreview = false)
        advanceUntilIdle()

        vm.showEarlyAccessConfirmation(ProPlanCatalog.BEAST_LIFETIME)
        assertEquals(null, vm.uiState.value.pendingEarlyAccessPlan)

        vm.activatePlan(ProPlanCatalog.BEAST_LIFETIME, purchaseToken = "", isPreview = true)
        advanceUntilIdle()

        assertEquals(MembershipTier.FREE, vm.uiState.value.preferences.membershipTier)
        assertTrue(api.requests.isEmpty())
    }

    @Test
    fun productionModeAcceptsVerifiedPurchaseTokenAndForwardsToCloud() = runTest {
        val api = RecordingAccountSyncApi(
            nextResponse = AccountSyncResponseDto(
                status = "synced",
                tier = "BEAST_PRO",
                activeSku = "fpspal_beast_pro_lifetime",
                eliteTheme = "BEAST_CRIMSON",
                purchaseVerified = true,
                previewMode = false,
                updatedAt = 1_700_000_000_000L
            )
        )
        val vm = createViewModel(api = api, allowClosedTestPreview = false)
        advanceUntilIdle()

        vm.onGoogleAccountSelected("player@gmail.com")
        advanceUntilIdle()
        api.requests.clear()

        vm.activatePlan(
            plan = ProPlanCatalog.BEAST_LIFETIME,
            purchaseToken = "play_verified_token_1234567890",
            isPreview = false
        )
        advanceUntilIdle()

        assertEquals(MembershipTier.BEAST_PRO, vm.uiState.value.preferences.membershipTier)
        assertFalse(vm.uiState.value.preferences.isPreviewMembership)
        assertEquals(1, api.requests.size)
        assertEquals("play_verified_token_1234567890", api.requests.first().purchaseToken)
        assertEquals("BEAST_PRO", api.requests.first().tier)
    }

    @Test
    fun closedTestPreviewNeverSendsPaidTierToCloud() = runTest {
        val api = RecordingAccountSyncApi(
            nextResponse = AccountSyncResponseDto(
                status = "synced",
                tier = "FREE",
                activeSku = "",
                eliteTheme = "CLASSIC",
                purchaseVerified = false,
                previewMode = false,
                updatedAt = 1_700_000_000_000L
            )
        )
        val vm = createViewModel(api = api, allowClosedTestPreview = true)
        advanceUntilIdle()

        vm.onGoogleAccountSelected("tester@gmail.com")
        advanceUntilIdle()
        api.requests.clear()

        vm.activatePlan(ProPlanCatalog.BEAST_LIFETIME, purchaseToken = "", isPreview = true)
        advanceUntilIdle()

        assertEquals(MembershipTier.BEAST_PRO, vm.uiState.value.preferences.membershipTier)
        assertTrue(vm.uiState.value.preferences.isPreviewMembership)
        assertEquals(1, api.requests.size)
        assertEquals("FREE", api.requests.first().tier)
        assertEquals("", api.requests.first().purchaseToken)
    }

    @Test
    fun currentObfuscatedAccountIdMatchesCloudSyncTokenHash() = runTest {
        val api = RecordingAccountSyncApi()
        val vm = createViewModel(api = api, allowClosedTestPreview = false)
        advanceUntilIdle()

        assertEquals(null, vm.currentObfuscatedAccountId())

        vm.onGoogleAccountSelected("player@gmail.com")
        advanceUntilIdle()

        val obfId = vm.currentObfuscatedAccountId()
        assertTrue(obfId != null && Regex("^[0-9a-f]{64}$").matches(obfId))
        assertEquals(1, api.requests.size)
        assertEquals(api.requests.first().tokenHash, obfId)
    }

    private fun createViewModel(
        api: RecordingAccountSyncApi,
        allowClosedTestPreview: Boolean
    ): MainViewModel {
        val prefs = InMemoryPrefsStore()
        val catalogRepo = CatalogRepository(
            localStore = object : CatalogLocalStore {
                override suspend fun readBundledCatalogJson(): String = MINIMAL_CATALOG_JSON
                override suspend fun readCachedCatalogJson(): String? = null
                override suspend fun writeCachedCatalogJson(rawJson: String) {}
                override suspend fun clearCachedCatalog() {}
            },
            httpClient = object : CatalogHttpClient {
                override suspend fun getText(url: String): String = throw IOException("offline")
            }
        )
        val voteRepo = CommunityVoteRepository(
            localStore = object : CommunityVoteLocalStore {
                override suspend fun getOrCreateVoterSalt(): String = "salt"
                override suspend fun getRecordedVotes(): Map<String, VoteChoice> = emptyMap()
                override suspend fun saveRecordedVote(entryKey: String, choice: VoteChoice) {}
                override suspend fun getPendingVotes(): List<PendingVoteEntry> = emptyList()
                override suspend fun savePendingVotes(entries: List<PendingVoteEntry>) {}
            },
            apiClient = object : CommunityVoteApiClient {
                override suspend fun fetchSummary(profileId: String, socKey: String, tier: ComfortTier): VoteSummaryDto =
                    throw IOException("offline")
                override suspend fun submitVote(request: VoteSubmitRequestDto): VoteSummaryDto =
                    throw IOException("offline")
            }
        )
        val feedbackRepo = FeedbackRepository(
            localStore = object : FeedbackLocalStore {
                override suspend fun getPendingFeedback(): List<PendingFeedbackEntry> = emptyList()
                override suspend fun savePendingFeedback(entries: List<PendingFeedbackEntry>) {}
            },
            apiClient = object : FeedbackApiClient {
                override suspend fun submitFeedback(request: FeedbackSubmitRequestDto): FeedbackSubmitResponseDto =
                    throw IOException("offline")
            }
        )
        return MainViewModel(
            hardwareScanner = object : HardwareScanner {
                override suspend fun scan(): HardwareScanResult = FAKE_HARDWARE
            },
            installedGamesChecker = object : InstalledGamesLocator {
                override fun findInstalledPackage(packageNames: List<String>): String? = null
            },
            catalogRepository = catalogRepo,
            profileResolver = ProfileResolver(),
            userPreferences = prefs,
            dndController = object : DndGateway {
                override fun readStatus(): DndStatus = DndStatus()
                override fun setDndEnabled(enabled: Boolean): Boolean = false
            },
            communityVoteRepository = voteRepo,
            feedbackRepository = feedbackRepo,
            ioDispatcher = testDispatcher,
            accountRepository = AccountRepository(api),
            allowClosedTestPreview = allowClosedTestPreview
        )
    }

    private class RecordingAccountSyncApi(
        var nextResponse: AccountSyncResponseDto = AccountSyncResponseDto()
    ) : AccountSyncApiClient {
        val requests = mutableListOf<AccountSyncRequestDto>()
        override suspend fun syncAccount(request: AccountSyncRequestDto): AccountSyncResponseDto {
            requests += request
            return nextResponse
        }

        override suspend fun deleteAccount(request: AccountDeleteRequestDto): Boolean = true
    }

    private class InMemoryPrefsStore : UserPreferencesStore {
        private val flow = MutableStateFlow(UserPreferencesSnapshot())
        override val preferencesFlow: Flow<UserPreferencesSnapshot> = flow
        override suspend fun reconcileFromCockpitSync() {}
        override suspend fun setLanguage(language: AppLanguage) { flow.update { it.copy(language = language) } }
        override suspend fun setLastCatalogCheckEpochMs(epochMs: Long) {}
        override suspend fun toggleRecipeItem(profileId: String, settingKey: String) {}
        override suspend fun clearRecipeChecklist(profileId: String) {}
        override suspend fun setDndEnabledByFrameSafe(enabled: Boolean) {}
        override suspend fun saveGameMode(gameId: String, mode: ComfortMode) {}
        override suspend fun startActiveGameSession(session: ActiveGameSession) {}
        override suspend fun clearActiveGameSession() {}
        override suspend fun saveLastThermalSummary(summary: SessionThermalSummary?) {}
        override suspend fun setWidgetPromoDismissed(dismissed: Boolean) {}
        override suspend fun saveConnectedAccount(account: ConnectedGoogleAccount?) {
            flow.update { it.copy(connectedAccount = account) }
        }
        override suspend fun saveMembership(
            tier: MembershipTier,
            skuId: String,
            theme: EliteTheme,
            purchaseToken: String,
            isPreview: Boolean
        ) {
            flow.update {
                it.copy(
                    membershipTier = tier,
                    activeSkuId = skuId,
                    eliteTheme = theme,
                    activePurchaseToken = purchaseToken,
                    isPreviewMembership = isPreview
                )
            }
        }
    }

    companion object {
        private val FAKE_HARDWARE = HardwareScanResult(
            identity = DeviceIdentity("Samsung", "samsung", "SM-G975F", "beyond2", "12", 31),
            soc = SocInfo("Exynos 9820", "Samsung", "exynos9820", "universal9820", "exynos9820", SocDetectionSource.PROC_CPUINFO),
            gpu = GpuInfo("Mali-G76", "ARM", true),
            memory = MemorySnapshot(7_500_000_000L, 3_500_000_000L, false),
            display = DisplaySnapshot(60, listOf(60), 1080, 2280),
            battery = BatterySnapshot(80, 32.0f, false),
            thermal = ThermalSnapshot(ThermalSeverity.NONE, 10, 0.8f),
            preFlight = PreFlightAssessment(false, false, false, false),
            scannedAtEpochMs = 1_700_000_000_000L
        )

        private const val MINIMAL_CATALOG_JSON = """{"schemaVersion":1,"catalogVersion":"2026.12.16.1","games":[],"socCatalog":[],"deviceOverrides":[]}"""
    }
}
