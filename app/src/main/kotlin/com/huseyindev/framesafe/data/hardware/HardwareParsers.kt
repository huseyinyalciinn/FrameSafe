package com.huseyindev.framesafe.data.hardware

/**
 * Pure-Kotlin parsers and mappers for hardware, SoC, and thermal metrics.
 * Kept free of Android framework dependencies for deterministic JVM unit testing.
 */
data class CpuInfoData(
    val hardware: String = "",
    val processorName: String = "",
    val coreCount: Int = 0
)

object CpuInfoParser {
    private val processorIndexRegex = Regex("""^processor\s*:\s*\d+$""", RegexOption.IGNORE_CASE)

    fun parse(rawCpuInfo: String): CpuInfoData {
        if (rawCpuInfo.isBlank()) return CpuInfoData()

        var hardware = ""
        var processorName = ""
        var coreCount = 0

        rawCpuInfo.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach

            if (processorIndexRegex.matches(line)) {
                coreCount++
                return@forEach
            }

            val colonIdx = line.indexOf(':')
            if (colonIdx <= 0) return@forEach

            val key = line.substring(0, colonIdx).trim().lowercase()
            val value = line.substring(colonIdx + 1).trim()
            if (value.isEmpty()) return@forEach

            when (key) {
                "hardware" -> if (hardware.isEmpty()) hardware = value
                "model name", "processor" -> {
                    if (processorName.isEmpty() && !value.all { it.isDigit() }) {
                        processorName = value
                    }
                }
            }
        }

        return CpuInfoData(
            hardware = hardware,
            processorName = processorName,
            coreCount = coreCount
        )
    }
}

object SocNormalizer {
    private val invalidValues = setOf("", "unknown", "generic", "default", "n/a")

    fun resolve(
        buildSocModel: String?,
        buildSocManufacturer: String?,
        buildHardware: String?,
        buildBoard: String?,
        cpuInfoHardware: String?,
        gpuRenderer: String?
    ): SocInfo {
        val cleanSocModel = sanitize(buildSocModel)
        val cleanSocMfg = sanitize(buildSocManufacturer)
        val cleanHw = sanitize(buildHardware)
        val cleanBoard = sanitize(buildBoard)
        val cleanCpuHw = sanitize(cpuInfoHardware)
        val cleanGpu = sanitize(gpuRenderer)

        val (primaryCode, source) = when {
            cleanSocModel.isNotEmpty() -> cleanSocModel to SocDetectionSource.BUILD_SOC_MODEL
            cleanCpuHw.isNotEmpty() -> cleanCpuHw to SocDetectionSource.PROC_CPUINFO
            cleanGpu.isNotEmpty() -> cleanGpu to SocDetectionSource.GPU_RENDERER
            cleanHw.isNotEmpty() -> cleanHw to SocDetectionSource.BUILD_HARDWARE_BOARD
            cleanBoard.isNotEmpty() -> cleanBoard to SocDetectionSource.BUILD_HARDWARE_BOARD
            else -> "" to SocDetectionSource.UNKNOWN
        }

        val inferredManufacturer = when {
            cleanSocMfg.isNotEmpty() -> cleanSocMfg
            primaryCode.startsWith("SM", ignoreCase = true) ||
                primaryCode.startsWith("QCM", ignoreCase = true) ||
                cleanGpu.contains("adreno", ignoreCase = true) -> "Qualcomm"
            primaryCode.startsWith("MT", ignoreCase = true) -> "MediaTek"
            primaryCode.startsWith("s5e", ignoreCase = true) ||
                primaryCode.contains("exynos", ignoreCase = true) -> "Samsung"
            primaryCode.contains("tensor", ignoreCase = true) -> "Google"
            primaryCode.contains("unisoc", ignoreCase = true) ||
                primaryCode.startsWith("ums", ignoreCase = true) -> "UNISOC"
            else -> ""
        }

        return SocInfo(
            primaryCode = primaryCode,
            manufacturer = inferredManufacturer,
            hardwareFallback = cleanHw,
            boardFallback = cleanBoard,
            cpuInfoHardware = cleanCpuHw,
            source = source
        )
    }

    private fun sanitize(value: String?): String {
        val trimmed = value?.trim().orEmpty()
        return if (trimmed.lowercase() in invalidValues) "" else trimmed
    }
}

object ThermalMapper {
    const val HEAT_WARNING_TEMP_CELSIUS = 39.0f
    const val CONSTRAINED_AVAILABLE_RAM_GB = 1.2f

