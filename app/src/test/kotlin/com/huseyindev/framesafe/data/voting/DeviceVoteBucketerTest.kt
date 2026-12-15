package com.huseyindev.framesafe.data.voting

import com.huseyindev.framesafe.data.hardware.BatterySnapshot
import com.huseyindev.framesafe.data.hardware.DeviceIdentity
import com.huseyindev.framesafe.data.hardware.DisplaySnapshot
import com.huseyindev.framesafe.data.hardware.GpuInfo
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.hardware.MemorySnapshot
import com.huseyindev.framesafe.data.hardware.PreFlightAssessment
import com.huseyindev.framesafe.data.hardware.SocDetectionSource
import com.huseyindev.framesafe.data.hardware.SocInfo
import com.huseyindev.framesafe.data.hardware.ThermalSeverity
import com.huseyindev.framesafe.data.hardware.ThermalSnapshot
import com.huseyindev.framesafe.data.model.ComfortTier
import com.huseyindev.framesafe.data.model.SocCatalogEntry
import com.huseyindev.framesafe.domain.resolver.DeviceClassification
import com.huseyindev.framesafe.domain.resolver.TierMatchSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceVoteBucketerTest {

    private fun fakeHardware(primarySoc: String = ""): HardwareScanResult = HardwareScanResult(
        identity = DeviceIdentity(
            manufacturer = "Samsung",
            brand = "samsung",
            model = "SM-G975F",
            deviceCodeName = "beyond2",
            androidRelease = "12",
            sdkInt = 31
        ),
        soc = SocInfo(
            primaryCode = primarySoc,
            manufacturer = "Samsung",
            hardwareFallback = "exynos9820",
            boardFallback = "universal9820",
            cpuInfoHardware = "",
            source = SocDetectionSource.BUILD_SOC_MODEL
        ),
        gpu = GpuInfo(renderer = "Mali-G76", vendor = "ARM", probedSuccessfully = true),
        memory = MemorySnapshot(totalBytes = 8_000_000_000L, availableBytes = 4_000_000_000L, isLowMemory = false),
        display = DisplaySnapshot(currentRefreshRateHz = 60, supportedRefreshRatesHz = listOf(60), widthPx = 1440, heightPx = 3040),
        battery = BatterySnapshot(levelPercent = 80, temperatureCelsius = 30f, isCharging = false),
        thermal = ThermalSnapshot(severity = ThermalSeverity.NONE, headroomForecastSeconds = 10, thermalHeadroom = 0.5f),
        preFlight = PreFlightAssessment(
            hasHeatWarning = false,
            hasChargingWarning = false,
            hasLowMemoryWarning = false,
            recommendCoolMode = false
        ),
        scannedAtEpochMs = 1_000L
    )

    @Test
    fun `prefers matched catalog SoC id over raw SoC model`() {
        val classification = DeviceClassification(
            baseTier = ComfortTier.TIER_B,
            effectiveTier = ComfortTier.TIER_B,
            source = TierMatchSource.SOC_MODEL,
            matchedSoc = SocCatalogEntry(
                id = "exynos_9820",
                displayName = "Exynos 9820",
                tier = ComfortTier.TIER_B
            ),
            matchedOverride = null,
            wasTierSteppedDownForRam = false
        )
        val key = DeviceVoteBucketer.resolveSocKey(fakeHardware("EXYNOS9820"), classification)
        assertEquals("exynos_9820", key)
    }

    @Test
    fun `falls back to sanitized primaryCode then tier bucket`() {
        val unmatched = DeviceClassification(
            baseTier = ComfortTier.TIER_C,
            effectiveTier = ComfortTier.TIER_C,
            source = TierMatchSource.FALLBACK,
            matchedSoc = null,
            matchedOverride = null,
            wasTierSteppedDownForRam = false
        )
        assertEquals("sm_7435_ab", DeviceVoteBucketer.resolveSocKey(fakeHardware("SM 7435/AB"), unmatched))
        assertEquals("tier_c", DeviceVoteBucketer.resolveSocKey(fakeHardware(""), unmatched))
    }

    @Test
    fun `voterHash is deterministic 64-char lowercase sha256 and differs per profile`() {
        val h1 = DeviceVoteBucketer.computeVoterHash("salt-123", "pubg_tier_b_balanced_v1", "exynos_9820")
        val h2 = DeviceVoteBucketer.computeVoterHash("salt-123", "pubg_tier_b_balanced_v1", "exynos_9820")
        val h3 = DeviceVoteBucketer.computeVoterHash("salt-123", "mlbb_tier_b_balanced_v1", "exynos_9820")

        assertEquals(64, h1.length)
        assertTrue(h1.matches(Regex("^[0-9a-f]{64}$")))
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
    }
}
