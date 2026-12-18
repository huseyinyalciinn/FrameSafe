package com.huseyindev.framesafe.data.feedback

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class FeedbackCategory {
    @SerialName("GAME_REQUEST")
    GAME_REQUEST,

    @SerialName("RECIPE_TUNE")
    RECIPE_TUNE,

    @SerialName("BUG")
    BUG,

    @SerialName("IDEA")
    IDEA
}

@Serializable
data class FeedbackSubmitRequestDto(
    val category: FeedbackCategory,
    val message: String,
    val gameId: String = "",
    val socKey: String = "",
    val tier: String = "",
    val deviceModel: String = "",
    val appVersion: String = "0.3.0",
    val locale: String = "en"
)

@Serializable
data class FeedbackSubmitResponseDto(
    val status: String = "accepted",
    val feedbackId: String = ""
)

@Serializable
data class PendingFeedbackEntry(
    val request: FeedbackSubmitRequestDto,
    val createdAtEpochMs: Long
)

object FeedbackValidator {
    const val MIN_MESSAGE_CHARS = 3
    const val MAX_MESSAGE_CHARS = 1000

    fun sanitizeMessage(raw: String): String {
        return raw.replace("\u0000", "").trim().take(MAX_MESSAGE_CHARS)
    }

    fun isValidMessage(raw: String): Boolean {
        return sanitizeMessage(raw).length >= MIN_MESSAGE_CHARS
    }
}
