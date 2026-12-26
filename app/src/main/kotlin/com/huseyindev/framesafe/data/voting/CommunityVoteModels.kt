package com.huseyindev.framesafe.data.voting

import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.model.ComfortTier
import com.huseyindev.framesafe.domain.resolver.DeviceClassification
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToInt

@Serializable
enum class VoteChoice {
    @SerialName("STABLE")
    STABLE,

    @SerialName("HEATED")
    HEATED
}

@Serializable
data class VoteSummaryDto(
    val profileId: String,
    val socKey: String,
    val tier: ComfortTier,
    val socStable: Int = 0,
    val socHeated: Int = 0,
    val tierStable: Int = 0,
    val tierHeated: Int = 0
)

@Serializable
data class VoteSubmitRequestDto(
    val profileId: String,
    val socKey: String,
    val tier: ComfortTier,
    val vote: VoteChoice,
    val voterHash: String,
    val appVersion: String = "0.2.0"
)

@Serializable
data class PendingVoteEntry(
    val profileId: String,
    val socKey: String,
    val tier: ComfortTier,
    val vote: VoteChoice,
    val updatedAtEpochMs: Long
)

@Serializable
data class VoteDeleteItemDto(
    val profileId: String,
    val socKey: String,
    val tier: ComfortTier,
    val voterHash: String
)

@Serializable
data class VoteDeleteRequestDto(
    val entries: List<VoteDeleteItemDto>
)

@Serializable
data class VoteDeleteResponseDto(
    val status: String = "",
    val deletedCount: Int = 0
)

sealed interface VoteWithdrawOutcome {
    data class Deleted(val deletedCount: Int) : VoteWithdrawOutcome
    data object OfflineError : VoteWithdrawOutcome
}

enum class VoteDisplayScope {
    NO_VOTES_YET,
    EARLY_SAMPLES_SOC,
    EARLY_SAMPLES_TIER,
    SAME_SOC,
    SAME_TIER
}

data class CommunityConfidenceReport(
    val scope: VoteDisplayScope,
    val stableCount: Int,
    val heatedCount: Int,
    val totalCount: Int,
    val stablePercent: Int?,
    val shouldWarnThermal: Boolean,
    val bayesianStablePercent: Int? = stablePercent,
    val isBayesianBlended: Boolean = false
)

/**
 * Privacy-preserving hardware bucketer & one-way per-profile vote token generator.
 * Never reads or transmits AD_ID, ANDROID_ID, IMEI, or account identifiers.
 */
object DeviceVoteBucketer {
    private val NON_SLUG_REGEX = Regex("[^a-z0-9_-]+")
    private val MULTI_UNDERSCORE_REGEX = Regex("_+")

    fun resolveSocKey(
        hardware: HardwareScanResult,
        classification: DeviceClassification
    ): String {
        val matchedId = classification.matchedSoc?.id?.let(::sanitizeSlug)
        if (!matchedId.isNullOrEmpty() && matchedId.length >= 2) {
            return matchedId
        }

        val rawSoc = sanitizeSlug(hardware.soc.primaryCode)
        if (rawSoc.length >= 2) {
            return rawSoc
        }

        return classification.effectiveTier.name.lowercase(Locale.US)
    }

    fun sanitizeSlug(raw: String): String {
        val lowered = raw.trim().lowercase(Locale.US)
        if (lowered.isEmpty()) return ""
        val replaced = NON_SLUG_REGEX.replace(lowered, "_")
        val collapsed = MULTI_UNDERSCORE_REGEX.replace(replaced, "_")
        return collapsed.trim('_', '-').take(48)
    }

    fun computeVoterHash(
        localSalt: String,
        profileId: String,
        socKey: String
    ): String {
        val input = "$localSalt|$profileId|$socKey"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { byte ->
            "%02x".format(Locale.US, byte)
        }
    }

    fun voteEntryKey(profileId: String, socKey: String): String = "$profileId::$socKey"
}

