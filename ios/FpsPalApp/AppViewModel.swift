import ActivityKit
import Foundation
import FpsPalCore
import SwiftUI
import UIKit
import WidgetKit

enum AppTab: Hashable {
    case games
    case health
    case elite
    case settings
}

@MainActor
final class AppViewModel: ObservableObject {
    @Published var selectedTab: AppTab = .games
    @Published var selectedGameForNavigation: GameCatalogEntry?
    @Published var hardware: AppleHardwareSnapshot
    @Published var catalog: ProfileCatalog
    @Published var catalogSource: CatalogSource = .bundled
    @Published var catalogUpdateStatus: String?
    @Published var appLanguage: AppLanguage = .system
    @Published var selectedModesByGame: [String: ComfortMode] = [:]
    @Published var checkedSettingsByProfile: [String: Set<String>] = [:]
    @Published var activeSession: ActiveGameSession?
    @Published var sessionHistory: [SessionThermalSummary] = []
    @Published var pinnedGames: [CustomPinnedGame] = []
    @Published var membershipTier: MembershipTier = .free
    @Published var eliteTheme: EliteTheme = .classic
    @Published var selectedAppIcon: AppLauncherIcon = .default
    @Published var isFeedbackSheetPresented: Bool = false
    @Published var feedbackContextGameId: String = ""
    @Published var voteSummaryByProfile: [String: VoteSummaryDto] = [:]
    @Published var userVoteByProfile: [String: VoteChoice] = [:]

    let storeKit = StoreKitManager()
    let appleAuth = AppleAuthManager()

    private let resolver = ProfileResolver()
    private let catalogClient = CatalogUpdateClient()
    private let voteClient = CommunityVoteClient()
    private let feedbackClient = FeedbackClient()
    private let accountClient = AccountSyncClient()
    private let localSalt: String

    private let defaults = SharedCockpitStore.defaults

    var resolvedLanguage: String {
        appLanguage.resolvedCode()
    }

    var diagnostics: IosDiagnosticReport {
        IosDiagnosticEvaluator.evaluate(hardware: hardware)
    }

    var classification: DeviceClassification {
        resolver.classifyDevice(catalog: catalog, hardware: hardware)
    }

    var socKey: String {
        DeviceVoteBucketer.resolveSocKey(hardware: hardware, classification: classification)
    }

    var visibleHistory: [SessionThermalSummary] {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        return SessionReportEngine.visible(
            all: sessionHistory,
            nowEpochMs: nowMs,
            windowDays: ProPolicy.historyWindowDays(for: membershipTier)
        )
    }

    init() {
        self.hardware = AppleHardwareProbe.scanCurrentDevice()
        self.catalog = (try? BundledCatalogLoader.loadBundledCatalog()) ?? ProfileCatalog(schemaVersion: 1, catalogVersion: "2026.12.19.2")
        if let savedSalt = defaults.string(forKey: "fpspal_local_salt"), !savedSalt.isEmpty {
            self.localSalt = savedSalt
        } else {
            let created = UUID().uuidString
            defaults.set(created, forKey: "fpspal_local_salt")
            self.localSalt = created
        }
        if let savedLang = defaults.string(forKey: "fpspal_lang"), let parsed = AppLanguage(rawValue: savedLang) {
            self.appLanguage = parsed
        }
        if let savedTheme = defaults.string(forKey: "fpspal_theme"), let parsed = EliteTheme(rawValue: savedTheme) {
            self.eliteTheme = parsed
        }
        if let data = defaults.data(forKey: "fpspal_pinned_games"),
           let decoded = try? JSONDecoder().decode([CustomPinnedGame].self, from: data) {
            self.pinnedGames = decoded
        }
        self.activeSession = SharedCockpitStore.loadActiveSession()
        self.sessionHistory = SharedCockpitStore.loadHistory()
        observeSystemThermalAndPower()
    }

    func bootstrap() async {
        if let loaded = try? catalogClient.loadOfflineFirst() {
            self.catalog = loaded.catalog
            self.catalogSource = loaded.source
        }
        refreshHardware()
        syncWidgetSnapshot()

        #if DEBUG
        await handleDebugLaunchArguments()
        #endif

        storeKit.startObserving { [weak self] tier, sku, jws in
            self?.applyVerifiedEntitlement(tier: tier, sku: sku, jws: jws)
        }
        await storeKit.loadProducts()
        await storeKit.refreshCurrentEntitlements { [weak self] tier, sku, jws in
            self?.applyVerifiedEntitlement(tier: tier, sku: sku, jws: jws)
        }
    }

    func refreshHardware() {
        self.hardware = AppleHardwareProbe.scanCurrentDevice()
        syncWidgetSnapshot()
    }

    func selectedMode(for gameId: String) -> ComfortMode {
        selectedModesByGame[gameId] ?? (hardware.thermalLevel.isElevated ? .coolBattery : .balanced)
    }

