import ActivityKit
import Foundation

public struct FpsPalSessionAttributes: ActivityAttributes {
    public struct ContentState: Codable, Hashable, Sendable {
        public let comfortModeRaw: String
        public let targetFps: Int
        public let thermalLevelRaw: String
        public let lowPowerWarning: Bool

        public init(
            comfortModeRaw: String,
            targetFps: Int,
            thermalLevelRaw: String,
            lowPowerWarning: Bool
        ) {
            self.comfortModeRaw = comfortModeRaw
            self.targetFps = targetFps
            self.thermalLevelRaw = thermalLevelRaw
            self.lowPowerWarning = lowPowerWarning
        }
    }

    public let gameId: String
    public let gameTitle: String
    public let chipDisplayName: String
    public let startedAt: Date

    public init(gameId: String, gameTitle: String, chipDisplayName: String, startedAt: Date = Date()) {
        self.gameId = gameId
        self.gameTitle = gameTitle
        self.chipDisplayName = chipDisplayName
        self.startedAt = startedAt
    }
}
