package com.huseyindev.framesafe.data.session

enum class ThermalVerdict {
    COOL,
    WARM,
    HOT,
    UNKNOWN
}

/**
 * Pure Kotlin business rules for v0.4.0 Post-Match Thermal Reports.
 * Kept Android-free for deterministic JVM unit testing.
 */
object SessionReportLogic {
    const val MIN_REPORT_DURATION_MS: Long = 60_000L
    const val PROMPT_MIN_ELAPSED_MS: Long = 180_000L
    const val PROMPT_MIN_BACKGROUND_MS: Long = 45_000L
    const val STALE_SESSION_MS: Long = 6L * 60L * 60L * 1000L

    fun verdict(summary: SessionThermalSummary): ThermalVerdict {
        val start = summary.startTempCelsius
        val end = summary.endTempCelsius
        if (start == null || end == null) return ThermalVerdict.UNKNOWN
        val delta = summary.deltaTempCelsius ?: (end - start)
        return when {
            end >= 40.0f || delta >= 4.0f -> ThermalVerdict.HOT
            end >= 37.0f || delta >= 2.0f -> ThermalVerdict.WARM
            else -> ThermalVerdict.COOL
        }
    }

    fun shouldPromptEnd(
        session: ActiveGameSession?,
        nowMs: Long,
        backgroundedAtMs: Long?
    ): Boolean {
        if (session == null || session.startedAtEpochMs <= 0L) return false
        if (backgroundedAtMs == null) return false
        val elapsedSinceStart = nowMs - session.startedAtEpochMs
        val elapsedInBackground = nowMs - backgroundedAtMs
        return elapsedSinceStart >= PROMPT_MIN_ELAPSED_MS &&
            elapsedInBackground >= PROMPT_MIN_BACKGROUND_MS
    }

    fun buildReport(
        session: ActiveGameSession,
        nowMs: Long,
        endTempCelsius: Float?
    ): SessionThermalSummary? {
        if (session.startedAtEpochMs <= 0L) return null
        val elapsedMs = nowMs - session.startedAtEpochMs
        if (elapsedMs > STALE_SESSION_MS) return null
        return CockpitLogic.buildThermalSummary(
            session = session,
            endedAtEpochMs = nowMs,
            endTempCelsius = endTempCelsius,
            minDurationMs = MIN_REPORT_DURATION_MS
        )
    }
}
