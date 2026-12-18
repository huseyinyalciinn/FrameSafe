package com.huseyindev.framesafe.data.session

import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.ComfortTier
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CockpitLogicTest {

    @Test
    fun `alternativeModesFor always returns the exact two non-active modes for notification actions`() {
        assertEquals(
            listOf(ComfortMode.COOL_BATTERY, ComfortMode.MAX_STABLE),
            CockpitLogic.alternativeModesFor(ComfortMode.BALANCED)
        )
        assertEquals(
            listOf(ComfortMode.BALANCED, ComfortMode.MAX_STABLE),
            CockpitLogic.alternativeModesFor(ComfortMode.COOL_BATTERY)
        )
        assertEquals(
            listOf(ComfortMode.COOL_BATTERY, ComfortMode.BALANCED),
            CockpitLogic.alternativeModesFor(ComfortMode.MAX_STABLE)
        )
    }

    @Test
    fun `recordRecentGame moves launched game to front without duplicates`() {
        val step1 = CockpitLogic.recordRecentGame(emptyList(), "mobile_legends")
        assertEquals(listOf("mobile_legends"), step1)

        val step2 = CockpitLogic.recordRecentGame(step1, "pubg_mobile")
        assertEquals(listOf("pubg_mobile", "mobile_legends"), step2)

        val step3 = CockpitLogic.recordRecentGame(step2, "mobile_legends")
        assertEquals(listOf("mobile_legends", "pubg_mobile"), step3)
    }

    @Test
    fun `orderInstalledGameIds prioritizes recently played installed games then catalog order`() {
        val catalogIds = listOf("pubg_mobile", "cod_mobile", "mobile_legends", "brawl_stars")
        val installed = setOf("pubg_mobile", "mobile_legends", "brawl_stars")
        val recent = listOf("brawl_stars", "cod_mobile", "mobile_legends")

        val ordered = CockpitLogic.orderInstalledGameIds(
            catalogOrderIds = catalogIds,
            installedGameIds = installed,
            recentGameIds = recent
        )

        assertEquals(listOf("brawl_stars", "mobile_legends", "pubg_mobile"), ordered)
    }

    @Test
    fun `ActiveGameSession withMode updates mode, targetFps, and profileId from precomputed maps`() {
        val session = ActiveGameSession(
            gameId = "mobile_legends",
            gameTitle = "Mobile Legends: Bang Bang",
            packageName = "com.mobile.legends",
            mode = ComfortMode.BALANCED,
            targetFps = 60,
            targetFpsByMode = mapOf(
                ComfortMode.COOL_BATTERY to 45,
                ComfortMode.BALANCED to 60,
                ComfortMode.MAX_STABLE to 60
            ),
            startedAtEpochMs = 1234L,
            startedTempCelsius = 33.0f,
            profileId = "mlbb_b_bal",
            profileIdsByMode = mapOf(
                ComfortMode.COOL_BATTERY to "mlbb_b_cool",
                ComfortMode.BALANCED to "mlbb_b_bal",
                ComfortMode.MAX_STABLE to "mlbb_b_max"
            ),
            socKey = "exynos_9820",
            effectiveTier = ComfortTier.TIER_B
        )

        val cooled = session.withMode(ComfortMode.COOL_BATTERY)
        assertEquals(ComfortMode.COOL_BATTERY, cooled.mode)
        assertEquals(45, cooled.targetFps)
        assertEquals("mlbb_b_cool", cooled.profileId)
    }

    @Test
    fun `buildThermalSummary computes rounded duration and delta celsius and tolerates missing temps`() {
        val session = ActiveGameSession(
            gameId = "pubg_mobile",
            gameTitle = "PUBG Mobile",
            packageName = "com.tencent.ig",
            mode = ComfortMode.BALANCED,
            targetFps = 60,
            startedAtEpochMs = 1_000_000L,
            startedTempCelsius = 33.2f,
            profileId = "pubg_b_bal",
            socKey = "exynos_9820",
            effectiveTier = ComfortTier.TIER_B
        )

        // 24 minutes 40 seconds later -> rounds to 25 min, +4.8 C
        val summary = CockpitLogic.buildThermalSummary(
            session = session,
            endedAtEpochMs = 1_000_000L + (24 * 60_000L) + 40_000L,
            endTempCelsius = 38.04f
        )
        assertNotNull(summary)
        summary!!
        assertEquals(25, summary.durationMinutes)
        assertEquals(33.2f, summary.startTempCelsius!!, 0.01f)
        assertEquals(38.04f, summary.endTempCelsius!!, 0.01f)
        assertEquals(4.8f, summary.deltaTempCelsius!!, 0.01f)
        assertEquals("pubg_b_bal", summary.profileId)

        // Missing end temp yields null delta while preserving duration
        val plainSummary = CockpitLogic.buildThermalSummary(
            session = session,
            endedAtEpochMs = 1_000_000L + 15_000L,
            endTempCelsius = null
        )
        assertNotNull(plainSummary)
        assertEquals(1, plainSummary!!.durationMinutes)
        assertNull(plainSummary.deltaTempCelsius)

        // Zero startedAt returns null
        assertNull(
            CockpitLogic.buildThermalSummary(
                session = session.copy(startedAtEpochMs = 0L),
                endedAtEpochMs = 2_000_000L,
                endTempCelsius = 36.0f
            )
        )
    }

    @Test
    fun `old ActiveGameSession json without EXP-05 fields deserializes safely`() {
        val legacyJson = """
            {
              "gameId": "pubg_mobile",
              "gameTitle": "PUBG Mobile",
              "packageName": "com.tencent.ig",
              "mode": "balanced",
              "targetFps": 60,
              "startedAtEpochMs": 1700000000000
            }
        """.trimIndent()
        val parser = Json { ignoreUnknownKeys = true; coerceInputValues = true }
        val decoded = parser.decodeFromString(ActiveGameSession.serializer(), legacyJson)
        assertEquals("pubg_mobile", decoded.gameId)
        assertNull(decoded.startedTempCelsius)
        assertNull(decoded.profileId)
    }
}
