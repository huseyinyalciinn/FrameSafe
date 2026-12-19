import XCTest
@testable import FpsPalCore

final class CatalogAndResolverTests: XCTestCase {

    private func makeHardware(
        machineId: String,
        chipId: String,
        chipName: String,
        ramGiB: Double = 8.0,
        nativeHz: Int = 120,
        currentHz: Int? = nil,
        thermal: AppleThermalLevel = .nominal,
        lowPower: Bool = false,
        freeStorageGiB: Double = 64.0
    ) -> AppleHardwareSnapshot {
        AppleHardwareSnapshot(
            machineIdentifier: machineId,
            marketingName: AppleChipDatabase.lookup(machineIdentifier: machineId)?.marketingName ?? machineId,
            chipId: chipId,
            chipDisplayName: chipName,
            gpuName: "\(chipName) GPU",
            osVersion: "18.2",
            totalRamBytes: UInt64(ramGiB * 1_073_741_824.0),
            nativeMaxRefreshHz: nativeHz,
            currentMaxRefreshHz: currentHz ?? nativeHz,
            thermalLevel: thermal,
            isLowPowerModeEnabled: lowPower,
            batteryPercent: 80,
            isCharging: false,
            freeStorageBytes: Int64(freeStorageGiB * 1_073_741_824.0),
            totalStorageBytes: Int64(256.0 * 1_073_741_824.0),
            isSimulator: true
        )
    }

    func testBundledCatalogDecodesAll13GamesAnd195Profiles() throws {
        let catalog = try BundledCatalogLoader.loadBundledCatalog()
        XCTAssertEqual(catalog.schemaVersion, 1)
        XCTAssertEqual(catalog.catalogVersion, "2026.12.19.2")
        XCTAssertEqual(catalog.games.count, 13)
        XCTAssertGreaterThanOrEqual(catalog.socCatalog.count, 74)
        XCTAssertGreaterThanOrEqual(catalog.deviceOverrides.count, 14)

        var profileIds = Set<String>()
        for game in catalog.games {
            XCTAssertNotNil(game.iosAppStoreId, "Missing iosAppStoreId for \(game.id)")
            XCTAssertFalse(game.iosAppStoreId?.isEmpty ?? true)
            XCTAssertFalse(game.iosUrlSchemes.isEmpty, "Missing iosUrlSchemes for \(game.id)")
            XCTAssertNotNil(game.appStoreURL)
            for tier in ComfortTier.allCases {
                for mode in ComfortMode.allCases {
                    let profile = game.profile(for: tier, mode: mode)
                    XCTAssertNotNil(profile, "Missing \(game.id)/\(tier)/\(mode)")
                    if let p = profile {
                        XCTAssertTrue(profileIds.insert(p.profileId).inserted)
                        XCTAssertGreaterThan(p.targetFps, 0)
                        for lang in ["en", "tr", "id", "pt-BR", "es"] {
                            XCTAssertFalse(p.summary.resolve(languageCode: lang).isEmpty)
                            XCTAssertGreaterThanOrEqual(p.tips.resolve(languageCode: lang).count, 2)
                        }
                    }
                }
            }
        }
        XCTAssertEqual(profileIds.count, 195)
    }

    func testAppleChipDatabaseCoversA12ThroughA18ProAndM1ThroughM4() {
        let checks: [(String, String, Int)] = [
            ("iPhone11,8", "apple_a12_bionic", 60),
            ("iPhone12,1", "apple_a13_bionic", 60),
            ("iPhone13,2", "apple_a14_bionic", 60),
            ("iPhone14,2", "apple_a15_bionic", 120),
            ("iPhone15,2", "apple_a16_bionic", 120),
            ("iPhone16,1", "apple_a17_pro", 120),
            ("iPhone17,1", "apple_a18_pro", 120),
            ("iPhone17,3", "apple_a18", 60),
            ("iPad13,4", "apple_m1", 120),
            ("iPad14,5", "apple_m2", 120),
            ("iPad15,3", "apple_m3", 60),
            ("iPad16,5", "apple_m4", 120),
        ]
        for (machine, expectedChip, expectedHz) in checks {
            let spec = AppleChipDatabase.lookup(machineIdentifier: machine)
            XCTAssertNotNil(spec, "Missing spec for \(machine)")
            XCTAssertEqual(spec?.chipId, expectedChip)
            XCTAssertEqual(spec?.nativeMaxRefreshHz, expectedHz)
        }
    }

    func testFutureAppleIdentifierFallback() {
        let futurePhone = AppleChipDatabase.lookup(machineIdentifier: "iPhone19,1")
        XCTAssertEqual(futurePhone?.defaultTier, .tierS)
        let futurePad = AppleChipDatabase.lookup(machineIdentifier: "iPad17,2")
        XCTAssertEqual(futurePad?.defaultTier, .tierS)
    }

