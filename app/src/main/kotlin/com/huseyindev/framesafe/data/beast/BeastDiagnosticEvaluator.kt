package com.huseyindev.framesafe.data.beast

import com.huseyindev.framesafe.data.hardware.ThermalMapper
import com.huseyindev.framesafe.data.hardware.ThermalSeverity
import java.util.Locale

/**
 * Pure-Kotlin bottleneck analyzer for Katman 1 ("Cihaz Darboğaz Röntgeni").
 * Reports ONLY real measured system indicators — zero fabricated "junk %" metrics.
 * Guards against false positives on stock Android 12-16 cgroup v2 freezer defaults,
 * compressed in-RAM zRAM, 4 GB low-RAM phones, 12-16 GB flagships, and 512 GB-1 TB storage.
 */
object BeastDiagnosticEvaluator {
    const val LOW_FREE_STORAGE_RATIO = 0.15f
    const val LOW_FREE_STORAGE_GB = 10.0f
    const val STORAGE_RATIO_CAP_GB = 30.0f
    const val CRITICAL_FREE_STORAGE_GB = 5.0f

    const val HIGH_SWAP_RATIO_WHEN_VRAM_ON = 0.50f
    const val HIGH_SWAP_USED_MB_WHEN_VRAM_ON = 1536L
    const val HIGH_SWAP_RATIO_WHEN_UNKNOWN = 0.65f
    const val HIGH_SWAP_RATIO_WHEN_VRAM_OFF = 0.80f

    const val LOW_AVAIL_RAM_CRITICAL_MB = 1024L
    const val LOW_AVAIL_RAM_MODERATE_MB = 2048L
    const val LOW_AVAIL_RAM_MODERATE_RATIO = 0.16f

    const val DEFAULT_ANIMATION_THRESHOLD = 0.51f
    const val THERMAL_HEADROOM_WARN = 1.0f
    const val THERMAL_HEADROOM_HIGH = 1.15f

