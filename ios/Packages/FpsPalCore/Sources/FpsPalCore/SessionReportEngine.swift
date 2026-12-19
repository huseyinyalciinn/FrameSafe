import Foundation

public enum SessionThermalVerdict: String, Codable, Equatable, Sendable {
    case cool = "COOL"
    case warm = "WARM"
    case hot = "HOT"
}

public struct ActiveGameSession: Codable, Equatable, Sendable {
    public let gameId: String
    public let gameTitle: String
    public let profileId: String
    public let comfortMode: ComfortMode
    public let targetFps: Int
    public let startedAtEpochMs: Int64
    public let startThermalLevel: AppleThermalLevel
    public let peakThermalLevel: AppleThermalLevel
    public let startBatteryPercent: Int?

    public init(
        gameId: String,
        gameTitle: String,
        profileId: String,
        comfortMode: ComfortMode,
        targetFps: Int,
        startedAtEpochMs: Int64,
        startThermalLevel: AppleThermalLevel,
        peakThermalLevel: AppleThermalLevel? = nil,
        startBatteryPercent: Int?
    ) {
        self.gameId = gameId
        self.gameTitle = gameTitle
        self.profileId = profileId
        self.comfortMode = comfortMode
        self.targetFps = targetFps
        self.startedAtEpochMs = startedAtEpochMs
        self.startThermalLevel = startThermalLevel
        self.peakThermalLevel = max(startThermalLevel, peakThermalLevel ?? startThermalLevel)
        self.startBatteryPercent = startBatteryPercent
    }

    public func updating(mode: ComfortMode, targetFps: Int, currentThermal: AppleThermalLevel) -> ActiveGameSession {
        ActiveGameSession(
            gameId: gameId,
            gameTitle: gameTitle,
            profileId: profileId,
            comfortMode: mode,
            targetFps: targetFps,
            startedAtEpochMs: startedAtEpochMs,
            startThermalLevel: startThermalLevel,
            peakThermalLevel: max(peakThermalLevel, currentThermal),
            startBatteryPercent: startBatteryPercent
        )
    }
}

public struct SessionThermalSummary: Codable, Equatable, Identifiable, Sendable {
    public var id: String { "\(gameId)_\(startedAtEpochMs)" }
    public let gameId: String
    public let gameTitle: String
    public let profileId: String
    public let comfortMode: ComfortMode
    public let targetFps: Int
    public let startedAtEpochMs: Int64
    public let endedAtEpochMs: Int64
    public let durationMinutes: Int
    public let startThermalLevel: AppleThermalLevel
    public let endThermalLevel: AppleThermalLevel
    public let peakThermalLevel: AppleThermalLevel
    public let startBatteryPercent: Int?
    public let endBatteryPercent: Int?
    public let votedChoice: VoteChoice?

    public init(
        gameId: String,
        gameTitle: String,
        profileId: String,
        comfortMode: ComfortMode,
        targetFps: Int,
        startedAtEpochMs: Int64,
        endedAtEpochMs: Int64,
        durationMinutes: Int,
        startThermalLevel: AppleThermalLevel,
        endThermalLevel: AppleThermalLevel,
        peakThermalLevel: AppleThermalLevel,
        startBatteryPercent: Int?,
        endBatteryPercent: Int?,
        votedChoice: VoteChoice? = nil
    ) {
        self.gameId = gameId
        self.gameTitle = gameTitle
        self.profileId = profileId
        self.comfortMode = comfortMode
        self.targetFps = targetFps
        self.startedAtEpochMs = startedAtEpochMs
        self.endedAtEpochMs = endedAtEpochMs
        self.durationMinutes = durationMinutes
        self.startThermalLevel = startThermalLevel
        self.endThermalLevel = endThermalLevel
        self.peakThermalLevel = peakThermalLevel
        self.startBatteryPercent = startBatteryPercent
        self.endBatteryPercent = endBatteryPercent
        self.votedChoice = votedChoice
    }

    public var batteryDropPercent: Int? {
        guard let start = startBatteryPercent, let end = endBatteryPercent else { return nil }
        return max(0, start - end)
    }

