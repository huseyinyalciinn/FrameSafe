package com.huseyindev.framesafe.data.beast

import java.util.Locale

/**
 * Pure-Kotlin parser for `/proc/meminfo` (world-readable `0444` on Android 8-16).
 * Extracts physical RAM and swap counters without requiring root or special permissions.
 */
object MemInfoParser {
    private val lineRegex = Regex("""^([A-Za-z0-9_()]+):\s+(\d+)\s*kB$""", RegexOption.IGNORE_CASE)

    fun parse(rawMemInfo: String): MemInfoData {
        if (rawMemInfo.isBlank()) return MemInfoData()

        var memTotalKb = 0L
        var memAvailableKb = 0L
        var memFreeKb = 0L
        var swapTotalKb = 0L
        var swapFreeKb = 0L

        rawMemInfo.lineSequence().forEach { rawLine ->
            val match = lineRegex.matchEntire(rawLine.trim()) ?: return@forEach
            val key = match.groupValues[1].lowercase(Locale.ROOT)
            val valueKb = match.groupValues[2].toLongOrNull() ?: return@forEach
            if (valueKb < 0L) return@forEach

            when (key) {
                "memtotal" -> memTotalKb = valueKb
                "memavailable" -> memAvailableKb = valueKb
                "memfree" -> memFreeKb = valueKb
                "swaptotal" -> swapTotalKb = valueKb
                "swapfree" -> swapFreeKb = valueKb
            }
        }

        // Fall back to MemFree if an old kernel omits MemAvailable, and clamp to MemTotal
        val rawAvailableKb = if (memAvailableKb > 0L) memAvailableKb else memFreeKb
        val resolvedAvailableKb = if (memTotalKb > 0L) rawAvailableKb.coerceIn(0L, memTotalKb) else rawAvailableKb
        val resolvedSwapFreeKb = if (swapTotalKb > 0L) swapFreeKb.coerceIn(0L, swapTotalKb) else 0L

        return MemInfoData(
            memTotalKb = memTotalKb,
            memAvailableKb = resolvedAvailableKb,
            memFreeKb = memFreeKb,
            swapTotalKb = swapTotalKb,
            swapFreeKb = resolvedSwapFreeKb
        )
    }
}