    func setMode(_ mode: ComfortMode, for gameId: String) {
        selectedModesByGame[gameId] = mode
        if let active = activeSession, active.gameId == gameId {
            let fps = resolveProfile(for: gameId, mode: mode)?.effectiveTargetFps ?? active.targetFps
            let updated = active.updating(mode: mode, targetFps: fps, currentThermal: hardware.thermalLevel)
            activeSession = updated
            SharedCockpitStore.saveActiveSession(updated)
            Task { await updateLiveActivity(for: updated) }
        }
        syncWidgetSnapshot()
    }

    func resolveProfile(for gameId: String, mode: ComfortMode? = nil) -> ResolvedGameProfile? {
        let targetMode = mode ?? selectedMode(for: gameId)
        return resolver.resolveForGameId(catalog: catalog, gameId: gameId, hardware: hardware, mode: targetMode)
    }

    func isGameInstalled(_ game: GameCatalogEntry) -> Bool {
        for scheme in game.iosUrlSchemes {
            if let url = URL(string: "\(scheme)://"), UIApplication.shared.canOpenURL(url) {
                return true
            }
        }
        return false
    }

    func launchGame(_ game: GameCatalogEntry) {
        let mode = selectedMode(for: game.id)
        let resolved = resolveProfile(for: game.id, mode: mode)
        let targetFps = resolved?.effectiveTargetFps ?? 60
        let profileId = resolved?.profile.profileId ?? "\(game.id)_default"

        let session = ActiveGameSession(
            gameId: game.id,
            gameTitle: game.title,
            profileId: profileId,
            comfortMode: mode,
            targetFps: targetFps,
            startedAtEpochMs: Int64(Date().timeIntervalSince1970 * 1000),
            startThermalLevel: hardware.thermalLevel,
            startBatteryPercent: hardware.batteryPercent
        )
        self.activeSession = session
        SharedCockpitStore.saveActiveSession(session)
        Task { await startLiveActivity(for: session) }

        for scheme in game.iosUrlSchemes {
            if let url = URL(string: "\(scheme)://"), UIApplication.shared.canOpenURL(url) {
                UIApplication.shared.open(url)
                return
            }
        }
        if let storeURL = game.appStoreURL {
            UIApplication.shared.open(storeURL)
        }
    }

    func endActiveSession(allowShortForDemo: Bool = false) {
        guard let active = activeSession else { return }
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let minMs: Int64 = allowShortForDemo ? 0 : SessionReportEngine.minReportDurationMs
        if let summary = SessionReportEngine.buildReport(
            session: active,
            endedAtEpochMs: nowMs,
            endThermalLevel: hardware.thermalLevel,
            endBatteryPercent: hardware.batteryPercent,
            minDurationMs: minMs
        ) {
            let next = SessionReportEngine.upsert(existing: sessionHistory, summary: summary)
            self.sessionHistory = next
            SharedCockpitStore.saveHistory(next)
        }
        self.activeSession = nil
        SharedCockpitStore.saveActiveSession(nil)
        Task { await endLiveActivities() }
        syncWidgetSnapshot()
    }

    func toggleChecklistItem(profileId: String, key: String) {
        var set = checkedSettingsByProfile[profileId] ?? []
        if set.contains(key) {
            set.remove(key)
        } else {
            set.insert(key)
        }
        checkedSettingsByProfile[profileId] = set
    }

    func resetChecklist(profileId: String) {
        checkedSettingsByProfile[profileId] = []
    }

    func setLanguage(_ language: AppLanguage) {
        self.appLanguage = language
        defaults.set(language.rawValue, forKey: "fpspal_lang")
        syncWidgetSnapshot()
    }

    func setEliteTheme(_ theme: EliteTheme) {
        self.eliteTheme = theme
        defaults.set(theme.rawValue, forKey: "fpspal_theme")
        syncWidgetSnapshot()
    }

    func setAppIcon(_ icon: AppLauncherIcon) {
        let effective = icon.isUnlocked(for: membershipTier) ? icon : .default
        self.selectedAppIcon = effective
        defaults.set(effective.rawValue, forKey: "fpspal_app_icon")
        guard UIApplication.shared.supportsAlternateIcons else { return }
        if UIApplication.shared.alternateIconName != effective.alternateIconName {
            UIApplication.shared.setAlternateIconName(effective.alternateIconName) { _ in }
        }
    }

