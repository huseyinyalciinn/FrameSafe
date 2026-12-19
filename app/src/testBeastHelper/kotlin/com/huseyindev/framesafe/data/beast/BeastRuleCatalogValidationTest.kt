package com.huseyindev.framesafe.data.beast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BeastRuleCatalogValidationTest {

    private fun loadBundledRules(): BeastRuleCatalog {
        val assetFile = listOf(
            File("src/beastHelper/assets/beast_rules_v1.json"),
            File("app/src/beastHelper/assets/beast_rules_v1.json")
        ).firstOrNull { it.exists() }
        assertNotNull("Bundled beast_rules_v1.json asset must exist", assetFile)
        return BeastRuleCatalogParser.decodeCatalog(assetFile!!.readText(Charsets.UTF_8))
    }

    @Test
    fun `bundled beast_rules_v1 json decodes cleanly and preserves all hardened safety red lines`() {
        val catalog = loadBundledRules()

        assertEquals(1, catalog.schemaVersion)
        assertEquals(5200, catalog.safetyRedLines.minPhysicalRamMbForVirtualRamDisable)
        assertTrue(catalog.oemProfiles.keys.containsAll(setOf("samsung", "xiaomi", "oppo_realme_oneplus", "vivo", "aosp_generic")))

        val samsung = catalog.oemProfiles.getValue("samsung")
        assertTrue("com.samsung.knox.securefolder" in samsung.protectedPackages)
        assertTrue("com.samsung.android.forest" in samsung.protectedPackages)
        assertTrue("com.samsung.android.bixby.wakeup" in samsung.protectedPackages)
        assertTrue("com.samsung.android.app.spage" in samsung.protectedPackages)
        assertEquals(33, samsung.throttlerMaxAutoDisableSdk)
        assertEquals(34, samsung.throttlerSdhmWarningFromSdk)
        assertTrue("com.samsung.android.sm.devicesecurity" in samsung.installScannerPackages)

        val xiaomi = catalog.oemProfiles.getValue("xiaomi")
        assertTrue("com.xiaomi.joyose" in xiaomi.protectedPackages)
        assertTrue(xiaomi.virtualRamSetting!!.isSystemPropertyOnlyHint)
        assertTrue(xiaomi.virtualRamSetting!!.isBooleanFlag)

        val oplus = catalog.oemProfiles.getValue("oppo_realme_oneplus")
        assertTrue("com.heytap.mcs" in oplus.protectedPackages)
        assertTrue("com.heytap.mcs" !in oplus.safeTelemetryBloat)

        val vivo = catalog.oemProfiles.getValue("vivo")
        assertTrue("com.vivo.abe" in vivo.protectedPackages)
        assertTrue("com.vivo.abe" !in vivo.safeTelemetryBloat)
    }

    @Test(expected = Exception::class)
    fun `parser rejects null coercion of red-line booleans`() {
        val tampered = """
            {
              "schemaVersion": 1,
              "catalogVersion": "bad",
              "safetyRedLines": {
                "neverTouchGameDataOrObb": null
              },
              "universalCore": {
                "artSpeedCompile": {},
                "storageMaintenance": {},
                "cachedAppsFreezer": {},
                "uiSnappiness": {},
                "hardwareGameDriver": {}
              },
              "oemProfiles": {}
            }
        """.trimIndent()
        BeastRuleCatalogParser.decodeCatalog(tampered)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parser rejects scanner package placed inside throttlerPackages`() {
        val catalog = loadBundledRules()
        val samsung = catalog.oemProfiles.getValue("samsung")
        val badCatalog = catalog.copy(
            oemProfiles = catalog.oemProfiles + (
                "samsung" to samsung.copy(
                    throttlerPackages = samsung.throttlerPackages + "com.samsung.android.sm.devicesecurity"
                )
                )
        )
        BeastRuleCatalogParser.validateSafetyInvariants(badCatalog)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parser rejects inverted SDHM SDK gate`() {
        val catalog = loadBundledRules()
        val samsung = catalog.oemProfiles.getValue("samsung")
        val badCatalog = catalog.copy(
            oemProfiles = catalog.oemProfiles + (
                "samsung" to samsung.copy(
                    throttlerMaxAutoDisableSdk = 35,
                    throttlerSdhmWarningFromSdk = 34
                )
                )
        )
        BeastRuleCatalogParser.validateSafetyInvariants(badCatalog)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parser rejects unsupported schemaVersion`() {
        val badCatalog = loadBundledRules().copy(schemaVersion = 99)
        BeastRuleCatalogParser.validateSafetyInvariants(badCatalog)
    }
}
