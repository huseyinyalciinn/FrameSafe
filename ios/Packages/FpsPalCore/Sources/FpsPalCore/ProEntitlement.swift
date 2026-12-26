import Foundation

public enum MembershipTier: String, Codable, Equatable, Sendable {
    case free = "FREE"
    case pro = "PRO"
    case beastPro = "BEAST_PRO"

    public var isPaidTier: Bool { self != .free }
}

public enum EliteTheme: String, Codable, CaseIterable, Equatable, Sendable {
    case classic = "CLASSIC"
    case eliteGold = "ELITE_GOLD"
    case beastCrimson = "BEAST_CRIMSON"
    case cyberEmerald = "CYBER_EMERALD"
}

public enum AppLauncherIcon: String, Codable, CaseIterable, Equatable, Sendable {
    case `default` = "DEFAULT"
    case eliteGold = "ELITE_GOLD"
    case cyberEmerald = "CYBER_EMERALD"
    case beastCrimson = "BEAST_CRIMSON"

    public var alternateIconName: String? {
        switch self {
        case .default: return nil
        case .eliteGold: return "AppIconGold"
        case .cyberEmerald: return "AppIconCyber"
        case .beastCrimson: return "AppIconBeast"
        }
    }

    public func isUnlocked(for tier: MembershipTier) -> Bool {
        switch self {
        case .default: return true
        case .eliteGold, .cyberEmerald: return tier.isPaidTier
        case .beastCrimson: return tier == .beastPro
        }
    }
}

public enum IosProPlanCatalog: String, CaseIterable, Identifiable, Sendable {
    case monthly = "fpspal_pro_monthly"
    case season3m = "fpspal_pro_season_3m"
    case lifetime = "fpspal_pro_lifetime"

    public var id: String { rawValue }
    public var skuId: String { rawValue }

    public var isSubscription: Bool {
        self == .monthly || self == .season3m
    }

    public var fallbackPriceTr: String {
        switch self {
        case .monthly: return "49,99 TL / ay"
        case .season3m: return "119,99 TL / 3 ay"
        case .lifetime: return "249,99 TL"
        }
    }

    public var fallbackPriceUsd: String {
        switch self {
        case .monthly: return "$2.99 / mo"
        case .season3m: return "$3.99 / 3 mo"
        case .lifetime: return "$7.99"
        }
    }

    public func fallbackPrice(forLanguageCode lang: String) -> String {
        lang.lowercased().hasPrefix("tr") ? fallbackPriceTr : fallbackPriceUsd
    }
}

public enum ProPolicy {
    public static let freeHistoryDays = 7
    public static let proHistoryDays = 90
    public static let freeCustomGamesLimit = 1
    public static let proCustomGamesLimit = 50

    public static func historyWindowDays(for tier: MembershipTier) -> Int {
        tier.isPaidTier ? proHistoryDays : freeHistoryDays
    }

    public static func customGameLimit(for tier: MembershipTier) -> Int {
        tier.isPaidTier ? proCustomGamesLimit : freeCustomGamesLimit
    }
}

public struct IosBillingConfig: Equatable, Sendable {
    /// Flip to `true` once Apple App Store Connect IAP products and K6 CPA confirmation are active.
    /// When `false`, StoreKit 2 remains compiled and testable while the UI offers a clean Free v1.0 experience.
    public static let isCommercialPaywallEnabled: Bool = true
}

public struct CustomPinnedGame: Codable, Equatable, Identifiable, Sendable {
    public let id: String
    public let title: String
    public let urlScheme: String

    public init(id: String = UUID().uuidString, title: String, urlScheme: String) {
        self.id = id
        self.title = title
        self.urlScheme = urlScheme
    }
}
