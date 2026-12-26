package com.huseyindev.framesafe.data.session

import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.ComfortTier
import com.huseyindev.framesafe.data.voting.VoteChoice
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
data class ActiveGameSession(
    val gameId: String,
    val gameTitle: String,
    val packageName: String,
    val mode: ComfortMode,
    val targetFps: Int? = null,
    val targetFpsByMode: Map<ComfortMode, Int> = emptyMap(),
    val startedAtEpochMs: Long = 0L,
    val startedTempCelsius: Float? = null,
    val profileId: String? = null,
    val profileIdsByMode: Map<ComfortMode, String> = emptyMap(),
    val socKey: String? = null,
    val effectiveTier: ComfortTier? = null
) {
    fun withMode(newMode: ComfortMode): ActiveGameSession {
        return copy(
            mode = newMode,
            targetFps = targetFpsByMode[newMode] ?: targetFps,
            profileId = profileIdsByMode[newMode] ?: profileId
        )
    }
}

@Serializable
data class SessionThermalSummary(
    val gameId: String,
    val gameTitle: String,
    val mode: ComfortMode,
    val profileId: String? = null,
    val socKey: String? = null,
    val effectiveTier: ComfortTier? = null,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val durationMinutes: Int,
    val startTempCelsius: Float? = null,
    val endTempCelsius: Float? = null,
    val deltaTempCelsius: Float? = null,
    val votedChoice: VoteChoice? = null,
    val targetFps: Int? = null
)

/**
 * Pure Kotlin helper for ordering quick-launch games and computing notification mode actions.
 * Kept Android-free for fast deterministic JVM unit tests.
 */
object CockpitLogic {

    /**
     * Returns the two alternative [ComfortMode] choices to display as 1-tap notification
     * switch actions alongside the End button (fitting Android's 3-action notification bar).
     */
    fun alternativeModesFor(activeMode: ComfortMode): List<ComfortMode> {
        return ComfortMode.entries.filter { it != activeMode }
    }

    /**
     * Records [launchedGameId] at the front of [existingRecentIds], deduplicating and capping size.
     */
    fun recordRecentGame(
        existingRecentIds: List<String>,
        launchedGameId: String,
        maxEntries: Int = 10
    ): List<String> {
        val cleaned = launchedGameId.trim()
        if (cleaned.isEmpty()) return existingRecentIds.take(maxEntries)
        return (listOf(cleaned) + existingRecentIds.filterNot { it == cleaned }).take(maxEntries)
    }

    /**
     * Orders installed game IDs so the gamer's most recently played games always appear first
     * in both the Home Screen Widget and the Quick-Launch Deck.
     */
    fun orderInstalledGameIds(
        catalogOrderIds: List<String>,
        installedGameIds: Set<String>,
        recentGameIds: List<String>
    ): List<String> {
        val installedInCatalog = catalogOrderIds.filter { it in installedGameIds }
        if (installedInCatalog.size <= 1) return installedInCatalog
        val rankByRecent = recentGameIds.withIndex().associate { (idx, id) -> id to idx }
        return installedInCatalog.sortedWith(
            compareBy<String> { rankByRecent[it] ?: Int.MAX_VALUE }
                .thenBy { catalogOrderIds.indexOf(it) }
        )
    }

    /**
     * Builds an on-device EXP-05 thermal summary card when an active session finishes.
     */
    fun buildThermalSummary(
        session: ActiveGameSession,
        endedAtEpochMs: Long,
        endTempCelsius: Float?,
        minDurationMs: Long = 0L
    ): SessionThermalSummary? {
        if (session.startedAtEpochMs <= 0L) return null
        val elapsedMs = (endedAtEpochMs - session.startedAtEpochMs).coerceAtLeast(0L)
        if (elapsedMs < minDurationMs) return null

        val durationMinutes = ((elapsedMs + 30_000L) / 60_000L).toInt().coerceAtLeast(1)
        val delta = if (session.startedTempCelsius != null && endTempCelsius != null) {
            ((endTempCelsius - session.startedTempCelsius) * 10f).roundToInt() / 10f
        } else {
            null
        }
        return SessionThermalSummary(
            gameId = session.gameId,
            gameTitle = session.gameTitle,
            mode = session.mode,
            profileId = session.profileId,
            socKey = session.socKey,
            effectiveTier = session.effectiveTier,
            startedAtEpochMs = session.startedAtEpochMs,
            endedAtEpochMs = endedAtEpochMs,
            durationMinutes = durationMinutes,
            startTempCelsius = session.startedTempCelsius,
            endTempCelsius = endTempCelsius,
            deltaTempCelsius = delta,
            targetFps = session.targetFps
        )
    }
}