    fun evaluate(
        matchedOemKey: String,
        oemProfile: OemDiagnosticProfile,
        sdkInt: Int,
        minPhysicalRamMbForVirtualRamDisable: Int,
        memInfo: MemInfoData,
        storage: StorageSnapshot,
        globalSettings: GlobalSettingsSnapshot,
        batteryTempCelsius: Float?,
        thermalSeverity: ThermalSeverity,
        thermalHeadroom: Float? = null
    ): List<BeastBottleneck> {
        val bottlenecks = mutableListOf<BeastBottleneck>()
        val physicalRamMb = memInfo.memTotalMb
        val isHighRamDevice = physicalRamMb >= minPhysicalRamMbForVirtualRamDisable
        val vramRule = oemProfile.virtualRamSetting
        val rawVramVal = globalSettings.detectedVirtualRamValue(matchedOemKey)
        val isVramExplicitlyOff = rawVramVal == "0" || rawVramVal.equals("false", ignoreCase = true)
        val isVramExplicitlyOn = rawVramVal != null && !isVramExplicitlyOff &&
            (rawVramVal.toIntOrNull()?.let { it > 0 } == true || rawVramVal.equals("true", ignoreCase = true))

        val showOemVramHint = isHighRamDevice &&
            !isVramExplicitlyOff &&
            matchedOemKey != "aosp_generic" &&
            !vramRule?.nativeSettingsHint.isNullOrBlank()

        // 1. Virtual RAM / Flash Swap explicitly enabled on a high-RAM device (>= ~6 GB physical RAM)
        if (isHighRamDevice && isVramExplicitlyOn) {
            val numeric = rawVramVal?.toIntOrNull()
            val formatted = when {
                vramRule?.isBooleanFlag == true || rawVramVal.equals("true", ignoreCase = true) -> "On"
                numeric != null && numeric >= 64 -> "$numeric MB"
                numeric != null && numeric in 1..63 -> "$numeric GB"
                else -> rawVramVal.orEmpty()
            }
            bottlenecks += BeastBottleneck(
                kind = BeastBottleneckKind.VIRTUAL_RAM_HIGH_RAM_DEVICE,
                severity = BeastBottleneckSeverity.HIGH,
                metricValue = formatted,
                nativeSettingsHint = vramRule?.nativeSettingsHint?.takeIf { it.isNotBlank() },
                requiresReboot = vramRule?.requiresRebootForKernelTeardown ?: true
            )
        }

        // 2. Active Swap Pressure (distinguishes confirmed flash swap vs generic in-RAM zRAM)
        if (memInfo.swapTotalKb > 0L) {
            val swapPercent = (memInfo.swapUsedRatio * 100f).toInt()
            val swapLabel = String.format(Locale.US, "%.1f GiB (%d%%)", memInfo.swapUsedMb / 1024f, swapPercent)

            val shouldFlagHigh = when {
                isVramExplicitlyOn && isHighRamDevice ->
                    memInfo.swapUsedRatio >= HIGH_SWAP_RATIO_WHEN_VRAM_ON ||
                        memInfo.swapUsedMb >= HIGH_SWAP_USED_MB_WHEN_VRAM_ON
                isVramExplicitlyOff ->
                    memInfo.swapUsedRatio >= HIGH_SWAP_RATIO_WHEN_VRAM_OFF &&
                        memInfo.memAvailableMb < 2048L
                else ->
                    // Key hidden (e.g., Xiaomi HyperOS / Vivo / AOSP): higher threshold to avoid zRAM false positives
                    memInfo.swapUsedRatio >= HIGH_SWAP_RATIO_WHEN_UNKNOWN &&
                        memInfo.memAvailableRatio < 0.35f
            }

            val shouldFlagMedium = !shouldFlagHigh && !isVramExplicitlyOff && (
                (isVramExplicitlyOn && memInfo.swapUsedRatio >= 0.35f) ||
                    (rawVramVal == null && isHighRamDevice && memInfo.swapUsedRatio >= 0.55f && memInfo.memAvailableRatio < 0.40f)
                )

            if (shouldFlagHigh || shouldFlagMedium) {
                bottlenecks += BeastBottleneck(
                    kind = BeastBottleneckKind.HIGH_SWAP_PRESSURE,
                    severity = if (shouldFlagHigh) BeastBottleneckSeverity.HIGH else BeastBottleneckSeverity.MEDIUM,
                    metricValue = swapLabel,
                    nativeSettingsHint = if (showOemVramHint) vramRule?.nativeSettingsHint else null,
                    requiresReboot = showOemVramHint && vramRule?.requiresRebootForKernelTeardown == true
                )
            }
        }

        // 3. Low available RAM (guarded for both 4 GB budget and 12-16 GB flagship devices)
        if (memInfo.memTotalKb > 0L) {
            val isCriticalLow = memInfo.memAvailableMb < LOW_AVAIL_RAM_CRITICAL_MB
            val isModerateLow = !isCriticalLow &&
                memInfo.memAvailableMb < LOW_AVAIL_RAM_MODERATE_MB &&
                memInfo.memAvailableRatio < LOW_AVAIL_RAM_MODERATE_RATIO
            if (isCriticalLow || isModerateLow) {
                val availLabel = String.format(Locale.US, "%.2f GiB", memInfo.memAvailableMb / 1024f)
                bottlenecks += BeastBottleneck(
                    kind = BeastBottleneckKind.LOW_AVAILABLE_MEMORY,
                    severity = if (isCriticalLow) BeastBottleneckSeverity.HIGH else BeastBottleneckSeverity.MEDIUM,
                    metricValue = availLabel
                )
            }
        }

        // 4. Low free /data storage (capped ratio avoids flagging 70 GB free on a 1 TB phone)
        if (storage.totalBytes > 0L) {
            val isLowStorage = storage.availableGb < LOW_FREE_STORAGE_GB ||
                (storage.freeRatio < LOW_FREE_STORAGE_RATIO && storage.availableGb < STORAGE_RATIO_CAP_GB)
            if (isLowStorage) {
                val freePct = (storage.freeRatio * 100f).toInt()
                val storageLabel = String.format(Locale.US, "%.1f GiB (%d%%)", storage.availableGb, freePct)
                val isCritical = storage.availableGb < CRITICAL_FREE_STORAGE_GB ||
                    (storage.freeRatio < 0.08f && storage.availableGb < 15.0f)
                bottlenecks += BeastBottleneck(
                    kind = BeastBottleneckKind.LOW_FREE_STORAGE,
                    severity = if (isCritical) BeastBottleneckSeverity.HIGH else BeastBottleneckSeverity.MEDIUM,
                    metricValue = storageLabel
                )
            }
        }

        // 5. Android 12+ Cached Apps Freezer explicitly disabled only
        // Stock Android 12-16 leaves Settings.Global null/"device_default" while kernel cgroup v2 freezer runs.
        if (sdkInt >= 31) {
            val freezer = globalSettings.cachedAppsFreezer?.trim()?.lowercase(Locale.ROOT)
            if (freezer == "disabled") {
                bottlenecks += BeastBottleneck(
                    kind = BeastBottleneckKind.FREEZER_NOT_ENABLED,
                    severity = BeastBottleneckSeverity.MEDIUM,
                    metricValue = "disabled"
                )
            }
        }

        // 6. Default UI animation scales (> 0.5x, including untouched factory null -> 1.0x default)
        val effectiveScales = listOf(
            globalSettings.windowAnimationScale ?: 1.0f,
            globalSettings.transitionAnimationScale ?: 1.0f,
            globalSettings.animatorDurationScale ?: 1.0f
        )
        val maxScale = effectiveScales.maxOrNull() ?: 1.0f
        val allNull = globalSettings.windowAnimationScale == null &&
            globalSettings.transitionAnimationScale == null &&
            globalSettings.animatorDurationScale == null
        if (maxScale > DEFAULT_ANIMATION_THRESHOLD) {
            val label = if (allNull) "1.0x (default)" else String.format(Locale.US, "%.1fx", maxScale)
            bottlenecks += BeastBottleneck(
                kind = BeastBottleneckKind.DEFAULT_ANIMATION_SCALES,
                severity = BeastBottleneckSeverity.LOW,
                metricValue = label
            )
        }

        // 7. Thermal pressure warning (battery temp, thermal severity, or SDK 30+ thermal headroom)
        val isHot = batteryTempCelsius != null && batteryTempCelsius >= ThermalMapper.HEAT_WARNING_TEMP_CELSIUS
        val isThrottling = thermalSeverity.level >= ThermalSeverity.MODERATE.level
        val isHeadroomHot = thermalHeadroom != null && thermalHeadroom >= THERMAL_HEADROOM_WARN
        if (isHot || isThrottling || isHeadroomHot) {
            val metric = when {
                batteryTempCelsius != null && (isHot || !isHeadroomHot) ->
                    String.format(Locale.US, "%.1f°C", batteryTempCelsius)
                thermalHeadroom != null && isHeadroomHot ->
                    String.format(Locale.US, "Headroom %.2f", thermalHeadroom)
                else -> thermalSeverity.name
            }
            val severity = if (
                (batteryTempCelsius != null && batteryTempCelsius >= 42.0f) ||
                thermalSeverity.level >= ThermalSeverity.SEVERE.level ||
                (thermalHeadroom != null && thermalHeadroom >= THERMAL_HEADROOM_HIGH)
            ) {
                BeastBottleneckSeverity.HIGH
            } else {
                BeastBottleneckSeverity.MEDIUM
            }
            bottlenecks += BeastBottleneck(
                kind = BeastBottleneckKind.HIGH_THERMAL_PRESSURE,
                severity = severity,
                metricValue = metric
            )
        }

        return bottlenecks.sortedByDescending { it.severity.ordinal }
    }
}
