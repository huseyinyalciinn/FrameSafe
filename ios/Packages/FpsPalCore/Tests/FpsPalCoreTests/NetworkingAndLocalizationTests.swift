import XCTest
@testable import FpsPalCore

private final class MockCatalogStore: CatalogLocalStore, @unchecked Sendable {
    var bundled: String
    var cached: String?
    init(bundled: String, cached: String? = nil) {
        self.bundled = bundled
        self.cached = cached
    }
    func readBundledRawJson() throws -> String { bundled }
    func readCachedRawJson() -> String? { cached }
    func writeCachedRawJson(_ rawJson: String) throws { cached = rawJson }
    func clearCachedCatalog() { cached = nil }
}

private struct MockCatalogTransport: CatalogHttpTransport {
    let responses: [String: Data]
    func getData(from url: URL) async throws -> Data {
        guard let data = responses[url.absoluteString] else {
            throw URLError(.fileDoesNotExist)
        }
        return data
    }
}

final class NetworkingAndLocalizationTests: XCTestCase {

    func testCommunityConfidenceHonestyAndBayesianBlend() {
        let empty = CommunityConfidenceEvaluator.evaluate(
            VoteSummaryDto(profileId: "p1", socKey: "apple_a18_pro", tier: .tierS)
        )
        XCTAssertEqual(empty.scope, .noVotesYet)
        XCTAssertNil(empty.stablePercent)
        XCTAssertFalse(empty.shouldWarnThermal)

        let early = CommunityConfidenceEvaluator.evaluate(
            VoteSummaryDto(profileId: "p1", socKey: "apple_a18_pro", tier: .tierS, socStable: 2, socHeated: 0, tierStable: 2, tierHeated: 0)
        )
        XCTAssertEqual(early.scope, .earlySamplesSoc)
        XCTAssertNil(early.stablePercent)
        XCTAssertTrue(early.isBayesianBlended)
        XCTAssertNotNil(early.bayesianStablePercent)

        let hot = CommunityConfidenceEvaluator.evaluate(
            VoteSummaryDto(profileId: "p1", socKey: "apple_a18_pro", tier: .tierS, socStable: 3, socHeated: 2, tierStable: 3, tierHeated: 2)
        )
        XCTAssertEqual(hot.scope, .sameSoc)
        XCTAssertEqual(hot.stablePercent, 60)
        XCTAssertTrue(hot.shouldWarnThermal)
        XCTAssertFalse(hot.isBayesianBlended)
    }

    func testVoterHashAndAccountTokenDeterminism() {
        let h1 = DeviceVoteBucketer.computeVoterHash(localSalt: "salt-1", profileId: "pubg_tier_s_balanced_v1", socKey: "apple_a18_pro")
        let h2 = DeviceVoteBucketer.computeVoterHash(localSalt: "salt-1", profileId: "pubg_tier_s_balanced_v1", socKey: "apple_a18_pro")
        XCTAssertEqual(h1, h2)
        XCTAssertEqual(h1.count, 64)

        let t1 = ConnectedAppleAccount.deterministicTokenHash(forAppleUserId: "001234.abcdef.9999")
        let t2 = ConnectedAppleAccount.deterministicTokenHash(forAppleUserId: "001234.abcdef.9999")
        XCTAssertEqual(t1, t2)
        XCTAssertEqual(t1.count, 64)

        let u1 = ConnectedAppleAccount.deterministicAppAccountToken(forAppleUserId: "001234.abcdef.9999")
        let u2 = ConnectedAppleAccount.deterministicAppAccountToken(forAppleUserId: "001234.abcdef.9999")
        XCTAssertEqual(u1, u2)
    }

    func testFeedbackValidator() {
        XCTAssertFalse(FeedbackValidator.isValidMessage("hi"))
        XCTAssertTrue(FeedbackValidator.isValidMessage("Please add Valorant Mobile"))
        XCTAssertEqual(FeedbackValidator.sanitizeMessage("  test\u{0000}msg  "), "testmsg")
    }

    func testCatalogUpdateClientThrottleHttpRejectAndChecksumMismatch() async throws {
        let bundledRaw = try BundledCatalogLoader.loadBundledRawJson()
        let bundled = try BundledCatalogLoader.decodeCatalog(rawJson: bundledRaw)
        let store = MockCatalogStore(bundled: bundledRaw)

        let throttledClient = CatalogUpdateClient(
            localStore: store,
            transport: MockCatalogTransport(responses: [:]),
            nowEpochMsProvider: { 10_000_000 }
        )
        let resThrottled = await throttledClient.checkAndUpdate(currentCatalog: bundled, lastCheckEpochMs: 9_999_000, force: false)
        if case .throttled = resThrottled {
            // expected
        } else {
            XCTFail("Expected throttled result")
        }

        let manifestUrl = "https://example.test/manifest.json"
        let badHttpManifest = Data(#"{"schemaVersion":1,"catalogVersion":"2026.12.25.1","profilesUrl":"http://insecure.test/p.json"}"#.utf8)
        let httpClient = CatalogUpdateClient(
            localStore: store,
            transport: MockCatalogTransport(responses: [manifestUrl: badHttpManifest]),
            config: CatalogUpdaterConfig(manifestURL: manifestUrl)
        )
        let resHttp = await httpClient.checkAndUpdate(currentCatalog: bundled, lastCheckEpochMs: 0, force: true)
        if case .invalidPayload = resHttp {
            // expected
        } else {
            XCTFail("Expected invalidPayload for non-HTTPS URL")
        }

        let profilesUrl = "https://example.test/profiles.json"
        let mismatchManifest = Data(#"{"schemaVersion":1,"catalogVersion":"2026.12.25.1","profilesUrl":"https://example.test/profiles.json","sha256":"0000000000000000000000000000000000000000000000000000000000000000"}"#.utf8)
        let mismatchClient = CatalogUpdateClient(
            localStore: store,
            transport: MockCatalogTransport(responses: [
                manifestUrl: mismatchManifest,
                profilesUrl: Data(bundledRaw.utf8),
            ]),
            config: CatalogUpdaterConfig(manifestURL: manifestUrl)
        )
        let resMismatch = await mismatchClient.checkAndUpdate(currentCatalog: bundled, lastCheckEpochMs: 0, force: true)
        if case .checksumMismatch = resMismatch {
            // expected
        } else {
            XCTFail("Expected checksumMismatch")
        }
    }

    func testLocalizationFiveLanguageKeyParityAndZeroForbiddenTokens() {
        let baseKeys = L10n.allKeys(for: "en")
        XCTAssertGreaterThanOrEqual(baseKeys.count, 80)
        let forbidden = ["shizuku", "pm disable-user", "ram cleaner", "game booster", "anti-ban", "jailbreak"]
        for code in L10n.supportedCodes {
            let keys = L10n.allKeys(for: code)
            XCTAssertEqual(keys, baseKeys, "Key mismatch in locale \(code)")
            for key in keys {
                let value = L10n.tr(key, lang: code)
                XCTAssertFalse(value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty, "Empty string \(code).\(key)")
                let lower = value.lowercased()
                for token in forbidden {
                    XCTAssertFalse(lower.contains(token), "Forbidden token '\(token)' in \(code).\(key)")
                }
            }
        }
    }
}
