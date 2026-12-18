package com.huseyindev.framesafe.data.feedback

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class FeedbackRepositoryTest {

    private class FakeFeedbackApiClient : FeedbackApiClient {
        var shouldFail: Boolean = false
        val received = mutableListOf<FeedbackSubmitRequestDto>()

        override suspend fun submitFeedback(
            request: FeedbackSubmitRequestDto
        ): FeedbackSubmitResponseDto {
            if (shouldFail) throw IOException("Network unavailable")
            received += request
            return FeedbackSubmitResponseDto(status = "accepted", feedbackId = "fb_${received.size}")
        }
    }

    private class InMemoryFeedbackStore : FeedbackLocalStore {
        private var queue: List<PendingFeedbackEntry> = emptyList()
        override suspend fun getPendingFeedback(): List<PendingFeedbackEntry> = queue
        override suspend fun savePendingFeedback(entries: List<PendingFeedbackEntry>) {
            queue = entries
        }
    }

    @Test
    fun `validator rejects blank or too-short messages and strips null bytes`() {
        assertFalse(FeedbackValidator.isValidMessage("  "))
        assertFalse(FeedbackValidator.isValidMessage("ok"))
        assertTrue(FeedbackValidator.isValidMessage("Valorant Mobile"))
        assertEquals("PUBG 90fps", FeedbackValidator.sanitizeMessage("  PUBG\u0000 90fps  "))
    }

    @Test
    fun `submit sends directly when online and attaches device context`() = runTest {
        val api = FakeFeedbackApiClient()
        val store = InMemoryFeedbackStore()
        val repo = FeedbackRepository(apiClient = api, localStore = store, clockEpochMs = { 1000L })

        val outcome = repo.submit(
            category = FeedbackCategory.GAME_REQUEST,
            rawMessage = "  Honor of Kings eklensin lütfen  ",
            gameId = "",
            socKey = "exynos_9820",
            tier = "TIER_B",
            deviceModel = "Samsung SM-G975F",
            appVersion = "0.3.0",
            locale = "tr"
        )

        assertEquals(FeedbackSubmitOutcome.Sent("fb_1"), outcome)
        assertEquals(1, api.received.size)
        assertEquals("Honor of Kings eklensin lütfen", api.received.first().message)
        assertEquals("exynos_9820", api.received.first().socKey)
        assertTrue(store.getPendingFeedback().isEmpty())
    }

    @Test
    fun `submit queues offline when network fails and flushes once online`() = runTest {
        val api = FakeFeedbackApiClient().apply { shouldFail = true }
        val store = InMemoryFeedbackStore()
        val repo = FeedbackRepository(apiClient = api, localStore = store, clockEpochMs = { 2000L })

        val queued = repo.submit(
            category = FeedbackCategory.RECIPE_TUNE,
            rawMessage = "MLBB gölge kapalı daha serin çalışıyor",
            gameId = "mobile_legends",
            socKey = "exynos_9820",
            tier = "TIER_B",
            deviceModel = "Samsung SM-G975F",
            appVersion = "0.3.0",
            locale = "tr"
        )

        assertEquals(FeedbackSubmitOutcome.QueuedOffline, queued)
        assertEquals(1, store.getPendingFeedback().size)

        api.shouldFail = false
        val flushedCount = repo.flushPendingFeedback()
        assertEquals(1, flushedCount)
        assertEquals(1, api.received.size)
        assertTrue(store.getPendingFeedback().isEmpty())
    }

    @Test
    fun `submit returns TooShort without hitting network or queue`() = runTest {
        val api = FakeFeedbackApiClient()
        val store = InMemoryFeedbackStore()
        val repo = FeedbackRepository(apiClient = api, localStore = store)

        val outcome = repo.submit(
            category = FeedbackCategory.BUG,
            rawMessage = "a "
        )

        assertEquals(FeedbackSubmitOutcome.TooShort, outcome)
        assertTrue(api.received.isEmpty())
        assertTrue(store.getPendingFeedback().isEmpty())
    }
}
