package com.huseyindev.framesafe.data.hardware

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.Display
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

interface HardwareScanner {
    suspend fun scan(): HardwareScanResult
}

/**
 * Reads official Android hardware, memory, display, battery, and thermal APIs
 * without requiring special permissions or touching game files.
 */
class AndroidHardwareScanner(
    private val context: Context
) : HardwareScanner {

    @Volatile
    private var cachedGpuInfo: GpuInfo? = null

    @Volatile
    private var cachedCpuInfo: CpuInfoData? = null

    @Volatile
    private var cachedCpuMaxFreqKhz: Map<Int, Long>? = null

    override suspend fun scan(): HardwareScanResult = withContext(Dispatchers.IO) {
        val identity = DeviceIdentity(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            deviceCodeName = Build.DEVICE.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT
        )

        val gpu = cachedGpuInfo ?: EglGpuProbe.probe().also { cachedGpuInfo = it }
        val cpuInfo = cachedCpuInfo ?: readCpuInfo().also { cachedCpuInfo = it }
        val cpuTopology = readCpuTopology(fallbackCoreCount = cpuInfo.coreCount)

        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL
        } else {
            null
        }
        val socMfg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MANUFACTURER
        } else {
            null
        }

        val soc = SocNormalizer.resolve(
            buildSocModel = socModel,
            buildSocManufacturer = socMfg,
            buildHardware = Build.HARDWARE,
            buildBoard = Build.BOARD,
            cpuInfoHardware = cpuInfo.hardware,
            gpuRenderer = gpu.renderer
        )

        val memory = readMemorySnapshot()
        val display = readDisplaySnapshot()
        val battery = readBatterySnapshot()
        val thermal = readThermalSnapshot()

        val preFlight = ThermalMapper.evaluatePreFlight(
            batteryTempC = battery.temperatureCelsius,
            thermalSeverity = thermal.severity,
            isCharging = battery.isCharging,
            availableRamGb = memory.availableGb,
            isLowMemoryFlag = memory.isLowMemory
        )

        HardwareScanResult(
            identity = identity,
            soc = soc,
            gpu = gpu,
            memory = memory,
            display = display,
            battery = battery,
            thermal = thermal,
            preFlight = preFlight,
            scannedAtEpochMs = System.currentTimeMillis(),
            cpuTopology = cpuTopology
        )
    }

    private fun readCpuTopology(fallbackCoreCount: Int): CpuTopologySnapshot {
        val coreLimit = Runtime.getRuntime().availableProcessors().coerceIn(1, 16)
        val maxMap = cachedCpuMaxFreqKhz ?: buildMap {
            for (core in 0 until coreLimit) {
                val freq = readSysfsLong("/sys/devices/system/cpu/cpu$core/cpufreq/cpuinfo_max_freq")
                if (freq != null) put(core, freq)
            }
        }.also { if (it.isNotEmpty()) cachedCpuMaxFreqKhz = it }

        if (maxMap.isEmpty()) {
            return CpuTopologySnapshot(totalCores = fallbackCoreCount.coerceAtLeast(coreLimit))
        }

        val curMap = buildMap {
            for (core in maxMap.keys) {
                val freq = readSysfsLong("/sys/devices/system/cpu/cpu$core/cpufreq/scaling_cur_freq")
                if (freq != null) put(core, freq)
            }
        }
        return CpuTopologyParser.parseFromSysfsMap(maxMap, curMap)
    }

    private fun readSysfsLong(path: String): Long? {
        return try {
            val file = File(path)
            if (file.canRead()) file.readText().trim().toLongOrNull() else null
        } catch (_: Throwable) {
            null
        }
    }

    private fun readCpuInfo(): CpuInfoData {
        return try {
            val file = File("/proc/cpuinfo")
            if (file.canRead()) {
                CpuInfoParser.parse(file.readText())
            } else {
                CpuInfoData()
            }
        } catch (_: Throwable) {
            CpuInfoData()
        }
    }

    private fun readMemorySnapshot(): MemorySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        return MemorySnapshot(
            totalBytes = info.totalMem,
            availableBytes = info.availMem,
            isLowMemory = info.lowMemory
        )
    }

    private fun readDisplaySnapshot(): DisplaySnapshot {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display: Display? = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)

        val currentMode = display?.mode
        val currentHz = currentMode?.refreshRate?.roundToInt()
            ?: display?.refreshRate?.roundToInt()
            ?: 60

        val supportedHz = display?.supportedModes
            ?.map { it.refreshRate.roundToInt() }
            ?.filter { it > 0 }
            ?.distinct()
            ?.sorted()
            ?: listOf(currentHz)

        val widthPx: Int
        val heightPx: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            val bounds = wm?.maximumWindowMetrics?.bounds
            widthPx = bounds?.width() ?: currentMode?.physicalWidth ?: 0
            heightPx = bounds?.height() ?: currentMode?.physicalHeight ?: 0
        } else {
            widthPx = currentMode?.physicalWidth ?: 0
            heightPx = currentMode?.physicalHeight ?: 0
        }

        return DisplaySnapshot(
            currentRefreshRateHz = currentHz,
            supportedRefreshRatesHz = supportedHz,
            widthPx = widthPx,
            heightPx = heightPx
        )
    }

    private fun readBatterySnapshot(): BatterySnapshot {
        val intent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else -1

        val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?: Int.MIN_VALUE
        val tempC = ThermalMapper.deciCelsiusToCelsius(rawTemp)

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val isCharging = plugged != 0 ||
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val plugType = when {
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> ChargingPlugType.WIRELESS
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> ChargingPlugType.AC
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> ChargingPlugType.USB
            else -> ChargingPlugType.NONE
        }

        val rawVoltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltageMv = BatteryPowerNormalizer.normalizeVoltageMillivolts(rawVoltage)

        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val rawCurrent = runCatching {
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: Int.MIN_VALUE
        }.getOrDefault(Int.MIN_VALUE)
        val currentMa = BatteryPowerNormalizer.normalizeCurrentMilliamps(rawCurrent)

        return BatterySnapshot(
            levelPercent = percent,
            temperatureCelsius = tempC,
            isCharging = isCharging,
            voltageMillivolts = voltageMv,
            currentNowMilliamps = currentMa,
            chargingPlugType = plugType
        )
    }

    private fun readThermalSnapshot(): ThermalSnapshot {
        val forecastSeconds = 10
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return ThermalSnapshot(
                severity = ThermalSeverity.UNSUPPORTED,
                headroomForecastSeconds = forecastSeconds,
                thermalHeadroom = null
            )
        }

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return ThermalSnapshot(
                severity = ThermalSeverity.UNSUPPORTED,
                headroomForecastSeconds = forecastSeconds,
                thermalHeadroom = null
            )

        val severity = ThermalMapper.fromPowerManagerStatus(pm.currentThermalStatus)
        val headroom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val value = pm.getThermalHeadroom(forecastSeconds)
                if (value.isNaN() || value < 0f) null else value
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }

        return ThermalSnapshot(
            severity = severity,
            headroomForecastSeconds = forecastSeconds,
            thermalHeadroom = headroom
        )
    }
}