    public var verdict: SessionThermalVerdict {
        switch peakThermalLevel {
        case .nominal: return .cool
        case .fair: return .warm
        case .serious, .critical: return .hot
        }
    }
}

public struct GameSessionStats: Equatable, Identifiable, Sendable {
    public var id: String { gameId }
    public let gameId: String
    public let gameTitle: String
    public let sessions: Int
    public let avgDurationMinutes: Int
    public let peakThermalLevel: AppleThermalLevel
    public let avgBatteryDropPercent: Int?
}

public enum SessionReportEngine {
    public static let minReportDurationMs: Int64 = 60_000
    public static let staleSessionMs: Int64 = 6 * 60 * 60 * 1000
    public static let maxHistoryEntries: Int = 200
    private static let dayMs: Int64 = 24 * 60 * 60 * 1000

    public static func buildReport(
        session: ActiveGameSession,
        endedAtEpochMs: Int64,
        endThermalLevel: AppleThermalLevel,
        endBatteryPercent: Int?,
        minDurationMs: Int64 = minReportDurationMs
    ) -> SessionThermalSummary? {
        guard session.startedAtEpochMs > 0 else { return nil }
        let elapsed = endedAtEpochMs - session.startedAtEpochMs
        guard elapsed >= minDurationMs, elapsed <= staleSessionMs else { return nil }
        let durationMinutes = max(1, Int((Double(elapsed) / 60_000.0).rounded()))
        let peak = max(session.peakThermalLevel, endThermalLevel)
        return SessionThermalSummary(
            gameId: session.gameId,
            gameTitle: session.gameTitle,
            profileId: session.profileId,
            comfortMode: session.comfortMode,
            targetFps: session.targetFps,
            startedAtEpochMs: session.startedAtEpochMs,
            endedAtEpochMs: endedAtEpochMs,
            durationMinutes: durationMinutes,
            startThermalLevel: session.startThermalLevel,
            endThermalLevel: endThermalLevel,
            peakThermalLevel: peak,
            startBatteryPercent: session.startBatteryPercent,
            endBatteryPercent: endBatteryPercent
        )
    }

    public static func upsert(
        existing: [SessionThermalSummary],
        summary: SessionThermalSummary,
        maxEntries: Int = maxHistoryEntries
    ) -> [SessionThermalSummary] {
        let filtered = existing.filter {
            !($0.startedAtEpochMs == summary.startedAtEpochMs && $0.gameId == summary.gameId)
        }
        return ([summary] + filtered)
            .sorted { $0.endedAtEpochMs > $1.endedAtEpochMs }
            .prefix(maxEntries)
            .map { $0 }
    }

    public static func visible(
        all: [SessionThermalSummary],
        nowEpochMs: Int64,
        windowDays: Int
    ) -> [SessionThermalSummary] {
        let cutoff = nowEpochMs - Int64(max(1, windowDays)) * dayMs
        return all.filter { $0.endedAtEpochMs >= cutoff }
            .sorted { $0.endedAtEpochMs > $1.endedAtEpochMs }
    }

    public static func statsByGame(_ list: [SessionThermalSummary]) -> [GameSessionStats] {
        let grouped = Dictionary(grouping: list, by: { $0.gameId })
        return grouped.map { gameId, entries in
            let avgMin = max(1, Int((Double(entries.reduce(0) { $0 + $1.durationMinutes }) / Double(entries.count)).rounded()))
            let peak = entries.map(\.peakThermalLevel).max() ?? .nominal
            let drops = entries.compactMap(\.batteryDropPercent)
            let avgDrop = drops.isEmpty ? nil : Int((Double(drops.reduce(0, +)) / Double(drops.count)).rounded())
            return GameSessionStats(
                gameId: gameId,
                gameTitle: entries.first?.gameTitle ?? gameId,
                sessions: entries.count,
                avgDurationMinutes: avgMin,
                peakThermalLevel: peak,
                avgBatteryDropPercent: avgDrop
            )
        }
        .sorted {
            if $0.sessions != $1.sessions { return $0.sessions > $1.sessions }
            return $0.gameTitle < $1.gameTitle
        }
    }
}
