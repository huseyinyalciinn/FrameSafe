package com.huseyindev.framesafe.data.beast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemInfoParserTest {

    @Test
    fun `parses real Galaxy S10+ before-maintenance meminfo snapshot accurately`() {
        val raw = """
            MemTotal:        7597912 kB
            MemFree:          186460 kB
            MemAvailable:    3204048 kB
            Buffers:           15200 kB
            SwapTotal:       4194300 kB
            SwapFree:        1310616 kB
        """.trimIndent()

        val parsed = MemInfoParser.parse(raw)

        assertEquals(7597912L, parsed.memTotalKb)
        assertEquals(3204048L, parsed.memAvailableKb)
        assertEquals(186460L, parsed.memFreeKb)
        assertEquals(4194300L, parsed.swapTotalKb)
        assertEquals(1310616L, parsed.swapFreeKb)
        assertEquals(2883684L, parsed.swapUsedKb)
        assertTrue("Expected ~68.7% swap used, got ${parsed.swapUsedRatio}", parsed.swapUsedRatio in 0.68f..0.695f)
        assertEquals(7419L, parsed.memTotalMb)
    }

    @Test
    fun `parses real Galaxy S10+ post-reboot meminfo snapshot accurately`() {
        val raw = """
            MemTotal:        7597908 kB
            MemFree:          365012 kB
            MemAvailable:    4212268 kB
            SwapTotal:       4194300 kB
            SwapFree:        2421128 kB
        """.trimIndent()

        val parsed = MemInfoParser.parse(raw)

        assertEquals(4113L, parsed.memAvailableMb)
        assertEquals(1773172L, parsed.swapUsedKb)
        assertTrue("Expected ~42.2% swap used, got ${parsed.swapUsedRatio}", parsed.swapUsedRatio in 0.415f..0.43f)
        assertTrue("Expected >55% available RAM", parsed.memAvailableRatio > 0.55f)
    }

    @Test
    fun `handles case-insensitivity clamps overflowed values and falls back to MemFree`() {
        val raw = """
            memtotal: 4096000 KB
            memfree:  5000000 kB
            BadLineWithoutUnits: 123
            SwapTotal: 1000000 kB
            SwapFree: 2000000 kB
        """.trimIndent()

        val parsed = MemInfoParser.parse(raw)

        assertEquals(4096000L, parsed.memTotalKb)
        assertEquals(4096000L, parsed.memAvailableKb)
        assertEquals(1.0f, parsed.memAvailableRatio, 0.0001f)
        assertEquals(1000000L, parsed.swapFreeKb)
        assertEquals(0L, parsed.swapUsedKb)
    }

    @Test
    fun `returns zeroed snapshot on blank input`() {
        val parsed = MemInfoParser.parse("   \n  ")
        assertEquals(MemInfoData(), parsed)
        assertEquals(0f, parsed.memAvailableRatio, 0.0001f)
    }
}
