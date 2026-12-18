package com.huseyindev.framesafe.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Locale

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
    val en: String = "",
    val i18n: Map<String, String> = emptyMap()
) {
    fun hasContent(): Boolean =
        tr.isNotBlank() || en.isNotBlank() || i18n.values.any { it.isNotBlank() }

    fun resolve(languageCode: String): String =
        resolveLocalizedValue(languageCode, tr, en, i18n) { it.isNotBlank() }
}

@Serializable
data class LocalizedStringList(
    val tr: List<String> = emptyList(),
    val en: List<String> = emptyList(),
    val i18n: Map<String, List<String>> = emptyMap()
) {
    fun resolve(languageCode: String): List<String> =
        resolveLocalizedValue(languageCode, tr, en, i18n) { it.isNotEmpty() }
}

private fun <T> resolveLocalizedValue(
    languageCode: String,
    tr: T,
    en: T,
    i18n: Map<String, T>,
    isNonEmpty: (T) -> Boolean
): T {
    val fallback = if (isNonEmpty(en)) en else tr
    val normalized = languageCode.trim().replace('_', '-').lowercase(Locale.ROOT)
    if (normalized.isEmpty() || normalized.startsWith("en")) return fallback
    if (normalized.startsWith("tr")) return if (isNonEmpty(tr)) tr else en

    val candidateKeys = when {
        normalized == "id" || normalized == "in" ||
            normalized.startsWith("id-") || normalized.startsWith("in-") ->
            listOf("id", "in")
        normalized == "pt-br" || normalized == "pt-rbr" ||
            normalized == "pt" || normalized.startsWith("pt-") ->
            listOf("pt-BR", "pt")
        normalized == "es" || normalized.startsWith("es-") ->
            listOf("es")
        else -> listOf(normalized, normalized.substringBefore('-')).distinct()
    }

    for (key in candidateKeys) {
        val direct = i18n[key]
        if (direct != null && isNonEmpty(direct)) return direct
        val caseInsensitive = i18n.entries.firstOrNull {
            it.key.equals(key, ignoreCase = true) && isNonEmpty(it.value)
        }?.value
        if (caseInsensitive != null) return caseInsensitive
    }
    return fallback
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
