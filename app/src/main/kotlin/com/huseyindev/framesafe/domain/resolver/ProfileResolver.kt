package com.huseyindev.framesafe.domain.resolver

import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.ComfortTier
import com.huseyindev.framesafe.data.model.DeviceOverride
import com.huseyindev.framesafe.data.model.GameCatalogEntry
import com.huseyindev.framesafe.data.model.GameComfortProfile
import com.huseyindev.framesafe.data.model.LocalizedText
import com.huseyindev.framesafe.data.model.ProfileCatalog
import com.huseyindev.framesafe.data.model.SocCatalogEntry

enum class TierMatchSource {
    DEVICE_OVERRIDE,
    SOC_MODEL,
    GPU_PATTERN,
    FALLBACK
}

enum class RuntimeAdjustmentType {
    DEVICE_OVERRIDE_NOTE,
    RAM_TIER_STEP_DOWN,
    DISPLAY_HZ_FPS_CAP,
    THERMAL_ADVISORY
}

data class RuntimeAdjustment(
    val type: RuntimeAdjustmentType,
    val message: LocalizedText
)

data class DeviceClassification(
    val baseTier: ComfortTier,
    val effectiveTier: ComfortTier,
    val source: TierMatchSource,
    val matchedSoc: SocCatalogEntry?,
    val matchedOverride: DeviceOverride?,
    val wasTierSteppedDownForRam: Boolean
)

data class ResolvedGameProfile(
    val game: GameCatalogEntry,
    val requestedMode: ComfortMode,
    val recommendedMode: ComfortMode,
    val classification: DeviceClassification,
    val profile: GameComfortProfile,
    val effectiveTargetFps: Int,
    val isFpsCappedByDisplay: Boolean,
    val adjustments: List<RuntimeAdjustment>
)

/**
 * Deterministic 3-layer profile resolution engine:
 * 1. Device-specific override (`manufacturer`/`brand` + `model`/`deviceCodeName`)
 * 2. SoC catalog match (`socModels` exact/token match, then `gpuPatterns` match, else safe fallback)
 * 3. Runtime constraints (RAM < 4.5 GB tier step-down, panel Hz FPS cap, thermal advisory)
 */
class ProfileResolver {

    fun classifyDevice(
        catalog: ProfileCatalog,
        hardware: HardwareScanResult
    ): DeviceClassification {
        val matchedOverride = findDeviceOverride(catalog.deviceOverrides, hardware)
        val (matchedSoc, socSource) = findSocEntry(catalog.socCatalog, hardware)

        val (baseTier, source) = when {
            matchedOverride != null -> matchedOverride.forcedTier to TierMatchSource.DEVICE_OVERRIDE
            matchedSoc != null -> matchedSoc.tier to socSource
            else -> DEFAULT_FALLBACK_TIER to TierMatchSource.FALLBACK
        }

        val effectiveTier = if (hardware.memory.isConstrainedRam) {
            baseTier.stepDown()
        } else {
            baseTier
        }

        return DeviceClassification(
            baseTier = baseTier,
            effectiveTier = effectiveTier,
            source = source,
            matchedSoc = matchedSoc,
            matchedOverride = matchedOverride,
            wasTierSteppedDownForRam = effectiveTier != baseTier
        )
    }

