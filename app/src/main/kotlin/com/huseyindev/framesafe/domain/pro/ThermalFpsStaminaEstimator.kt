package com.huseyindev.framesafe.domain.pro

import com.huseyindev.framesafe.data.hardware.ThermalSeverity
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.ComfortTier
import com.huseyindev.framesafe.data.session.ThermalVerdict
import kotlin.math.ceil

/**
 * Pure-Kotlin deterministic helper that estimates a conservative thermally comfortable
 * high-FPS play window (in minutes) from current battery temperature, thermal severity,
 * live board power draw (W), hardware tier, and comfort mode, plus passive cooldown
 * estimation and post-match stability grading.
 */
object ThermalFpsStaminaEstimator {

    fun estimateMinutes(
        startTempC: Float?,
        severity: ThermalSeverity,
        tier: ComfortTier,
        mode: ComfortMode,
        powerWatts: Float? = null,
        isWirelessCharging: Boolean = false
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
        val powerPenalty = when {
            powerWatts == null -> 0
            powerWatts >= 6.5f -> -10
            powerWatts >= 5.0f -> -6
            else -> 0
        }
        val wirelessPenalty = if (isWirelessCharging) -8 else 0
        return (baseByMode + tierOffset + tempPenalty + severityPenalty + powerPenalty + wirelessPenalty)
            .coerceIn(15, 65)
    }

    /**
     * Conservative Newton passive cooldown estimate (minutes) to reach targetTempC
     * when the phone is currently warm (>= 38.5°C). Returns 0 when already cool.
     */
    fun estimateCooldownMinutes(
        currentTempC: Float?,
        targetTempC: Float = 36.5f
    ): Int {
        val temp = currentTempC ?: return 0
        if (temp < 38.5f || temp <= targetTempC) return 0
        val delta = temp - targetTempC
        // Passive chassis cooling averages ~0.65°C/min in ambient room air
        return ceil(delta / 0.65f).toInt().coerceIn(2, 18)
    }

    /**
     * Computes live thermal velocity (°C/min) from rolling (epochMs, tempC) samples.
     */
    fun computeThermalVelocityPerMin(samples: List<Pair<Long, Float>>): Float? {
        if (samples.size < 2) return null
        val first = samples.first()
        val last = samples.last()
        val elapsedMs = last.first - first.first
        if (elapsedMs < 15_000L) return null
        val elapsedMin = elapsedMs / 60_000f
        return (last.second - first.second) / elapsedMin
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
