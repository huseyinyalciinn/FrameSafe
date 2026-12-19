import Foundation

public enum TierMatchSource: String, Codable, Equatable, Sendable {
    case deviceOverride = "DEVICE_OVERRIDE"
    case socModel = "SOC_MODEL"
    case gpuPattern = "GPU_PATTERN"
    case appleDatabase = "APPLE_DATABASE"
    case fallback = "FALLBACK"
}

public enum RuntimeAdjustmentType: String, Codable, Equatable, Sendable {
    case deviceOverrideNote = "DEVICE_OVERRIDE_NOTE"
    case ramTierStepDown = "RAM_TIER_STEP_DOWN"
    case displayHzFpsCap = "DISPLAY_HZ_FPS_CAP"
    case lowPowerModeCap = "LOW_POWER_MODE_CAP"
    case thermalAdvisory = "THERMAL_ADVISORY"
}

public struct RuntimeAdjustment: Equatable, Sendable {
    public let type: RuntimeAdjustmentType
    public let message: LocalizedText

    public init(type: RuntimeAdjustmentType, message: LocalizedText) {
        self.type = type
        self.message = message
    }
}

public struct DeviceClassification: Equatable, Sendable {
    public let baseTier: ComfortTier
    public let effectiveTier: ComfortTier
    public let source: TierMatchSource
    public let matchedSoc: SocCatalogEntry?
    public let matchedOverride: DeviceOverride?
    public let wasTierSteppedDownForRam: Bool

    public init(
        baseTier: ComfortTier,
        effectiveTier: ComfortTier,
        source: TierMatchSource,
        matchedSoc: SocCatalogEntry?,
        matchedOverride: DeviceOverride?,
        wasTierSteppedDownForRam: Bool
    ) {
        self.baseTier = baseTier
        self.effectiveTier = effectiveTier
        self.source = source
        self.matchedSoc = matchedSoc
        self.matchedOverride = matchedOverride
        self.wasTierSteppedDownForRam = wasTierSteppedDownForRam
    }
}

public struct ResolvedGameProfile: Equatable, Sendable {
    public let game: GameCatalogEntry
    public let requestedMode: ComfortMode
    public let recommendedMode: ComfortMode
    public let classification: DeviceClassification
    public let profile: GameComfortProfile
    public let effectiveTargetFps: Int
    public let isFpsCappedByDisplay: Bool
    public let adjustments: [RuntimeAdjustment]

    public init(
        game: GameCatalogEntry,
        requestedMode: ComfortMode,
        recommendedMode: ComfortMode,
        classification: DeviceClassification,
        profile: GameComfortProfile,
        effectiveTargetFps: Int,
        isFpsCappedByDisplay: Bool,
        adjustments: [RuntimeAdjustment]
    ) {
        self.game = game
        self.requestedMode = requestedMode
        self.recommendedMode = recommendedMode
        self.classification = classification
        self.profile = profile
        self.effectiveTargetFps = effectiveTargetFps
        self.isFpsCappedByDisplay = isFpsCappedByDisplay
        self.adjustments = adjustments
    }
}

public struct ProfileResolver: Sendable {
    public init() {}

    public func classifyDevice(
        catalog: ProfileCatalog,
        hardware: AppleHardwareSnapshot
    ) -> DeviceClassification {
        let matchedOverride = findDeviceOverride(catalog.deviceOverrides, hardware: hardware)
        let (matchedSoc, socSource) = findSocEntry(catalog.socCatalog, hardware: hardware)

        let baseTier: ComfortTier
        let source: TierMatchSource
        if let ov = matchedOverride {
            baseTier = ov.forcedTier
            source = .deviceOverride
        } else if let soc = matchedSoc {
            baseTier = soc.tier
            source = socSource
        } else if let spec = AppleChipDatabase.lookup(machineIdentifier: hardware.machineIdentifier) {
            baseTier = spec.defaultTier
            source = .appleDatabase
        } else {
            baseTier = .tierB
            source = .fallback
        }

        let effectiveTier = hardware.isConstrainedRam ? baseTier.stepDown() : baseTier
        return DeviceClassification(
            baseTier: baseTier,
            effectiveTier: effectiveTier,
            source: source,
            matchedSoc: matchedSoc,
            matchedOverride: matchedOverride,
            wasTierSteppedDownForRam: effectiveTier != baseTier
        )
    }