    fun resolveForGame(
        catalog: ProfileCatalog,
        game: GameCatalogEntry,
        hardware: HardwareScanResult,
        mode: ComfortMode = ComfortMode.BALANCED
    ): ResolvedGameProfile? {
        val classification = classifyDevice(catalog, hardware)
        val rawProfile = selectProfile(game, classification.effectiveTier, mode) ?: return null

        val adjustments = mutableListOf<RuntimeAdjustment>()

        classification.matchedOverride?.thermalNote?.let { note ->
            if (note.hasContent()) {
                adjustments += RuntimeAdjustment(
                    type = RuntimeAdjustmentType.DEVICE_OVERRIDE_NOTE,
                    message = note
                )
            }
        }

        if (hardware.memory.isConstrainedRam) {
            val ramNote = if (classification.wasTierSteppedDownForRam) {
                LocalizedText(
                    tr = "4.5 GB altı RAM nedeniyle doku ve efekt kademesi bir seviye düşürüldü.",
                    en = "Texture and effect tier stepped down by one level due to RAM under 4.5 GB.",
                    i18n = mapOf(
                        "id" to "Tingkat tekstur dan efek diturunkan satu level karena RAM di bawah 4.5 GB.",
                        "pt-BR" to "Nível de textura e efeitos reduzido em um degrau por causa da RAM abaixo de 4,5 GB.",
                        "es" to "El nivel de texturas y efectos bajó un escalón por tener menos de 4,5 GB de RAM."
                    )
                )
            } else {
                LocalizedText(
                    tr = "4.5 GB altı RAM tespit edildi; doku kalitesini düşük tutmanız önerilir.",
                    en = "RAM under 4.5 GB detected; keeping texture quality low is recommended.",
                    i18n = mapOf(
                        "id" to "RAM di bawah 4.5 GB terdeteksi; disarankan menjaga kualitas tekstur tetap rendah.",
                        "pt-BR" to "RAM abaixo de 4,5 GB detectada; recomendamos manter a qualidade das texturas baixa.",
                        "es" to "Se detectó menos de 4,5 GB de RAM; se recomienda mantener la calidad de texturas baja."
                    )
                )
            }
            adjustments += RuntimeAdjustment(
                type = RuntimeAdjustmentType.RAM_TIER_STEP_DOWN,
                message = ramNote
            )
        }

        val panelCapHz = resolveMaxPanelHz(hardware)
        val isFpsCapped = panelCapHz > 0 && rawProfile.targetFps > panelCapHz
        val effectiveTargetFps = if (isFpsCapped) panelCapHz else rawProfile.targetFps

        if (isFpsCapped) {
            adjustments += RuntimeAdjustment(
                type = RuntimeAdjustmentType.DISPLAY_HZ_FPS_CAP,
                message = LocalizedText(
                    tr = "Ekran yenileme hızı ${panelCapHz} Hz olduğu için hedef FPS ${panelCapHz} ile sınırlandı.",
                    en = "Target FPS capped at ${panelCapHz} to match the ${panelCapHz} Hz display panel.",
                    i18n = mapOf(
                        "id" to "Target FPS dibatasi di ${panelCapHz} agar sesuai dengan layar ${panelCapHz} Hz.",
                        "pt-BR" to "FPS alvo limitado a ${panelCapHz} para acompanhar a tela de ${panelCapHz} Hz.",
                        "es" to "El objetivo de FPS se limitó a ${panelCapHz} para igualar la pantalla de ${panelCapHz} Hz."
                    )
                )
            )
        }

        val recommendCool = hardware.preFlight.recommendCoolMode || hardware.preFlight.hasHeatWarning
        if (recommendCool) {
            adjustments += RuntimeAdjustment(
                type = RuntimeAdjustmentType.THERMAL_ADVISORY,
                message = LocalizedText(
                    tr = "Cihaz şu an sıcak veya termal baskı altında; Serin & Uzun Pil modu önerilir.",
                    en = "Device is currently warm or under thermal pressure; Cool & Battery mode is recommended.",
                    i18n = mapOf(
                        "id" to "Perangkat sedang hangat atau tertekan panas; mode Sejuk & Hemat Baterai disarankan.",
                        "pt-BR" to "O aparelho está quente ou sob carga térmica; recomendamos o modo Frio & Bateria.",
                        "es" to "El dispositivo está caliente o bajo presión térmica; se recomienda el modo Fresco y Batería."
                    )
                )
            )
        }

        val recommendedMode = if (recommendCool) {
            ComfortMode.COOL_BATTERY
        } else {
            ComfortMode.BALANCED
        }

        return ResolvedGameProfile(
            game = game,
            requestedMode = mode,
            recommendedMode = recommendedMode,
            classification = classification,
            profile = rawProfile,
            effectiveTargetFps = effectiveTargetFps,
            isFpsCappedByDisplay = isFpsCapped,
            adjustments = adjustments
        )
    }

    fun resolveForGameId(
        catalog: ProfileCatalog,
        gameId: String,
        hardware: HardwareScanResult,
        mode: ComfortMode = ComfortMode.BALANCED
    ): ResolvedGameProfile? {
        val game = catalog.games.firstOrNull { it.id.equals(gameId, ignoreCase = true) }
            ?: return null
        return resolveForGame(catalog, game, hardware, mode)
    }

    fun resolveAllGames(
        catalog: ProfileCatalog,
        hardware: HardwareScanResult,
        mode: ComfortMode = ComfortMode.BALANCED
    ): List<ResolvedGameProfile> {
        return catalog.games.mapNotNull { game ->
            resolveForGame(catalog, game, hardware, mode)
        }
    }

    private fun findDeviceOverride(
        overrides: List<DeviceOverride>,
        hardware: HardwareScanResult
    ): DeviceOverride? {
        val mfg = hardware.identity.manufacturer.trim()
        val brand = hardware.identity.brand.trim()
        val candidates = listOf(
            hardware.identity.model.trim(),
            hardware.identity.deviceCodeName.trim(),
            hardware.identity.displayTitle.trim()
        ).filter { it.isNotEmpty() }

        if (candidates.isEmpty()) return null

        var bestMatch: DeviceOverride? = null
        var bestPatternLength = -1

        for (override in overrides) {
            val targetMfg = override.manufacturer.trim()
            val mfgMatches = targetMfg.equals(mfg, ignoreCase = true) ||
                targetMfg.equals(brand, ignoreCase = true)
            if (!mfgMatches) continue

            for (rawPattern in override.modelPatterns) {
                val pattern = rawPattern.trim()
                if (pattern.isEmpty()) continue
                val matched = candidates.any { candidate ->
                    candidate.equals(pattern, ignoreCase = true) ||
                        candidate.contains(pattern, ignoreCase = true)
                }
                if (matched && pattern.length > bestPatternLength) {
                    bestMatch = override
                    bestPatternLength = pattern.length
                }
            }
        }

        return bestMatch
    }

