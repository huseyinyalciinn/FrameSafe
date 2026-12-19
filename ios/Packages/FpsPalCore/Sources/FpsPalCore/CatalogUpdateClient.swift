import CryptoKit
import Foundation

public protocol CatalogHttpTransport: Sendable {
    func getData(from url: URL) async throws -> Data
}

public struct URLSessionCatalogTransport: CatalogHttpTransport {
    private let userAgent: String

    public init(userAgent: String = "FpsPal-iOS/1.0.0") {
        self.userAgent = userAgent
    }

    public func getData(from url: URL) async throws -> Data {
        var req = URLRequest(url: url)
        req.timeoutInterval = 12
        req.setValue(userAgent, forHTTPHeaderField: "User-Agent")
        let (data, response) = try await URLSession.shared.data(for: req)
        if let http = response as? HTTPURLResponse, !(200...299).contains(http.statusCode) {
            throw URLError(.badServerResponse)
        }
        return data
    }
}

public protocol CatalogLocalStore: Sendable {
    func readBundledRawJson() throws -> String
    func readCachedRawJson() -> String?
    func writeCachedRawJson(_ rawJson: String) throws
    func clearCachedCatalog()
}

public struct FileCatalogLocalStore: CatalogLocalStore {
    private let cacheURL: URL

    public init(cacheDirectory: URL? = nil) {
        let dir = cacheDirectory ?? FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask).first
            ?? URL(fileURLWithPath: NSTemporaryDirectory())
        self.cacheURL = dir.appendingPathComponent("fpspal_profiles_cache_v1.json")
    }

    public func readBundledRawJson() throws -> String {
        try BundledCatalogLoader.loadBundledRawJson()
    }

    public func readCachedRawJson() -> String? {
        try? String(contentsOf: cacheURL, encoding: .utf8)
    }

    public func writeCachedRawJson(_ rawJson: String) throws {
        try rawJson.write(to: cacheURL, atomically: true, encoding: .utf8)
    }

    public func clearCachedCatalog() {
        try? FileManager.default.removeItem(at: cacheURL)
    }
}

public enum CatalogSource: String, Codable, Equatable, Sendable {
    case bundled = "BUNDLED"
    case cachedCdn = "CACHED_CDN"
}

public struct LoadedCatalog: Equatable, Sendable {
    public let catalog: ProfileCatalog
    public let source: CatalogSource

    public init(catalog: ProfileCatalog, source: CatalogSource) {
        self.catalog = catalog
        self.source = source
    }
}

public enum CatalogUpdateResult: Equatable, Sendable {
    case updated(catalog: ProfileCatalog, previousVersion: String)
    case upToDate(currentVersion: String)
    case throttled(currentVersion: String, nextAllowedAtEpochMs: Int64)
    case incompatibleSchema(remoteSchemaVersion: Int, supportedSchemaVersion: Int)
    case checksumMismatch(expectedSha256: String, actualSha256: String)
    case invalidPayload(reason: String)
    case networkError(message: String)
}

public struct CatalogUpdaterConfig: Equatable, Sendable {
    public static let defaultManifestURL = "https://framesafe-api.huseyinyalciinn.workers.dev/v1/catalog/manifest.json"
    public static let supportedSchemaVersion = 1
    public static let defaultSilentIntervalMs: Int64 = 24 * 60 * 60 * 1000

    public let manifestURL: String
    public let supportedSchemaVersion: Int
    public let silentCheckIntervalMs: Int64

    public init(
        manifestURL: String = Self.defaultManifestURL,
        supportedSchemaVersion: Int = Self.supportedSchemaVersion,
        silentCheckIntervalMs: Int64 = Self.defaultSilentIntervalMs
    ) {
        self.manifestURL = manifestURL
        self.supportedSchemaVersion = supportedSchemaVersion
        self.silentCheckIntervalMs = silentCheckIntervalMs
    }
}

public struct CatalogUpdateClient: Sendable {
    private let localStore: CatalogLocalStore
    private let transport: CatalogHttpTransport
    private let config: CatalogUpdaterConfig
    private let nowEpochMsProvider: @Sendable () -> Int64

    public init(
        localStore: CatalogLocalStore = FileCatalogLocalStore(),
        transport: CatalogHttpTransport = URLSessionCatalogTransport(),
        config: CatalogUpdaterConfig = CatalogUpdaterConfig(),
        nowEpochMsProvider: @escaping @Sendable () -> Int64 = { Int64(Date().timeIntervalSince1970 * 1000) }
    ) {
        self.localStore = localStore
        self.transport = transport
        self.config = config
        self.nowEpochMsProvider = nowEpochMsProvider
    }

