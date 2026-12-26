package com.huseyindev.framesafe.domain.pro

import kotlinx.serialization.Serializable

@Serializable
enum class MembershipTier {
    FREE,
    PRO,
    BEAST_PRO;

    val isPaidTier: Boolean get() = this != FREE
    val isBeast: Boolean get() = this == BEAST_PRO
}

@Serializable
enum class EliteTheme {
    CLASSIC,
    ELITE_GOLD,
    BEAST_CRIMSON,
    CYBER_EMERALD
}

@Serializable
enum class AppLauncherIcon(
    val aliasShortName: String,
    val minimumTier: MembershipTier
) {
    DEFAULT("LauncherDefault", MembershipTier.FREE),
    ELITE_GOLD("LauncherGold", MembershipTier.PRO),
    CYBER_EMERALD("LauncherCyber", MembershipTier.PRO),
    BEAST_CRIMSON("LauncherBeast", MembershipTier.BEAST_PRO);

    fun isUnlockedFor(tier: MembershipTier): Boolean = when (minimumTier) {
        MembershipTier.FREE -> true
        MembershipTier.PRO -> tier.isPaidTier
        MembershipTier.BEAST_PRO -> tier.isBeast
    }

    companion object {
        fun coerceForTier(desired: AppLauncherIcon, tier: MembershipTier): AppLauncherIcon {
            return if (desired.isUnlockedFor(tier)) {
                desired
            } else if (tier.isPaidTier) {
                ELITE_GOLD
            } else {
                DEFAULT
            }
        }

        fun defaultForTier(tier: MembershipTier): AppLauncherIcon = when (tier) {
            MembershipTier.FREE -> DEFAULT
            MembershipTier.PRO -> ELITE_GOLD
            MembershipTier.BEAST_PRO -> BEAST_CRIMSON
        }
    }
}

enum class ProPlanCatalog(
    val skuId: String,
    val productType: String,
    val targetTier: MembershipTier,
    val defaultTheme: EliteTheme,
    val fallbackPriceTr: String,
    val fallbackPriceUsd: String,
    val defaultFreeTrialDays: Int
) {
    PRO_MONTHLY(
        skuId = "fpspal_pro_monthly",
        productType = "subs",
        targetTier = MembershipTier.PRO,
        defaultTheme = EliteTheme.ELITE_GOLD,
        fallbackPriceTr = "49,99 TL / ay",
        fallbackPriceUsd = "$2.99 / mo",
        defaultFreeTrialDays = 3
    ),
    PRO_SEASON_3M(
        skuId = "fpspal_pro_season_3m",
        productType = "subs",
        targetTier = MembershipTier.PRO,
        defaultTheme = EliteTheme.ELITE_GOLD,
        fallbackPriceTr = "119,99 TL / 3 ay",
        fallbackPriceUsd = "$3.99 / 3 mo",
        defaultFreeTrialDays = 3
    ),
    PRO_LIFETIME(
        skuId = "fpspal_pro_lifetime",
        productType = "inapp",
        targetTier = MembershipTier.PRO,
        defaultTheme = EliteTheme.ELITE_GOLD,
        fallbackPriceTr = "249,99 TL",
        fallbackPriceUsd = "$7.99",
        defaultFreeTrialDays = 0
    ),
    BEAST_SEASON_3M(
        skuId = "fpspal_beast_pro_season_3m",
        productType = "subs",
        targetTier = MembershipTier.BEAST_PRO,
        defaultTheme = EliteTheme.BEAST_CRIMSON,
        fallbackPriceTr = "149,99 TL / 3 ay",
        fallbackPriceUsd = "$4.99 / 3 mo",
        defaultFreeTrialDays = 3
    ),
    BEAST_LIFETIME(
        skuId = "fpspal_beast_pro_lifetime",
        productType = "inapp",
        targetTier = MembershipTier.BEAST_PRO,
        defaultTheme = EliteTheme.BEAST_CRIMSON,
        fallbackPriceTr = "349,99 TL",
        fallbackPriceUsd = "$11.99",
        defaultFreeTrialDays = 0
    );

    val isSubscription: Boolean get() = productType == "subs"

    fun fallbackPriceForLocale(languageCode: String): String {
        return if (languageCode == "tr") fallbackPriceTr else fallbackPriceUsd
    }

    companion object {
        fun fromSkuId(skuId: String): ProPlanCatalog? = entries.firstOrNull { it.skuId == skuId }
    }
}

object ProgressiveEliteCatalog {
    private val periodPattern = Regex("P([0-9]+)([DWM])")

    fun visibleTiersFor(currentTier: MembershipTier): List<MembershipTier> = when (currentTier) {
        MembershipTier.FREE -> listOf(
            MembershipTier.BEAST_PRO,
            MembershipTier.PRO,
            MembershipTier.FREE
        )
        MembershipTier.PRO -> listOf(MembershipTier.BEAST_PRO, MembershipTier.PRO)
        MembershipTier.BEAST_PRO -> listOf(MembershipTier.BEAST_PRO)
    }

