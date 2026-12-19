package com.huseyindev.framesafe.data.beast

import com.huseyindev.framesafe.data.hardware.ThermalSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BeastDiagnosticEvaluatorTest {

    private val samsungProfile = OemDiagnosticProfile(
        manufacturerMatches = listOf("samsung"),
        virtualRamSetting = VirtualRamSettingRule(
            namespace = "global",
            key = "ram_expand_size",
            disableValueWhenHighRam = "0",
            safeValueWhenLowRam = "2048",
            requiresRebootForKernelTeardown = true,
            nativeSettingsHint = "Settings > Device care > Memory > RAM Plus"
        )
    )

    private val xiaomiProfile = OemDiagnosticProfile(
        manufacturerMatches = listOf("xiaomi", "redmi", "poco"),
        virtualRamSetting = VirtualRamSettingRule(
            namespace = "global",
            key = "miui_extm_enable",
            disableValueWhenHighRam = "0",
            safeValueWhenLowRam = "1",
            requiresRebootForKernelTeardown = true,
            isSystemPropertyOnlyHint = true,
            isBooleanFlag = true,
            nativeSettingsHint = "Settings > Additional settings > Memory extension"
        )
    )

    @Test
    fun `flags real Galaxy S10+ pre-maintenance bottlenecks accurately`() {
        val bottlenecks = BeastDiagnosticEvaluator.evaluate(
            matchedOemKey = "samsung",
            oemProfile = samsungProfile,
            sdkInt = 31,
            minPhysicalRamMbForVirtualRamDisable = 5200,
            memInfo = MemInfoData(
                memTotalKb = 7597912L,
                memAvailableKb = 3204048L,
                memFreeKb = 186460L,
                swapTotalKb = 4194300L,
                swapFreeKb = 1310616L
            ),
            storage = StorageSnapshot(
                totalBytes = 487215636L * 1024L,
                availableBytes = 178630628L * 1024L
            ),
            globalSettings = GlobalSettingsSnapshot(
                samsungRamExpandSize = "4096",
                cachedAppsFreezer = "disabled",
                windowAnimationScale = 1.0f,
                transitionAnimationScale = 1.0f,
                animatorDurationScale = 1.0f
            ),
            batteryTempCelsius = 34.9f,
            thermalSeverity = ThermalSeverity.NONE
        )

        val kinds = bottlenecks.map { it.kind }.toSet()
        assertTrue(BeastBottleneckKind.VIRTUAL_RAM_HIGH_RAM_DEVICE in kinds)
        assertTrue(BeastBottleneckKind.HIGH_SWAP_PRESSURE in kinds)
        assertTrue(BeastBottleneckKind.FREEZER_NOT_ENABLED in kinds)
        assertTrue(BeastBottleneckKind.DEFAULT_ANIMATION_SCALES in kinds)
        assertFalse(BeastBottleneckKind.LOW_FREE_STORAGE in kinds)
        assertFalse(BeastBottleneckKind.HIGH_THERMAL_PRESSURE in kinds)
        assertEquals(BeastBottleneckSeverity.HIGH, bottlenecks.first().severity)
        assertEquals("4096 MB", bottlenecks.first { it.kind == BeastBottleneckKind.VIRTUAL_RAM_HIGH_RAM_DEVICE }.metricValue)
        assertTrue(bottlenecks.first().requiresReboot)
    }

    @Test
    fun `reports zero bottlenecks on optimized post-reboot Galaxy S10+`() {
        val bottlenecks = BeastDiagnosticEvaluator.evaluate(
            matchedOemKey = "samsung",
            oemProfile = samsungProfile,
            sdkInt = 31,
            minPhysicalRamMbForVirtualRamDisable = 5200,
            memInfo = MemInfoData(
                memTotalKb = 7597908L,
                memAvailableKb = 4212268L,
                memFreeKb = 365012L,
                swapTotalKb = 4194300L,
                swapFreeKb = 2421128L
            ),
            storage = StorageSnapshot(
                totalBytes = 487215636L * 1024L,
                availableBytes = 194132268L * 1024L
            ),
            globalSettings = GlobalSettingsSnapshot(
                samsungRamExpandSize = "0",
                cachedAppsFreezer = "enabled",
                windowAnimationScale = 0.5f,
                transitionAnimationScale = 0.5f,
                animatorDurationScale = 0.5f
            ),
            batteryTempCelsius = 31.5f,
            thermalSeverity = ThermalSeverity.NONE,
            thermalHeadroom = 0.72f
        )

        assertTrue("Expected clean optimized state, found: $bottlenecks", bottlenecks.isEmpty())
    }

    @Test
    fun `does not false-flag stock device_default freezer or 1 TB phone with 70 GB free or 16 GB flagship`() {
        val bottlenecks = BeastDiagnosticEvaluator.evaluate(
            matchedOemKey = "aosp_generic",
            oemProfile = OemDiagnosticProfile(manufacturerMatches = listOf("*")),
            sdkInt = 35,
            minPhysicalRamMbForVirtualRamDisable = 5200,
            memInfo = MemInfoData(
                memTotalKb = 16_000_000L,
                memAvailableKb = 3_000_000L,
                memFreeKb = 500_000L,
                swapTotalKb = 4_000_000L,
                swapFreeKb = 2_400_000L
            ),
            storage = StorageSnapshot(
                totalBytes = 1_000_000_000_000L,
                availableBytes = 75_161_927_680L // 70 GiB free (7.5%)
            ),
            globalSettings = GlobalSettingsSnapshot(
                cachedAppsFreezer = "device_default",
                windowAnimationScale = 0.5f,
                transitionAnimationScale = 0.5f,
                animatorDurationScale = 0.5f
            ),
            batteryTempCelsius = 34.0f,
            thermalSeverity = ThermalSeverity.NONE
        )

        assertTrue("Expected zero false positives on flagship, found: $bottlenecks", bottlenecks.isEmpty())
    }

    @Test
    fun `does not advise disabling virtual RAM or show reboot hint on 4 GB RAM device`() {
        val bottlenecks = BeastDiagnosticEvaluator.evaluate(
            matchedOemKey = "samsung",
            oemProfile = samsungProfile,
            sdkInt = 30,
            minPhysicalRamMbForVirtualRamDisable = 5200,
            memInfo = MemInfoData(
                memTotalKb = 4096000L,
                memAvailableKb = 900000L,
                memFreeKb = 200000L,
                swapTotalKb = 2048000L,
                swapFreeKb = 800000L
            ),
            storage = StorageSnapshot(totalBytes = 64_000_000_000L, availableBytes = 4_000_000_000L),
            globalSettings = GlobalSettingsSnapshot(
                samsungRamExpandSize = "2048",
                windowAnimationScale = 0.5f,
                transitionAnimationScale = 0.5f,
                animatorDurationScale = 0.5f
            ),
            batteryTempCelsius = 35.0f,
            thermalSeverity = ThermalSeverity.NONE,
            thermalHeadroom = 1.05f
        )

        val kinds = bottlenecks.map { it.kind }.toSet()
        assertFalse(BeastBottleneckKind.VIRTUAL_RAM_HIGH_RAM_DEVICE in kinds)
        assertFalse("Freezer warning must not appear on SDK 30", BeastBottleneckKind.FREEZER_NOT_ENABLED in kinds)
        assertTrue(BeastBottleneckKind.LOW_AVAILABLE_MEMORY in kinds)
        assertTrue(BeastBottleneckKind.LOW_FREE_STORAGE in kinds)
        assertTrue("Thermal headroom >= 1.0 must warn", BeastBottleneckKind.HIGH_THERMAL_PRESSURE in kinds)
    }

    @Test
    fun `formats Xiaomi boolean extm as On instead of 1 MB and suppresses hint when RAM Plus is already off`() {
        val xiaomiBottlenecks = BeastDiagnosticEvaluator.evaluate(
            matchedOemKey = "xiaomi",
            oemProfile = xiaomiProfile,
            sdkInt = 34,
            minPhysicalRamMbForVirtualRamDisable = 5200,
            memInfo = MemInfoData(
                memTotalKb = 8192000L,
                memAvailableKb = 2500000L,
                memFreeKb = 250000L,
                swapTotalKb = 6291456L,
                swapFreeKb = 2000000L
            ),
            storage = StorageSnapshot(totalBytes = 256_000_000_000L, availableBytes = 80_000_000_000L),
            globalSettings = GlobalSettingsSnapshot(
                xiaomiExtmEnable = "1",
                windowAnimationScale = 0.5f,
                transitionAnimationScale = 0.5f,
                animatorDurationScale = 0.5f
            ),
            batteryTempCelsius = 35.0f,
            thermalSeverity = ThermalSeverity.NONE
        )

        val vram = xiaomiBottlenecks.first { it.kind == BeastBottleneckKind.VIRTUAL_RAM_HIGH_RAM_DEVICE }
        assertEquals("On", vram.metricValue)

        // When RAM Plus is already OFF on Samsung, even severe swap pressure must NOT attach RAM Plus reboot hint
        val offSwap = BeastDiagnosticEvaluator.evaluate(
            matchedOemKey = "samsung",
            oemProfile = samsungProfile,
            sdkInt = 31,
            minPhysicalRamMbForVirtualRamDisable = 5200,
            memInfo = MemInfoData(
                memTotalKb = 7597912L,
                memAvailableKb = 1800000L,
                swapTotalKb = 4194300L,
                swapFreeKb = 400000L
            ),
            storage = StorageSnapshot(totalBytes = 256_000_000_000L, availableBytes = 80_000_000_000L),
            globalSettings = GlobalSettingsSnapshot(
                samsungRamExpandSize = "0",
                cachedAppsFreezer = "enabled",
                windowAnimationScale = 0.5f,
                transitionAnimationScale = 0.5f,
                animatorDurationScale = 0.5f
            ),
            batteryTempCelsius = 34.0f,
            thermalSeverity = ThermalSeverity.NONE
        ).first { it.kind == BeastBottleneckKind.HIGH_SWAP_PRESSURE }

        assertNull(offSwap.nativeSettingsHint)
        assertFalse(offSwap.requiresReboot)
    }

    @Test
    fun `detects factory null animation scales as default 1_0x`() {
        val bottlenecks = BeastDiagnosticEvaluator.evaluate(
            matchedOemKey = "aosp_generic",
            oemProfile = OemDiagnosticProfile(manufacturerMatches = listOf("*")),
            sdkInt = 34,
            minPhysicalRamMbForVirtualRamDisable = 5200,
            memInfo = MemInfoData(memTotalKb = 8192000L, memAvailableKb = 4500000L),
            storage = StorageSnapshot(totalBytes = 256_000_000_000L, availableBytes = 100_000_000_000L),
            globalSettings = GlobalSettingsSnapshot(),
            batteryTempCelsius = 30.0f,
            thermalSeverity = ThermalSeverity.NONE
        )

        val anim = bottlenecks.firstOrNull { it.kind == BeastBottleneckKind.DEFAULT_ANIMATION_SCALES }
        assertTrue(anim != null)
        assertEquals("1.0x (default)", anim!!.metricValue)
    }
}
