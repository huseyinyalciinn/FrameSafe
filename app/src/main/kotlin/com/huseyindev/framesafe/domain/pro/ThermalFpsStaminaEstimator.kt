package com.huseyindev.framesafe.domain.pro

import com.huseyindev.framesafe.data.hardware.ThermalSeverity
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.ComfortTier
import com.huseyindev.framesafe.data.session.ThermalVerdict

/**
 * Pure-Kotlin deterministic helper that estimates a conservative thermally comfortable
 * high-FPS play window (in minutes) from current battery temperature, thermal severity,
 * hardware tier, and comfort mode, plus a deterministic post-match stability grade.
 */
object ThermalFpsStaminaEstimator {

    fun estimateMinutes(
        startTempC: Float?,
        severity: ThermalSeverity,
        tier: ComfortTier,
        mode: ComfortMode
    ): Int {
        val baseByMode = when (mode) {
            ComfortMode.COOL_BATTERY -> 60
            ComfortMode.BALANCED -> 45
            ComfortMode.MAX_STABLE -> 32
        }
        val tierOffset = when (tier) {
            ComfortTier.TIER_S -> 10
            ComfortTier.TIER_A -> 5
            ComfortTier.TIER_B -> 0
            ComfortTier.TIER_C -> -5
            ComfortTier.TIER_D -> -8
        }
        val tempPenalty = when {
            startTempC == null -> 0
            startTempC >= 42.0f -> -22
            startTempC >= 39.0f -> -14
            startTempC >= 36.5f -> -6
            startTempC <= 32.0f -> 6
            else -> 0
        }
        if (severity == ThermalSeverity.CRITICAL) return 0
        val severityPenalty = when (severity) {
            ThermalSeverity.NONE,
            ThermalSeverity.UNSUPPORTED -> 0
            ThermalSeverity.LIGHT -> -4
            ThermalSeverity.MODERATE -> -10
            ThermalSeverity.SEVERE -> -18
            ThermalSeverity.CRITICAL -> -18
        }
        return (baseByMode + tierOffset + tempPenalty + severityPenalty).coerceIn(15, 65)
    }

    fun stabilityGrade(
        verdict: ThermalVerdict,
        deltaTempC: Float?
    ): String {
        return when (verdict) {
            ThermalVerdict.COOL -> if (deltaTempC != null && deltaTempC <= 1.5f) "S+" else "A+"
            ThermalVerdict.WARM -> "A"
            ThermalVerdict.HOT -> "B"
            ThermalVerdict.UNKNOWN -> "—"
        }
    }
}
