package com.huseyindev.framesafe.data.beast

import android.content.Context
import android.os.StatFs
import android.provider.Settings
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.hardware.HardwareScanner
import com.huseyindev.framesafe.data.hardware.MemorySnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

interface BeastDiagnosticsProvider {
    suspend fun scan(existingHardware: HardwareScanResult? = null): BeastDiagnosticSnapshot
}

/**
 * Katman 1 — Zero-Permission, Zero-ADB Read-Only "Cihaz Darboğaz Röntgeni".
 * Reads `/proc/meminfo` (falling back to `ActivityManager.MemoryInfo`), `StatFs`,
 * `PowerManager`/battery thermal telemetry, and public `Settings.Global` keys without
 * sending any bytes off-device or referencing privileged shell rules.
 */
class BeastDiagnosticScanner(
    private val context: Context,
    private val hardwareScanner: HardwareScanner
) : BeastDiagnosticsProvider {

    override suspend fun scan(existingHardware: HardwareScanResult?): BeastDiagnosticSnapshot =
        withContext(Dispatchers.IO) {
            val hw = existingHardware ?: hardwareScanner.scan()
            val (oemKey, oemProfile) = BeastOemDiagnosticProfiles.resolve(
                manufacturer = hw.identity.manufacturer,
                brand = hw.identity.brand
            )

            val memInfo = readMemInfo(fallback = hw.memory)
            val storage = readStorageSnapshot()
            val globalSettings = readGlobalSettings(oemProfile.virtualRamSetting?.key)

            val bottlenecks = BeastDiagnosticEvaluator.evaluate(
                matchedOemKey = oemKey,
                oemProfile = oemProfile,
                sdkInt = hw.identity.sdkInt,
                minPhysicalRamMbForVirtualRamDisable = BeastOemDiagnosticProfiles.MIN_PHYSICAL_RAM_MB_FOR_VRAM_DISABLE,
                memInfo = memInfo,
                storage = storage,
                globalSettings = globalSettings,
                batteryTempCelsius = hw.battery.temperatureCelsius,
                thermalSeverity = hw.thermal.severity,
                thermalHeadroom = hw.thermal.thermalHeadroom
            )

            BeastDiagnosticSnapshot(
                manufacturer = hw.identity.manufacturer,
                model = hw.identity.model,
                sdkInt = hw.identity.sdkInt,
                matchedOemKey = oemKey,
                memInfo = memInfo,
                storage = storage,
                globalSettings = globalSettings,
                batteryTempCelsius = hw.battery.temperatureCelsius,
                thermalSeverityLevel = hw.thermal.severity.level,
                thermalHeadroom = hw.thermal.thermalHeadroom,
                bottlenecks = bottlenecks,
                scannedAtEpochMs = System.currentTimeMillis()
            )
        }

    private fun readMemInfo(fallback: MemorySnapshot): MemInfoData {
        val parsed = runCatching {
            val file = File("/proc/meminfo")
            if (file.canRead()) {
                MemInfoParser.parse(file.readText())
            } else {
                MemInfoData()
            }
        }.getOrDefault(MemInfoData())

        return if (parsed.memTotalKb > 0L) {
            parsed
        } else {
            MemInfoData(
                memTotalKb = (fallback.totalBytes / 1024L).coerceAtLeast(0L),
                memAvailableKb = (fallback.availableBytes / 1024L).coerceAtLeast(0L)
            )
        }
    }

    private fun readStorageSnapshot(): StorageSnapshot {
        return runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            StorageSnapshot(
                totalBytes = stat.totalBytes,
                availableBytes = stat.availableBytes
            )
        }.getOrDefault(StorageSnapshot())
    }

    private fun readGlobalSettings(dynamicVirtualRamKey: String?): GlobalSettingsSnapshot {
        val resolver = context.contentResolver
        fun readStr(key: String): String? = runCatching {
            Settings.Global.getString(resolver, key)
        }.getOrNull()

        fun readFloat(key: String): Float? = readStr(key)?.trim()?.toFloatOrNull()

        return GlobalSettingsSnapshot(
            samsungRamExpandSize = readStr("ram_expand_size"),
            xiaomiExtmEnable = readStr("miui_extm_enable"),
            oplusRamExpandSize = readStr("oplus_customize_ram_expand_size"),
            oemVirtualRamValue = dynamicVirtualRamKey?.takeIf { it.isNotBlank() }?.let { readStr(it) },
            cachedAppsFreezer = readStr("cached_apps_freezer"),
            windowAnimationScale = readFloat("window_animation_scale"),
            transitionAnimationScale = readFloat("transition_animation_scale"),
            animatorDurationScale = readFloat("animator_duration_scale")
        )
    }
}