    public func resolveForGame(
        catalog: ProfileCatalog,
        game: GameCatalogEntry,
        hardware: AppleHardwareSnapshot,
        mode: ComfortMode = .balanced
    ) -> ResolvedGameProfile? {
        let classification = classifyDevice(catalog: catalog, hardware: hardware)
        guard let rawProfile = selectProfile(game: game, tier: classification.effectiveTier, mode: mode) else {
            return nil
        }

        var adjustments: [RuntimeAdjustment] = []

        if let note = classification.matchedOverride?.thermalNote, note.hasContent {
            adjustments.append(RuntimeAdjustment(type: .deviceOverrideNote, message: note))
        }

        if hardware.isConstrainedRam {
            let ramMsg = LocalizedText(
                tr: "4.5 GB altı RAM nedeniyle doku ve efekt kademesi bir seviye düşürüldü.",
                en: "Texture and effect tier stepped down by one level due to RAM under 4.5 GB.",
                i18n: [
                    "id": "Tingkat tekstur dan efek diturunkan satu level karena RAM di bawah 4.5 GB.",
                    "pt-BR": "Nível de textura e efeitos reduzido em um degrau por causa da RAM abaixo de 4,5 GB.",
                    "es": "El nivel de texturas y efectos bajó un escalón por tener menos de 4,5 GB de RAM.",
                ]
            )
            adjustments.append(RuntimeAdjustment(type: .ramTierStepDown, message: ramMsg))
        }

        let panelCapHz = hardware.effectiveRefreshHz
        let isCapped = panelCapHz > 0 && rawProfile.targetFps > panelCapHz
        let effectiveFps = isCapped ? panelCapHz : rawProfile.targetFps

        if hardware.isProMotionCappedByLowPowerMode {
            let lpmMsg = LocalizedText(
                tr: "Düşük Güç Modu açık olduğu için 120 Hz ProMotion ekran şu an 60 Hz ile sınırlı.",
                en: "Low Power Mode is on, capping your 120 Hz ProMotion display to 60 Hz.",
                i18n: [
                    "id": "Mode Daya Rendah aktif sehingga layar ProMotion 120 Hz dibatasi di 60 Hz.",
                    "pt-BR": "O Modo Pouca Energia está ativo e limita sua tela ProMotion 120 Hz a 60 Hz.",
                    "es": "El modo Ahorrar batería está activo y limita tu pantalla ProMotion 120 Hz a 60 Hz.",
                ]
            )
            adjustments.append(RuntimeAdjustment(type: .lowPowerModeCap, message: lpmMsg))
        } else if isCapped {
            let capMsg = LocalizedText(
                tr: "Ekran yenileme hızı \(panelCapHz) Hz olduğu için hedef FPS \(panelCapHz) ile sınırlandı.",
                en: "Target FPS capped at \(panelCapHz) to match the \(panelCapHz) Hz display panel.",
                i18n: [
                    "id": "Target FPS dibatasi di \(panelCapHz) agar sesuai dengan layar \(panelCapHz) Hz.",
                    "pt-BR": "FPS alvo limitado a \(panelCapHz) para acompanhar a tela de \(panelCapHz) Hz.",
                    "es": "El objetivo de FPS se limitó a \(panelCapHz) para igualar la pantalla de \(panelCapHz) Hz.",
                ]
            )
            adjustments.append(RuntimeAdjustment(type: .displayHzFpsCap, message: capMsg))
        }

        let recommendCool = hardware.thermalLevel.isElevated
        if recommendCool {
            let thermalMsg = LocalizedText(
                tr: "Cihaz şu an termal baskı altında; Serin & Uzun Pil modu önerilir.",
                en: "Device is under thermal pressure; Cool & Battery mode is recommended.",
                i18n: [
                    "id": "Perangkat sedang tertekan panas; mode Sejuk & Hemat Baterai disarankan.",
                    "pt-BR": "O aparelho está sob carga térmica; recomendamos o modo Frio & Bateria.",
                    "es": "El dispositivo está bajo presión térmica; se recomienda el modo Fresco y Batería.",
                ]
            )
            adjustments.append(RuntimeAdjustment(type: .thermalAdvisory, message: thermalMsg))
        }

        return ResolvedGameProfile(
            game: game,
            requestedMode: mode,
            recommendedMode: recommendCool ? .coolBattery : .balanced,
            classification: classification,
            profile: rawProfile,
            effectiveTargetFps: effectiveFps,
            isFpsCappedByDisplay: isCapped,
            adjustments: adjustments
        )
    }

