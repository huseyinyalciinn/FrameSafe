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

enum class ProPlanCatalog(
    val skuId: String,
    val productType: String,
    val targetTier: MembershipTier,
    val defaultTheme: EliteTheme,
    val fallbackPriceTr: String,
    val fallbackPriceUsd: String
) {
    PRO_MONTHLY(
        skuId = "fpspal_pro_monthly",
        productType = "subs",
        targetTier = MembershipTier.PRO,
        defaultTheme = EliteTheme.ELITE_GOLD,
        fallbackPriceTr = "49,99 TL / ay",
        fallbackPriceUsd = "$2.99 / mo"
    ),
    PRO_SEASON_3M(
        skuId = "fpspal_pro_season_3m",
        productType = "subs",
        targetTier = MembershipTier.PRO,
        defaultTheme = EliteTheme.ELITE_GOLD,
        fallbackPriceTr = "119,99 TL / 3 ay",
        fallbackPriceUsd = "$3.99 / 3 mo"
    ),
    PRO_LIFETIME(
        skuId = "fpspal_pro_lifetime",
        productType = "inapp",
        targetTier = MembershipTier.PRO,
        defaultTheme = EliteTheme.ELITE_GOLD,
        fallbackPriceTr = "249,99 TL",
        fallbackPriceUsd = "$7.99"
    ),
    BEAST_SEASON_3M(
        skuId = "fpspal_beast_pro_season_3m",
        productType = "subs",
        targetTier = MembershipTier.BEAST_PRO,
        defaultTheme = EliteTheme.BEAST_CRIMSON,
        fallbackPriceTr = "149,99 TL / 3 ay",
        fallbackPriceUsd = "$4.99 / 3 mo"
    ),
    BEAST_LIFETIME(
        skuId = "fpspal_beast_pro_lifetime",
        productType = "inapp",
        targetTier = MembershipTier.BEAST_PRO,
        defaultTheme = EliteTheme.BEAST_CRIMSON,
        fallbackPriceTr = "349,99 TL",
        fallbackPriceUsd = "$11.99"
    );

    fun fallbackPriceForLocale(languageCode: String): String {
        return if (languageCode == "tr") fallbackPriceTr else fallbackPriceUsd
    }

    companion object {
        fun fromSkuId(skuId: String): ProPlanCatalog? = entries.firstOrNull { it.skuId == skuId }
    }
}

enum class ProFeature {
    THERMAL_HISTORY_90D,
    THERMAL_TREND_CHART,
    CUSTOM_WIDGET_THEMES,
    CLOUD_RECIPE_SYNC,
    UNLIMITED_CUSTOM_GAMES,
    ELITE_THEMES,
    GOLD_SHARE_CARD
}

interface EntitlementProvider {
    fun hasPro(): Boolean
    fun isUnlocked(feature: ProFeature): Boolean = hasPro()
}

object FreeTierEntitlementProvider : EntitlementProvider {
    override fun hasPro(): Boolean = false
}

class TierEntitlementProvider(
    private val tierProvider: () -> MembershipTier
) : EntitlementProvider {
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
