import Foundation

public struct ProfileCatalog: Codable, Equatable, Sendable {
    public let schemaVersion: Int
    public let catalogVersion: String
    public let games: [GameCatalogEntry]
    public let socCatalog: [SocCatalogEntry]
    public let deviceOverrides: [DeviceOverride]

    public init(
        schemaVersion: Int,
        catalogVersion: String,
        games: [GameCatalogEntry] = [],
        socCatalog: [SocCatalogEntry] = [],
        deviceOverrides: [DeviceOverride] = []
    ) {
        self.schemaVersion = schemaVersion
        self.catalogVersion = catalogVersion
        self.games = games
        self.socCatalog = socCatalog
        self.deviceOverrides = deviceOverrides
    }
}

public struct CatalogManifest: Codable, Equatable, Sendable {
    public let schemaVersion: Int
    public let catalogVersion: String
    public let profilesUrl: String
    public let sha256: String?

    public init(schemaVersion: Int, catalogVersion: String, profilesUrl: String, sha256: String? = nil) {
        self.schemaVersion = schemaVersion
        self.catalogVersion = catalogVersion
        self.profilesUrl = profilesUrl
        self.sha256 = sha256
    }
}

public enum ComfortTier: String, Codable, CaseIterable, Equatable, Hashable, Sendable {
    case tierS = "TIER_S"
    case tierA = "TIER_A"
    case tierB = "TIER_B"
    case tierC = "TIER_C"
    case tierD = "TIER_D"

    public func stepDown() -> ComfortTier {
        switch self {
        case .tierS: return .tierA
        case .tierA: return .tierB
        case .tierB: return .tierC
        case .tierC: return .tierD
        case .tierD: return .tierD
        }
    }
}

public enum ComfortMode: String, Codable, CaseIterable, Equatable, Hashable, Sendable {
    case coolBattery = "cool_battery"
    case balanced = "balanced"
    case maxStable = "max_stable"
}

public struct LocalizedText: Codable, Equatable, Sendable {
    public let tr: String
    public let en: String
    public let i18n: [String: String]

    public init(tr: String = "", en: String = "", i18n: [String: String] = [:]) {
        self.tr = tr
        self.en = en
        self.i18n = i18n
    }

    enum CodingKeys: String, CodingKey {
        case tr, en, i18n
    }

    public init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        self.tr = try c.decodeIfPresent(String.self, forKey: .tr) ?? ""
        self.en = try c.decodeIfPresent(String.self, forKey: .en) ?? ""
        self.i18n = try c.decodeIfPresent([String: String].self, forKey: .i18n) ?? [:]
    }

    public var hasContent: Bool {
        !tr.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ||
        !en.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ||
        i18n.values.contains { !$0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }
    }

    public func resolve(languageCode: String) -> String {
        resolveLocalizedValue(
            languageCode: languageCode,
            tr: tr,
            en: en,
            i18n: i18n,
            isNonEmpty: { !$0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }
        )
    }
}

public struct LocalizedStringList: Codable, Equatable, Sendable {
    public let tr: [String]
    public let en: [String]
    public let i18n: [String: [String]]

    public init(tr: [String] = [], en: [String] = [], i18n: [String: [String]] = [:]) {
        self.tr = tr
        self.en = en
        self.i18n = i18n
    }

    enum CodingKeys: String, CodingKey {
        case tr, en, i18n
    }

    public init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        self.tr = try c.decodeIfPresent([String].self, forKey: .tr) ?? []
        self.en = try c.decodeIfPresent([String].self, forKey: .en) ?? []
        self.i18n = try c.decodeIfPresent([String: [String]].self, forKey: .i18n) ?? [:]
    }

    public func resolve(languageCode: String) -> [String] {
        resolveLocalizedValue(
            languageCode: languageCode,
            tr: tr,
            en: en,
            i18n: i18n,
            isNonEmpty: { !$0.isEmpty }
        )
    }
}

private func resolveLocalizedValue<T>(
    languageCode: String,
    tr: T,
    en: T,
    i18n: [String: T],
    isNonEmpty: (T) -> Bool
) -> T {
    let fallback = isNonEmpty(en) ? en : tr
    let normalized = languageCode
        .trimmingCharacters(in: .whitespacesAndNewlines)
        .replacingOccurrences(of: "_", with: "-")
        .lowercased()
    if normalized.isEmpty || normalized.hasPrefix("en") { return fallback }
    if normalized.hasPrefix("tr") { return isNonEmpty(tr) ? tr : en }

    let candidates: [String]
    if normalized == "id" || normalized == "in" || normalized.hasPrefix("id-") || normalized.hasPrefix("in-") {
        candidates = ["id", "in"]
    } else if normalized == "pt-br" || normalized == "pt-rbr" || normalized == "pt" || normalized.hasPrefix("pt-") {
        candidates = ["pt-BR", "pt"]
    } else if normalized == "es" || normalized.hasPrefix("es-") {
        candidates = ["es"]
    } else {
        let prefix = String(normalized.split(separator: "-").first ?? Substring(normalized))
        candidates = prefix == normalized ? [normalized] : [normalized, prefix]
    }

    for key in candidates {
        if let direct = i18n[key], isNonEmpty(direct) {
            return direct
        }
        if let ci = i18n.first(where: { $0.key.caseInsensitiveCompare(key) == .orderedSame && isNonEmpty($0.value) })?.value {
            return ci
        }
    }
    return fallback
}

public struct SettingRecommendation: Codable, Equatable, Identifiable, Sendable {
    public var id: String { key }
    public let key: String
    public let label: LocalizedText
    public let value: LocalizedText
    public let reason: LocalizedText

