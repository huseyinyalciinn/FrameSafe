package com.huseyindev.framesafe.data.session

import com.huseyindev.framesafe.data.model.ComfortMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionReportLogicTest {

    private fun sampleSummary(start: Float?, end: Float?, delta: Float? = null) =
        SessionThermalSummary(
            gameId = "mobile_legends",
            gameTitle = "Mobile Legends: Bang Bang",
            mode = ComfortMode.BALANCED,
            startedAtEpochMs = 1_000_000L,
            endedAtEpochMs = 1_300_000L,
            durationMinutes = 5,
            startTempCelsius = start,
            endTempCelsius = end,
            deltaTempCelsius = delta ?: if (start != null && end != null) end - start else null
        )

    private fun sampleSession(startedAt: Long = 1_000_000L, startTemp: Float? = 33.0f) =
        ActiveGameSession(
            gameId = "mobile_legends",
            gameTitle = "Mobile Legends: Bang Bang",
            packageName = "com.mobile.legends",
            mode = ComfortMode.BALANCED,
            startedAtEpochMs = startedAt,
            startedTempCelsius = startTemp
        )

    @Test
    fun verdict_classifiesBoundariesCorrectly() {
        assertEquals(ThermalVerdict.UNKNOWN, SessionReportLogic.verdict(sampleSummary(null, 35.0f)))
        assertEquals(ThermalVerdict.UNKNOWN, SessionReportLogic.verdict(sampleSummary(33.0f, null)))
        assertEquals(ThermalVerdict.COOL, SessionReportLogic.verdict(sampleSummary(33.0f, 34.5f)))
        assertEquals(ThermalVerdict.WARM, SessionReportLogic.verdict(sampleSummary(35.0f, 37.0f)))
        assertEquals(ThermalVerdict.WARM, SessionReportLogic.verdict(sampleSummary(33.0f, 35.0f)))
        assertEquals(ThermalVerdict.HOT, SessionReportLogic.verdict(sampleSummary(38.0f, 40.0f)))
        assertEquals(ThermalVerdict.HOT, SessionReportLogic.verdict(sampleSummary(32.0f, 36.0f)))
    }

    @Test
    fun shouldPromptEnd_checksThresholds() {
        val start = 1_000_000L
        val session = sampleSession(startedAt = start)

        assertFalse(SessionReportLogic.shouldPromptEnd(null, start + 300_000L, start + 200_000L))
        assertFalse(SessionReportLogic.shouldPromptEnd(session, start + 120_000L, start + 50_000L))
        assertFalse(SessionReportLogic.shouldPromptEnd(session, start + 240_000L, null))
        assertFalse(SessionReportLogic.shouldPromptEnd(session, start + 240_000L, start + 210_000L))
        assertTrue(SessionReportLogic.shouldPromptEnd(session, start + 240_000L, start + 180_000L))
    }

    @Test
    fun buildReport_enforcesMinAndStaleLimits() {
        val start = 1_000_000L
        val session = sampleSession(startedAt = start, startTemp = 33.0f)

        assertNull(SessionReportLogic.buildReport(session, start + 30_000L, 34.0f))
        assertNull(
            SessionReportLogic.buildReport(
                session,
                start + SessionReportLogic.STALE_SESSION_MS + 1_000L,
                35.0f
            )
        )

        val valid = SessionReportLogic.buildReport(session, start + 300_000L, 36.5f)
        assertNotNull(valid)
        assertEquals(5, valid!!.durationMinutes)
        assertEquals(3.5f, valid.deltaTempCelsius)
    }
}
