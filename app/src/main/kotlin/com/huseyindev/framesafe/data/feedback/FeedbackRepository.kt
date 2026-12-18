package com.huseyindev.framesafe.data.feedback

import com.huseyindev.framesafe.BuildConfig
import com.huseyindev.framesafe.data.voting.HttpUrlConnectionVoteApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

interface FeedbackApiClient {
    @Throws(IOException::class)
    suspend fun submitFeedback(request: FeedbackSubmitRequestDto): FeedbackSubmitResponseDto
}

interface FeedbackLocalStore {
    suspend fun getPendingFeedback(): List<PendingFeedbackEntry>
    suspend fun savePendingFeedback(entries: List<PendingFeedbackEntry>)
}

sealed interface FeedbackSubmitOutcome {
    data class Sent(val feedbackId: String) : FeedbackSubmitOutcome
    data object QueuedOffline : FeedbackSubmitOutcome
    data object TooShort : FeedbackSubmitOutcome
}

/**
 * Zero-dependency HTTPS client for FpsPal's Cloudflare Worker + D1 in-app feedback API.
 * Replaces external GitHub browser redirects with 1-tap native submission.
 */
class HttpUrlConnectionFeedbackApiClient(
    private val baseUrl: String = HttpUrlConnectionVoteApiClient.DEFAULT_BASE_URL,
    private val connectTimeoutMs: Int = 6_000,
    private val readTimeoutMs: Int = 8_000,
    private val maxResponseBytes: Int = 32 * 1024
) : FeedbackApiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    override suspend fun submitFeedback(
        request: FeedbackSubmitRequestDto
    ): FeedbackSubmitResponseDto = withContext(Dispatchers.IO) {
        val fullUrl = "${baseUrl.trimEnd('/')}/v1/feedback"
        if (!fullUrl.startsWith("https://", ignoreCase = true)) {
            throw IOException("Only HTTPS URLs are permitted for feedback submission")
        }

        val payload = json.encodeToString(FeedbackSubmitRequestDto.serializer(), request)
        val connection = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            instanceFollowRedirects = false
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("User-Agent", "FpsPal-Android/${BuildConfig.VERSION_NAME}")
        }

        try {
            val bytes = payload.toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { out ->
                out.write(bytes)
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("HTTP $code from feedback API")
            }

            val body = BufferedInputStream(connection.inputStream).use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(4 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > maxResponseBytes) {
                        throw IOException("Feedback API response exceeds $maxResponseBytes bytes")
                    }
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
            json.decodeFromString(FeedbackSubmitResponseDto.serializer(), body)
        } finally {
            connection.disconnect()
        }
    }
}

class FeedbackRepository(
    private val apiClient: FeedbackApiClient,
    private val localStore: FeedbackLocalStore,
    private val clockEpochMs: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun submit(
        category: FeedbackCategory,
        rawMessage: String,
        gameId: String = "",
        socKey: String = "",
        tier: String = "",
        deviceModel: String = "",
        appVersion: String = "0.3.0",
        locale: String = "en"
    ): FeedbackSubmitOutcome {
        val cleaned = FeedbackValidator.sanitizeMessage(rawMessage)
        if (cleaned.length < FeedbackValidator.MIN_MESSAGE_CHARS) {
            return FeedbackSubmitOutcome.TooShort
        }

        val request = FeedbackSubmitRequestDto(
            category = category,
            message = cleaned,
            gameId = gameId.trim().take(64),
            socKey = socKey.trim().take(48),
            tier = tier.trim().take(16),
            deviceModel = deviceModel.trim().take(64),
            appVersion = appVersion.trim().take(24).ifBlank { "0.3.0" },
            locale = locale.trim().take(16).ifBlank { "en" }
        )

        return try {
            val response = apiClient.submitFeedback(request)
            FeedbackSubmitOutcome.Sent(response.feedbackId)
        } catch (_: Exception) {
            enqueueOffline(request)
            FeedbackSubmitOutcome.QueuedOffline
        }
    }

    suspend fun flushPendingFeedback(): Int {
        val pending = localStore.getPendingFeedback()
        if (pending.isEmpty()) return 0

        val remaining = mutableListOf<PendingFeedbackEntry>()
        var sentCount = 0
        for (entry in pending) {
            try {
                apiClient.submitFeedback(entry.request)
                sentCount++
            } catch (_: Exception) {
                remaining += entry
            }
        }
        if (remaining.size != pending.size) {
            localStore.savePendingFeedback(remaining)
        }
        return sentCount
    }

    private suspend fun enqueueOffline(request: FeedbackSubmitRequestDto) {
        val existing = localStore.getPendingFeedback()
        val updated = (existing + PendingFeedbackEntry(request, clockEpochMs()))
            .takeLast(MAX_PENDING_FEEDBACK)
        localStore.savePendingFeedback(updated)
    }

    companion object {
        private const val MAX_PENDING_FEEDBACK = 20
    }
}
