import Foundation
#if canImport(Metal)
import Metal
#endif
#if canImport(UIKit)
import UIKit
#endif

/// Strictly maps Apple's official `ProcessInfo.ThermalState` without fabricating Celsius readings
/// or calling any undocumented system APIs.
public enum AppleThermalLevel: String, Codable, CaseIterable, Comparable, Sendable {
    case nominal = "NOMINAL"
    case fair = "FAIR"
    case serious = "SERIOUS"
    case critical = "CRITICAL"

    public var severityRank: Int {
        switch self {
        case .nominal: return 0
        case .fair: return 1
        case .serious: return 2
        case .critical: return 3
        }
    }

    public static func < (lhs: AppleThermalLevel, rhs: AppleThermalLevel) -> Bool {
        lhs.severityRank < rhs.severityRank
    }

    public var isElevated: Bool {
        self == .serious || self == .critical
    }

    public init(processThermalState: ProcessInfo.ThermalState) {
        switch processThermalState {
        case .nominal: self = .nominal
        case .fair: self = .fair
        case .serious: self = .serious
        case .critical: self = .critical
        @unknown default: self = .nominal
        }
    }
}

public struct AppleHardwareSnapshot: Codable, Equatable, Sendable {
    public let machineIdentifier: String
    public let marketingName: String
    public let chipId: String
    public let chipDisplayName: String
    public let gpuName: String
    public let osVersion: String
    public let totalRamBytes: UInt64
    public let nativeMaxRefreshHz: Int
    public let currentMaxRefreshHz: Int
    public let thermalLevel: AppleThermalLevel
    public let isLowPowerModeEnabled: Bool
    public let batteryPercent: Int?
    public let isCharging: Bool
    public let freeStorageBytes: Int64
    public let totalStorageBytes: Int64
    public let isSimulator: Bool
    public let scannedAtEpochMs: Int64

    public init(
        machineIdentifier: String,
        marketingName: String,
        chipId: String,
        chipDisplayName: String,
        gpuName: String,
        osVersion: String,
        totalRamBytes: UInt64,
        nativeMaxRefreshHz: Int,
        currentMaxRefreshHz: Int,
        thermalLevel: AppleThermalLevel,
        isLowPowerModeEnabled: Bool,
        batteryPercent: Int?,
        isCharging: Bool,
        freeStorageBytes: Int64,
        totalStorageBytes: Int64,
        isSimulator: Bool = false,
        scannedAtEpochMs: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
    ) {
        self.machineIdentifier = machineIdentifier
        self.marketingName = marketingName
        self.chipId = chipId
        self.chipDisplayName = chipDisplayName
        self.gpuName = gpuName
        self.osVersion = osVersion
        self.totalRamBytes = totalRamBytes
        self.nativeMaxRefreshHz = nativeMaxRefreshHz
        self.currentMaxRefreshHz = currentMaxRefreshHz
        self.thermalLevel = thermalLevel
        self.isLowPowerModeEnabled = isLowPowerModeEnabled
        self.batteryPercent = batteryPercent
        self.isCharging = isCharging
        self.freeStorageBytes = freeStorageBytes
        self.totalStorageBytes = totalStorageBytes
        self.isSimulator = isSimulator
        self.scannedAtEpochMs = scannedAtEpochMs
    }

    public var totalRamGiB: Double {
        Double(totalRamBytes) / 1_073_741_824.0
    }

    public var isConstrainedRam: Bool {
        totalRamGiB < 4.5
    }

    public var freeStorageGiB: Double {
        Double(max(0, freeStorageBytes)) / 1_073_741_824.0
    }

    public var totalStorageGiB: Double {
        Double(max(0, totalStorageBytes)) / 1_073_741_824.0
    }

    public var isProMotionCapable: Bool {
        nativeMaxRefreshHz >= 120
    }

    public var isProMotionCappedByLowPowerMode: Bool {
        isProMotionCapable && isLowPowerModeEnabled
    }

    public var effectiveRefreshHz: Int {
        if isLowPowerModeEnabled {
            return min(currentMaxRefreshHz, 60)
        }
        return max(currentMaxRefreshHz, 60)
    }
}

