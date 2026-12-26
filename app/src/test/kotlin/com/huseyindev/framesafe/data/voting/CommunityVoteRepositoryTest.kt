package com.huseyindev.framesafe.data.voting

import com.huseyindev.framesafe.data.model.ComfortTier
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class CommunityVoteRepositoryTest {

    private class FakeLocalStore : CommunityVoteLocalStore {
        var salt: String = "test-install-salt-uuid"
        val recorded = mutableMapOf<String, VoteChoice>()
        var pending = mutableListOf<PendingVoteEntry>()

        override suspend fun getOrCreateVoterSalt(): String = salt
        override suspend fun getRecordedVotes(): Map<String, VoteChoice> = recorded.toMap()
        override suspend fun saveRecordedVote(entryKey: String, choice: VoteChoice) {
            recorded[entryKey] = choice
        }
        override suspend fun clearRecordedVotes() {
            recorded.clear()
        }
        override suspend fun getPendingVotes(): List<PendingVoteEntry> = pending.toList()
        override suspend fun savePendingVotes(entries: List<PendingVoteEntry>) {
            pending = entries.toMutableList()
        }
    }

    private class FakeApiClient : CommunityVoteApiClient {
        var shouldFailNetwork = false
        val submittedRequests = mutableListOf<VoteSubmitRequestDto>()
        val deletedRequests = mutableListOf<VoteDeleteRequestDto>()
        private val votesByKey = mutableMapOf<String, VoteChoice>()

        override suspend fun fetchSummary(
            profileId: String,
            socKey: String,
            tier: ComfortTier
        ): VoteSummaryDto {
            if (shouldFailNetwork) throw IOException("Offline")
            return computeSummary(profileId, socKey, tier)
        }

        override suspend fun submitVote(request: VoteSubmitRequestDto): VoteSummaryDto {
            if (shouldFailNetwork) throw IOException("Offline")
            submittedRequests += request
            val key = "${request.profileId}|${request.socKey}|${request.voterHash}"
            votesByKey[key] = request.vote
            return computeSummary(request.profileId, request.socKey, request.tier)
        }

        override suspend fun deleteVotes(request: VoteDeleteRequestDto): VoteDeleteResponseDto {
            if (shouldFailNetwork) throw IOException("Offline")
            deletedRequests += request
            var removed = 0
            for (item in request.entries) {
                val key = "${item.profileId}|${item.socKey}|${item.voterHash}"
                if (votesByKey.remove(key) != null) removed += 1
            }
            return VoteDeleteResponseDto(status = "deleted", deletedCount = removed)
        }

        private fun computeSummary(profileId: String, socKey: String, tier: ComfortTier): VoteSummaryDto {
            val matching = votesByKey.entries.filter { it.key.startsWith("$profileId|$socKey|") }
            val stable = matching.count { it.value == VoteChoice.STABLE }
            val heated = matching.count { it.value == VoteChoice.HEATED }
            return VoteSummaryDto(
                profileId = profileId,
                socKey = socKey,
                tier = tier,
                socStable = stable,
                socHeated = heated,
                tierStable = stable,
                tierHeated = heated
            )
        }
    }

    @Test
    fun `submits vote online and flips vote without double counting`() = runTest {
        val store = FakeLocalStore()
        val api = FakeApiClient()
        val repo = CommunityVoteRepository(apiClient = api, localStore = store)

        val first = repo.castVote("mlbb_tier_b_balanced_v1", "exynos_9820", ComfortTier.TIER_B, VoteChoice.STABLE)
        assertTrue(first is VoteSubmitOutcome.Synced)
        first as VoteSubmitOutcome.Synced
        assertEquals(1, first.summary.socStable)
        assertEquals(0, first.summary.socHeated)

        val flipped = repo.castVote("mlbb_tier_b_balanced_v1", "exynos_9820", ComfortTier.TIER_B, VoteChoice.HEATED)
        assertTrue(flipped is VoteSubmitOutcome.Synced)
        flipped as VoteSubmitOutcome.Synced
        assertEquals(0, flipped.summary.socStable)
        assertEquals(1, flipped.summary.socHeated)
        assertEquals(VoteChoice.HEATED, store.recorded["mlbb_tier_b_balanced_v1::exynos_9820"])
    }

    @Test
    fun `queues vote offline with optimistic tally and flushes when online`() = runTest {
        val store = FakeLocalStore()
        val api = FakeApiClient().apply { shouldFailNetwork = true }
        val repo = CommunityVoteRepository(apiClient = api, localStore = store, clockEpochMs = { 1_000L })

        val offlineOutcome = repo.castVote("pubg_tier_b_balanced_v1", "exynos_9820", ComfortTier.TIER_B, VoteChoice.STABLE)
        assertTrue(offlineOutcome is VoteSubmitOutcome.QueuedOffline)
        offlineOutcome as VoteSubmitOutcome.QueuedOffline
        assertEquals(1, offlineOutcome.optimisticSummary.socStable)
        assertEquals(1, store.pending.size)

        // Network recovers
        api.shouldFailNetwork = false
        val flushed = repo.flushPendingVotes("0.2.0")
        assertEquals(1, flushed)
        assertTrue(store.pending.isEmpty())

        val reloaded = repo.loadSummary("pubg_tier_b_balanced_v1", "exynos_9820", ComfortTier.TIER_B)
        assertEquals(1, reloaded.socStable)
    }

    @Test
    fun `withdrawAllVotes deletes remote votes and preserves local keys when offline`() = runTest {
        val store = FakeLocalStore()
        val api = FakeApiClient()
        val repo = CommunityVoteRepository(apiClient = api, localStore = store)

        repo.castVote("mlbb_tier_b_balanced_v1", "exynos_9820", ComfortTier.TIER_B, VoteChoice.STABLE)
        assertEquals(1, store.recorded.size)

        // Offline attempt must keep local recorded votes so user can retry when online
        api.shouldFailNetwork = true
        val offlineRes = repo.withdrawAllVotes(ComfortTier.TIER_B)
        assertTrue(offlineRes is VoteWithdrawOutcome.OfflineError)
        assertEquals(1, store.recorded.size)

        // Online attempt deletes on server and clears local state
        api.shouldFailNetwork = false
        val onlineRes = repo.withdrawAllVotes(ComfortTier.TIER_B)
        assertTrue(onlineRes is VoteWithdrawOutcome.Deleted)
        onlineRes as VoteWithdrawOutcome.Deleted
        assertEquals(1, onlineRes.deletedCount)
        assertEquals(1, api.deletedRequests.size)
        assertTrue(store.recorded.isEmpty())
    }
}