/**
 * Evaluates community vote tallies honestly:
 * - Never displays a percentage below [MIN_PERCENT_SAMPLE] votes (no fake/exaggerated social proof).
 * - Prefers exact SoC matches when sample size is sufficient, otherwise falls back to Tier matches.
 * - Flags a thermal advisory when >= [THERMAL_WARN_MIN_SAMPLE] players voted and >= 40% reported heat.
 */
object CommunityConfidenceEvaluator {
    const val MIN_PERCENT_SAMPLE = 3
    const val BAYESIAN_TARGET_SAMPLE = 5
    const val THERMAL_WARN_MIN_SAMPLE = 5
    const val THERMAL_WARN_RATIO_PERCENT = 40
    const val BAYESIAN_PRIOR_WEIGHT = 5.0
    const val NEUTRAL_PRIOR_RATE = 0.75
    private const val TIER_SHRINK_WEIGHT = 2.0

    fun evaluate(summary: VoteSummaryDto): CommunityConfidenceReport {
        val socStable = summary.socStable.coerceAtLeast(0)
        val socHeated = summary.socHeated.coerceAtLeast(0)
        val socTotal = socStable + socHeated

        val tierStable = summary.tierStable.coerceAtLeast(0)
        val tierHeated = summary.tierHeated.coerceAtLeast(0)
        val tierTotal = tierStable + tierHeated

        val (scope, stable, heated) = when {
            socTotal >= MIN_PERCENT_SAMPLE -> Triple(VoteDisplayScope.SAME_SOC, socStable, socHeated)
            tierTotal >= MIN_PERCENT_SAMPLE -> Triple(VoteDisplayScope.SAME_TIER, tierStable, tierHeated)
            socTotal > 0 -> Triple(VoteDisplayScope.EARLY_SAMPLES_SOC, socStable, socHeated)
            tierTotal > 0 -> Triple(VoteDisplayScope.EARLY_SAMPLES_TIER, tierStable, tierHeated)
            else -> Triple(VoteDisplayScope.NO_VOTES_YET, 0, 0)
        }

        val total = stable + heated
        val stablePercent = if (total >= MIN_PERCENT_SAMPLE) {
            ((stable.toDouble() * 100.0) / total.toDouble()).roundToInt().coerceIn(0, 100)
        } else {
            null
        }

        val (bayesianStablePercent, isBayesianBlended) = when {
            socTotal == 0 && tierTotal == 0 -> null to false
            socTotal >= BAYESIAN_TARGET_SAMPLE -> {
                val empirical = ((socStable.toDouble() * 100.0) / socTotal.toDouble())
                    .roundToInt()
                    .coerceIn(0, 100)
                empirical to false
            }
            else -> {
                // Exclude this chip's own samples if the backend tier rollup already contains them.
                val otherTierTotal = (tierTotal - socTotal).coerceAtLeast(0)
                val otherTierStable = (tierStable - socStable).coerceAtLeast(0)
                val tierPriorRate = if (otherTierTotal > 0) {
                    (otherTierStable.toDouble() + TIER_SHRINK_WEIGHT * NEUTRAL_PRIOR_RATE) /
                        (otherTierTotal.toDouble() + TIER_SHRINK_WEIGHT)
                } else {
                    NEUTRAL_PRIOR_RATE
                }
                val blendedRate = (socStable.toDouble() + BAYESIAN_PRIOR_WEIGHT * tierPriorRate) /
                    (socTotal.toDouble() + BAYESIAN_PRIOR_WEIGHT)
                (blendedRate * 100.0).roundToInt().coerceIn(0, 100) to true
            }
        }

        val shouldWarnThermal = total >= THERMAL_WARN_MIN_SAMPLE &&
            (heated * 100) >= (total * THERMAL_WARN_RATIO_PERCENT)

        return CommunityConfidenceReport(
            scope = scope,
            stableCount = stable,
            heatedCount = heated,
            totalCount = total,
            stablePercent = stablePercent,
            shouldWarnThermal = shouldWarnThermal,
            bayesianStablePercent = bayesianStablePercent,
            isBayesianBlended = isBayesianBlended
        )
    }
}
