package com.huseyindev.framesafe.data.session

import android.content.Context
import com.huseyindev.framesafe.data.voting.VoteChoice
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

data class GameThermalStats(
    val gameId: String,
    val gameTitle: String,
    val sessions: Int,
    val avgDeltaCelsius: Float?,
    val maxEndTempCelsius: Float?,
    val stableVotes: Int,
    val heatedVotes: Int
)

interface SessionHistoryStore {
    fun readAll(): List<SessionThermalSummary>
    fun upsert(summary: SessionThermalSummary)
    fun clear()
}

object SessionHistoryLogic {
    const val MAX_ENTRIES: Int = 200
    private const val DAY_MS: Long = 24L * 60L * 60L * 1000L

    fun upsert(
        existing: List<SessionThermalSummary>,
        summary: SessionThermalSummary,
        maxEntries: Int = MAX_ENTRIES
    ): List<SessionThermalSummary> {
        val filtered = existing.filterNot {
            it.startedAtEpochMs == summary.startedAtEpochMs && it.gameId == summary.gameId
        }
        return (listOf(summary) + filtered)
            .sortedByDescending { it.endedAtEpochMs }
            .take(maxEntries)
    }

    fun visible(
        all: List<SessionThermalSummary>,
        nowMs: Long,
        windowDays: Int
    ): List<SessionThermalSummary> {
        val cutoff = nowMs - (windowDays.coerceAtLeast(1) * DAY_MS)
        return all.filter { it.endedAtEpochMs >= cutoff }
            .sortedByDescending { it.endedAtEpochMs }
    }

    fun statsByGame(list: List<SessionThermalSummary>): List<GameThermalStats> {
        if (list.isEmpty()) return emptyList()
        return list.groupBy { it.gameId }
            .map { (gameId, entries) ->
                val deltas = entries.mapNotNull { it.deltaTempCelsius }
                val avgDelta = if (deltas.isNotEmpty()) {
                    ((deltas.average().toFloat()) * 10f).roundToInt() / 10f
                } else {
                    null
                }
                val maxEnd = entries.mapNotNull { it.endTempCelsius }.maxOrNull()
                GameThermalStats(
                    gameId = gameId,
                    gameTitle = entries.first().gameTitle,
                    sessions = entries.size,
                    avgDeltaCelsius = avgDelta,
                    maxEndTempCelsius = maxEnd,
                    stableVotes = entries.count { it.votedChoice == VoteChoice.STABLE },
                    heatedVotes = entries.count { it.votedChoice == VoteChoice.HEATED }
                )
            }
            .sortedWith(
                compareByDescending<GameThermalStats> { it.sessions }
                    .thenBy { it.gameTitle }
            )
    }
}

class SharedPrefsSessionHistoryStore(context: Context) : SessionHistoryStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }
    private val serializer = ListSerializer(SessionThermalSummary.serializer())

    @Synchronized
    override fun readAll(): List<SessionThermalSummary> {
        val raw = prefs.getString(KEY_HISTORY_JSON, null) ?: return emptyList()
        return runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())
    }

    @Synchronized
    override fun upsert(summary: SessionThermalSummary) {
        val updated = SessionHistoryLogic.upsert(readAll(), summary)
        prefs.edit()
            .putString(KEY_HISTORY_JSON, json.encodeToString(serializer, updated))
            .apply()
    }

    @Synchronized
    override fun clear() {
        prefs.edit().remove(KEY_HISTORY_JSON).apply()
    }

    companion object {
        private const val PREFS_NAME = "fpspal_session_history"
        private const val KEY_HISTORY_JSON = "history_json_v1"
    }
}

class InMemorySessionHistoryStore(
    initial: List<SessionThermalSummary> = emptyList()
) : SessionHistoryStore {
    private var items: List<SessionThermalSummary> = initial

    @Synchronized
    override fun readAll(): List<SessionThermalSummary> = items

    @Synchronized
    override fun upsert(summary: SessionThermalSummary) {
        items = SessionHistoryLogic.upsert(items, summary)
    }

    @Synchronized
    override fun clear() {
        items = emptyList()
    }
}