    func testIphone16ProMaxResolves120FpsWithoutCap() throws {
        let catalog = try BundledCatalogLoader.loadBundledCatalog()
        let hw = makeHardware(machineId: "iPhone17,2", chipId: "apple_a18_pro", chipName: "Apple A18 Pro", ramGiB: 8.0, nativeHz: 120)
        let resolved = ProfileResolver().resolveForGameId(catalog: catalog, gameId: "pubg_mobile", hardware: hw, mode: .maxStable)
        XCTAssertNotNil(resolved)
        XCTAssertEqual(resolved?.classification.effectiveTier, .tierS)
        XCTAssertEqual(resolved?.effectiveTargetFps, 120)
        XCTAssertEqual(resolved?.isFpsCappedByDisplay, false)
    }

    func testIphone16Base60HzCaps120FpsTo60WithDisplayNote() throws {
        let catalog = try BundledCatalogLoader.loadBundledCatalog()
        let hw = makeHardware(machineId: "iPhone17,3", chipId: "apple_a18", chipName: "Apple A18", ramGiB: 8.0, nativeHz: 60)
        let resolved = ProfileResolver().resolveForGameId(catalog: catalog, gameId: "pubg_mobile", hardware: hw, mode: .maxStable)
        XCTAssertEqual(resolved?.classification.effectiveTier, .tierS)
        XCTAssertEqual(resolved?.effectiveTargetFps, 60)
        XCTAssertEqual(resolved?.isFpsCappedByDisplay, true)
        XCTAssertTrue(resolved?.adjustments.contains { $0.type == .displayHzFpsCap } ?? false)
    }

    func testIphone15ProLowPowerModeAddsLowPowerCapAdjustment() throws {
        let catalog = try BundledCatalogLoader.loadBundledCatalog()
        let hw = makeHardware(machineId: "iPhone16,1", chipId: "apple_a17_pro", chipName: "Apple A17 Pro", ramGiB: 8.0, nativeHz: 120, lowPower: true)
        let resolved = ProfileResolver().resolveForGameId(catalog: catalog, gameId: "pubg_mobile", hardware: hw, mode: .maxStable)
        XCTAssertEqual(resolved?.effectiveTargetFps, 60)
        XCTAssertTrue(resolved?.adjustments.contains { $0.type == .lowPowerModeCap } ?? false)
        XCTAssertTrue(resolved?.adjustments.contains { $0.type == .deviceOverrideNote } ?? false)
    }

    func testIphone12FourGbRamStepsDownOneTier() throws {
        let catalog = try BundledCatalogLoader.loadBundledCatalog()
        let hw = makeHardware(machineId: "iPhone13,2", chipId: "apple_a14_bionic", chipName: "Apple A14 Bionic", ramGiB: 4.0, nativeHz: 60)
        let resolved = ProfileResolver().resolveForGameId(catalog: catalog, gameId: "genshin_impact", hardware: hw, mode: .balanced)
        XCTAssertEqual(resolved?.classification.baseTier, .tierA)
        XCTAssertEqual(resolved?.classification.effectiveTier, .tierB)
        XCTAssertEqual(resolved?.classification.wasTierSteppedDownForRam, true)
        XCTAssertTrue(resolved?.adjustments.contains { $0.type == .ramTierStepDown } ?? false)
    }

    func testSeriousThermalStateRecommendsCoolMode() throws {
        let catalog = try BundledCatalogLoader.loadBundledCatalog()
        let hw = makeHardware(machineId: "iPhone17,1", chipId: "apple_a18_pro", chipName: "Apple A18 Pro", thermal: .serious)
        let resolved = ProfileResolver().resolveForGameId(catalog: catalog, gameId: "pubg_mobile", hardware: hw, mode: .balanced)
        XCTAssertEqual(resolved?.recommendedMode, .coolBattery)
        XCTAssertTrue(resolved?.adjustments.contains { $0.type == .thermalAdvisory } ?? false)
    }

    func testResolveAllGamesReturnsAll13() throws {
        let catalog = try BundledCatalogLoader.loadBundledCatalog()
        let hw = makeHardware(machineId: "iPad16,5", chipId: "apple_m4", chipName: "Apple M4", ramGiB: 16.0, nativeHz: 120)
        let all = ProfileResolver().resolveAllGames(catalog: catalog, hardware: hw, mode: .balanced)
        XCTAssertEqual(all.count, 13)
    }

    func testCatalogVersionComparator() {
        XCTAssertTrue(CatalogVersionComparator.isNewer("2026.12.19.2", than: "2026.12.19.1"))
        XCTAssertFalse(CatalogVersionComparator.isNewer("2026.12.19.1", than: "2026.12.19.2"))
        XCTAssertEqual(CatalogVersionComparator.compare("2026.12.19.2", "2026.12.19.2"), 0)
        XCTAssertTrue(CatalogVersionComparator.isNewer("2027.1.1.0", than: "2026.12.31.9"))
    }
}
