package com.huseyindev.framesafe.domain.pro

import com.huseyindev.framesafe.domain.pro.MembershipTier.BEAST_PRO
import com.huseyindev.framesafe.domain.pro.MembershipTier.FREE
import com.huseyindev.framesafe.domain.pro.MembershipTier.PRO
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog.BEAST_LIFETIME
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog.BEAST_SEASON_3M
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog.PRO_LIFETIME
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog.PRO_MONTHLY
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog.PRO_SEASON_3M
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressiveEliteUxTest {
    private val catalog = ProgressiveEliteCatalog

    @Test
    fun stageA_freeShowsAllTiersInSalesOrder() {
        assertEquals(listOf(BEAST_PRO, PRO, FREE), catalog.visibleTiersFor(FREE))
        assertTrue(catalog.showComparisonMatrix(FREE))
        assertEquals(listOf(FREE, PRO, BEAST_PRO), catalog.comparisonColumnsFor(FREE))
        assertEquals(listOf(BEAST_PRO, PRO), catalog.upgradeSheetTiersFor(FREE))
    }

    @Test
    fun stageB_proShowsOnlyPaidTiersAndBeastUpgrade() {
        assertEquals(listOf(BEAST_PRO, PRO), catalog.visibleTiersFor(PRO))
        assertTrue(catalog.showComparisonMatrix(PRO))
        assertEquals(listOf(PRO, BEAST_PRO), catalog.comparisonColumnsFor(PRO))
        assertEquals(listOf(BEAST_PRO), catalog.upgradeSheetTiersFor(PRO))
    }

    @Test
    fun stageC_beastHasNoComparisonOrUpgradeSales() {
        assertEquals(listOf(BEAST_PRO), catalog.visibleTiersFor(BEAST_PRO))
        assertFalse(catalog.showComparisonMatrix(BEAST_PRO))
        assertTrue(catalog.comparisonColumnsFor(BEAST_PRO).isEmpty())
        assertTrue(catalog.upgradeSheetTiersFor(BEAST_PRO).isEmpty())
    }

    @Test
    fun paidMembersNeverSeeFreeTier() {
        for (tier in listOf(PRO, BEAST_PRO)) {
            val allDisplayedTiers = catalog.visibleTiersFor(tier) +
                catalog.comparisonColumnsFor(tier) +
                catalog.upgradeSheetTiersFor(tier)
            assertEquals("FREE leaked for $tier", 0, allDisplayedTiers.count { it == FREE })
        }
    }

    @Test
    fun upgradeSheetsNeverOfferFreeOrCurrentTier() {
        for (tier in MembershipTier.entries) {
            val upgrades = catalog.upgradeSheetTiersFor(tier)
            assertFalse(FREE in upgrades)
            assertFalse(tier in upgrades)
            assertEquals(upgrades.distinct(), upgrades)
        }
    }

    @Test
    fun comparisonVisibilityMatchesColumnAvailability() {
        for (tier in MembershipTier.entries) {
            val columns = catalog.comparisonColumnsFor(tier)
            assertEquals(columns.isNotEmpty(), catalog.showComparisonMatrix(tier))
            assertEquals(columns.distinct(), columns)
        }
    }

    @Test
    fun highestTierDefaultsToFreeForEmptyOrFreeOnlyCollections() {
        assertEquals(FREE, catalog.highestTierOf(emptyList()))
        assertEquals(FREE, catalog.highestTierOf(listOf(FREE)))
        assertEquals(FREE, catalog.highestTierOf(listOf(FREE, FREE)))
    }

    @Test
    fun highestTierSelectsProOverFreeRegardlessOfOrder() {
        assertEquals(PRO, catalog.highestTierOf(listOf(PRO)))
        assertEquals(PRO, catalog.highestTierOf(listOf(PRO, FREE)))
        assertEquals(PRO, catalog.highestTierOf(listOf(FREE, PRO, PRO)))
    }

    @Test
    fun highestTierSelectsBeastAcrossMixedPurchaseOrders() {
        assertEquals(BEAST_PRO, catalog.highestTierOf(listOf(BEAST_PRO)))
        assertEquals(BEAST_PRO, catalog.highestTierOf(listOf(BEAST_PRO, PRO, FREE)))
        assertEquals(BEAST_PRO, catalog.highestTierOf(listOf(FREE, PRO, BEAST_PRO)))
        assertEquals(BEAST_PRO, catalog.highestTierOf(listOf(PRO, BEAST_PRO, PRO)))
        assertEquals(BEAST_PRO, catalog.highestTierOf(setOf(PRO, FREE, BEAST_PRO)))
    }

    @Test
    fun highestTierCombinesSubscriptionAndLifetimePlans() {
        val plans = listOf(PRO_MONTHLY, BEAST_LIFETIME, PRO_LIFETIME)
        assertEquals(BEAST_PRO, catalog.highestTierOf(plans.map { it.targetTier }))
        val reversedPlans = listOf(BEAST_SEASON_3M, PRO_LIFETIME)
        assertEquals(BEAST_PRO, catalog.highestTierOf(reversedPlans.map { it.targetTier }))
    }

    @Test
    fun subscriptionAndLifetimeMetadataMatchesCatalog() {
        val subscriptions = listOf(PRO_MONTHLY, PRO_SEASON_3M, BEAST_SEASON_3M)
        val lifetimePlans = listOf(PRO_LIFETIME, BEAST_LIFETIME)
        assertEquals(ProPlanCatalog.entries.toSet(), (subscriptions + lifetimePlans).toSet())
        for (plan in subscriptions) {
            assertTrue(plan.isSubscription)
            assertEquals("subs", plan.productType)
            assertEquals(3, plan.defaultFreeTrialDays)
        }
        for (plan in lifetimePlans) {
            assertFalse(plan.isSubscription)
            assertEquals("inapp", plan.productType)
            assertEquals(0, plan.defaultFreeTrialDays)
        }
    }

    @Test
    fun parsesDayPeriods() {
        assertEquals(3, catalog.parseIso8601PeriodDays("P3D"))
        assertEquals(7, catalog.parseIso8601PeriodDays("P7D"))
        assertEquals(1, catalog.parseIso8601PeriodDays("P1D"))
        assertEquals(14, catalog.parseIso8601PeriodDays("P14D"))
    }

    @Test
    fun parsesWeekAndMonthPeriods() {
        assertEquals(7, catalog.parseIso8601PeriodDays("P1W"))
        assertEquals(14, catalog.parseIso8601PeriodDays("P2W"))
        assertEquals(30, catalog.parseIso8601PeriodDays("P1M"))
        assertEquals(90, catalog.parseIso8601PeriodDays("P3M"))
    }

    @Test
    fun rejectsEmptyMalformedAndNonPositivePeriods() {
        val invalidPeriods = listOf<String?>(
            null,
            "",
            " ",
            "invalid",
            "P",
            "P3",
            "3D",
            "P0D",
            "P0W",
            "P0M",
            "P-3D",
            "P1.5D",
            "P3X",
            "PT3H",
            "p3d",
            "P3Dextra"
        )
        for (period in invalidPeriods) {
            assertNull("Unexpected period $period", catalog.parseIso8601PeriodDays(period))
        }
    }

    @Test
    fun rejectsPeriodsThatOverflowInt() {
        assertNull(catalog.parseIso8601PeriodDays("P2147483648D"))
        assertNull(catalog.parseIso8601PeriodDays("P2147483647W"))
        assertNull(catalog.parseIso8601PeriodDays("P2147483647M"))
        assertNull(catalog.parseIso8601PeriodDays("P999999999999999999999D"))
    }

    @Test
    fun liveEligibleTrialUsesPlayDurationForEverySubscription() {
        for (plan in ProPlanCatalog.entries.filter { it.isSubscription }) {
            assertEquals(7, trialDays(plan, FREE, true, 7, false))
            assertEquals(14, trialDays(plan, FREE, true, 14, true))
            assertEquals(1, trialDays(plan, FREE, true, 1, false))
        }
    }

    @Test
    fun liveIneligibleTrialNeverUsesPreviewFallback() {
        for (plan in ProPlanCatalog.entries.filter { it.isSubscription }) {
            for (tier in MembershipTier.entries) {
                for (liveDays in listOf<Int?>(null, 0, -1)) {
                    assertEquals(0, trialDays(plan, tier, true, liveDays, true))
                    assertEquals(0, trialDays(plan, tier, true, liveDays, false))
                }
            }
        }
    }

    @Test
    fun offlinePreviewUsesThreeDaysForFreeSubscriptionsOnly() {
        for (plan in ProPlanCatalog.entries.filter { it.isSubscription }) {
            assertEquals(3, trialDays(plan, FREE, false, null, true))
            assertEquals(3, trialDays(plan, FREE, false, 14, true))
            assertEquals(0, trialDays(plan, PRO, false, null, true))
            assertEquals(0, trialDays(plan, BEAST_PRO, false, null, true))
        }
    }

    @Test
    fun offlineWithoutPreviewNeverShowsTrialEvenWithCachedLiveDays() {
        for (plan in ProPlanCatalog.entries) {
            for (tier in MembershipTier.entries) {
                assertEquals(0, trialDays(plan, tier, false, null, false))
                assertEquals(0, trialDays(plan, tier, false, 7, false))
            }
        }
    }

    @Test
    fun lifetimePlansNeverShowTrialUnderAnyDisplayCondition() {
        for (plan in listOf(PRO_LIFETIME, BEAST_LIFETIME)) {
            for (tier in MembershipTier.entries) {
                for (ready in listOf(true, false)) {
                    for (preview in listOf(true, false)) {
                        for (liveDays in listOf<Int?>(null, -1, 0, 3, 14)) {
                            assertEquals(
                                "Unexpected trial for $plan, $tier, ready=$ready, preview=$preview",
                                0,
                                trialDays(plan, tier, ready, liveDays, preview)
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun proToBeastWithoutPlayTrialShowsNoTrial() {
        assertEquals(0, trialDays(BEAST_SEASON_3M, PRO, true, null, true))
        assertEquals(0, trialDays(BEAST_SEASON_3M, PRO, true, 0, true))
        assertEquals(0, trialDays(BEAST_SEASON_3M, PRO, true, -3, true))
        assertEquals(0, trialDays(BEAST_SEASON_3M, PRO, false, null, true))
        assertEquals(0, trialDays(BEAST_SEASON_3M, PRO, false, 7, true))
    }

    @Test
    fun proToBeastUsesExplicitLivePlayTrialWhenEligible() {
        assertEquals(3, trialDays(BEAST_SEASON_3M, PRO, true, 3, false))
        assertEquals(7, trialDays(BEAST_SEASON_3M, PRO, true, 7, true))
        assertEquals(14, trialDays(BEAST_SEASON_3M, PRO, true, 14, false))
    }

    @Test
    fun becomingPlayReadyImmediatelyRemovesUnconfirmedPreviewTrial() {
        assertEquals(3, trialDays(PRO_MONTHLY, FREE, false, null, true))
        assertEquals(0, trialDays(PRO_MONTHLY, FREE, true, null, true))
        assertEquals(7, trialDays(PRO_MONTHLY, FREE, true, 7, true))
        assertEquals(0, trialDays(PRO_MONTHLY, FREE, true, null, true))
    }

    private fun trialDays(
        plan: ProPlanCatalog,
        currentTier: MembershipTier,
        isPlayStoreReady: Boolean,
        liveTrialDays: Int?,
        allowPreviewFallback: Boolean
    ): Int = catalog.resolveTrialDaysForDisplay(
        plan = plan,
        currentTier = currentTier,
        isPlayStoreReady = isPlayStoreReady,
        liveTrialDays = liveTrialDays,
        allowPreviewFallback = allowPreviewFallback
    )
}