    public init(key: String, label: LocalizedText, value: LocalizedText, reason: LocalizedText) {
        self.key = key
        self.label = label
        self.value = value
        self.reason = reason
    }
}

public struct GameComfortProfile: Codable, Equatable, Sendable {
    public let profileId: String
    public let targetFps: Int
    public let summary: LocalizedText
    public let settings: [SettingRecommendation]
    public let tips: LocalizedStringList

    public init(
        profileId: String,
        targetFps: Int,
        summary: LocalizedText,
        settings: [SettingRecommendation] = [],
        tips: LocalizedStringList = LocalizedStringList()
    ) {
        self.profileId = profileId
        self.targetFps = targetFps
        self.summary = summary
        self.settings = settings
        self.tips = tips
    }
}

public struct GameCatalogEntry: Codable, Equatable, Hashable, Identifiable, Sendable {
    public let id: String

    public func hash(into hasher: inout Hasher) {
        hasher.combine(id)
    }
    public let packageNames: [String]
    public let title: String
    public let genre: String
    public let iosAppStoreId: String?
    public let iosRegionalAppStoreIds: [String]
    public let iosUrlSchemes: [String]
    public let profilesByTier: [String: [String: GameComfortProfile]]

    enum CodingKeys: String, CodingKey {
        case id, packageNames, title, genre, iosAppStoreId, iosRegionalAppStoreIds, iosUrlSchemes, profilesByTier
    }

    public init(
        id: String,
        packageNames: [String],
        title: String,
        genre: String,
        iosAppStoreId: String? = nil,
        iosRegionalAppStoreIds: [String] = [],
        iosUrlSchemes: [String] = [],
        profilesByTier: [String: [String: GameComfortProfile]] = [:]
    ) {
        self.id = id
        self.packageNames = packageNames
        self.title = title
        self.genre = genre
        self.iosAppStoreId = iosAppStoreId
        self.iosRegionalAppStoreIds = iosRegionalAppStoreIds
        self.iosUrlSchemes = iosUrlSchemes
        self.profilesByTier = profilesByTier
    }

    public init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        self.id = try c.decode(String.self, forKey: .id)
        self.packageNames = try c.decodeIfPresent([String].self, forKey: .packageNames) ?? []
        self.title = try c.decode(String.self, forKey: .title)
        self.genre = try c.decode(String.self, forKey: .genre)
        self.iosAppStoreId = try c.decodeIfPresent(String.self, forKey: .iosAppStoreId)
        self.iosRegionalAppStoreIds = try c.decodeIfPresent([String].self, forKey: .iosRegionalAppStoreIds) ?? []
        self.iosUrlSchemes = try c.decodeIfPresent([String].self, forKey: .iosUrlSchemes) ?? []
        self.profilesByTier = try c.decodeIfPresent([String: [String: GameComfortProfile]].self, forKey: .profilesByTier) ?? [:]
    }

    public func profile(for tier: ComfortTier, mode: ComfortMode) -> GameComfortProfile? {
        profilesByTier[tier.rawValue]?[mode.rawValue]
    }

    public var appStoreURL: URL? {
        guard let id = iosAppStoreId, !id.isEmpty else { return nil }
        return URL(string: "https://apps.apple.com/app/id\(id)")
    }
}

public struct SocCatalogEntry: Codable, Equatable, Identifiable, Sendable {
    public let id: String
    public let displayName: String
    public let socModels: [String]
    public let gpuPatterns: [String]
    public let tier: ComfortTier

    public init(
        id: String,
        displayName: String,
        socModels: [String] = [],
        gpuPatterns: [String] = [],
        tier: ComfortTier
    ) {
        self.id = id
        self.displayName = displayName
        self.socModels = socModels
        self.gpuPatterns = gpuPatterns
        self.tier = tier
    }
}

public struct DeviceOverride: Codable, Equatable, Sendable {
    public let manufacturer: String
    public let modelPatterns: [String]
    public let forcedTier: ComfortTier
    public let thermalNote: LocalizedText?

    public init(
        manufacturer: String,
        modelPatterns: [String],
        forcedTier: ComfortTier,
        thermalNote: LocalizedText? = nil
    ) {
        self.manufacturer = manufacturer
        self.modelPatterns = modelPatterns
        self.forcedTier = forcedTier
        self.thermalNote = thermalNote
    }
}

public enum CatalogDecodeError: Error, Equatable, Sendable {
    case resourceNotFound
    case unsupportedSchema(Int)
    case invalidUtf8
}

public enum BundledCatalogLoader {
    public static func decodeCatalog(from data: Data) throws -> ProfileCatalog {
        let catalog = try JSONDecoder().decode(ProfileCatalog.self, from: data)
        guard catalog.schemaVersion >= 1 else {
            throw CatalogDecodeError.unsupportedSchema(catalog.schemaVersion)
        }
        return catalog
    }

    public static func decodeCatalog(rawJson: String) throws -> ProfileCatalog {
        guard let data = rawJson.data(using: .utf8) else {
            throw CatalogDecodeError.invalidUtf8
        }
        return try decodeCatalog(from: data)
    }

    public static func decodeManifest(from data: Data) throws -> CatalogManifest {
        try JSONDecoder().decode(CatalogManifest.self, from: data)
    }

    public static func loadBundledRawJson() throws -> String {
        guard let url = Bundle.module.url(forResource: "profiles_v1", withExtension: "json") else {
            throw CatalogDecodeError.resourceNotFound
        }
        return try String(contentsOf: url, encoding: .utf8)
    }

    public static func loadBundledCatalog() throws -> ProfileCatalog {
        let raw = try loadBundledRawJson()
        return try decodeCatalog(rawJson: raw)
    }
}
