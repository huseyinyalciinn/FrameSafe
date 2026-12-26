package com.huseyindev.framesafe.data.voting

import com.huseyindev.framesafe.BuildConfig
import com.huseyindev.framesafe.data.model.ComfortTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

interface CommunityVoteApiClient {
    @Throws(IOException::class)
    suspend fun fetchSummary(
        profileId: String,
        socKey: String,
        tier: ComfortTier
    ): VoteSummaryDto

    @Throws(IOException::class)
    suspend fun submitVote(request: VoteSubmitRequestDto): VoteSummaryDto

    @Throws(IOException::class)
    suspend fun deleteVotes(request: VoteDeleteRequestDto): VoteDeleteResponseDto =
        VoteDeleteResponseDto(status = "deleted", deletedCount = request.entries.size)
}

interface CommunityVoteLocalStore {
    suspend fun getOrCreateVoterSalt(): String
    suspend fun getRecordedVotes(): Map<String, VoteChoice>
    suspend fun saveRecordedVote(entryKey: String, choice: VoteChoice)
    suspend fun clearRecordedVotes() {}
    suspend fun getPendingVotes(): List<PendingVoteEntry>
    suspend fun savePendingVotes(entries: List<PendingVoteEntry>)
}

sealed interface VoteSubmitOutcome {
    data class Synced(
        val summary: VoteSummaryDto,
        val selectedVote: VoteChoice
    ) : VoteSubmitOutcome

    data class QueuedOffline(
        val optimisticSummary: VoteSummaryDto,
        val selectedVote: VoteChoice
    ) : VoteSubmitOutcome
}

/**
 * Zero-dependency HTTPS client for FrameSafe's Cloudflare Worker + D1 voting API.
 */
class HttpUrlConnectionVoteApiClient(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val connectTimeoutMs: Int = 6_000,
    private val readTimeoutMs: Int = 8_000,
    private val maxResponseBytes: Int = 64 * 1024
) : CommunityVoteApiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    override suspend fun fetchSummary(
        profileId: String,
        socKey: String,
        tier: ComfortTier
    ): VoteSummaryDto = withContext(Dispatchers.IO) {
        val encodedProfile = URLEncoder.encode(profileId, Charsets.UTF_8.name())
        val encodedSoc = URLEncoder.encode(socKey, Charsets.UTF_8.name())
        val encodedTier = URLEncoder.encode(tier.name, Charsets.UTF_8.name())
        val fullUrl = "${baseUrl.trimEnd('/')}/v1/votes?profileId=$encodedProfile&socKey=$encodedSoc&tier=$encodedTier"
        val body = executeRequest(url = fullUrl, method = "GET", jsonBody = null)
        json.decodeFromString(VoteSummaryDto.serializer(), body)
    }

    override suspend fun submitVote(request: VoteSubmitRequestDto): VoteSummaryDto =
        withContext(Dispatchers.IO) {
            val fullUrl = "${baseUrl.trimEnd('/')}/v1/votes"
            val payload = json.encodeToString(VoteSubmitRequestDto.serializer(), request)
            val body = executeRequest(url = fullUrl, method = "POST", jsonBody = payload)
            json.decodeFromString(VoteSummaryDto.serializer(), body)
        }

    override suspend fun deleteVotes(request: VoteDeleteRequestDto): VoteDeleteResponseDto =
        withContext(Dispatchers.IO) {
            val fullUrl = "${baseUrl.trimEnd('/')}/v1/votes"
            val payload = json.encodeToString(VoteDeleteRequestDto.serializer(), request)
            val body = executeRequest(url = fullUrl, method = "DELETE", jsonBody = payload)
            json.decodeFromString(VoteDeleteResponseDto.serializer(), body)
        }

    private fun executeRequest(url: String, method: String, jsonBody: String?): String {
        if (!url.startsWith("https://", ignoreCase = true)) {
            throw IOException("Only HTTPS URLs are permitted for community voting")
        }

        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "FpsPal-Android/${BuildConfig.VERSION_NAME}")
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        try {
            if (jsonBody != null) {
                val bytes = jsonBody.toByteArray(Charsets.UTF_8)
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { out ->
                    out.write(bytes)
                }
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("HTTP $code from community vote API")
            }

            return BufferedInputStream(connection.inputStream).use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(4 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > maxResponseBytes) {
                        throw IOException("Vote API response exceeds $maxResponseBytes byte limit")
                    }
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://framesafe-api.huseyinyalciinn.workers.dev"
    }
}