    fun showComparisonMatrix(currentTier: MembershipTier): Boolean {
        return currentTier != MembershipTier.BEAST_PRO
    }

    fun comparisonColumnsFor(currentTier: MembershipTier): List<MembershipTier> = when (currentTier) {
        MembershipTier.FREE -> listOf(
            MembershipTier.FREE,
            MembershipTier.PRO,
            MembershipTier.BEAST_PRO
        )
        MembershipTier.PRO -> listOf(MembershipTier.PRO, MembershipTier.BEAST_PRO)
        MembershipTier.BEAST_PRO -> emptyList()
    }

    fun upgradeSheetTiersFor(currentTier: MembershipTier): List<MembershipTier> = when (currentTier) {
        MembershipTier.FREE -> listOf(MembershipTier.BEAST_PRO, MembershipTier.PRO)
        MembershipTier.PRO -> listOf(MembershipTier.BEAST_PRO)
        MembershipTier.BEAST_PRO -> emptyList()
    }

    fun highestTierOf(tiers: Collection<MembershipTier>): MembershipTier = when {
        MembershipTier.BEAST_PRO in tiers -> MembershipTier.BEAST_PRO
        MembershipTier.PRO in tiers -> MembershipTier.PRO
        else -> MembershipTier.FREE
    }

    fun parseIso8601PeriodDays(period: String?): Int? {
        val match = periodPattern.matchEntire(period ?: return null) ?: return null
        val amount = match.groupValues[1].toIntOrNull()?.takeIf { it > 0 } ?: return null
        val multiplier = when (match.groupValues[2]) {
            "D" -> 1
            "W" -> 7
            "M" -> 30
            else -> return null
        }
        if (amount > Int.MAX_VALUE / multiplier) return null
        return amount * multiplier
    }

    fun resolveTrialDaysForDisplay(
        plan: ProPlanCatalog,
        currentTier: MembershipTier,
        isPlayStoreReady: Boolean,
        liveTrialDays: Int?,
        allowPreviewFallback: Boolean
    ): Int {
        if (!plan.isSubscription) return 0
        if (isPlayStoreReady) return liveTrialDays?.takeIf { it > 0 } ?: 0
        return if (allowPreviewFallback && currentTier == MembershipTier.FREE) {
            plan.defaultFreeTrialDays
        } else {
            0
        }
    }
}

enum class ProFeature(val minimumTier: MembershipTier = MembershipTier.PRO) {
    THERMAL_HISTORY_90D(MembershipTier.PRO),
    THERMAL_TREND_CHART(MembershipTier.PRO),
    CUSTOM_WIDGET_THEMES(MembershipTier.PRO),
    CLOUD_RECIPE_SYNC(MembershipTier.PRO),
    UNLIMITED_CUSTOM_GAMES(MembershipTier.PRO),
    ELITE_THEMES(MembershipTier.PRO),
    GOLD_SHARE_CARD(MembershipTier.PRO),
    CUSTOM_APP_ICON(MembershipTier.PRO),
    COMPETITIVE_ADVISOR(MembershipTier.PRO),
    BEAST_APP_ICON(MembershipTier.BEAST_PRO),
    BEAST_DEEP_CARE(MembershipTier.BEAST_PRO)
}

interface EntitlementProvider {
    fun currentTier(): MembershipTier = if (hasPro()) MembershipTier.PRO else MembershipTier.FREE
    fun hasPro(): Boolean
    fun isUnlocked(feature: ProFeature): Boolean {
        val tier = currentTier()
        return when (feature.minimumTier) {
            MembershipTier.FREE -> true
            MembershipTier.PRO -> tier.isPaidTier
            MembershipTier.BEAST_PRO -> tier.isBeast
        }
    }
}

object FreeTierEntitlementProvider : EntitlementProvider {
    override fun currentTier(): MembershipTier = MembershipTier.FREE
    override fun hasPro(): Boolean = false
}

class TierEntitlementProvider(
    private val tierProvider: () -> MembershipTier
) : EntitlementProvider {
    override fun currentTier(): MembershipTier = tierProvider()
    override fun hasPro(): Boolean = tierProvider().isPaidTier
}

object ProPolicy {
    const val FREE_HISTORY_DAYS: Int = 7
    const val PRO_HISTORY_DAYS: Int = 90
    const val FREE_CUSTOM_GAMES_LIMIT: Int = 1
    const val PRO_CUSTOM_GAMES_LIMIT: Int = 50

    fun historyWindowDays(entitlement: EntitlementProvider): Int {
        return if (entitlement.isUnlocked(ProFeature.THERMAL_HISTORY_90D)) {
            PRO_HISTORY_DAYS
        } else {
            FREE_HISTORY_DAYS
        }
    }

    fun customGameLimit(tier: MembershipTier): Int {
        return if (tier.isPaidTier) PRO_CUSTOM_GAMES_LIMIT else FREE_CUSTOM_GAMES_LIMIT
    }
}