public enum AppleHardwareProbe {
    public static func readRawMachineIdentifier() -> String {
        var size = 0
        sysctlbyname("hw.machine", nil, &size, nil, 0)
        guard size > 0 else { return "iPhone17,1" }
        var machine = [CChar](repeating: 0, count: size)
        sysctlbyname("hw.machine", &machine, &size, nil, 0)
        return String(cString: machine)
    }

    public static func resolveMachineIdentifier() -> (identifier: String, isSimulator: Bool) {
        let raw = readRawMachineIdentifier()
        if raw == "arm64" || raw == "x86_64" || raw == "i386" {
            let simId = ProcessInfo.processInfo.environment["SIMULATOR_MODEL_IDENTIFIER"]?.trimmingCharacters(in: .whitespacesAndNewlines)
            if let simId, !simId.isEmpty {
                return (simId, true)
            }
            return ("iPhone17,1", true)
        }
        return (raw, false)
    }

    public static func readMetalGpuName(fallbackChip: String) -> String {
        #if canImport(Metal)
        if let name = MTLCreateSystemDefaultDevice()?.name, !name.isEmpty {
            return name
        }
        #endif
        return "\(fallbackChip) GPU"
    }

    public static func readStorageBytes() -> (free: Int64, total: Int64) {
        let homeURL = URL(fileURLWithPath: NSHomeDirectory())
        do {
            let values = try homeURL.resourceValues(forKeys: [
                .volumeAvailableCapacityForImportantUsageKey,
                .volumeTotalCapacityKey,
            ])
            let free = values.volumeAvailableCapacityForImportantUsage ?? 0
            let total = Int64(values.volumeTotalCapacity ?? 0)
            return (free, total)
        } catch {
            return (0, 0)
        }
    }

    @MainActor
    public static func scanCurrentDevice() -> AppleHardwareSnapshot {
        let (machineId, isSim) = resolveMachineIdentifier()
        let spec = AppleChipDatabase.lookup(machineIdentifier: machineId)
        let chipName = spec?.chipDisplayName ?? "Apple Silicon"
        let chipId = spec?.chipId ?? "apple_a16_bionic"
        let marketingName = spec?.marketingName ?? machineId
        let gpuName = readMetalGpuName(fallbackChip: chipName)
        let storage = readStorageBytes()
        let processInfo = ProcessInfo.processInfo
        let thermal = AppleThermalLevel(processThermalState: processInfo.thermalState)
        let lowPower = processInfo.isLowPowerModeEnabled

        let osVer = processInfo.operatingSystemVersion
        let osVersionString = "\(osVer.majorVersion).\(osVer.minorVersion)"

        var maxHz = spec?.nativeMaxRefreshHz ?? 60
        var batteryPct: Int? = nil
        var charging = false

        #if canImport(UIKit)
        maxHz = max(UIScreen.main.maximumFramesPerSecond, spec?.nativeMaxRefreshHz ?? 60)
        let device = UIDevice.current
        device.isBatteryMonitoringEnabled = true
        if device.batteryLevel >= 0 {
            batteryPct = Int((device.batteryLevel * 100.0).rounded())
        }
        charging = (device.batteryState == .charging || device.batteryState == .full)
        #endif

        let effectiveCurrentHz = lowPower ? min(maxHz, 60) : maxHz

        return AppleHardwareSnapshot(
            machineIdentifier: machineId,
            marketingName: marketingName,
            chipId: chipId,
            chipDisplayName: chipName,
            gpuName: gpuName,
            osVersion: osVersionString,
            totalRamBytes: processInfo.physicalMemory,
            nativeMaxRefreshHz: spec?.nativeMaxRefreshHz ?? maxHz,
            currentMaxRefreshHz: effectiveCurrentHz,
            thermalLevel: thermal,
            isLowPowerModeEnabled: lowPower,
            batteryPercent: batteryPct,
            isCharging: charging,
            freeStorageBytes: storage.free,
            totalStorageBytes: storage.total,
            isSimulator: isSim
        )
    }
}
