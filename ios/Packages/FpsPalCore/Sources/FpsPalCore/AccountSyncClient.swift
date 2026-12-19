import Foundation

public struct ConnectedAppleAccount: Codable, Equatable, Sendable {
    public let appleUserId: String
    public let email: String
    public let displayName: String
    public let connectedAtEpochMs: Int64
    public let lastSyncedEpochMs: Int64
    public let welcomeReceiptId: String?

    public init(
        appleUserId: String,
        email: String,
        displayName: String,
        connectedAtEpochMs: Int64,
        lastSyncedEpochMs: Int64 = 0,
        welcomeReceiptId: String? = nil
    ) {
        self.appleUserId = appleUserId
        self.email = email
        self.displayName = displayName
        self.connectedAtEpochMs = connectedAtEpochMs
        self.lastSyncedEpochMs = lastSyncedEpochMs
        self.welcomeReceiptId = welcomeReceiptId
    }

    public static func syntheticEmail(forAppleUserId userId: String) -> String {
        let slug = DeviceVoteBucketer.sanitizeSlug(userId)
        let prefix = slug.isEmpty ? "appleuser" : String(slug.prefix(40))
        return "\(prefix)@appleid.fpspal.app"
    }

    public static func deterministicTokenHash(forAppleUserId userId: String) -> String {
        CatalogUpdateClient.sha256Hex("siwa:\(userId.trimmingCharacters(in: .whitespacesAndNewlines))")
    }

    /// Deterministic UUIDv4-formatted `appAccountToken` derived from `tokenHash` so StoreKit 2
    /// transactions bind cleanly to this user account on `framesafe-api`.
    public static func deterministicAppAccountToken(forAppleUserId userId: String) -> UUID {
        let hex = deterministicTokenHash(forAppleUserId: userId)
        let p1 = hex.prefix(8)
        let p2 = hex.dropFirst(8).prefix(4)
        let p3 = "4" + hex.dropFirst(13).prefix(3)
        let p4 = "a" + hex.dropFirst(17).prefix(3)
        let p5 = hex.dropFirst(20).prefix(12)
        let formatted = "\(p1)-\(p2)-\(p3)-\(p4)-\(p5)"
        return UUID(uuidString: formatted) ?? UUID()
    }
}

public struct AccountSyncRequestDto: Codable, Equatable, Sendable {
    public let platform: String
    public let email: String
    public let tokenHash: String
    public let displayName: String
    public let tier: String
    public let activeSku: String
    public let eliteTheme: String
    public let appleTransactionJws: String
    public let appleAppAccountToken: String
    public let explicitDowngrade: Bool
    public let savedModesJson: String
    public let customGamesJson: String

    public init(
        platform: String = "ios",
        email: String,
        tokenHash: String,
        displayName: String,
        tier: String,
        activeSku: String,
        eliteTheme: String,
        appleTransactionJws: String = "",
        appleAppAccountToken: String = "",
        explicitDowngrade: Bool = false,
        savedModesJson: String = "{}",
        customGamesJson: String = "[]"
    ) {
        self.platform = platform
        self.email = email
        self.tokenHash = tokenHash
        self.displayName = displayName
        self.tier = tier
        self.activeSku = activeSku
        self.eliteTheme = eliteTheme
        self.appleTransactionJws = appleTransactionJws
        self.appleAppAccountToken = appleAppAccountToken
        self.explicitDowngrade = explicitDowngrade
        self.savedModesJson = savedModesJson
        self.customGamesJson = customGamesJson
    }
}

public struct AccountSyncResponseDto: Codable, Equatable, Sendable {
    public let status: String
    public let tier: String
    public let activeSku: String
    public let eliteTheme: String
    public let displayName: String
    public let savedModesJson: String
    public let customGamesJson: String
    public let welcomeReceiptId: String?
    public let welcomeSentAt: Int64
    public let purchaseVerified: Bool
    public let previewMode: Bool
    public let updatedAt: Int64
}

public struct AccountDeleteRequestDto: Codable, Equatable, Sendable {
    public let email: String
    public let tokenHash: String
    public let appleAuthorizationCode: String
    public let appleRefreshToken: String

    public init(
        email: String,
        tokenHash: String,
        appleAuthorizationCode: String = "",
        appleRefreshToken: String = ""
    ) {
        self.email = email
        self.tokenHash = tokenHash
        self.appleAuthorizationCode = appleAuthorizationCode
        self.appleRefreshToken = appleRefreshToken
    }
}

public struct AccountSyncClient: Sendable {
    public static let defaultBaseURL = "https://framesafe-api.huseyinyalciinn.workers.dev"
    private let baseURL: String
    private let userAgent: String

    public init(baseURL: String = Self.defaultBaseURL, userAgent: String = "FpsPal-iOS/1.0.0") {
        self.baseURL = baseURL
        self.userAgent = userAgent
    }

    public func syncAccount(_ payload: AccountSyncRequestDto) async -> AccountSyncResponseDto? {
        guard let url = URL(string: "\(baseURL)/v1/account/sync"),
              url.scheme?.lowercased() == "https" else {
            return nil
        }
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.timeoutInterval = 10
        req.setValue("application/json; charset=utf-8", forHTTPHeaderField: "Content-Type")
        req.setValue(userAgent, forHTTPHeaderField: "User-Agent")
        do {
            req.httpBody = try JSONEncoder().encode(payload)
            let (data, response) = try await URLSession.shared.data(for: req)
            guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
                return nil
            }
            return try JSONDecoder().decode(AccountSyncResponseDto.self, from: data)
        } catch {
            return nil
        }
    }

    public func deleteAccount(_ payload: AccountDeleteRequestDto) async -> Bool {
        guard let url = URL(string: "\(baseURL)/v1/account"),
              url.scheme?.lowercased() == "https" else {
            return false
        }
        var req = URLRequest(url: url)
        req.httpMethod = "DELETE"
        req.timeoutInterval = 10
        req.setValue("application/json; charset=utf-8", forHTTPHeaderField: "Content-Type")
        req.setValue(userAgent, forHTTPHeaderField: "User-Agent")
        do {
            req.httpBody = try JSONEncoder().encode(payload)
            let (_, response) = try await URLSession.shared.data(for: req)
            guard let http = response as? HTTPURLResponse else { return false }
            return (200...299).contains(http.statusCode)
        } catch {
            return false
        }
    }
}