    func addPinnedGame(title: String, urlScheme: String) {
        let cleanTitle = title.trimmingCharacters(in: .whitespacesAndNewlines)
        let cleanScheme = urlScheme.trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "://", with: "")
        guard !cleanTitle.isEmpty, pinnedGames.count < ProPolicy.customGameLimit(for: membershipTier) else { return }
        pinnedGames.append(CustomPinnedGame(title: cleanTitle, urlScheme: cleanScheme))
        if let data = try? JSONEncoder().encode(pinnedGames) {
            defaults.set(data, forKey: "fpspal_pinned_games")
        }
        syncWidgetSnapshot()
    }

    func loadCommunityVotes(for profileId: String) async {
        if let summary = await voteClient.fetchSummary(profileId: profileId, socKey: socKey, tier: classification.effectiveTier) {
            voteSummaryByProfile[profileId] = summary
        }
    }

    func submitCommunityVote(profileId: String, choice: VoteChoice) async {
        userVoteByProfile[profileId] = choice
        let hash = DeviceVoteBucketer.computeVoterHash(localSalt: localSalt, profileId: profileId, socKey: socKey)
        let req = VoteSubmitRequestDto(
            profileId: profileId,
            socKey: socKey,
            tier: classification.effectiveTier,
            vote: choice,
            voterHash: hash,
            appVersion: "1.0.0"
        )
        if let updated = await voteClient.submitVote(req) {
            voteSummaryByProfile[profileId] = updated
        }
    }

    func submitFeedback(category: FeedbackCategory, message: String, gameId: String) async -> Bool {
        let cleaned = FeedbackValidator.sanitizeMessage(message)
        guard FeedbackValidator.isValidMessage(cleaned) else { return false }
        let req = FeedbackSubmitRequestDto(
            category: category,
            message: cleaned,
            gameId: gameId,
            socKey: socKey,
            tier: classification.effectiveTier.rawValue,
            deviceModel: hardware.marketingName,
            appVersion: "1.0.0",
            locale: resolvedLanguage
        )
        return await feedbackClient.submit(req) != nil
    }

    func checkForCatalogUpdates() async {
        let res = await catalogClient.checkAndUpdate(currentCatalog: catalog, lastCheckEpochMs: 0, force: true)
        switch res {
        case .updated(let updatedCatalog, _):
            self.catalog = updatedCatalog
            self.catalogSource = .cachedCdn
            self.catalogUpdateStatus = "v\(updatedCatalog.catalogVersion)"
        case .upToDate(let current):
            self.catalogUpdateStatus = "Up to date (v\(current))"
        case .networkError(let msg):
            self.catalogUpdateStatus = msg
        default:
            self.catalogUpdateStatus = "v\(catalog.catalogVersion)"
        }
    }

    func syncConnectedAppleAccount() async {
        guard let acct = appleAuth.account else { return }
        let tokenHash = ConnectedAppleAccount.deterministicTokenHash(forAppleUserId: acct.appleUserId)
        let appToken = ConnectedAppleAccount.deterministicAppAccountToken(forAppleUserId: acct.appleUserId).uuidString
        let req = AccountSyncRequestDto(
            platform: "ios",
            email: acct.email,
            tokenHash: tokenHash,
            displayName: acct.displayName,
            tier: membershipTier.rawValue,
            activeSku: storeKit.activeSku ?? "",
            eliteTheme: eliteTheme.rawValue,
            appleTransactionJws: storeKit.latestSignedJws,
            appleAppAccountToken: appToken
        )
        if let res = await accountClient.syncAccount(req) {
            if let serverTier = MembershipTier(rawValue: res.tier) {
                self.membershipTier = serverTier
            }
            if let serverTheme = EliteTheme(rawValue: res.eliteTheme), membershipTier.isPaidTier {
                self.eliteTheme = serverTheme
            }
            appleAuth.updateSyncedMetadata(displayName: res.displayName, receiptId: res.welcomeReceiptId)
        }
    }

    func deleteConnectedAppleAccount() async -> Bool {
        guard let acct = appleAuth.account else { return false }
        let tokenHash = ConnectedAppleAccount.deterministicTokenHash(forAppleUserId: acct.appleUserId)
        let req = AccountDeleteRequestDto(
            email: acct.email,
            tokenHash: tokenHash,
            appleAuthorizationCode: appleAuth.lastAuthorizationCode
        )
        let deleted = await accountClient.deleteAccount(req)
        appleAuth.clearLocalAccount()
        self.membershipTier = .free
        self.eliteTheme = .classic
        return deleted
    }

    private func applyVerifiedEntitlement(tier: MembershipTier, sku: String, jws: String) {
        self.membershipTier = tier
        if eliteTheme == .classic && tier.isPaidTier {
            self.eliteTheme = .eliteGold
        }
        Task { await syncConnectedAppleAccount() }
    }

    private func syncWidgetSnapshot() {
        let top = catalog.games.prefix(4).map { game -> WidgetGameSlot in
            let mode = selectedMode(for: game.id)
            let fps = resolveProfile(for: game.id, mode: mode)?.effectiveTargetFps ?? 60
            return WidgetGameSlot(id: game.id, title: game.title, modeRaw: mode.rawValue, targetFps: fps)
        }
        let snapshot = WidgetCockpitSnapshot(
            chipDisplayName: hardware.chipDisplayName,
            thermalLevelRaw: hardware.thermalLevel.rawValue,
            maxRefreshHz: hardware.effectiveRefreshHz,
            isLowPowerMode: hardware.isLowPowerModeEnabled,
            eliteThemeRaw: eliteTheme.rawValue,
            languageCode: resolvedLanguage,
            topGames: top
        )
        SharedCockpitStore.saveSnapshot(snapshot)
        WidgetCenter.shared.reloadAllTimelines()
    }

    private func startLiveActivity(for session: ActiveGameSession) async {
        guard ActivityAuthorizationInfo().areActivitiesEnabled else { return }
        await endLiveActivities()
        let attrs = FpsPalSessionAttributes(
            gameId: session.gameId,
            gameTitle: session.gameTitle,
            chipDisplayName: hardware.chipDisplayName,
            startedAt: Date()
        )
        let state = FpsPalSessionAttributes.ContentState(
            comfortModeRaw: session.comfortMode.rawValue,
            targetFps: session.targetFps,
            thermalLevelRaw: hardware.thermalLevel.rawValue,
            lowPowerWarning: hardware.isLowPowerModeEnabled
        )
        do {
            _ = try Activity.request(
                attributes: attrs,
                content: ActivityContent(state: state, staleDate: nil),
                pushType: nil
            )
        } catch {
            // Gracefully fallback to in-app Active Session banner
        }
    }

    private func updateLiveActivity(for session: ActiveGameSession) async {
        let state = FpsPalSessionAttributes.ContentState(
            comfortModeRaw: session.comfortMode.rawValue,
            targetFps: session.targetFps,
            thermalLevelRaw: hardware.thermalLevel.rawValue,
            lowPowerWarning: hardware.isLowPowerModeEnabled
        )
        for activity in Activity<FpsPalSessionAttributes>.activities {
            await activity.update(ActivityContent(state: state, staleDate: nil))
        }
    }

    private func endLiveActivities() async {
        for activity in Activity<FpsPalSessionAttributes>.activities {
            await activity.end(nil, dismissalPolicy: .immediate)
        }
    }

    private func observeSystemThermalAndPower() {
        NotificationCenter.default.addObserver(
            forName: ProcessInfo.thermalStateDidChangeNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor in self?.refreshHardware() }
        }
        NotificationCenter.default.addObserver(
            forName: Notification.Name.NSProcessInfoPowerStateDidChange,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor in self?.refreshHardware() }
        }
    }

    #if DEBUG
    private func handleDebugLaunchArguments() async {
        let args = ProcessInfo.processInfo.arguments
        if args.contains("--seed-demo-sessions") && sessionHistory.isEmpty {
            let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
            sessionHistory = [
                SessionThermalSummary(
                    gameId: "pubg_mobile",
                    gameTitle: "PUBG Mobile",
                    profileId: "pubg_tier_s_balanced_v1",
                    comfortMode: .balanced,
                    targetFps: 90,
                    startedAtEpochMs: nowMs - 24 * 60_000,
                    endedAtEpochMs: nowMs - 2 * 60_000,
                    durationMinutes: 22,
                    startThermalLevel: .nominal,
                    endThermalLevel: .fair,
                    peakThermalLevel: .fair,
                    startBatteryPercent: 86,
                    endBatteryPercent: 79
                ),
                SessionThermalSummary(
                    gameId: "genshin_impact",
                    gameTitle: "Genshin Impact",
                    profileId: "genshin_tier_s_cool_battery_v1",
                    comfortMode: .coolBattery,
                    targetFps: 60,
                    startedAtEpochMs: nowMs - 86_400_000,
                    endedAtEpochMs: nowMs - 86_400_000 + 28 * 60_000,
                    durationMinutes: 28,
                    startThermalLevel: .nominal,
                    endThermalLevel: .nominal,
                    peakThermalLevel: .nominal,
                    startBatteryPercent: 92,
                    endBatteryPercent: 83
                ),
            ]
            SharedCockpitStore.saveHistory(sessionHistory)
        }
        if args.contains("--demo-tour") {
            Task { @MainActor in
                try? await Task.sleep(nanoseconds: 2_500_000_000)
                if let firstGame = self.catalog.games.first {
                    self.selectedGameForNavigation = firstGame
                }
                try? await Task.sleep(nanoseconds: 2_800_000_000)
                self.selectedGameForNavigation = nil
                self.selectedTab = .health
                try? await Task.sleep(nanoseconds: 2_800_000_000)
                self.selectedTab = .elite
                try? await Task.sleep(nanoseconds: 2_500_000_000)
                self.setLanguage(.tr)
                self.selectedTab = .settings
            }
        }
    }
    #endif
}
