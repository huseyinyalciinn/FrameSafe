package com.huseyindev.framesafe.data.session

import com.huseyindev.framesafe.data.model.ComfortMode
import org.junit.Assert.assertEquals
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
    fun `ActiveGameSession withMode updates mode and targetFps from precomputed map`() {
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
            startedAtEpochMs = 1234L
        )

        val cooled = session.withMode(ComfortMode.COOL_BATTERY)
        assertEquals(ComfortMode.COOL_BATTERY, cooled.mode)
        assertEquals(45, cooled.targetFps)
    }
}
