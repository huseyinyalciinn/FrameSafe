import XCTest
@testable import FpsPalCore

final class DiagnosticsAndSessionTests: XCTestCase {

    private func makeHw(
        lowPower: Bool = false,
        thermal: AppleThermalLevel = .nominal,
        charging: Bool = false,
        freeStorageGiB: Double = 64.0,
        ramGiB: Double = 8.0,
        nativeHz: Int = 120
    ) -> AppleHardwareSnapshot {
        AppleHardwareSnapshot(
            machineIdentifier: "iPhone17,1",
            marketingName: "iPhone 16 Pro",
            chipId: "apple_a18_pro",
            chipDisplayName: "Apple A18 Pro",
            gpuName: "Apple A18 Pro GPU",
            osVersion: "18.2",
            totalRamBytes: UInt64(ramGiB * 1_073_741_824.0),
            nativeMaxRefreshHz: nativeHz,
            currentMaxRefreshHz: lowPower ? 60 : nativeHz,
            thermalLevel: thermal,
            isLowPowerModeEnabled: lowPower,
            batteryPercent: 75,
            isCharging: charging,
            freeStorageBytes: Int64(freeStorageGiB * 1_073_741_824.0),
            totalStorageBytes: Int64(256.0 * 1_073_741_824.0)
        )
    }

    func testDiagnosticAllClear() {
        let report = IosDiagnosticEvaluator.evaluate(hardware: makeHw())
        XCTAssertTrue(report.isAllClear)
    }

    func testDiagnosticDetectsAllFiveBottlenecks() {
        let hw = makeHw(lowPower: true, thermal: .critical, charging: true, freeStorageGiB: 6.5, ramGiB: 4.0)
        let report = IosDiagnosticEvaluator.evaluate(hardware: hw)
        XCTAssertEqual(report.findings.count, 5)
        let kinds = Set(report.findings.map(\.kind))
        XCTAssertEqual(kinds, Set(IosBottleneckKind.allCases))
    }

    func testDiagnosticLowPowerProMotionVs60HzDescription() {
        let proReport = IosDiagnosticEvaluator.evaluate(hardware: makeHw(lowPower: true, nativeHz: 120))
        XCTAssertEqual(proReport.findings.first?.descriptionKey, "diag_lpm_promotion_desc")
        let stdReport = IosDiagnosticEvaluator.evaluate(hardware: makeHw(lowPower: true, nativeHz: 60))
        XCTAssertEqual(stdReport.findings.first?.descriptionKey, "diag_lpm_cpu_desc")
    }

    func testSessionReportIgnoresUnder60Seconds() {
        let session = ActiveGameSession(
            gameId: "pubg_mobile",
            gameTitle: "PUBG Mobile",
            profileId: "pubg_tier_s_balanced_v1",
            comfortMode: .balanced,
            targetFps: 90,
            startedAtEpochMs: 1_000_000,
            startThermalLevel: .nominal,
            startBatteryPercent: 80
        )
        let report = SessionReportEngine.buildReport(
            session: session,
            endedAtEpochMs: 1_059_000,
            endThermalLevel: .nominal,
            endBatteryPercent: 79
        )
        XCTAssertNil(report)
    }

    func testSessionReportIgnoresStaleOver6Hours() {
        let session = ActiveGameSession(
            gameId: "pubg_mobile",
            gameTitle: "PUBG Mobile",
            profileId: "pubg_tier_s_balanced_v1",
            comfortMode: .balanced,
            targetFps: 90,
            startedAtEpochMs: 1_000_000,
            startThermalLevel: .nominal,
            startBatteryPercent: 80
        )
        let report = SessionReportEngine.buildReport(
            session: session,
            endedAtEpochMs: 1_000_000 + SessionReportEngine.staleSessionMs + 1000,
            endThermalLevel: .fair,
            endBatteryPercent: 50
        )
        XCTAssertNil(report)
    }

    func testSessionReportComputesPeakThermalBatteryDropAndVerdict() {
        let started = ActiveGameSession(
            gameId: "genshin_impact",
            gameTitle: "Genshin Impact",
            profileId: "genshin_tier_s_balanced_v1",
            comfortMode: .balanced,
            targetFps: 60,
            startedAtEpochMs: 1_000_000,
            startThermalLevel: .nominal,
            startBatteryPercent: 88
        ).updating(mode: .coolBattery, targetFps: 60, currentThermal: .serious)

        let report = SessionReportEngine.buildReport(
            session: started,
            endedAtEpochMs: 1_000_000 + 18 * 60_000,
            endThermalLevel: .fair,
            endBatteryPercent: 79
        )
        XCTAssertNotNil(report)
        XCTAssertEqual(report?.durationMinutes, 18)
        XCTAssertEqual(report?.peakThermalLevel, .serious)
        XCTAssertEqual(report?.batteryDropPercent, 9)
        XCTAssertEqual(report?.verdict, .hot)
    }

    func testSessionHistoryRespects200CapAndWindowFilter() {
        let now: Int64 = 100 * 86_400_000
        var items: [SessionThermalSummary] = []
        for i in 0..<210 {
            let ended = now - Int64(i) * 86_400_000
            let s = SessionThermalSummary(
                gameId: i % 2 == 0 ? "pubg_mobile" : "roblox",
                gameTitle: i % 2 == 0 ? "PUBG Mobile" : "Roblox",
                profileId: "p_\(i)",
                comfortMode: .balanced,
                targetFps: 60,
                startedAtEpochMs: ended - 600_000,
                endedAtEpochMs: ended,
                durationMinutes: 10,
                startThermalLevel: .nominal,
                endThermalLevel: .nominal,
                peakThermalLevel: .nominal,
                startBatteryPercent: 80,
                endBatteryPercent: 76
            )
            items = SessionReportEngine.upsert(existing: items, summary: s)
        }
        XCTAssertEqual(items.count, 200)
        XCTAssertEqual(SessionReportEngine.visible(all: items, nowEpochMs: now, windowDays: 7).count, 8)
        XCTAssertEqual(SessionReportEngine.visible(all: items, nowEpochMs: now, windowDays: 90).count, 91)
        XCTAssertEqual(SessionReportEngine.statsByGame(items).count, 2)
    }

    func testProPolicyAndCrossPlatformBeastProUnlock() {
        XCTAssertEqual(ProPolicy.historyWindowDays(for: .free), 7)
        XCTAssertEqual(ProPolicy.historyWindowDays(for: .pro), 90)
        XCTAssertEqual(ProPolicy.historyWindowDays(for: .beastPro), 90)
        XCTAssertEqual(ProPolicy.customGameLimit(for: .free), 1)
        XCTAssertEqual(ProPolicy.customGameLimit(for: .pro), 50)
        XCTAssertEqual(IosProPlanCatalog.allCases.count, 3)
        XCTAssertEqual(IosProPlanCatalog.lifetime.fallbackPrice(forLanguageCode: "tr"), "249,99 TL")
        XCTAssertEqual(IosProPlanCatalog.lifetime.fallbackPrice(forLanguageCode: "en"), "$7.99")
    }
}
