package com.huseyindev.framesafe.data.model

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
import com.huseyindev.framesafe.domain.resolver.ProfileResolver
import com.huseyindev.framesafe.domain.resolver.RuntimeAdjustmentType
import com.huseyindev.framesafe.domain.resolver.TierMatchSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BundledCatalogValidationTest {

    private fun loadBundledCatalog(): ProfileCatalog {
        val assetFile = listOf(
            File("src/main/assets/profiles_v1.json"),
            File("app/src/main/assets/profiles_v1.json")
        ).firstOrNull { it.exists() }
        assertNotNull("Bundled profiles_v1.json asset must exist", assetFile)
        return CatalogJsonParser.decodeCatalog(assetFile!!.readText(Charsets.UTF_8))
    }

    @Test
    fun `bundled profiles_v1 json decodes cleanly and meets MVP catalog requirements`() {
        val catalog = loadBundledCatalog()

        assertEquals(1, catalog.schemaVersion)
        assertEquals("2026.12.19.2", catalog.catalogVersion)
        assertTrue("Expected at least 64 SoCs including Apple Silicon, found ${catalog.socCatalog.size}", catalog.socCatalog.size >= 64)
        assertTrue("Expected device overrides to be populated", catalog.deviceOverrides.size >= 8)
        assertEquals("Expected 13 catalog games", 13, catalog.games.size)

        val expectedGameIds = setOf(
            "pubg_mobile",
            "cod_mobile",
            "mobile_legends",
            "genshin_impact",
            "brawl_stars",
            "wild_rift",
            "efootball",
            "free_fire",
            "roblox",
            "fc_mobile",
            "honor_of_kings",
            "wuthering_waves",
            "standoff_2"
        )
        assertEquals(expectedGameIds, catalog.games.map { it.id }.toSet())

        val seenProfileIds = mutableSetOf<String>()
        for (game in catalog.games) {
            assertTrue("Game ${game.id} must have at least one packageName", game.packageNames.isNotEmpty())
            for (tier in ComfortTier.entries) {
                val modeMap = game.profilesByTier[tier]
                assertNotNull("Missing tier $tier for game ${game.id}", modeMap)
                for (mode in ComfortMode.entries) {
                    val profile = modeMap!![mode]
                    assertNotNull("Missing mode $mode for ${game.id}/$tier", profile)
                    profile!!

                    assertTrue("Duplicate profileId: ${profile.profileId}", seenProfileIds.add(profile.profileId))
                    assertTrue("Invalid targetFps for ${profile.profileId}", profile.targetFps > 0)
                    assertTrue("Missing TR summary for ${profile.profileId}", profile.summary.tr.isNotBlank())
                    assertTrue("Missing EN summary for ${profile.profileId}", profile.summary.en.isNotBlank())
                    for (lang in listOf("id", "pt-BR", "es")) {
                        assertTrue("Missing $lang summary for ${profile.profileId}", !profile.summary.i18n[lang].isNullOrBlank())
                    }
                    assertTrue("Expected at least 4 settings for ${profile.profileId}", profile.settings.size >= 4)
                    for (setting in profile.settings) {
                        assertTrue(setting.label.tr.isNotBlank() && setting.label.en.isNotBlank())
                        assertTrue(setting.value.tr.isNotBlank() && setting.value.en.isNotBlank())
                        assertTrue(setting.reason.tr.isNotBlank() && setting.reason.en.isNotBlank())
                        for (lang in listOf("id", "pt-BR", "es")) {
                            assertTrue("Missing $lang setting label in ${profile.profileId}", !setting.label.i18n[lang].isNullOrBlank())
                            assertTrue("Missing $lang setting value in ${profile.profileId}", !setting.value.i18n[lang].isNullOrBlank())
                            assertTrue("Missing $lang setting reason in ${profile.profileId}", !setting.reason.i18n[lang].isNullOrBlank())
                        }
                    }
                    assertTrue("Missing TR tips for ${profile.profileId}", profile.tips.tr.size >= 2)
                    assertTrue("Missing EN tips for ${profile.profileId}", profile.tips.en.size >= 2)
                    for (lang in listOf("id", "pt-BR", "es")) {
                        val localizedTips = profile.tips.i18n[lang]
                        assertNotNull("Missing $lang tips for ${profile.profileId}", localizedTips)
                        assertTrue("Expected at least 2 $lang tips for ${profile.profileId}", localizedTips!!.size >= 2 && localizedTips.all { it.isNotBlank() })
                    }
                }
            }
        }
        assertEquals(195, seenProfileIds.size)
        for (override in catalog.deviceOverrides) {
            override.thermalNote?.let { note ->
                for (lang in listOf("id", "pt-BR", "es")) {
                    assertTrue(
                        "Missing $lang thermalNote for ${override.manufacturer}",
                        !note.i18n[lang].isNullOrBlank()
                    )
                }
            }
        }
    }

    @Test
    fun `resolver resolves all 10 games for real-world flagship midrange and budget devices`() {
        val catalog = loadBundledCatalog()
        val resolver = ProfileResolver()

        // 1. POCO X6 Pro (Device Override -> TIER_A + matched Dimensity 8300-Ultra)
        val pocoX6Pro = makeHw("Xiaomi", "POCO", "2311DRK48G", "MT6897", "Mali-G615 MC6", 12f, 120)
        val pocoResults = resolver.resolveAllGames(catalog, pocoX6Pro, ComfortMode.BALANCED)
        assertEquals(13, pocoResults.size)
        assertEquals(TierMatchSource.DEVICE_OVERRIDE, pocoResults.first().classification.source)
        assertEquals(ComfortTier.TIER_A, pocoResults.first().classification.effectiveTier)
        assertEquals("dimensity_8300_ultra", pocoResults.first().classification.matchedSoc?.id)

        // 2. Samsung Galaxy S10+ (Exynos 9820, Mali-G76 MP12, 8 GB RAM -> TIER_B)
        val galaxyS10Plus = makeHw("samsung", "samsung", "SM-G975F", "Exynos 9820", "Mali-G76 MP12", 7.4f, 60)
        assertEquals("Samsung SM-G975F", galaxyS10Plus.identity.displayTitle)
        val s10Results = resolver.resolveAllGames(catalog, galaxyS10Plus, ComfortMode.BALANCED)
        assertEquals(13, s10Results.size)
        assertEquals(TierMatchSource.SOC_MODEL, s10Results.first().classification.source)
        assertEquals(ComfortTier.TIER_B, s10Results.first().classification.effectiveTier)
        assertEquals("exynos_9820", s10Results.first().classification.matchedSoc?.id)

        // 3. Budget 4 GB RAM + 60 Hz Helio G85 device
        val budgetPhone = makeHw("Xiaomi", "Redmi", "Redmi 12C", "MT6769H", "Mali-G52 MC2", 4.0f, 60)
        val budgetResults = resolver.resolveAllGames(catalog, budgetPhone, ComfortMode.MAX_STABLE)
        assertEquals(13, budgetResults.size)
        assertEquals(ComfortTier.TIER_D, budgetResults.first().classification.effectiveTier)
        assertTrue(budgetResults.all { it.effectiveTargetFps <= 60 })
        assertTrue(budgetResults.first().adjustments.any { it.type == RuntimeAdjustmentType.RAM_TIER_STEP_DOWN })

        // 4. Apple iPhone 16 Pro (A18 Pro, 120 Hz ProMotion -> TIER_S, 120 FPS)
        val iphone16Pro = makeHw("Apple", "Apple", "iPhone17,1", "iPhone17,1", "Apple A18 Pro GPU", 8.0f, 120)
        val iphone16ProPubg = resolver.resolveForGameId(catalog, "pubg_mobile", iphone16Pro, ComfortMode.MAX_STABLE)!!
        assertEquals(ComfortTier.TIER_S, iphone16ProPubg.classification.effectiveTier)
        assertEquals("apple_a18_pro", iphone16ProPubg.classification.matchedSoc?.id)
        assertEquals(120, iphone16ProPubg.effectiveTargetFps)

        // 5. Apple iPhone 16 (A18, 60 Hz panel -> TIER_S capped to 60 FPS by panel)
        val iphone16 = makeHw("Apple", "Apple", "iPhone17,3", "iPhone17,3", "Apple A18 GPU", 8.0f, 60)
        val iphone16Pubg = resolver.resolveForGameId(catalog, "pubg_mobile", iphone16, ComfortMode.MAX_STABLE)!!
        assertEquals(ComfortTier.TIER_S, iphone16Pubg.classification.effectiveTier)
        assertEquals(60, iphone16Pubg.effectiveTargetFps)
        assertTrue(iphone16Pubg.adjustments.any { it.type == RuntimeAdjustmentType.DISPLAY_HZ_FPS_CAP })
    }

    @Test
    fun `regional publisher editions are mapped to their base game and stay behind the global package`() {
        val catalog = loadBundledCatalog()
        val byId = catalog.games.associateBy { it.id }

        val expectedRegional = mapOf(
            "pubg_mobile" to listOf("com.pubg.imobile", "com.vng.pubgmobile"),
            "cod_mobile" to listOf("com.garena.game.codm", "com.vng.codmvn"),
            "wild_rift" to listOf("com.riotgames.league.wildriftvn"),
            "honor_of_kings" to listOf("com.tencent.tmgp.sgame")
        )
        val expectedPrimary = mapOf(
            "pubg_mobile" to "com.tencent.ig",
            "cod_mobile" to "com.activision.callofduty.shooter",
            "wild_rift" to "com.riotgames.league.wildrift",
            "honor_of_kings" to "com.levelinfinite.sgameGlobal"
        )
        for ((gameId, regional) in expectedRegional) {
            val game = byId[gameId]
            assertNotNull("Missing game $gameId", game)
            // Global package stays first: it is the Play Store fallback when nothing is installed.
            assertEquals(expectedPrimary[gameId], game!!.packageNames.first())
            assertTrue("$gameId must contain $regional", game.packageNames.containsAll(regional))
        }

        val allPackages = catalog.games.flatMap { it.packageNames }
        assertEquals("A package must belong to exactly one game", allPackages.size, allPackages.toSet().size)
    }

    @Test
    fun `every catalog package is declared in manifest queries and vice versa`() {
        val manifestFile = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        ).firstOrNull { it.exists() }
        assertNotNull("AndroidManifest.xml must exist", manifestFile)

        val manifest = manifestFile!!.readText(Charsets.UTF_8)
        val queriesBlock = Regex("<queries>([\\s\\S]*?)</queries>").find(manifest)?.groupValues?.get(1)
        assertNotNull("Manifest must declare <queries>", queriesBlock)
        val declared = Regex("<package\\s+android:name=\"([^\"]+)\"").findAll(queriesBlock!!)
            .map { it.groupValues[1] }
            .toSet()
        assertTrue(
            "QUERY_ALL_PACKAGES must not be requested",
            !Regex("<uses-permission[^>]*QUERY_ALL_PACKAGES").containsMatchIn(manifest)
        )

        val catalogPackages = loadBundledCatalog().games.flatMap { it.packageNames }.toSet()
        assertEquals(
            "Manifest <queries> and profiles_v1.json packageNames must match exactly",
            catalogPackages.sorted(),
            declared.sorted()
        )
    }

    private fun makeHw(
        manufacturer: String,
        brand: String,
        model: String,
        socCode: String,
        gpuRenderer: String,
        ramGb: Float,
        panelHz: Int
    ): HardwareScanResult {
        val bytes = (ramGb * 1024f * 1024f * 1024f).toLong()
        return HardwareScanResult(
            identity = DeviceIdentity(manufacturer, brand, model, model, "14", 34),
            soc = SocInfo(socCode, "", "", "", "", SocDetectionSource.BUILD_SOC_MODEL),
            gpu = GpuInfo(gpuRenderer, "", true),
            memory = MemorySnapshot(bytes, bytes / 2, false),
            display = DisplaySnapshot(panelHz, listOf(60, panelHz).distinct().sorted(), 1080, 2400),
            battery = BatterySnapshot(75, 34.0f, false),
            thermal = ThermalSnapshot(ThermalSeverity.NONE, 10, null),
            preFlight = PreFlightAssessment(false, false, false, false),
            scannedAtEpochMs = 1_700_000_000_000L
        )
    }
}