/**
 * Offline-first community voting repository with optimistic local tallies and durable pending queue.
 */
class CommunityVoteRepository(
    private val apiClient: CommunityVoteApiClient,
    private val localStore: CommunityVoteLocalStore,
    private val clockEpochMs: () -> Long = { System.currentTimeMillis() }
) {
    private val summaryCache = mutableMapOf<String, VoteSummaryDto>()

    suspend fun loadSummary(
        profileId: String,
        socKey: String,
        tier: ComfortTier
    ): VoteSummaryDto {
        val key = DeviceVoteBucketer.voteEntryKey(profileId, socKey)
        return try {
            val remote = apiClient.fetchSummary(profileId, socKey, tier)
            summaryCache[key] = remote
            remote
        } catch (_: Exception) {
            summaryCache[key] ?: buildOfflineFallbackSummary(profileId, socKey, tier, key)
        }
    }

    suspend fun castVote(
        profileId: String,
        socKey: String,
        tier: ComfortTier,
        vote: VoteChoice,
        appVersion: String = "0.2.0"
    ): VoteSubmitOutcome {
        val key = DeviceVoteBucketer.voteEntryKey(profileId, socKey)
        val recordedVotes = localStore.getRecordedVotes()
        val previousVote = recordedVotes[key]

        val baseSummary = summaryCache[key] ?: VoteSummaryDto(
            profileId = profileId,
            socKey = socKey,
            tier = tier
        )
        val optimisticSummary = applyOptimisticDelta(baseSummary, previousVote, vote)
        summaryCache[key] = optimisticSummary
        localStore.saveRecordedVote(key, vote)

        val salt = localStore.getOrCreateVoterSalt()
        val voterHash = DeviceVoteBucketer.computeVoterHash(salt, profileId, socKey)
        val request = VoteSubmitRequestDto(
            profileId = profileId,
            socKey = socKey,
            tier = tier,
            vote = vote,
            voterHash = voterHash,
            appVersion = appVersion
        )

        return try {
            val authoritative = apiClient.submitVote(request)
            summaryCache[key] = authoritative
            removePendingEntry(profileId, socKey)
            VoteSubmitOutcome.Synced(
                summary = authoritative,
                selectedVote = vote
            )
        } catch (_: Exception) {
            enqueuePendingEntry(
                PendingVoteEntry(
                    profileId = profileId,
                    socKey = socKey,
                    tier = tier,
                    vote = vote,
                    updatedAtEpochMs = clockEpochMs()
                )
            )
            VoteSubmitOutcome.QueuedOffline(
                optimisticSummary = optimisticSummary,
                selectedVote = vote
            )
        }
    }

    suspend fun flushPendingVotes(appVersion: String = "0.2.0"): Int {
        val pending = localStore.getPendingVotes()
        if (pending.isEmpty()) return 0

        val salt = localStore.getOrCreateVoterSalt()
        val remaining = mutableListOf<PendingVoteEntry>()
        var syncedCount = 0

        for (entry in pending) {
            val voterHash = DeviceVoteBucketer.computeVoterHash(salt, entry.profileId, entry.socKey)
            val request = VoteSubmitRequestDto(
                profileId = entry.profileId,
                socKey = entry.socKey,
                tier = entry.tier,
                vote = entry.vote,
                voterHash = voterHash,
                appVersion = appVersion
            )
            try {
                val summary = apiClient.submitVote(request)
                summaryCache[DeviceVoteBucketer.voteEntryKey(entry.profileId, entry.socKey)] = summary
                syncedCount++
            } catch (_: Exception) {
                remaining += entry
            }
        }

        if (remaining.size != pending.size) {
            localStore.savePendingVotes(remaining)
        }
        return syncedCount
    }

    suspend fun withdrawAllVotes(fallbackTier: ComfortTier = ComfortTier.TIER_B): VoteWithdrawOutcome {
        val recorded = localStore.getRecordedVotes()
        val pending = localStore.getPendingVotes()
        val tierByKey = pending.associate {
            DeviceVoteBucketer.voteEntryKey(it.profileId, it.socKey) to it.tier
        }
        val uniquePairs = linkedMapOf<String, Pair<String, String>>()
        for (entryKey in recorded.keys) {
            val parts = entryKey.split("::", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                uniquePairs[entryKey] = parts[0] to parts[1]
            }
        }
        for (p in pending) {
            val k = DeviceVoteBucketer.voteEntryKey(p.profileId, p.socKey)
            uniquePairs.putIfAbsent(k, p.profileId to p.socKey)
        }

        if (uniquePairs.isEmpty()) {
            localStore.savePendingVotes(emptyList())
            localStore.clearRecordedVotes()
            summaryCache.clear()
            return VoteWithdrawOutcome.Deleted(0)
        }

        val salt = localStore.getOrCreateVoterSalt()
        val items = uniquePairs.map { (key, pair) ->
            val (profileId, socKey) = pair
            VoteDeleteItemDto(
                profileId = profileId,
                socKey = socKey,
                tier = tierByKey[key] ?: fallbackTier,
                voterHash = DeviceVoteBucketer.computeVoterHash(salt, profileId, socKey)
            )
        }

        var totalDeleted = 0
        try {
            for (chunk in items.chunked(20)) {
                val resp = apiClient.deleteVotes(VoteDeleteRequestDto(chunk))
                totalDeleted += resp.deletedCount
            }
        } catch (_: Exception) {
            return VoteWithdrawOutcome.OfflineError
        }

        localStore.savePendingVotes(emptyList())
        localStore.clearRecordedVotes()
        summaryCache.clear()
        return VoteWithdrawOutcome.Deleted(totalDeleted)
    }

    private suspend fun buildOfflineFallbackSummary(
        profileId: String,
        socKey: String,
        tier: ComfortTier,
        entryKey: String
    ): VoteSummaryDto {
        val localVote = localStore.getRecordedVotes()[entryKey]
        val base = VoteSummaryDto(profileId = profileId, socKey = socKey, tier = tier)
        return if (localVote == null) base else applyOptimisticDelta(base, null, localVote)
    }

    private suspend fun enqueuePendingEntry(entry: PendingVoteEntry) {
        val current = localStore.getPendingVotes()
            .filterNot { it.profileId == entry.profileId && it.socKey == entry.socKey }
        val updated = (current + entry).takeLast(MAX_PENDING_VOTES)
        localStore.savePendingVotes(updated)
    }

    private suspend fun removePendingEntry(profileId: String, socKey: String) {
        val current = localStore.getPendingVotes()
        val filtered = current.filterNot { it.profileId == profileId && it.socKey == socKey }
        if (filtered.size != current.size) {
            localStore.savePendingVotes(filtered)
        }
    }

    companion object {
        private const val MAX_PENDING_VOTES = 50

        internal fun applyOptimisticDelta(
            base: VoteSummaryDto,
            previous: VoteChoice?,
            next: VoteChoice
        ): VoteSummaryDto {
            if (previous == next) return base
            val stableDelta = when {
                previous == null && next == VoteChoice.STABLE -> 1
                previous == VoteChoice.HEATED && next == VoteChoice.STABLE -> 1
                previous == VoteChoice.STABLE && next == VoteChoice.HEATED -> -1
                else -> 0
            }
            val heatedDelta = when {
                previous == null && next == VoteChoice.HEATED -> 1
                previous == VoteChoice.STABLE && next == VoteChoice.HEATED -> 1
                previous == VoteChoice.HEATED && next == VoteChoice.STABLE -> -1
                else -> 0
            }
            return base.copy(
                socStable = (base.socStable + stableDelta).coerceAtLeast(0),
                socHeated = (base.socHeated + heatedDelta).coerceAtLeast(0),
                tierStable = (base.tierStable + stableDelta).coerceAtLeast(0),
                tierHeated = (base.tierHeated + heatedDelta).coerceAtLeast(0)
            )
        }
    }
}
