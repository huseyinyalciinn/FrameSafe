import Foundation

public struct AppleDeviceSpec: Equatable, Sendable {
    public let machineIdentifier: String
    public let marketingName: String
    public let chipId: String
    public let chipDisplayName: String
    public let nativeMaxRefreshHz: Int
    public let defaultTier: ComfortTier

    public init(
        machineIdentifier: String,
        marketingName: String,
        chipId: String,
        chipDisplayName: String,
        nativeMaxRefreshHz: Int,
        defaultTier: ComfortTier
    ) {
        self.machineIdentifier = machineIdentifier
        self.marketingName = marketingName
        self.chipId = chipId
        self.chipDisplayName = chipDisplayName
        self.nativeMaxRefreshHz = nativeMaxRefreshHz
        self.defaultTier = defaultTier
    }
}

public enum AppleChipDatabase {
    private static let table: [String: AppleDeviceSpec] = {
        let specs: [AppleDeviceSpec] = [
            // iPhone 17 / 2025-2026 family
            .init(machineIdentifier: "iPhone18,1", marketingName: "iPhone 17 Pro", chipId: "apple_a19_family", chipDisplayName: "Apple A19 Pro", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone18,2", marketingName: "iPhone 17 Pro Max", chipId: "apple_a19_family", chipDisplayName: "Apple A19 Pro", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone18,3", marketingName: "iPhone 17", chipId: "apple_a19_family", chipDisplayName: "Apple A19", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone18,4", marketingName: "iPhone Air", chipId: "apple_a19_family", chipDisplayName: "Apple A19 Pro", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone18,5", marketingName: "iPhone 17e", chipId: "apple_a19_family", chipDisplayName: "Apple A19", nativeMaxRefreshHz: 60, defaultTier: .tierS),

            // iPhone 16 series
            .init(machineIdentifier: "iPhone17,1", marketingName: "iPhone 16 Pro", chipId: "apple_a18_pro", chipDisplayName: "Apple A18 Pro", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone17,2", marketingName: "iPhone 16 Pro Max", chipId: "apple_a18_pro", chipDisplayName: "Apple A18 Pro", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone17,3", marketingName: "iPhone 16", chipId: "apple_a18", chipDisplayName: "Apple A18", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone17,4", marketingName: "iPhone 16 Plus", chipId: "apple_a18", chipDisplayName: "Apple A18", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone17,5", marketingName: "iPhone 16e", chipId: "apple_a18", chipDisplayName: "Apple A18", nativeMaxRefreshHz: 60, defaultTier: .tierS),

            // iPhone 15 series
            .init(machineIdentifier: "iPhone16,1", marketingName: "iPhone 15 Pro", chipId: "apple_a17_pro", chipDisplayName: "Apple A17 Pro", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone16,2", marketingName: "iPhone 15 Pro Max", chipId: "apple_a17_pro", chipDisplayName: "Apple A17 Pro", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone15,4", marketingName: "iPhone 15", chipId: "apple_a16_bionic", chipDisplayName: "Apple A16 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),
            .init(machineIdentifier: "iPhone15,5", marketingName: "iPhone 15 Plus", chipId: "apple_a16_bionic", chipDisplayName: "Apple A16 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),

            // iPhone 14 series
            .init(machineIdentifier: "iPhone15,2", marketingName: "iPhone 14 Pro", chipId: "apple_a16_bionic", chipDisplayName: "Apple A16 Bionic", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone15,3", marketingName: "iPhone 14 Pro Max", chipId: "apple_a16_bionic", chipDisplayName: "Apple A16 Bionic", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone14,7", marketingName: "iPhone 14", chipId: "apple_a15_bionic", chipDisplayName: "Apple A15 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),
            .init(machineIdentifier: "iPhone14,8", marketingName: "iPhone 14 Plus", chipId: "apple_a15_bionic", chipDisplayName: "Apple A15 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),

            // iPhone 13 & SE 3rd gen
            .init(machineIdentifier: "iPhone14,2", marketingName: "iPhone 13 Pro", chipId: "apple_a15_bionic", chipDisplayName: "Apple A15 Bionic", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone14,3", marketingName: "iPhone 13 Pro Max", chipId: "apple_a15_bionic", chipDisplayName: "Apple A15 Bionic", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPhone14,4", marketingName: "iPhone 13 mini", chipId: "apple_a15_bionic", chipDisplayName: "Apple A15 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),
            .init(machineIdentifier: "iPhone14,5", marketingName: "iPhone 13", chipId: "apple_a15_bionic", chipDisplayName: "Apple A15 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),
            .init(machineIdentifier: "iPhone14,6", marketingName: "iPhone SE (3rd gen)", chipId: "apple_a15_bionic", chipDisplayName: "Apple A15 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierB),

            // iPhone 12 series
            .init(machineIdentifier: "iPhone13,1", marketingName: "iPhone 12 mini", chipId: "apple_a14_bionic", chipDisplayName: "Apple A14 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),
            .init(machineIdentifier: "iPhone13,2", marketingName: "iPhone 12", chipId: "apple_a14_bionic", chipDisplayName: "Apple A14 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),
            .init(machineIdentifier: "iPhone13,3", marketingName: "iPhone 12 Pro", chipId: "apple_a14_bionic", chipDisplayName: "Apple A14 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),
            .init(machineIdentifier: "iPhone13,4", marketingName: "iPhone 12 Pro Max", chipId: "apple_a14_bionic", chipDisplayName: "Apple A14 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),

            // iPhone 11 & SE 2nd gen
            .init(machineIdentifier: "iPhone12,1", marketingName: "iPhone 11", chipId: "apple_a13_bionic", chipDisplayName: "Apple A13 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierB),
            .init(machineIdentifier: "iPhone12,3", marketingName: "iPhone 11 Pro", chipId: "apple_a13_bionic", chipDisplayName: "Apple A13 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierB),
            .init(machineIdentifier: "iPhone12,5", marketingName: "iPhone 11 Pro Max", chipId: "apple_a13_bionic", chipDisplayName: "Apple A13 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierB),
            .init(machineIdentifier: "iPhone12,8", marketingName: "iPhone SE (2nd gen)", chipId: "apple_a13_bionic", chipDisplayName: "Apple A13 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierB),

            // iPhone XS / XR (A12 Bionic)
            .init(machineIdentifier: "iPhone11,2", marketingName: "iPhone XS", chipId: "apple_a12_bionic", chipDisplayName: "Apple A12 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierB),
            .init(machineIdentifier: "iPhone11,4", marketingName: "iPhone XS Max", chipId: "apple_a12_bionic", chipDisplayName: "Apple A12 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierB),
            .init(machineIdentifier: "iPhone11,6", marketingName: "iPhone XS Max", chipId: "apple_a12_bionic", chipDisplayName: "Apple A12 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierB),
            .init(machineIdentifier: "iPhone11,8", marketingName: "iPhone XR", chipId: "apple_a12_bionic", chipDisplayName: "Apple A12 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierB),

            // iPad Pro / Air / mini (M4, M3, M2, M1, A17 Pro, A15, A14)
            .init(machineIdentifier: "iPad16,3", marketingName: "iPad Pro 11-inch (M4)", chipId: "apple_m4", chipDisplayName: "Apple M4", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad16,4", marketingName: "iPad Pro 11-inch (M4)", chipId: "apple_m4", chipDisplayName: "Apple M4", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad16,5", marketingName: "iPad Pro 13-inch (M4)", chipId: "apple_m4", chipDisplayName: "Apple M4", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad16,6", marketingName: "iPad Pro 13-inch (M4)", chipId: "apple_m4", chipDisplayName: "Apple M4", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad16,8", marketingName: "iPad Air 11-inch (M4)", chipId: "apple_m4", chipDisplayName: "Apple M4", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad16,9", marketingName: "iPad Air 11-inch (M4)", chipId: "apple_m4", chipDisplayName: "Apple M4", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad16,10", marketingName: "iPad Air 13-inch (M4)", chipId: "apple_m4", chipDisplayName: "Apple M4", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad16,11", marketingName: "iPad Air 13-inch (M4)", chipId: "apple_m4", chipDisplayName: "Apple M4", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad16,1", marketingName: "iPad mini (A17 Pro)", chipId: "apple_a17_pro", chipDisplayName: "Apple A17 Pro", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad16,2", marketingName: "iPad mini (A17 Pro)", chipId: "apple_a17_pro", chipDisplayName: "Apple A17 Pro", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad15,3", marketingName: "iPad Air 11-inch (M3)", chipId: "apple_m3", chipDisplayName: "Apple M3", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad15,4", marketingName: "iPad Air 11-inch (M3)", chipId: "apple_m3", chipDisplayName: "Apple M3", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad15,5", marketingName: "iPad Air 13-inch (M3)", chipId: "apple_m3", chipDisplayName: "Apple M3", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad15,6", marketingName: "iPad Air 13-inch (M3)", chipId: "apple_m3", chipDisplayName: "Apple M3", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad14,3", marketingName: "iPad Pro 11-inch (M2)", chipId: "apple_m2", chipDisplayName: "Apple M2", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad14,4", marketingName: "iPad Pro 11-inch (M2)", chipId: "apple_m2", chipDisplayName: "Apple M2", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad14,5", marketingName: "iPad Pro 12.9-inch (M2)", chipId: "apple_m2", chipDisplayName: "Apple M2", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad14,6", marketingName: "iPad Pro 12.9-inch (M2)", chipId: "apple_m2", chipDisplayName: "Apple M2", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad14,8", marketingName: "iPad Air 11-inch (M2)", chipId: "apple_m2", chipDisplayName: "Apple M2", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad14,9", marketingName: "iPad Air 11-inch (M2)", chipId: "apple_m2", chipDisplayName: "Apple M2", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad14,10", marketingName: "iPad Air 13-inch (M2)", chipId: "apple_m2", chipDisplayName: "Apple M2", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad14,11", marketingName: "iPad Air 13-inch (M2)", chipId: "apple_m2", chipDisplayName: "Apple M2", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad14,1", marketingName: "iPad mini (6th gen)", chipId: "apple_a15_bionic", chipDisplayName: "Apple A15 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),
            .init(machineIdentifier: "iPad14,2", marketingName: "iPad mini (6th gen)", chipId: "apple_a15_bionic", chipDisplayName: "Apple A15 Bionic", nativeMaxRefreshHz: 60, defaultTier: .tierA),
            .init(machineIdentifier: "iPad13,4", marketingName: "iPad Pro 11-inch (M1)", chipId: "apple_m1", chipDisplayName: "Apple M1", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad13,5", marketingName: "iPad Pro 11-inch (M1)", chipId: "apple_m1", chipDisplayName: "Apple M1", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad13,8", marketingName: "iPad Pro 12.9-inch (M1)", chipId: "apple_m1", chipDisplayName: "Apple M1", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad13,9", marketingName: "iPad Pro 12.9-inch (M1)", chipId: "apple_m1", chipDisplayName: "Apple M1", nativeMaxRefreshHz: 120, defaultTier: .tierS),
            .init(machineIdentifier: "iPad13,16", marketingName: "iPad Air (5th gen · M1)", chipId: "apple_m1", chipDisplayName: "Apple M1", nativeMaxRefreshHz: 60, defaultTier: .tierS),
            .init(machineIdentifier: "iPad13,17", marketingName: "iPad Air (5th gen · M1)", chipId: "apple_m1", chipDisplayName: "Apple M1", nativeMaxRefreshHz: 60, defaultTier: .tierS),
        ]
        var dict: [String: AppleDeviceSpec] = [:]
        for item in specs {
            dict[item.machineIdentifier] = item
        }
        return dict
    }()

    public static func lookup(machineIdentifier: String) -> AppleDeviceSpec? {
        if let exact = table[machineIdentifier] {
            return exact
        }
        // Future-proof fallback for unreleased iPhone19+/iPad17+ identifiers
        if machineIdentifier.hasPrefix("iPhone"),
           let major = Int(machineIdentifier.dropFirst("iPhone".count).split(separator: ",").first ?? ""),
           major >= 18 {
            return AppleDeviceSpec(
                machineIdentifier: machineIdentifier,
                marketingName: "iPhone (\(machineIdentifier))",
                chipId: "apple_a19_family",
                chipDisplayName: "Apple Silicon",
                nativeMaxRefreshHz: 120,
                defaultTier: .tierS
            )
        }
        if machineIdentifier.hasPrefix("iPad"),
           let major = Int(machineIdentifier.dropFirst("iPad".count).split(separator: ",").first ?? ""),
           major >= 16 {
            return AppleDeviceSpec(
                machineIdentifier: machineIdentifier,
                marketingName: "iPad (\(machineIdentifier))",
                chipId: "apple_m4",
                chipDisplayName: "Apple M-Series",
                nativeMaxRefreshHz: 120,
                defaultTier: .tierS
            )
        }
        return nil
    }
}
