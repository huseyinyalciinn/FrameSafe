package com.huseyindev.framesafe.data.session

import com.huseyindev.framesafe.data.model.ComfortMode
import kotlinx.serialization.Serializable

@Serializable
data class ActiveGameSession(
    val gameId: String,
    val gameTitle: String,
    val packageName: String,
    val mode: ComfortMode,
    val targetFps: Int? = null,
    val targetFpsByMode: Map<ComfortMode, Int> = emptyMap(),
    val startedAtEpochMs: Long = 0L
) {
    fun withMode(newMode: ComfortMode): ActiveGameSession {
        return copy(
            mode = newMode,
            targetFps = targetFpsByMode[newMode] ?: targetFps
        )
    }
}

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
}
