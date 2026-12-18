package com.huseyindev.framesafe.domain.resolver

import com.huseyindev.framesafe.data.hardware.BatterySnapshot
import com.huseyindev.framesafe.data.hardware.DeviceIdentity
import com.huseyindev.framesafe.data.hardware.DisplaySnapshot
import com.huseyindev.framesafe.data.hardware.GpuInfo
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.hardware.MemorySnapshot
import com.huseyindev.framesafe.data.hardware.PreFlightAssessment
import com.huseyindev.framesafe.data.hardware.SocDetectionSource
import com.huseyindev.framesafe.data.hardware.SocInfo
import com.huseyindev.framesafe.data.hardware.ThermalSeverity
import com.huseyindev.framesafe.data.hardware.ThermalSnapshot
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.ComfortTier
import com.huseyindev.framesafe.data.model.DeviceOverride
import com.huseyindev.framesafe.data.model.GameCatalogEntry
import com.huseyindev.framesafe.data.model.GameComfortProfile
import com.huseyindev.framesafe.data.model.LocalizedStringList
import com.huseyindev.framesafe.data.model.LocalizedText
import com.huseyindev.framesafe.data.model.ProfileCatalog
import com.huseyindev.framesafe.data.model.SettingRecommendation
import com.huseyindev.framesafe.data.model.SocCatalogEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileResolverTest {

    private val resolver = ProfileResolver()

    @Test
    fun `layer 1 device override takes precedence over SoC tier while keeping matchedSoc`() {
        val catalog = sampleCatalog()
        val hw = sampleHardware(
            manufacturer = "Xiaomi",
            brand = "POCO",
            model = "2311DRK48G",
            socPrimary = "SM8650",
            gpuRenderer = "Adreno (TM) 750",
            ramGb = 12f,
            maxHz = 120
        )

        val resolved = resolver.resolveForGameId(catalog, "pubg_mobile", hw, ComfortMode.BALANCED)
        assertNotNull(resolved)
        resolved!!

        assertEquals(TierMatchSource.DEVICE_OVERRIDE, resolved.classification.source)
        assertEquals(ComfortTier.TIER_A, resolved.classification.baseTier)
        assertEquals(ComfortTier.TIER_A, resolved.classification.effectiveTier)
        assertEquals("sd_8_gen_3", resolved.classification.matchedSoc?.id)
        assertTrue(resolved.adjustments.any { it.type == RuntimeAdjustmentType.DEVICE_OVERRIDE_NOTE })
    }

    @Test
    fun `layer 2 matches SoC by exact code and token variant without numeric false positives`() {
        val catalog = sampleCatalog()

        val exactHw = sampleHardware(socPrimary = "MT6897")
        val exactClass = resolver.classifyDevice(catalog, exactHw)
        assertEquals(TierMatchSource.SOC_MODEL, exactClass.source)
        assertEquals(ComfortTier.TIER_A, exactClass.effectiveTier)
        assertEquals("dimensity_8300_ultra", exactClass.matchedSoc?.id)

        val variantHw = sampleHardware(socPrimary = "MT6897V/ZA")
        val variantClass = resolver.classifyDevice(catalog, variantHw)
        assertEquals(TierMatchSource.SOC_MODEL, variantClass.source)
        assertEquals("dimensity_8300_ultra", variantClass.matchedSoc?.id)

        val falsePositiveHw = sampleHardware(socPrimary = "MT67690", gpuRenderer = "Unknown GPU")
        val falsePositiveClass = resolver.classifyDevice(catalog, falsePositiveHw)
        assertEquals(TierMatchSource.FALLBACK, falsePositiveClass.source)
        assertNull(falsePositiveClass.matchedSoc)
    }

    @Test
    fun `layer 2 falls back to GPU renderer pattern when SoC model is unavailable`() {
        val catalog = sampleCatalog()
        val hw = sampleHardware(
            socPrimary = "",
            gpuRenderer = "Adreno (TM) 750"
        )

        val classification = resolver.classifyDevice(catalog, hw)
        assertEquals(TierMatchSource.GPU_PATTERN, classification.source)
        assertEquals(ComfortTier.TIER_S, classification.effectiveTier)
        assertEquals("sd_8_gen_3", classification.matchedSoc?.id)
    }

    @Test
    fun `layer 2 falls back safely to TIER_C when both SoC and GPU are unknown`() {
        val catalog = sampleCatalog()
        val hw = sampleHardware(
            socPrimary = "MysteryChip9000",
            gpuRenderer = "MysteryGPU",
            ramGb = 8f
        )

        val classification = resolver.classifyDevice(catalog, hw)
        assertEquals(TierMatchSource.FALLBACK, classification.source)
        assertEquals(ComfortTier.TIER_C, classification.effectiveTier)
        assertNull(classification.matchedSoc)
    }

    @Test
    fun `layer 3 steps down tier by one when RAM is under 4_5 GB`() {
        val catalog = sampleCatalog()
        val hw = sampleHardware(
            socPrimary = "MT6897",
            ramGb = 4.0f
        )

        val resolved = resolver.resolveForGameId(catalog, "pubg_mobile", hw, ComfortMode.BALANCED)
        assertNotNull(resolved)
        resolved!!

        assertEquals(ComfortTier.TIER_A, resolved.classification.baseTier)
        assertEquals(ComfortTier.TIER_B, resolved.classification.effectiveTier)
        assertTrue(resolved.classification.wasTierSteppedDownForRam)
        assertTrue(resolved.adjustments.any { it.type == RuntimeAdjustmentType.RAM_TIER_STEP_DOWN })
    }

    @Test
    fun `layer 3 caps target FPS to panel refresh rate when display Hz is lower`() {
        val catalog = sampleCatalog()
        val hw = sampleHardware(
            socPrimary = "SM8650",
            ramGb = 12f,
            currentHz = 60,
            maxHz = 60
        )

        val resolved = resolver.resolveForGameId(catalog, "pubg_mobile", hw, ComfortMode.MAX_STABLE)
        assertNotNull(resolved)
        resolved!!

        assertEquals(120, resolved.profile.targetFps)
        assertEquals(60, resolved.effectiveTargetFps)
        assertTrue(resolved.isFpsCappedByDisplay)
        assertTrue(resolved.adjustments.any { it.type == RuntimeAdjustmentType.DISPLAY_HZ_FPS_CAP })
    }

    @Test
    fun `layer 3 respects supported 120Hz panel even when currently running at 60Hz`() {
        val catalog = sampleCatalog()
        val hw = sampleHardware(
            socPrimary = "SM8650",
            ramGb = 12f,
            currentHz = 60,
            maxHz = 120
        )

        val resolved = resolver.resolveForGameId(catalog, "pubg_mobile", hw, ComfortMode.MAX_STABLE)
        assertNotNull(resolved)
        resolved!!

        assertEquals(120, resolved.effectiveTargetFps)
        assertFalse(resolved.isFpsCappedByDisplay)
    }

    @Test
    fun `layer 3 recommends COOL_BATTERY mode and emits thermal advisory when device is hot`() {
        val catalog = sampleCatalog()
        val hw = sampleHardware(
            socPrimary = "SM8650",
            batteryTempC = 41.2f,
            thermalSeverity = ThermalSeverity.MODERATE,
            hasHeatWarning = true,
            recommendCoolMode = true
        )

        val resolved = resolver.resolveForGameId(catalog, "pubg_mobile", hw, ComfortMode.BALANCED)
        assertNotNull(resolved)
        resolved!!

        assertEquals(ComfortMode.COOL_BATTERY, resolved.recommendedMode)
        assertTrue(resolved.adjustments.any { it.type == RuntimeAdjustmentType.THERMAL_ADVISORY })
    }

    @Test
    fun `gracefully falls back to nearest available tier if game lacks exact tier`() {
        val sparseGame = GameCatalogEntry(
            id = "sparse_game",
            packageNames = listOf("com.example.sparse"),
            title = "Sparse Game",
            genre = "Test",
            profilesByTier = mapOf(
                ComfortTier.TIER_C to mapOf(
                    ComfortMode.BALANCED to stubProfile("sparse_c_bal", 40)
                )
            )
        )
        val catalog = sampleCatalog().copy(games = listOf(sparseGame))
        val hw = sampleHardware(socPrimary = "SM8650")

        val resolved = resolver.resolveForGame(catalog, sparseGame, hw, ComfortMode.MAX_STABLE)
        assertNotNull(resolved)
        assertEquals("sparse_c_bal", resolved!!.profile.profileId)
    }

    @Test
    fun `resolveAllGames returns resolved entries for all games in catalog`() {
        val catalog = sampleCatalog()
        val hw = sampleHardware(socPrimary = "SM8650")

        val results = resolver.resolveAllGames(catalog, hw, ComfortMode.BALANCED)
        assertEquals(catalog.games.size, results.size)
        assertEquals("pubg_mobile", results.first().game.id)
    }

    @Test
    fun `runtime adjustments resolve cleanly across all 5 languages`() {
        val catalog = sampleCatalog()
        val hw = sampleHardware(
            socPrimary = "SM8650",
            ramGb = 4.0f,
            currentHz = 60,
            maxHz = 60,
            batteryTempC = 41.0f,
            thermalSeverity = ThermalSeverity.MODERATE,
            hasHeatWarning = true,
            recommendCoolMode = true
        )

        val resolved = resolver.resolveForGameId(catalog, "pubg_mobile", hw, ComfortMode.MAX_STABLE)!!
        val ramAdj = resolved.adjustments.first { it.type == RuntimeAdjustmentType.RAM_TIER_STEP_DOWN }.message
        val hzAdj = resolved.adjustments.first { it.type == RuntimeAdjustmentType.DISPLAY_HZ_FPS_CAP }.message
        val thermalAdj = resolved.adjustments.first { it.type == RuntimeAdjustmentType.THERMAL_ADVISORY }.message

        for (msg in listOf(ramAdj, hzAdj, thermalAdj)) {
            val enText = msg.resolve("en")
            val trText = msg.resolve("tr")
            val idText = msg.resolve("id")
            val ptText = msg.resolve("pt-BR")
            val esText = msg.resolve("es")
            assertTrue(trText.isNotBlank() && trText != enText)
            assertTrue(idText.isNotBlank() && idText != enText)
            assertTrue(ptText.isNotBlank() && ptText != enText)
            assertTrue(esText.isNotBlank() && esText != enText)
        }
    }

    private fun sampleCatalog(): ProfileCatalog {
        val pubgProfiles = mapOf(
            ComfortTier.TIER_S to mapOf(
                ComfortMode.COOL_BATTERY to stubProfile("pubg_s_cool", 60),
                ComfortMode.BALANCED to stubProfile("pubg_s_bal", 90),
                ComfortMode.MAX_STABLE to stubProfile("pubg_s_max", 120)
            ),
            ComfortTier.TIER_A to mapOf(
                ComfortMode.COOL_BATTERY to stubProfile("pubg_a_cool", 60),
                ComfortMode.BALANCED to stubProfile("pubg_a_bal", 60),
                ComfortMode.MAX_STABLE to stubProfile("pubg_a_max", 90)
            ),
            ComfortTier.TIER_B to mapOf(
                ComfortMode.COOL_BATTERY to stubProfile("pubg_b_cool", 40),
                ComfortMode.BALANCED to stubProfile("pubg_b_bal", 60),
                ComfortMode.MAX_STABLE to stubProfile("pubg_b_max", 60)
            ),
            ComfortTier.TIER_C to mapOf(
                ComfortMode.COOL_BATTERY to stubProfile("pubg_c_cool", 30),
                ComfortMode.BALANCED to stubProfile("pubg_c_bal", 40),
                ComfortMode.MAX_STABLE to stubProfile("pubg_c_max", 60)
            ),
            ComfortTier.TIER_D to mapOf(
                ComfortMode.COOL_BATTERY to stubProfile("pubg_d_cool", 25),
                ComfortMode.BALANCED to stubProfile("pubg_d_bal", 30),
                ComfortMode.MAX_STABLE to stubProfile("pubg_d_max", 40)
            )
        )

        return ProfileCatalog(
            schemaVersion = 1,
            catalogVersion = "test.1",
            games = listOf(
                GameCatalogEntry(
                    id = "pubg_mobile",
                    packageNames = listOf("com.tencent.ig"),
                    title = "PUBG Mobile",
                    genre = "Battle Royale",
                    profilesByTier = pubgProfiles
                )
            ),
            socCatalog = listOf(
                SocCatalogEntry(
                    id = "sd_8_gen_3",
                    displayName = "Snapdragon 8 Gen 3",
                    socModels = listOf("SM8650"),
                    gpuPatterns = listOf("Adreno (TM) 750"),
                    tier = ComfortTier.TIER_S
                ),
                SocCatalogEntry(
                    id = "dimensity_8300_ultra",
                    displayName = "Dimensity 8300-Ultra",
                    socModels = listOf("MT6897"),
                    gpuPatterns = listOf("Mali-G615"),
                    tier = ComfortTier.TIER_A
                ),
                SocCatalogEntry(
                    id = "helio_g88",
                    displayName = "MediaTek Helio G88",
                    socModels = listOf("MT6769"),
                    gpuPatterns = listOf("Mali-G52 MC2"),
                    tier = ComfortTier.TIER_D
                )
            ),
            deviceOverrides = listOf(
                DeviceOverride(
                    manufacturer = "xiaomi",
                    modelPatterns = listOf("2311DRK48G", "POCO X6 Pro"),
                    forcedTier = ComfortTier.TIER_A,
                    thermalNote = LocalizedText(
                        tr = "Uzun seanslarda Dengeli mod önerilir.",
                        en = "Balanced mode recommended for long sessions."
                    )
                )
            )
        )
    }

    private fun stubProfile(id: String, fps: Int): GameComfortProfile = GameComfortProfile(
        profileId = id,
        targetFps = fps,
        summary = LocalizedText(tr = "Özet $id", en = "Summary $id"),
        settings = listOf(
            SettingRecommendation(
                key = "graphics",
                label = LocalizedText(tr = "Grafikler", en = "Graphics"),
                value = LocalizedText(tr = "Akıcı", en = "Smooth"),
                reason = LocalizedText(tr = "Serin çalışır.", en = "Runs cool.")
            )
        ),
        tips = LocalizedStringList(
            tr = listOf("Parlaklığı %70 tutun."),
            en = listOf("Keep brightness at 70%.")
        )
    )

    private fun sampleHardware(
        manufacturer: String = "TestBrand",
        brand: String = "TestBrand",
        model: String = "TestModel",
        deviceCodeName: String = "test_codename",
        socPrimary: String = "SM8650",
        gpuRenderer: String = "Adreno (TM) 750",
        ramGb: Float = 8.0f,
        currentHz: Int = 120,
        maxHz: Int = 120,
        batteryTempC: Float = 33.0f,
        thermalSeverity: ThermalSeverity = ThermalSeverity.NONE,
        hasHeatWarning: Boolean = false,
        recommendCoolMode: Boolean = false
    ): HardwareScanResult {
        val totalBytes = (ramGb * 1024f * 1024f * 1024f).toLong()
        return HardwareScanResult(
            identity = DeviceIdentity(
                manufacturer = manufacturer,
                brand = brand,
                model = model,
                deviceCodeName = deviceCodeName,
                androidRelease = "15",
                sdkInt = 35
            ),
            soc = SocInfo(
                primaryCode = socPrimary,
                manufacturer = "",
                hardwareFallback = "",
                boardFallback = "",
                cpuInfoHardware = "",
                source = if (socPrimary.isNotBlank()) SocDetectionSource.BUILD_SOC_MODEL else SocDetectionSource.UNKNOWN
            ),
            gpu = GpuInfo(
                renderer = gpuRenderer,
                vendor = "",
                probedSuccessfully = gpuRenderer.isNotBlank()
            ),
            memory = MemorySnapshot(
                totalBytes = totalBytes,
                availableBytes = totalBytes / 2,
                isLowMemory = false
            ),
            display = DisplaySnapshot(
                currentRefreshRateHz = currentHz,
                supportedRefreshRatesHz = listOf(60, maxHz).distinct().sorted(),
                widthPx = 1080,
                heightPx = 2400
            ),
            battery = BatterySnapshot(
                levelPercent = 80,
                temperatureCelsius = batteryTempC,
                isCharging = false
            ),
            thermal = ThermalSnapshot(
                severity = thermalSeverity,
                headroomForecastSeconds = 10,
                thermalHeadroom = null
            ),
            preFlight = PreFlightAssessment(
                hasHeatWarning = hasHeatWarning,
                hasChargingWarning = false,
                hasLowMemoryWarning = false,
                recommendCoolMode = recommendCoolMode
            ),
            scannedAtEpochMs = 1_700_000_000_000L
        )
    }
}
