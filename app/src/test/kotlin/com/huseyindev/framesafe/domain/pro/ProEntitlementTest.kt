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
}
