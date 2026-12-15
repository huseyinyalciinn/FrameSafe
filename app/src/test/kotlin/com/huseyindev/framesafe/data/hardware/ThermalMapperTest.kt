package com.huseyindev.framesafe.data.hardware

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThermalMapperTest {

    @Test
    fun `converts deci-celsius battery temperatures accurately and rejects sentinels`() {
        assertEquals(34.5f, ThermalMapper.deciCelsiusToCelsius(345)!!, 0.01f)
        assertEquals(41.0f, ThermalMapper.deciCelsiusToCelsius(410)!!, 0.01f)
        assertNull(ThermalMapper.deciCelsiusToCelsius(Int.MIN_VALUE))
        assertNull(ThermalMapper.deciCelsiusToCelsius(9999))
    }

    @Test
    fun `maps PowerManager thermal status constants accurately`() {
        assertEquals(ThermalSeverity.UNSUPPORTED, ThermalMapper.fromPowerManagerStatus(-1))
        assertEquals(ThermalSeverity.NONE, ThermalMapper.fromPowerManagerStatus(0))
        assertEquals(ThermalSeverity.LIGHT, ThermalMapper.fromPowerManagerStatus(1))
        assertEquals(ThermalSeverity.MODERATE, ThermalMapper.fromPowerManagerStatus(2))
        assertEquals(ThermalSeverity.SEVERE, ThermalMapper.fromPowerManagerStatus(3))
        assertEquals(ThermalSeverity.CRITICAL, ThermalMapper.fromPowerManagerStatus(4))
        assertEquals(ThermalSeverity.CRITICAL, ThermalMapper.fromPowerManagerStatus(6))
    }

    @Test
    fun `flags heat warning and cool mode when temp reaches 39C or thermal status is MODERATE`() {
        val hotByTemp = ThermalMapper.evaluatePreFlight(
            batteryTempC = 39.2f,
            thermalSeverity = ThermalSeverity.LIGHT,
            isCharging = false,
            availableRamGb = 4.2f,
            isLowMemoryFlag = false
        )
        assertTrue(hotByTemp.hasHeatWarning)
        assertTrue(hotByTemp.recommendCoolMode)
        assertFalse(hotByTemp.hasChargingWarning)
        assertFalse(hotByTemp.hasLowMemoryWarning)

        val hotByThermalApi = ThermalMapper.evaluatePreFlight(
            batteryTempC = 36.0f,
            thermalSeverity = ThermalSeverity.MODERATE,
            isCharging = false,
            availableRamGb = 3.0f,
            isLowMemoryFlag = false
        )
        assertTrue(hotByThermalApi.hasHeatWarning)
        assertTrue(hotByThermalApi.recommendCoolMode)
    }

    @Test
    fun `flags charging and low memory warnings properly`() {
        val chargingWarm = ThermalMapper.evaluatePreFlight(
            batteryTempC = 37.0f,
            thermalSeverity = ThermalSeverity.NONE,
            isCharging = true,
            availableRamGb = 0.9f,
            isLowMemoryFlag = false
        )
        assertFalse(chargingWarm.hasHeatWarning)
        assertTrue(chargingWarm.hasChargingWarning)
        assertTrue(chargingWarm.hasLowMemoryWarning)
        assertTrue(chargingWarm.recommendCoolMode)
    }
}
