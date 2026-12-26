package com.huseyindev.framesafe.domain.pro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProEntitlementTest {

    @Test
    fun freeTier_returns7DaysAndLockedFeatures() {
        assertFalse(FreeTierEntitlementProvider.hasPro())
        assertFalse(FreeTierEntitlementProvider.isUnlocked(ProFeature.THERMAL_HISTORY_90D))
        assertEquals(ProPolicy.FREE_HISTORY_DAYS, ProPolicy.historyWindowDays(FreeTierEntitlementProvider))
    }

    @Test
    fun proTier_returns90DaysAndUnlockedFeatures() {
        val fakePro = object : EntitlementProvider {
            override fun hasPro(): Boolean = true
        }
        assertTrue(fakePro.hasPro())
        assertTrue(fakePro.isUnlocked(ProFeature.THERMAL_HISTORY_90D))
        assertTrue(fakePro.isUnlocked(ProFeature.THERMAL_TREND_CHART))
        assertEquals(ProPolicy.PRO_HISTORY_DAYS, ProPolicy.historyWindowDays(fakePro))
    }

    @Test
    fun competitiveAdvisor_gatingMatchesFreeAndProTiers() {
        assertFalse(FreeTierEntitlementProvider.isUnlocked(ProFeature.COMPETITIVE_ADVISOR))
        val proProvider = TierEntitlementProvider { MembershipTier.PRO }
        assertTrue(proProvider.isUnlocked(ProFeature.COMPETITIVE_ADVISOR))
        val brTips = ProCompetitiveAdvisor.tipsForGenre("Battle Royale")
        assertTrue(brTips.size >= 2)
        assertTrue(brTips.all { it.title("tr").isNotBlank() && it.title("en").isNotBlank() })
    }

    @Test
    fun thermalFpsStaminaEstimator_computesMonotonicWindowAndGrades() {
        val coolWin = ThermalFpsStaminaEstimator.estimateMinutes(
            startTempC = 31.0f,
            severity = com.huseyindev.framesafe.data.hardware.ThermalSeverity.NONE,
            tier = com.huseyindev.framesafe.data.model.ComfortTier.TIER_A,
            mode = com.huseyindev.framesafe.data.model.ComfortMode.COOL_BATTERY
        )
        val hotWin = ThermalFpsStaminaEstimator.estimateMinutes(
            startTempC = 43.0f,
            severity = com.huseyindev.framesafe.data.hardware.ThermalSeverity.MODERATE,
            tier = com.huseyindev.framesafe.data.model.ComfortTier.TIER_C,
            mode = com.huseyindev.framesafe.data.model.ComfortMode.MAX_STABLE
        )
        assertTrue(coolWin > hotWin)
        assertTrue(coolWin in 15..65)
        assertTrue(hotWin in 15..65)
        assertEquals("S+", ThermalFpsStaminaEstimator.stabilityGrade(com.huseyindev.framesafe.data.session.ThermalVerdict.COOL, 0.8f))
        assertEquals("A+", ThermalFpsStaminaEstimator.stabilityGrade(com.huseyindev.framesafe.data.session.ThermalVerdict.COOL, 2.4f))
        assertEquals("A", ThermalFpsStaminaEstimator.stabilityGrade(com.huseyindev.framesafe.data.session.ThermalVerdict.WARM, 3.0f))
        assertEquals("B", ThermalFpsStaminaEstimator.stabilityGrade(com.huseyindev.framesafe.data.session.ThermalVerdict.HOT, 5.2f))
    }

    @Test
    fun buildThermalSummary_propagatesTargetFps() {
        val session = com.huseyindev.framesafe.data.session.ActiveGameSession(
            gameId = "mlbb",
            gameTitle = "Mobile Legends: Bang Bang",
            packageName = "com.mobile.legends",
            mode = com.huseyindev.framesafe.data.model.ComfortMode.MAX_STABLE,
            targetFps = 60,
            startedAtEpochMs = 1_000_000L,
            startedTempCelsius = 34.0f
        )
        val summary = com.huseyindev.framesafe.data.session.CockpitLogic.buildThermalSummary(
            session = session,
            endedAtEpochMs = 1_600_000L,
            endTempCelsius = 34.5f
        )
        assertEquals(60, summary?.targetFps)
    }
}
