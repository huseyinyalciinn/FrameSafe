package com.huseyindev.framesafe.domain.pro

enum class ProFeature {
    THERMAL_HISTORY_90D,
    THERMAL_TREND_CHART,
    CUSTOM_WIDGET_THEMES,
    CLOUD_RECIPE_SYNC
}

interface EntitlementProvider {
    fun hasPro(): Boolean
    fun isUnlocked(feature: ProFeature): Boolean = hasPro()
}

/**
 * Default free-tier entitlement provider.
 * Play Billing integration is intentionally gated by `docs/PRO_DECISION_GATE.md` and
 * founder tax/accountancy approval (K6).
 */
object FreeTierEntitlementProvider : EntitlementProvider {
    override fun hasPro(): Boolean = false
}

object ProPolicy {
    const val FREE_HISTORY_DAYS: Int = 7
    const val PRO_HISTORY_DAYS: Int = 90

    fun historyWindowDays(entitlement: EntitlementProvider): Int {
        return if (entitlement.isUnlocked(ProFeature.THERMAL_HISTORY_90D)) {
            PRO_HISTORY_DAYS
        } else {
            FREE_HISTORY_DAYS
        }
    }
}
