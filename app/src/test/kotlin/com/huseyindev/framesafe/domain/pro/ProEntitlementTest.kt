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
}
