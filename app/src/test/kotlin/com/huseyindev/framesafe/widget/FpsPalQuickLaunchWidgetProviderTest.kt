package com.huseyindev.framesafe.widget

import com.huseyindev.framesafe.data.model.GameCatalogEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FpsPalQuickLaunchWidgetProviderTest {

    @Test
    fun `invalidateCatalogCache clears cached widget games`() {
        FpsPalQuickLaunchWidgetProvider.seedCachedGamesForTest(
            listOf(
                GameCatalogEntry(
                    id = "pubg_mobile",
                    packageNames = listOf("com.tencent.ig"),
                    title = "PUBG Mobile",
                    genre = "Battle Royale"
                )
            )
        )
        assertTrue(FpsPalQuickLaunchWidgetProvider.hasCachedGamesForTest())

        FpsPalQuickLaunchWidgetProvider.invalidateCatalogCache()
        assertFalse(FpsPalQuickLaunchWidgetProvider.hasCachedGamesForTest())
    }

    @Test
    fun `launchBackgroundWork runs off caller synchronously and always invokes finish in finally`() = runTest {
        val bgDispatcher = StandardTestDispatcher(testScheduler)
        var finishedNormal = false
        var executedNormal = false

        FpsPalQuickLaunchWidgetProvider.launchBackgroundWork(
            pendingToken = object : PendingBroadcastToken {
                override fun finish() {
                    finishedNormal = true
                }
            },
            dispatcher = bgDispatcher
        ) {
            executedNormal = true
        }

        // Must not have completed synchronously before background dispatcher runs
        assertFalse(executedNormal)
        assertFalse(finishedNormal)

        advanceUntilIdle()
        assertTrue(executedNormal)
        assertTrue(finishedNormal)

        // Failure path must still call finish() inside finally
        var finishCountOnError = 0
        val job = FpsPalQuickLaunchWidgetProvider.launchBackgroundWork(
            pendingToken = object : PendingBroadcastToken {
                override fun finish() {
                    finishCountOnError++
                }
            },
            dispatcher = bgDispatcher
        ) {
            throw IllegalStateException("Simulated widget build failure")
        }

        advanceUntilIdle()
        assertTrue(job.isCancelled || job.isCompleted)
        assertEquals(1, finishCountOnError)
    }
}
