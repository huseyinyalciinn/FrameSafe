package com.huseyindev.framesafe.data.hardware

import java.util.Locale

/**
 * Complete, immutable hardware and thermal snapshot of the current Android device.
 */
data class HardwareScanResult(
    val identity: DeviceIdentity,
    val soc: SocInfo,
    val gpu: GpuInfo,
    val memory: MemorySnapshot,
    val display: DisplaySnapshot,
    val battery: BatterySnapshot,
    val thermal: ThermalSnapshot,
    val preFlight: PreFlightAssessment,
    val scannedAtEpochMs: Long
)

data class DeviceIdentity(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val deviceCodeName: String,
    val androidRelease: String,
    val sdkInt: Int
) {
    val displayTitle: String
        get() {
            val rawMfg = manufacturer.trim()
            val mfg = if (rawMfg.isNotEmpty() && rawMfg == rawMfg.lowercase(Locale.ROOT)) {
                rawMfg.replaceFirstChar { it.titlecase(Locale.ROOT) }
            } else {
                rawMfg
            }
            val mdl = model.trim()
            return if (mdl.startsWith(mfg, ignoreCase = true)) mdl else "$mfg $mdl".trim()
        }
}

enum class SocDetectionSource {
    BUILD_SOC_MODEL,
    PROC_CPUINFO,
    GPU_RENDERER,
    BUILD_HARDWARE_BOARD,
    UNKNOWN
}

data class SocInfo(
    val primaryCode: String,
    val manufacturer: String,
    val hardwareFallback: String,
    val boardFallback: String,
    val cpuInfoHardware: String,
    val source: SocDetectionSource
)

data class GpuInfo(
    val renderer: String,
    val vendor: String,
    val probedSuccessfully: Boolean
)

data class MemorySnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
    val isLowMemory: Boolean
) {
    val totalGb: Float get() = totalBytes / BYTES_PER_GIB
    val availableGb: Float get() = availableBytes / BYTES_PER_GIB
    val isConstrainedRam: Boolean get() = totalGb in 0.1f..4.5f

    companion object {
        private const val BYTES_PER_GIB = 1024f * 1024f * 1024f
    }
}

data class DisplaySnapshot(
    val currentRefreshRateHz: Int,
    val supportedRefreshRatesHz: List<Int>,
    val widthPx: Int,
    val heightPx: Int
)

data class BatterySnapshot(
    val levelPercent: Int,
    val temperatureCelsius: Float?,
    val isCharging: Boolean
)

enum class ThermalSeverity(val level: Int) {
    UNSUPPORTED(-1),
    NONE(0),
    LIGHT(1),
    MODERATE(2),
    SEVERE(3),
    CRITICAL(4)
}

data class ThermalSnapshot(
    val severity: ThermalSeverity,
    val headroomForecastSeconds: Int,
    val thermalHeadroom: Float?
)

data class PreFlightAssessment(
    val hasHeatWarning: Boolean,
    val hasChargingWarning: Boolean,
    val hasLowMemoryWarning: Boolean,
    val recommendCoolMode: Boolean
)