    // Mirrors android.os.PowerManager.THERMAL_STATUS_* constants
    private const val PM_THERMAL_NONE = 0
    private const val PM_THERMAL_LIGHT = 1
    private const val PM_THERMAL_MODERATE = 2
    private const val PM_THERMAL_SEVERE = 3
    private const val PM_THERMAL_CRITICAL = 4

    /**
     * Android BatteryManager reports temperature in tenths of a degree Celsius (e.g. 345 -> 34.5°C).
     */
    fun deciCelsiusToCelsius(tenthsOfDegree: Int): Float? {
        if (tenthsOfDegree <= -1000 || tenthsOfDegree > 1200) return null
        return tenthsOfDegree / 10.0f
    }

    fun fromPowerManagerStatus(status: Int): ThermalSeverity {
        return when {
            status < 0 -> ThermalSeverity.UNSUPPORTED
            status == PM_THERMAL_NONE -> ThermalSeverity.NONE
            status == PM_THERMAL_LIGHT -> ThermalSeverity.LIGHT
            status == PM_THERMAL_MODERATE -> ThermalSeverity.MODERATE
            status == PM_THERMAL_SEVERE -> ThermalSeverity.SEVERE
            status >= PM_THERMAL_CRITICAL -> ThermalSeverity.CRITICAL
            else -> ThermalSeverity.UNSUPPORTED
        }
    }

    fun evaluatePreFlight(
        batteryTempC: Float?,
        thermalSeverity: ThermalSeverity,
        isCharging: Boolean,
        availableRamGb: Float,
        isLowMemoryFlag: Boolean
    ): PreFlightAssessment {
        val isTempHot = batteryTempC != null && batteryTempC >= HEAT_WARNING_TEMP_CELSIUS
        val isThermalThrottling = thermalSeverity.level >= ThermalSeverity.MODERATE.level
        val hasHeatWarning = isTempHot || isThermalThrottling
        val hasLowMemoryWarning = isLowMemoryFlag ||
            (availableRamGb > 0f && availableRamGb < CONSTRAINED_AVAILABLE_RAM_GB)

        return PreFlightAssessment(
            hasHeatWarning = hasHeatWarning,
            hasChargingWarning = isCharging,
            hasLowMemoryWarning = hasLowMemoryWarning,
            recommendCoolMode = hasHeatWarning || (isCharging && (batteryTempC ?: 0f) >= 36.5f)
        )
    }
}

object CpuTopologyParser {
    fun parseFromSysfsMap(
        maxFreqKhzByCore: Map<Int, Long>,
        curFreqKhzByCore: Map<Int, Long> = emptyMap()
    ): CpuTopologySnapshot {
        val validMax = maxFreqKhzByCore.filterValues { it in 100_000L..6_000_000L }
        if (validMax.isEmpty()) return CpuTopologySnapshot()

        // Group cores by rounded 25 MHz buckets so minor kernel rounding stays in one cluster
        val grouped = validMax.entries.groupBy { (_, khz) ->
            ((khz / 1000L) / 25L) * 25L
        }

        val clusters = grouped.values.map { entries ->
            val maxMhz = entries.maxOf { (it.value / 1000L).toInt() }
            val curValues = entries.mapNotNull { (coreIdx, _) ->
                curFreqKhzByCore[coreIdx]?.takeIf { it in 50_000L..6_000_000L }?.let { (it / 1000L).toInt() }
            }
            val avgCur = if (curValues.isNotEmpty()) curValues.sum() / curValues.size else null
            CpuClusterInfo(
                coreCount = entries.size,
                maxFreqMhz = maxMhz,
                currentAvgFreqMhz = avgCur
            )
        }.sortedByDescending { it.maxFreqMhz }

        return CpuTopologySnapshot(
            totalCores = validMax.size,
            clusters = clusters
        )
    }
}

object BatteryPowerNormalizer {
    /**
     * Android OEMs vary between reporting BATTERY_PROPERTY_CURRENT_NOW in microamps (µA)
     * or milliamps (mA). Values with magnitude >= 20,000 are normalized from µA to mA.
     */
    fun normalizeCurrentMilliamps(rawCurrent: Int): Float? {
        if (rawCurrent == Int.MIN_VALUE || rawCurrent == Int.MAX_VALUE || rawCurrent == 0) return null
        val absVal = kotlin.math.abs(rawCurrent.toLong())
        val ma = if (absVal >= 20_000L) rawCurrent / 1000f else rawCurrent.toFloat()
        return if (kotlin.math.abs(ma) in 15f..10_000f) ma else null
    }

    fun normalizeVoltageMillivolts(rawVoltage: Int): Int? {
        if (rawVoltage <= 0) return null
        val mv = if (rawVoltage < 20) rawVoltage * 1000 else rawVoltage
        return if (mv in 2500..6000) mv else null
    }
}
