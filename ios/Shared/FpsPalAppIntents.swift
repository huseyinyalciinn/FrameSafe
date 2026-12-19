import ActivityKit
import AppIntents
import Foundation
import FpsPalCore
import WidgetKit

public struct SwitchComfortModeIntent: LiveActivityIntent {
    public static var title: LocalizedStringResource = "Switch FpsPal Comfort Mode"
    public static var description = IntentDescription("Switches the active FpsPal match comfort mode directly from Dynamic Island or Lock Screen.")

    @Parameter(title: "Mode")
    public var modeRaw: String

    public init() {
        self.modeRaw = ComfortMode.balanced.rawValue
    }

    public init(mode: ComfortMode) {
        self.modeRaw = mode.rawValue
    }

    public func perform() async throws -> some IntentResult {
        let mode = ComfortMode(rawValue: modeRaw) ?? .balanced
        let thermal = AppleThermalLevel(processThermalState: ProcessInfo.processInfo.thermalState)
        let lowPower = ProcessInfo.processInfo.isLowPowerModeEnabled
        var updatedFps = 60

        if let session = SharedCockpitStore.loadActiveSession() {
            if let catalog = try? BundledCatalogLoader.loadBundledCatalog(),
               let game = catalog.games.first(where: { $0.id == session.gameId }),
               let profile = game.profile(for: .tierS, mode: mode) {
                updatedFps = lowPower ? min(profile.targetFps, 60) : profile.targetFps
            } else {
                updatedFps = session.targetFps
            }
            let nextSession = session.updating(mode: mode, targetFps: updatedFps, currentThermal: thermal)
            SharedCockpitStore.saveActiveSession(nextSession)
        }

        let nextState = FpsPalSessionAttributes.ContentState(
            comfortModeRaw: mode.rawValue,
            targetFps: updatedFps,
            thermalLevelRaw: thermal.rawValue,
            lowPowerWarning: lowPower
        )
        for activity in Activity<FpsPalSessionAttributes>.activities {
            await activity.update(ActivityContent(state: nextState, staleDate: nil))
        }
        WidgetCenter.shared.reloadAllTimelines()
        return .result()
    }
}

public struct EndGameSessionIntent: LiveActivityIntent {
    public static var title: LocalizedStringResource = "End FpsPal Match Session"
    public static var description = IntentDescription("Ends the active FpsPal match and records your on-device thermal report.")

    public init() {}

    public func perform() async throws -> some IntentResult {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let thermal = AppleThermalLevel(processThermalState: ProcessInfo.processInfo.thermalState)
        if let active = SharedCockpitStore.loadActiveSession() {
            if let summary = SessionReportEngine.buildReport(
                session: active,
                endedAtEpochMs: nowMs,
                endThermalLevel: thermal,
                endBatteryPercent: nil
            ) {
                let updated = SessionReportEngine.upsert(existing: SharedCockpitStore.loadHistory(), summary: summary)
                SharedCockpitStore.saveHistory(updated)
            }
            SharedCockpitStore.saveActiveSession(nil)
        }
        for activity in Activity<FpsPalSessionAttributes>.activities {
            await activity.end(nil, dismissalPolicy: .immediate)
        }
        WidgetCenter.shared.reloadAllTimelines()
        return .result()
    }
}

public struct StartFpsPalCockpitIntent: AppIntent {
    public static var title: LocalizedStringResource = "Open FpsPal Game Cockpit"
    public static var description = IntentDescription("Opens FpsPal so you can check live thermal readiness and launch your game with Dynamic Island.")
    public static var openAppWhenRun: Bool = true

    public init() {}

    public func perform() async throws -> some IntentResult {
        .result()
    }
}

public struct FpsPalShortcutsProvider: AppShortcutsProvider {
    public static var appShortcuts: [AppShortcut] {
        AppShortcut(
            intent: StartFpsPalCockpitIntent(),
            phrases: [
                "Open \(.applicationName) Cockpit",
                "Check gaming readiness in \(.applicationName)",
            ],
            shortTitle: "Game Cockpit",
            systemImageName: "gamecontroller.fill"
        )
    }
}
