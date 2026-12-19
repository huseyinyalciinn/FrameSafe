package com.huseyindev.framesafe.data.session

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class TesterNudgeSchedulerTest {

    private val istanbul = TimeZone.getTimeZone("Europe/Istanbul")

    private fun epochFor(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(istanbul).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `morning schedules today 13 30`() {
        val now = epochFor(2026, Calendar.DECEMBER, 19, 10, 0)
        val next = TesterNudgeScheduler.computeNextSlotEpochMs(now, istanbul)
        assertEquals(epochFor(2026, Calendar.DECEMBER, 19, 13, 30), next)
    }

    @Test
    fun `afternoon schedules today 21 00`() {
        val now = epochFor(2026, Calendar.DECEMBER, 19, 14, 0)
        val next = TesterNudgeScheduler.computeNextSlotEpochMs(now, istanbul)
        assertEquals(epochFor(2026, Calendar.DECEMBER, 19, 21, 0), next)
    }

    @Test
    fun `late evening schedules tomorrow 13 30`() {
        val now = epochFor(2026, Calendar.DECEMBER, 19, 21, 5)
        val next = TesterNudgeScheduler.computeNextSlotEpochMs(now, istanbul)
        assertEquals(epochFor(2026, Calendar.DECEMBER, 20, 13, 30), next)
    }
}
