package com.huseyindev.framesafe.data.session

import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.voting.VoteChoice
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionHistoryLogicTest {

    private fun makeSummary(
        gameId: String = "pubg_mobile",
        title: String = "PUBG Mobile",
        startedAt: Long,
        endedAt: Long,
        delta: Float = 2.5f,
        endTemp: Float = 36.5f,
        vote: VoteChoice? = null
    ) = SessionThermalSummary(
        gameId = gameId,
        gameTitle = title,
        mode = ComfortMode.BALANCED,
        startedAtEpochMs = startedAt,
        endedAtEpochMs = endedAt,
        durationMinutes = 10,
        startTempCelsius = endTemp - delta,
        endTempCelsius = endTemp,
        deltaTempCelsius = delta,
        votedChoice = vote
    )

    @Test
    fun upsert_ordersNewestFirst_dedupesAndKeepsVoteUpdate_andCapsAt200() {
        val s1 = makeSummary(startedAt = 1000L, endedAt = 2000L, vote = null)
        val s2 = makeSummary(startedAt = 3000L, endedAt = 4000L, vote = VoteChoice.STABLE)
        val s1Voted = s1.copy(votedChoice = VoteChoice.HEATED)

        var list = SessionHistoryLogic.upsert(emptyList(), s1)
        list = SessionHistoryLogic.upsert(list, s2)
        list = SessionHistoryLogic.upsert(list, s1Voted)

        assertEquals(2, list.size)
        assertEquals(4000L, list[0].endedAtEpochMs)
        assertEquals(VoteChoice.HEATED, list[1].votedChoice)

        var capped = emptyList<SessionThermalSummary>()
        for (i in 1..220) {
            capped = SessionHistoryLogic.upsert(
                capped,
                makeSummary(startedAt = i * 1000L, endedAt = i * 1000L + 500L)
            )
        }
        assertEquals(SessionHistoryLogic.MAX_ENTRIES, capped.size)
        assertEquals(220 * 1000L + 500L, capped.first().endedAtEpochMs)
    }

    @Test
    fun visible_filtersBy7And90DayWindow() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 100L * dayMs
        val recent = makeSummary(startedAt = now - 2 * dayMs, endedAt = now - 2 * dayMs)
        val mid = makeSummary(startedAt = now - 20 * dayMs, endedAt = now - 20 * dayMs)
        val old = makeSummary(startedAt = now - 100 * dayMs, endedAt = now - 100 * dayMs)
        val all = listOf(recent, mid, old)

        assertEquals(1, SessionHistoryLogic.visible(all, now, 7).size)
        assertEquals(2, SessionHistoryLogic.visible(all, now, 90).size)
    }

    @Test
    fun statsByGame_aggregatesAvgMaxAndVotes() {
        val list = listOf(
            makeSummary("pubg", "PUBG", 1L, 10L, delta = 2.0f, endTemp = 36.0f, vote = VoteChoice.STABLE),
            makeSummary("pubg", "PUBG", 2L, 20L, delta = 4.0f, endTemp = 39.0f, vote = VoteChoice.HEATED),
            makeSummary("mlbb", "MLBB", 3L, 30L, delta = 1.0f, endTemp = 34.0f, vote = VoteChoice.STABLE)
        )
        val stats = SessionHistoryLogic.statsByGame(list)
        assertEquals(2, stats.size)
        assertEquals("pubg", stats[0].gameId)
        assertEquals(2, stats[0].sessions)
        assertEquals(3.0f, stats[0].avgDeltaCelsius)
        assertEquals(39.0f, stats[0].maxEndTempCelsius)
        assertEquals(1, stats[0].stableVotes)
        assertEquals(1, stats[0].heatedVotes)
    }
}