    public func loadOfflineFirst() throws -> LoadedCatalog {
        let bundledRaw = try localStore.readBundledRawJson()
        let bundled = try BundledCatalogLoader.decodeCatalog(rawJson: bundledRaw)

        if let cachedRaw = localStore.readCachedRawJson(),
           !cachedRaw.isEmpty,
           let cached = try? BundledCatalogLoader.decodeCatalog(rawJson: cachedRaw),
           isCatalogValid(cached),
           CatalogVersionComparator.compare(cached.catalogVersion, bundled.catalogVersion) >= 0 {
            return LoadedCatalog(catalog: cached, source: .cachedCdn)
        } else {
            localStore.clearCachedCatalog()
        }
        return LoadedCatalog(catalog: bundled, source: .bundled)
    }

    public func checkAndUpdate(
        currentCatalog: ProfileCatalog,
        lastCheckEpochMs: Int64,
        force: Bool = false
    ) async -> CatalogUpdateResult {
        let now = nowEpochMsProvider()
        if !force && lastCheckEpochMs > 0 {
            let elapsed = now - lastCheckEpochMs
            if elapsed >= 0 && elapsed < config.silentCheckIntervalMs {
                return .throttled(
                    currentVersion: currentCatalog.catalogVersion,
                    nextAllowedAtEpochMs: lastCheckEpochMs + config.silentCheckIntervalMs
                )
            }
        }

        guard let manifestURL = URL(string: config.manifestURL), manifestURL.scheme?.lowercased() == "https" else {
            return .invalidPayload(reason: "Manifest URL must use HTTPS")
        }

        let manifestData: Data
        do {
            manifestData = try await transport.getData(from: manifestURL)
        } catch {
            return .networkError(message: error.localizedDescription)
        }

        let manifest: CatalogManifest
        do {
            manifest = try BundledCatalogLoader.decodeManifest(from: manifestData)
        } catch {
            return .invalidPayload(reason: "Invalid manifest JSON")
        }

        if manifest.schemaVersion != config.supportedSchemaVersion {
            return .incompatibleSchema(
                remoteSchemaVersion: manifest.schemaVersion,
                supportedSchemaVersion: config.supportedSchemaVersion
            )
        }

        if !CatalogVersionComparator.isNewer(manifest.catalogVersion, than: currentCatalog.catalogVersion) {
            return .upToDate(currentVersion: currentCatalog.catalogVersion)
        }

        guard let profilesURL = URL(string: manifest.profilesUrl),
              profilesURL.scheme?.lowercased() == "https" else {
            return .invalidPayload(reason: "Catalog URL must use HTTPS")
        }

        let profilesData: Data
        do {
            profilesData = try await transport.getData(from: profilesURL)
        } catch {
            return .networkError(message: error.localizedDescription)
        }

        if let expectedSha = manifest.sha256?.trimmingCharacters(in: .whitespacesAndNewlines),
           !expectedSha.isEmpty {
            let actualSha = Self.sha256Hex(profilesData)
            if actualSha.caseInsensitiveCompare(expectedSha) != .orderedSame {
                return .checksumMismatch(expectedSha256: expectedSha, actualSha256: actualSha)
            }
        }

        guard let profilesRaw = String(data: profilesData, encoding: .utf8),
              let decoded = try? BundledCatalogLoader.decodeCatalog(rawJson: profilesRaw),
              isCatalogValid(decoded) else {
            return .invalidPayload(reason: "Invalid catalog payload")
        }

        if !CatalogVersionComparator.isNewer(decoded.catalogVersion, than: currentCatalog.catalogVersion) {
            return .upToDate(currentVersion: currentCatalog.catalogVersion)
        }

        do {
            try localStore.writeCachedRawJson(profilesRaw)
        } catch {
            return .invalidPayload(reason: "Failed to persist cached catalog")
        }

        return .updated(catalog: decoded, previousVersion: currentCatalog.catalogVersion)
    }

    private func isCatalogValid(_ catalog: ProfileCatalog) -> Bool {
        catalog.schemaVersion == config.supportedSchemaVersion &&
        !catalog.catalogVersion.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
        !catalog.games.isEmpty &&
        !catalog.socCatalog.isEmpty
    }

    public static func sha256Hex(_ data: Data) -> String {
        let digest = SHA256.hash(data: data)
        return digest.map { String(format: "%02x", $0) }.joined()
    }

    public static func sha256Hex(_ text: String) -> String {
        sha256Hex(Data(text.utf8))
    }
}
