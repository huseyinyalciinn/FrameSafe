package com.huseyindev.framesafe.data.voting

import com.huseyindev.framesafe.data.model.ComfortTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityConfidenceEvaluatorTest {

    @Test
    fun `zero votes returns NO_VOTES_YET with null percentage`() {
        val summary = VoteSummaryDto(
            profileId = "mlbb_tier_b_balanced_v1",
            socKey = "exynos_9820",
            tier = ComfortTier.TIER_B
        )
        val report = CommunityConfidenceEvaluator.evaluate(summary)

        assertEquals(VoteDisplayScope.NO_VOTES_YET, report.scope)
        assertEquals(0, report.totalCount)
        assertNull(report.stablePercent)
        assertFalse(report.shouldWarnThermal)
    }

    @Test
    fun `early samples under 3 hide percentage to prevent misleading social proof`() {
        val summary = VoteSummaryDto(
            profileId = "mlbb_tier_b_balanced_v1",
            socKey = "exynos_9820",
            tier = ComfortTier.TIER_B,
            socStable = 2,
            socHeated = 0,
            tierStable = 2,
            tierHeated = 0
        )
        val report = CommunityConfidenceEvaluator.evaluate(summary)

        assertEquals(VoteDisplayScope.EARLY_SAMPLES_SOC, report.scope)
        assertEquals(2, report.stableCount)
        assertEquals(0, report.heatedCount)
        assertEquals(2, report.totalCount)
        assertNull(report.stablePercent)
        assertFalse(report.shouldWarnThermal)
        assertTrue(report.isBayesianBlended)
        // Blended toward neutral 0.75 prior: (2 + 5 * 0.75) / (2 + 5) = 82%
        assertEquals(82, report.bayesianStablePercent)
    }

    @Test
    fun `bayesian blending smooths sparse SoC samples under 5 using other devices in same tier`() {
        // 1 heated report out of 1 on this SoC while 18 of 19 other Tier B devices run smooth
        val singleOutlier = VoteSummaryDto(
            profileId = "pubg_tier_b_balanced_v1",
            socKey = "exynos_9820",
            tier = ComfortTier.TIER_B,
            socStable = 0,
            socHeated = 1,
            tierStable = 18,
            tierHeated = 2
        )
        val report = CommunityConfidenceEvaluator.evaluate(singleOutlier)

        assertTrue(report.isBayesianBlended)
        assertNotNull(report.bayesianStablePercent)
        assertTrue(
            "Single outlier should not collapse estimate below 65%: got ${report.bayesianStablePercent}",
            report.bayesianStablePercent!! in 70..85
        )
        assertEquals(77, report.bayesianStablePercent)

        // Adding 1 stable vote on same SoC increases Bayesian estimate monotonically
        val withOneMoreStable = singleOutlier.copy(
            socStable = 1,
            tierStable = 19
        )
        val updatedReport = CommunityConfidenceEvaluator.evaluate(withOneMoreStable)
        assertTrue(updatedReport.isBayesianBlended)
        assertTrue(updatedReport.bayesianStablePercent!! >= report.bayesianStablePercent!!)
    }

    @Test
    fun `bayesian blending turns off at 5 or more SoC samples and uses exact empirical rate`() {
        val summary = VoteSummaryDto(
            profileId = "mlbb_tier_b_balanced_v1",
            socKey = "exynos_9820",
            tier = ComfortTier.TIER_B,
            socStable = 4,
            socHeated = 1,
            tierStable = 4,
            tierHeated = 11
        )
        val report = CommunityConfidenceEvaluator.evaluate(summary)

        assertFalse(report.isBayesianBlended)
        assertEquals(80, report.bayesianStablePercent)
        assertEquals(80, report.stablePercent)
    }

    @Test
    fun `prefers same SoC when at least 3 SoC votes exist`() {
        val summary = VoteSummaryDto(
            profileId = "pubg_tier_a_balanced_v1",
            socKey = "dimensity_8300",
            tier = ComfortTier.TIER_A,
            socStable = 7,
            socHeated = 1,
            tierStable = 20,
            tierHeated = 10
        )
        val report = CommunityConfidenceEvaluator.evaluate(summary)

        assertEquals(VoteDisplayScope.SAME_SOC, report.scope)
        assertEquals(8, report.totalCount)
        assertEquals(88, report.stablePercent)
        assertFalse(report.shouldWarnThermal)
    }

    @Test
    fun `falls back to same tier when SoC has fewer than 3 votes but tier has enough`() {
        val summary = VoteSummaryDto(
            profileId = "pubg_tier_b_balanced_v1",
            socKey = "exynos_9820",
            tier = ComfortTier.TIER_B,
            socStable = 1,
            socHeated = 0,
            tierStable = 8,
            tierHeated = 2
        )
        val report = CommunityConfidenceEvaluator.evaluate(summary)

        assertEquals(VoteDisplayScope.SAME_TIER, report.scope)
        assertEquals(10, report.totalCount)
        assertEquals(80, report.stablePercent)
        assertFalse(report.shouldWarnThermal)
    }

    @Test
    fun `triggers thermal advisory when at least 5 votes and 40 percent or more heated`() {
        val summary = VoteSummaryDto(
            profileId = "genshin_tier_b_max_v1",
            socKey = "exynos_9820",
            tier = ComfortTier.TIER_B,
            socStable = 3,
            socHeated = 2,
            tierStable = 3,
            tierHeated = 2
        )
        val report = CommunityConfidenceEvaluator.evaluate(summary)

        assertEquals(VoteDisplayScope.SAME_SOC, report.scope)
        assertEquals(60, report.stablePercent)
        assertTrue(report.shouldWarnThermal)
    }
}
