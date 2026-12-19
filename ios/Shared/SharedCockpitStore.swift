import Foundation
import FpsPalCore

public struct WidgetGameSlot: Codable, Equatable, Identifiable, Sendable {
    public let id: String
    public let title: String
    public let modeRaw: String
    public let targetFps: Int

    public init(id: String, title: String, modeRaw: String, targetFps: Int) {
        self.id = id
        self.title = title
        self.modeRaw = modeRaw
        self.targetFps = targetFps
    }
}

public struct WidgetCockpitSnapshot: Codable, Equatable, Sendable {
    public let chipDisplayName: String
    public let thermalLevelRaw: String
    public let maxRefreshHz: Int
    public let isLowPowerMode: Bool
    public let eliteThemeRaw: String
    public let languageCode: String
    public let topGames: [WidgetGameSlot]
    public let updatedAtEpochMs: Int64

    public init(
        chipDisplayName: String,
        thermalLevelRaw: String,
        maxRefreshHz: Int,
        isLowPowerMode: Bool,
        eliteThemeRaw: String,
        languageCode: String,
        topGames: [WidgetGameSlot],
        updatedAtEpochMs: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
    ) {
        self.chipDisplayName = chipDisplayName
        self.thermalLevelRaw = thermalLevelRaw
        self.maxRefreshHz = maxRefreshHz
        self.isLowPowerMode = isLowPowerMode
        self.eliteThemeRaw = eliteThemeRaw
        self.languageCode = languageCode
        self.topGames = topGames
        self.updatedAtEpochMs = updatedAtEpochMs
    }

    public static let placeholder = WidgetCockpitSnapshot(
        chipDisplayName: "Apple A18 Pro",
        thermalLevelRaw: AppleThermalLevel.nominal.rawValue,
        maxRefreshHz: 120,
        isLowPowerMode: false,
        eliteThemeRaw: EliteTheme.classic.rawValue,
        languageCode: "en",
        topGames: [
            WidgetGameSlot(id: "pubg_mobile", title: "PUBG Mobile", modeRaw: ComfortMode.balanced.rawValue, targetFps: 90),
            WidgetGameSlot(id: "cod_mobile", title: "CoD: Mobile", modeRaw: ComfortMode.balanced.rawValue, targetFps: 90),
            WidgetGameSlot(id: "genshin_impact", title: "Genshin Impact", modeRaw: ComfortMode.coolBattery.rawValue, targetFps: 60),
            WidgetGameSlot(id: "mobile_legends", title: "Mobile Legends", modeRaw: ComfortMode.maxStable.rawValue, targetFps: 120),
        ]
    )
}

public enum SharedCockpitStore {
    public static let appGroupId = "group.com.huseyindev.framesafe"
    private static let keySnapshot = "fpspal_widget_snapshot_v1"
    private static let keyActiveSession = "fpspal_active_session_v1"
    private static let keyHistory = "fpspal_session_history_v1"

    public static var defaults: UserDefaults {
        UserDefaults(suiteName: appGroupId) ?? .standard
    }

    public static func saveSnapshot(_ snapshot: WidgetCockpitSnapshot) {
        if let data = try? JSONEncoder().encode(snapshot) {
            defaults.set(data, forKey: keySnapshot)
        }
    }

    public static func loadSnapshot() -> WidgetCockpitSnapshot {
        guard let data = defaults.data(forKey: keySnapshot),
              let decoded = try? JSONDecoder().decode(WidgetCockpitSnapshot.self, from: data) else {
            return .placeholder
        }
        return decoded
    }

    public static func saveActiveSession(_ session: ActiveGameSession?) {
        if let session, let data = try? JSONEncoder().encode(session) {
            defaults.set(data, forKey: keyActiveSession)
        } else {
            defaults.removeObject(forKey: keyActiveSession)
        }
    }

    public static func loadActiveSession() -> ActiveGameSession? {
        guard let data = defaults.data(forKey: keyActiveSession) else { return nil }
        return try? JSONDecoder().decode(ActiveGameSession.self, from: data)
    }

    public static func saveHistory(_ items: [SessionThermalSummary]) {
        if let data = try? JSONEncoder().encode(items) {
            defaults.set(data, forKey: keyHistory)
        }
    }

    public static func loadHistory() -> [SessionThermalSummary] {
        guard let data = defaults.data(forKey: keyHistory),
              let decoded = try? JSONDecoder().decode([SessionThermalSummary].self, from: data) else {
            return []
        }
        return decoded
    }
}