    public func resolveForGameId(
        catalog: ProfileCatalog,
        gameId: String,
        hardware: AppleHardwareSnapshot,
        mode: ComfortMode = .balanced
    ) -> ResolvedGameProfile? {
        guard let game = catalog.games.first(where: { $0.id.caseInsensitiveCompare(gameId) == .orderedSame }) else {
            return nil
        }
        return resolveForGame(catalog: catalog, game: game, hardware: hardware, mode: mode)
    }

    public func resolveAllGames(
        catalog: ProfileCatalog,
        hardware: AppleHardwareSnapshot,
        mode: ComfortMode = .balanced
    ) -> [ResolvedGameProfile] {
        catalog.games.compactMap { resolveForGame(catalog: catalog, game: $0, hardware: hardware, mode: mode) }
    }

    private func findDeviceOverride(
        _ overrides: [DeviceOverride],
        hardware: AppleHardwareSnapshot
    ) -> DeviceOverride? {
        let candidates = [hardware.machineIdentifier, hardware.marketingName]
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
        var best: DeviceOverride?
        var bestLen = -1
        for ov in overrides {
            guard ov.manufacturer.caseInsensitiveCompare("apple") == .orderedSame else { continue }
            for pat in ov.modelPatterns {
                let trimmed = pat.trimmingCharacters(in: .whitespacesAndNewlines)
                guard !trimmed.isEmpty else { continue }
                let matched = candidates.contains {
                    $0.caseInsensitiveCompare(trimmed) == .orderedSame ||
                    $0.localizedCaseInsensitiveContains(trimmed)
                }
                if matched && trimmed.count > bestLen {
                    best = ov
                    bestLen = trimmed.count
                }
            }
        }
        return best
    }

    private func findSocEntry(
        _ socCatalog: [SocCatalogEntry],
        hardware: AppleHardwareSnapshot
    ) -> (SocCatalogEntry?, TierMatchSource) {
        let candidates = [hardware.machineIdentifier, hardware.chipDisplayName, hardware.chipId]
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }

        for cand in candidates {
            if let exact = socCatalog.first(where: { entry in
                entry.id.caseInsensitiveCompare(cand) == .orderedSame ||
                entry.socModels.contains { $0.caseInsensitiveCompare(cand) == .orderedSame }
            }) {
                return (exact, .socModel)
            }
        }

        let gpu = hardware.gpuName.trimmingCharacters(in: .whitespacesAndNewlines)
        if !gpu.isEmpty {
            var bestGpu: SocCatalogEntry?
            var bestLen = -1
            for entry in socCatalog {
                for pat in entry.gpuPatterns where !pat.isEmpty {
                    if gpu.localizedCaseInsensitiveContains(pat) && pat.count > bestLen {
                        bestGpu = entry
                        bestLen = pat.count
                    }
                }
            }
            if let bestGpu {
                return (bestGpu, .gpuPattern)
            }
        }

        return (nil, .fallback)
    }

    private func selectProfile(
        game: GameCatalogEntry,
        tier: ComfortTier,
        mode: ComfortMode
    ) -> GameComfortProfile? {
        let all: [ComfortTier] = [.tierS, .tierA, .tierB, .tierC, .tierD]
        let idx = all.firstIndex(of: tier) ?? 2
        let order = Array(all[idx...]) + Array(all[..<idx].reversed())
        for candidateTier in order {
            guard let modeMap = game.profilesByTier[candidateTier.rawValue] else { continue }
            if let exact = modeMap[mode.rawValue] { return exact }
            if let balanced = modeMap[ComfortMode.balanced.rawValue] { return balanced }
            if let first = modeMap.values.first { return first }
        }
        return nil
    }
}
