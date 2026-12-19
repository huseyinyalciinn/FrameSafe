import Foundation

public enum IosBottleneckKind: String, Codable, Equatable, CaseIterable, Sendable {
    case lowPowerMode60HzCap = "LOW_POWER_MODE_60HZ_CAP"
    case thermalPressure = "THERMAL_PRESSURE"
    case chargingHeatRisk = "CHARGING_HEAT_RISK"
    case lowFreeStorage = "LOW_FREE_STORAGE"
    case constrainedMemory = "CONSTRAINED_MEMORY"
}

public enum DiagnosticSeverity: String, Codable, Equatable, Sendable {
    case high = "HIGH"
    case medium = "MEDIUM"
}

public struct IosDiagnosticFinding: Equatable, Identifiable, Sendable {
    public var id: String { kind.rawValue }
    public let kind: IosBottleneckKind
    public let severity: DiagnosticSeverity
    public let titleKey: String
    public let descriptionKey: String
    public let settingsPathKey: String?

    public init(
        kind: IosBottleneckKind,
        severity: DiagnosticSeverity,
        titleKey: String,
        descriptionKey: String,
        settingsPathKey: String? = nil
    ) {
        self.kind = kind
        self.severity = severity
        self.titleKey = titleKey
        self.descriptionKey = descriptionKey
        self.settingsPathKey = settingsPathKey
    }
}

public struct IosDiagnosticReport: Equatable, Sendable {
    public let findings: [IosDiagnosticFinding]
    public var isAllClear: Bool { findings.isEmpty }

    public init(findings: [IosDiagnosticFinding]) {
        self.findings = findings
    }
}

/// Pure Swift iPhone / iPad Gaming Readiness & Bottleneck X-Ray.
/// 100% official Apple API signals — zero fake cleaner scores, zero private APIs.
public enum IosDiagnosticEvaluator {
    public static let minRecommendedFreeStorageGiB: Double = 12.0

    public static func evaluate(hardware: AppleHardwareSnapshot) -> IosDiagnosticReport {
        var findings: [IosDiagnosticFinding] = []

        if hardware.isLowPowerModeEnabled {
            findings.append(
                IosDiagnosticFinding(
                    kind: .lowPowerMode60HzCap,
                    severity: .high,
                    titleKey: "diag_lpm_title",
                    descriptionKey: hardware.isProMotionCapable ? "diag_lpm_promotion_desc" : "diag_lpm_cpu_desc",
                    settingsPathKey: "diag_path_battery"
                )
            )
        }

        if hardware.thermalLevel.isElevated {
            findings.append(
                IosDiagnosticFinding(
                    kind: .thermalPressure,
                    severity: .high,
                    titleKey: "diag_thermal_title",
                    descriptionKey: "diag_thermal_desc",
                    settingsPathKey: nil
                )
            )
        }

        if hardware.isCharging {
            findings.append(
                IosDiagnosticFinding(
                    kind: .chargingHeatRisk,
                    severity: .medium,
                    titleKey: "diag_charging_title",
                    descriptionKey: "diag_charging_desc",
                    settingsPathKey: nil
                )
            )
        }

        if hardware.totalStorageBytes > 0 && hardware.freeStorageGiB < minRecommendedFreeStorageGiB {
            findings.append(
                IosDiagnosticFinding(
                    kind: .lowFreeStorage,
                    severity: .medium,
                    titleKey: "diag_storage_title",
                    descriptionKey: "diag_storage_desc",
                    settingsPathKey: "diag_path_storage"
                )
            )
        }

        if hardware.isConstrainedRam {
            findings.append(
                IosDiagnosticFinding(
                    kind: .constrainedMemory,
                    severity: .medium,
                    titleKey: "diag_ram_title",
                    descriptionKey: "diag_ram_desc",
                    settingsPathKey: nil
                )
            )
        }

        return IosDiagnosticReport(findings: findings)
    }
}
