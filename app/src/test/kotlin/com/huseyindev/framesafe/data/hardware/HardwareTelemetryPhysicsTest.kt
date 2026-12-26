package com.huseyindev.framesafe.data.hardware

import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.ComfortTier
import com.huseyindev.framesafe.domain.pro.ThermalFpsStaminaEstimator
import com.huseyindev.framesafe.ui.common.formatGiBFree
import com.huseyindev.framesafe.ui.common.formatGiBRatio
import com.huseyindev.framesafe.ui.common.formatThermalHeadroomValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class HardwareTelemetryPhysicsTest {

    @Test
    fun cpuTopologyParserGroupsExynos9820TriClusterCorrectly() {
        val maxFreqKhz = mapOf(
            0 to 1_950_000L,
            1 to 1_950_000L,
            2 to 1_950_000L,
            3 to 1_950_000L,
            4 to 2_314_000L,
            5 to 2_314_000L,
            6 to 2_730_000L,
            7 to 2_730_000L
        )
        val curFreqKhz = mapOf(
            6 to 2_100_000L,
            7 to 2_300_000L
        )
        val topology = CpuTopologyParser.parseFromSysfsMap(maxFreqKhz, curFreqKhz)
        assertEquals(8, topology.totalCores)
        assertEquals(3, topology.clusters.size)
        assertEquals(2, topology.clusters[0].coreCount)
        assertEquals(2730, topology.clusters[0].maxFreqMhz)
        assertEquals(2200, topology.clusters[0].currentAvgFreqMhz)
        assertEquals(2, topology.clusters[1].coreCount)
        assertEquals(4, topology.clusters[2].coreCount)
        assertEquals("2×2.73 + 2×2.31 + 4×1.95 GHz", topology.formatSummary(Locale.US))
    }

    @Test
    fun batteryPowerNormalizerHandlesMicroAmpsAndMilliAmps() {
        // Qualcomm/Samsung microamp reading (-850,000 µA -> -850 mA)
        val maFromUa = BatteryPowerNormalizer.normalizeCurrentMilliamps(-850_000)
        assertNotNull(maFromUa)
        assertEquals(-850f, maFromUa!!, 0.1f)

        // Direct milliamp reading (-620 mA -> -620 mA)
        val maDirect = BatteryPowerNormalizer.normalizeCurrentMilliamps(-620)
        assertNotNull(maDirect)
        assertEquals(-620f, maDirect!!, 0.1f)

        // Invalid sentinel
        assertNull(BatteryPowerNormalizer.normalizeCurrentMilliamps(Int.MIN_VALUE))
        assertNull(BatteryPowerNormalizer.normalizeCurrentMilliamps(0))

        // Voltage mV vs V normalization
        assertEquals(4120, BatteryPowerNormalizer.normalizeVoltageMillivolts(4120))
        assertEquals(4000, BatteryPowerNormalizer.normalizeVoltageMillivolts(4))

        val battery = BatterySnapshot(
            levelPercent = 72,
            temperatureCelsius = 34.5f,
            isCharging = false,
            voltageMillivolts = 4000,
            currentNowMilliamps = -1000f,
            chargingPlugType = ChargingPlugType.NONE
        )
        assertEquals(4.0f, battery.estimatedPowerWatts!!, 0.01f)
    }

    @Test
    fun staminaEstimatorAppliesPowerAndWirelessPenaltyAndCooldown() {
        val base = ThermalFpsStaminaEstimator.estimateMinutes(
            startTempC = 34.0f,
            severity = ThermalSeverity.NONE,
            tier = ComfortTier.TIER_B,
            mode = ComfortMode.BALANCED
        )
        val underHeavyLoad = ThermalFpsStaminaEstimator.estimateMinutes(
            startTempC = 34.0f,
            severity = ThermalSeverity.NONE,
            tier = ComfortTier.TIER_B,
            mode = ComfortMode.BALANCED,
            powerWatts = 7.0f,
            isWirelessCharging = true
        )
        assertTrue(underHeavyLoad < base)

        assertEquals(0, ThermalFpsStaminaEstimator.estimateCooldownMinutes(35.0f))
        assertTrue(ThermalFpsStaminaEstimator.estimateCooldownMinutes(41.0f) in 5..9)

        val velocity = ThermalFpsStaminaEstimator.computeThermalVelocityPerMin(
            listOf(0L to 34.0f, 60_000L to 35.5f)
        )
        assertNotNull(velocity)
        assertEquals(1.5f, velocity!!, 0.01f)
    }

    @Test
    fun localeFormattersRespectTurkishAndEnglishConventions() {
        val tr = Locale.forLanguageTag("tr-TR")
        assertEquals("2,3 / 7,2 GiB (%86)", formatGiBRatio(2.3f, 7.2f, 86, tr))
        assertEquals("187,8 GiB (%40)", formatGiBFree(187.8f, 40, tr))
        assertEquals("0,79 (10 sn)", formatThermalHeadroomValue(0.79f, 10, tr))

        assertEquals("2.3 / 7.2 GiB (86%)", formatGiBRatio(2.3f, 7.2f, 86, Locale.US))
        assertEquals("187.8 GiB (40%)", formatGiBFree(187.8f, 40, Locale.US))
        assertEquals("0.79 (10 s)", formatThermalHeadroomValue(0.79f, 10, Locale.US))
    }
}
