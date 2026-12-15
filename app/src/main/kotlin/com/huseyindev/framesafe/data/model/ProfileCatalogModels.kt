package com.huseyindev.framesafe.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Root catalog structure loaded from bundled `assets/profiles_v1.json`
 * or cached CDN updates.
 */
@Serializable
data class ProfileCatalog(
    val schemaVersion: Int,
    val catalogVersion: String,
    val games: List<GameCatalogEntry> = emptyList(),
    val socCatalog: List<SocCatalogEntry> = emptyList(),
    val deviceOverrides: List<DeviceOverride> = emptyList()
)

/**
 * Lightweight manifest used by the silent background CDN updater.
 */
@Serializable
data class CatalogManifest(
    val schemaVersion: Int,
    val catalogVersion: String,
    val profilesUrl: String,
    val sha256: String? = null
)

@Serializable
data class GameCatalogEntry(
    val id: String,
    val packageNames: List<String>,
    val title: String,
    val genre: String,
    val profilesByTier: Map<ComfortTier, Map<ComfortMode, GameComfortProfile>> = emptyMap()
)

@Serializable
enum class ComfortTier {
    @SerialName("TIER_S")
    TIER_S,

    @SerialName("TIER_A")
    TIER_A,

    @SerialName("TIER_B")
    TIER_B,

    @SerialName("TIER_C")
    TIER_C,

    @SerialName("TIER_D")
    TIER_D;

    /**
     * Steps down one performance tier (e.g. when RAM < 4.5 GB or thermal limits apply).
     */
    fun stepDown(): ComfortTier = when (this) {
        TIER_S -> TIER_A
        TIER_A -> TIER_B
        TIER_B -> TIER_C
        TIER_C -> TIER_D
        TIER_D -> TIER_D
    }
}

@Serializable
enum class ComfortMode {
    @SerialName("cool_battery")
    COOL_BATTERY,

    @SerialName("balanced")
    BALANCED,

    @SerialName("max_stable")
    MAX_STABLE
}

/**
 * Verified in-game recipe for a given game + tier + comfort mode.
 * `profileId` is stable across releases for v0.2.0 community voting linkage.
 */
@Serializable
data class GameComfortProfile(
    val profileId: String,
    val targetFps: Int,
    val summary: LocalizedText,
    val settings: List<SettingRecommendation> = emptyList(),
    val tips: LocalizedStringList = LocalizedStringList()
)

@Serializable
data class SettingRecommendation(
    val key: String,
    val label: LocalizedText,
    val value: LocalizedText,
    val reason: LocalizedText
)

@Serializable
data class LocalizedText(
    val tr: String = "",
    val en: String = ""
) {
    fun resolve(languageCode: String): String {
        val normalized = languageCode.lowercase()
        return when {
            normalized.startsWith("tr") -> tr.ifBlank { en }
            else -> en.ifBlank { tr }
        }
    }
}

@Serializable
data class LocalizedStringList(
    val tr: List<String> = emptyList(),
    val en: List<String> = emptyList()
) {
    fun resolve(languageCode: String): List<String> {
        val normalized = languageCode.lowercase()
        return when {
            normalized.startsWith("tr") -> tr.ifEmpty { en }
            else -> en.ifEmpty { tr }
        }
    }
}

@Serializable
data class SocCatalogEntry(
    val id: String,
    val displayName: String,
    val socModels: List<String> = emptyList(),
    val gpuPatterns: List<String> = emptyList(),
    val tier: ComfortTier
)

@Serializable
data class DeviceOverride(
    val manufacturer: String,
    val modelPatterns: List<String>,
    val forcedTier: ComfortTier,
    val thermalNote: LocalizedText? = null
)
