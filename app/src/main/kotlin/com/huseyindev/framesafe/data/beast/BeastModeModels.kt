package com.huseyindev.framesafe.data.beast

import kotlinx.serialization.Serializable

/**
 * Play-safe read-only diagnostic models for Katman 1 ("Cihaz Darboğaz Röntgeni").
 * Contains ZERO privileged shell commands, package disable lists, or OEM throttler names.
 */
@Serializable
data class VirtualRamSettingRule(
    val namespace: String = "global",
    val key: String,
    val disableValueWhenHighRam: String = "0",
    val safeValueWhenLowRam: String = "2048",
    val requiresRebootForKernelTeardown: Boolean = true,
    val isSystemPropertyOnlyHint: Boolean = false,
    val isBooleanFlag: Boolean = false,
    val nativeSettingsHint: String = ""
)

data class OemDiagnosticProfile(
    val manufacturerMatches: List<String> = emptyList(),
    val virtualRamSetting: VirtualRamSettingRule? = null
)

data class MemInfoData(
    val memTotalKb: Long = 0L,
    val memAvailableKb: Long = 0L,
    val memFreeKb: Long = 0L,
    val swapTotalKb: Long = 0L,
    val swapFreeKb: Long = 0L
) {
    val memTotalMb: Long get() = memTotalKb / 1024L
    val memAvailableMb: Long get() = memAvailableKb / 1024L
    val swapTotalMb: Long get() = swapTotalKb / 1024L
    val swapFreeMb: Long get() = swapFreeKb / 1024L
    val swapUsedKb: Long get() = (swapTotalKb - swapFreeKb).coerceAtLeast(0L)
    val swapUsedMb: Long get() = swapUsedKb / 1024L
    val swapUsedRatio: Float
        get() = if (swapTotalKb > 0L) swapUsedKb.toFloat() / swapTotalKb.toFloat() else 0f
    val memAvailableRatio: Float
        get() = if (memTotalKb > 0L) {
            memAvailableKb.coerceIn(0L, memTotalKb).toFloat() / memTotalKb.toFloat()
        } else {
            0f
        }
}

data class StorageSnapshot(
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L
) {
    val totalGb: Float get() = totalBytes / BYTES_PER_GIB
    val availableGb: Float get() = availableBytes / BYTES_PER_GIB
    val freeRatio: Float
        get() = if (totalBytes > 0L) {
            availableBytes.coerceIn(0L, totalBytes).toFloat() / totalBytes.toFloat()
        } else {
            0f
        }

    companion object {
        private const val BYTES_PER_GIB = 1024f * 1024f * 1024f
    }
}

data class GlobalSettingsSnapshot(
    val samsungRamExpandSize: String? = null,
    val xiaomiExtmEnable: String? = null,
    val oplusRamExpandSize: String? = null,
    val oemVirtualRamValue: String? = null,
    val cachedAppsFreezer: String? = null,
    val windowAnimationScale: Float? = null,
    val transitionAnimationScale: Float? = null,
    val animatorDurationScale: Float? = null
) {
    fun detectedVirtualRamValue(oemKey: String): String? {
        val dynamic = oemVirtualRamValue?.trim()?.takeIf { it.isNotEmpty() }
        if (dynamic != null) return dynamic
        return when (oemKey) {
            "samsung" -> samsungRamExpandSize
            "xiaomi" -> xiaomiExtmEnable
            "oppo_realme_oneplus" -> oplusRamExpandSize
            "vivo" -> samsungRamExpandSize
            else -> null
        }?.trim()?.takeIf { it.isNotEmpty() }
    }
}

enum class BeastBottleneckKind {
    VIRTUAL_RAM_HIGH_RAM_DEVICE,
    HIGH_SWAP_PRESSURE,
    LOW_AVAILABLE_MEMORY,
    LOW_FREE_STORAGE,
    FREEZER_NOT_ENABLED,
    DEFAULT_ANIMATION_SCALES,
    HIGH_THERMAL_PRESSURE
}

enum class BeastBottleneckSeverity {
    LOW,
    MEDIUM,
    HIGH
}

data class BeastBottleneck(
    val kind: BeastBottleneckKind,
    val severity: BeastBottleneckSeverity,
    val metricValue: String,
    val nativeSettingsHint: String? = null,
    val requiresReboot: Boolean = false
)

data class BeastDiagnosticSnapshot(
    val manufacturer: String,
    val model: String,
    val sdkInt: Int,
    val matchedOemKey: String,
    val memInfo: MemInfoData,
    val storage: StorageSnapshot,
    val globalSettings: GlobalSettingsSnapshot,
    val batteryTempCelsius: Float?,
    val thermalSeverityLevel: Int,
    val thermalHeadroom: Float?,
    val bottlenecks: List<BeastBottleneck>,
    val scannedAtEpochMs: Long
) {
    val hasActionableBottlenecks: Boolean get() = bottlenecks.isNotEmpty()
    val highSeverityCount: Int get() = bottlenecks.count { it.severity == BeastBottleneckSeverity.HIGH }
}

/**
 * Storage contract implemented by `UserPreferencesRepository` (existing `framesafe_prefs`
 * DataStore — zero extra DataStore files, zero network egress).
 * Kept in `src/main` as a pure string persistence contract so `beastHelper` can persist
 * rollback snapshots without leaking privileged types into `play`.
 */
interface BeastRollbackLocalStore {
    suspend fun getBeastRollbackSnapshotJson(): String?
    suspend fun saveBeastRollbackSnapshotJson(rawJson: String?)
    suspend fun updateBeastRollbackSnapshotAtomically(transform: (currentRaw: String?) -> String?)
}
