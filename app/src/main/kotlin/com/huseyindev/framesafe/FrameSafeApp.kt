package com.huseyindev.framesafe

import android.app.Application
import com.huseyindev.framesafe.data.account.AccountRepository
import com.huseyindev.framesafe.data.account.HttpUrlConnectionAccountSyncClient
import com.huseyindev.framesafe.data.beast.BeastDiagnosticScanner
import com.huseyindev.framesafe.data.beast.BeastDiagnosticsProvider
import com.huseyindev.framesafe.data.billing.PlayBillingManager
import com.huseyindev.framesafe.data.catalog.CatalogRepository
import com.huseyindev.framesafe.data.catalog.FileCatalogLocalStore
import com.huseyindev.framesafe.data.catalog.HttpUrlConnectionCatalogClient
import com.huseyindev.framesafe.data.feedback.FeedbackRepository
import com.huseyindev.framesafe.data.feedback.HttpUrlConnectionFeedbackApiClient
import com.huseyindev.framesafe.data.hardware.AndroidHardwareScanner
import com.huseyindev.framesafe.data.hardware.HardwareScanner
import com.huseyindev.framesafe.data.hardware.InstalledGamesChecker
import com.huseyindev.framesafe.data.prefs.UserPreferencesRepository
import com.huseyindev.framesafe.data.session.SessionHistoryStore
import com.huseyindev.framesafe.data.session.SharedPrefsSessionHistoryStore
import com.huseyindev.framesafe.data.session.TesterNudgeScheduler
import com.huseyindev.framesafe.data.system.DndController
import com.huseyindev.framesafe.data.voting.CommunityVoteRepository
import com.huseyindev.framesafe.data.voting.HttpUrlConnectionVoteApiClient
import com.huseyindev.framesafe.domain.resolver.ProfileResolver
import com.huseyindev.framesafe.widget.FpsPalQuickLaunchWidgetProvider

class AppContainer(app: Application) {
    val hardwareScanner: HardwareScanner by lazy { AndroidHardwareScanner(app) }
    val installedGamesChecker: InstalledGamesChecker by lazy { InstalledGamesChecker(app) }
    val catalogRepository: CatalogRepository by lazy {
        CatalogRepository(
            localStore = FileCatalogLocalStore(app),
            httpClient = HttpUrlConnectionCatalogClient(),
            onCatalogUpdated = { FpsPalQuickLaunchWidgetProvider.invalidateCatalogCache() }
        )
    }
    val widgetRefresher: (invalidateCatalogCache: Boolean) -> Unit = { invalidateCatalogCache ->
        if (invalidateCatalogCache) {
            FpsPalQuickLaunchWidgetProvider.invalidateCatalogCache()
        }
        FpsPalQuickLaunchWidgetProvider.refreshAll(app)
    }
    val profileResolver: ProfileResolver by lazy { ProfileResolver() }
    val userPreferences: UserPreferencesRepository by lazy { UserPreferencesRepository(app) }
    val dndController: DndController by lazy { DndController(app) }
    val communityVoteRepository: CommunityVoteRepository by lazy {
        CommunityVoteRepository(
            apiClient = HttpUrlConnectionVoteApiClient(),
            localStore = userPreferences
        )
    }
    val feedbackRepository: FeedbackRepository by lazy {
        FeedbackRepository(
            apiClient = HttpUrlConnectionFeedbackApiClient(),
            localStore = userPreferences
        )
    }
    val sessionHistoryStore: SessionHistoryStore by lazy {
        SharedPrefsSessionHistoryStore(app)
    }
    val beastDiagnosticScanner: BeastDiagnosticsProvider by lazy {
        BeastDiagnosticScanner(
            context = app,
            hardwareScanner = hardwareScanner
        )
    }
    val accountRepository: AccountRepository by lazy {
        AccountRepository(apiClient = HttpUrlConnectionAccountSyncClient())
    }
    val playBillingManager: PlayBillingManager by lazy {
        PlayBillingManager(app)
    }
}

class FrameSafeApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        TesterNudgeScheduler.ensureNextSlotScheduled(this)
    }
}