    private fun findSocEntry(
        socCatalog: List<SocCatalogEntry>,
        hardware: HardwareScanResult
    ): Pair<SocCatalogEntry?, TierMatchSource> {
        val socCandidates = listOf(
            hardware.soc.primaryCode,
            hardware.soc.cpuInfoHardware,
            hardware.soc.hardwareFallback,
            hardware.soc.boardFallback
        ).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

        // 2a: Exact match on socModels
        for (candidate in socCandidates) {
            val exact = socCatalog.firstOrNull { entry ->
                entry.socModels.any { it.trim().equals(candidate, ignoreCase = true) }
            }
            if (exact != null) return exact to TierMatchSource.SOC_MODEL
        }

        // 2b: Longest token/prefix/substring match on socModels (handles variants like "MT6897V/ZA" or "Qualcomm SM8550")
        var bestSocEntry: SocCatalogEntry? = null
        var bestSocScore = -1
        for (entry in socCatalog) {
            for (rawModel in entry.socModels) {
                val model = rawModel.trim()
                if (model.length < MIN_SOC_PATTERN_LENGTH) continue
                val matched = socCandidates.any { candidate ->
                    matchesSocToken(candidate, model)
                }
                if (matched && model.length > bestSocScore) {
                    bestSocEntry = entry
                    bestSocScore = model.length
                }
            }
        }
        if (bestSocEntry != null) return bestSocEntry to TierMatchSource.SOC_MODEL

        // 2c: Fallback to GPU renderer pattern match (longest match wins)
        val gpuRenderer = hardware.gpu.renderer.trim()
        if (gpuRenderer.isNotEmpty()) {
            var bestGpuEntry: SocCatalogEntry? = null
            var bestGpuScore = -1
            for (entry in socCatalog) {
                for (rawPattern in entry.gpuPatterns) {
                    val pattern = rawPattern.trim()
                    if (pattern.isEmpty()) continue
                    if (gpuRenderer.contains(pattern, ignoreCase = true) && pattern.length > bestGpuScore) {
                        bestGpuEntry = entry
                        bestGpuScore = pattern.length
                    }
                }
            }
            if (bestGpuEntry != null) return bestGpuEntry to TierMatchSource.GPU_PATTERN
        }

        return null to TierMatchSource.FALLBACK
    }

    private fun matchesSocToken(candidate: String, pattern: String): Boolean {
        val candLower = candidate.lowercase()
        val patLower = pattern.lowercase()
        val idx = candLower.indexOf(patLower)
        if (idx < 0) return false

        val beforeOk = idx == 0 || !candLower[idx - 1].isLetterOrDigit()
        val endIdx = idx + patLower.length
        // Allow suffix characters like "SM8650-AB", "MT6897V/ZA", or end-of-string,
        // but prevent a shorter numeric model (e.g. "MT6769") from matching a different digit sequence ("MT67690").
        val afterOk = endIdx == candLower.length || !candLower[endIdx].isDigit()
        return beforeOk && afterOk
    }

    private fun selectProfile(
        game: GameCatalogEntry,
        tier: ComfortTier,
        mode: ComfortMode
    ): GameComfortProfile? {
        if (game.profilesByTier.isEmpty()) return null

        val tierOrder = buildTierFallbackOrder(tier)
        for (candidateTier in tierOrder) {
            val modeMap = game.profilesByTier[candidateTier] ?: continue
            modeMap[mode]?.let { return it }
            modeMap[ComfortMode.BALANCED]?.let { return it }
            modeMap.values.firstOrNull()?.let { return it }
        }
        return null
    }

    private fun buildTierFallbackOrder(start: ComfortTier): List<ComfortTier> {
        val all = listOf(
            ComfortTier.TIER_S,
            ComfortTier.TIER_A,
            ComfortTier.TIER_B,
            ComfortTier.TIER_C,
            ComfortTier.TIER_D
        )
        val idx = all.indexOf(start)
        val lower = all.subList(idx, all.size)
        val higher = all.subList(0, idx).reversed()
        return lower + higher
    }

    private fun resolveMaxPanelHz(hardware: HardwareScanResult): Int {
        val maxSupported = hardware.display.supportedRefreshRatesHz.maxOrNull() ?: 0
        return maxOf(maxSupported, hardware.display.currentRefreshRateHz)
    }

    companion object {
        private val DEFAULT_FALLBACK_TIER = ComfortTier.TIER_C
        private const val MIN_SOC_PATTERN_LENGTH = 4
    }
}
