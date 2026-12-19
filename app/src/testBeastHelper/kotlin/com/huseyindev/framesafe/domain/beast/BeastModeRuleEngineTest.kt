package com.huseyindev.framesafe.domain.beast

import com.huseyindev.framesafe.data.beast.BeastActionKind
import com.huseyindev.framesafe.data.beast.BeastActionRisk
import com.huseyindev.framesafe.data.beast.BeastDeviceConfigState
import com.huseyindev.framesafe.data.beast.BeastPackageState
import com.huseyindev.framesafe.data.beast.BeastRollbackSnapshot
import com.huseyindev.framesafe.data.beast.BeastRuleCatalog
import com.huseyindev.framesafe.data.beast.BeastRuleCatalogParser
import com.huseyindev.framesafe.data.beast.BeastSettingState
import com.huseyindev.framesafe.data.beast.OemBeastProfile
import com.huseyindev.framesafe.data.beast.PerformanceSettingRule
import com.huseyindev.framesafe.data.beast.RebootGuardReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BeastModeRuleEngineTest {

    private val engine = BeastModeRuleEngine()

    private fun loadBundledRules(): BeastRuleCatalog {
        val assetFile = listOf(
            File("src/beastHelper/assets/beast_rules_v1.json"),
            File("app/src/beastHelper/assets/beast_rules_v1.json")
        ).firstOrNull { it.exists() }
        assertNotNull(assetFile)
        return BeastRuleCatalogParser.decodeCatalog(assetFile!!.readText(Charsets.UTF_8))
    }

    @Test
    fun `Samsung Galaxy S10+ 8GB SDK 31 builds complete safe argv plan without verifier_timeout or am kill-all`() {
        val catalog = loadBundledRules()
        val plan = engine.buildPlan(
            catalog = catalog,
            manufacturer = "samsung",
            brand = "samsung",
            sdkInt = 31,
            physicalRamMb = 7419L,
            installedGamePackages = listOf("com.mobile.legends"),
            extraPriorityPackages = listOf("com.huseyindev.framesafe"),
            deepSleepingUserPackages = setOf("com.samsung.android.aremoji", "com.facebook.appmanager"),
            existingGameDriverOptInCsv = "com.existing.customgame",
            isHotspotActive = true
        )

        assertEquals("samsung", plan.oemKey)
        assertFalse(plan.virtualRamProtectedDueToLowRam)
        assertFalse(plan.canSuggestAutoReboot)
        assertEquals(RebootGuardReason.HOTSPOT_ACTIVE, plan.rebootGuardReason)
        assertTrue(plan.requiresRebootAfterApply)

        val safeActions = plan.defaultSafeActions
        val safeCmds = safeActions.mapNotNull { it.command }
        assertTrue(safeActions.all { it.argv.isNotEmpty() })
        assertTrue("settings put global ram_expand_size 0" in safeCmds)
        assertTrue("cmd device_config put activity_manager_native_boot use_freezer true" in safeCmds)
        assertTrue("settings put global cached_apps_freezer enabled" in safeCmds)
        assertTrue("cmd package compile -m speed -f com.mobile.legends" in safeCmds)
        assertTrue("settings put global updatable_driver_production_opt_in_apps com.existing.customgame,com.mobile.legends" in safeCmds)

        assertTrue(safeCmds.none { it.contains("verifier_timeout") })
        assertTrue(safeCmds.none { it.contains("am kill-all") })
        assertTrue(safeCmds.none { it.contains("--compile-layouts") || it.contains("|") })
        assertTrue(safeCmds.none { it.contains("pm clear") || it.contains("Android/data") || it.contains("SYSTEM_ALERT_WINDOW") })
        assertTrue("com.samsung.android.aremoji" in plan.skippedDeepSleepPackages)
        assertTrue(safeCmds.none { it.contains("com.samsung.android.sm.devicesecurity") })
        assertEquals(
            BeastActionRisk.CAUTION_SECURITY_SCANNER,
            plan.optInCautionActions.first { it.targetPackage == "com.samsung.android.sm.devicesecurity" }.risk
        )
        assertTrue("pm disable-user --user 0 com.samsung.android.game.gos" in safeCmds)
        assertTrue(safeCmds.none { it.contains("disable-user") && it.contains("com.huseyindev.framesafe") })
        assertTrue(safeCmds.none { it.contains("game_auto_temperature_control") })
    }

    @Test
    fun `Samsung 6GB carveout 5350MB is treated as high-RAM while 4GB device protects virtual RAM`() {
        val catalog = loadBundledRules()
        val sixGb = engine.buildPlan(
            catalog = catalog,
            manufacturer = "samsung",
            sdkInt = 35,
            physicalRamMb = 5350L,
            installedGamePackages = listOf("com.tencent.ig")
        )
        assertFalse(sixGb.virtualRamProtectedDueToLowRam)
        assertTrue(sixGb.defaultSafeActions.any { it.command == "settings put global ram_expand_size 0" })
        // One UI 6/7 SDHM guard
        assertTrue(sixGb.defaultSafeActions.none { it.command!!.contains("com.samsung.android.game.gos") })
        assertEquals(
            BeastActionRisk.CAUTION_SDHM_BACK_THROTTLE,
            sixGb.optInCautionActions.first { it.targetPackage == "com.samsung.android.game.gos" }.risk
        )

        val fourGb = engine.buildPlan(
            catalog = catalog,
            manufacturer = "realme",
            sdkInt = 29,
            physicalRamMb = 3800L,
            installedGamePackages = listOf("com.dts.freefireth")
        )
        assertTrue(fourGb.virtualRamProtectedDueToLowRam)
        assertFalse(fourGb.requiresRebootAfterApply)
        assertTrue(fourGb.defaultSafeActions.none { it.command!!.contains("oplus_customize_ram_expand_size") })
    }

    @Test
    fun `blocks flag injection empty-string OEM match and non-allowlisted setting keys`() {
        val base = loadBundledRules()
        val samsung = base.oemProfiles.getValue("samsung")

        // 1. Parser & buildPlan both reject blank manufacturerMatches outright
        val emptyMatchCatalog = base.copy(
            oemProfiles = base.oemProfiles + (
                "evil_empty" to OemBeastProfile(manufacturerMatches = listOf(""))
                )
        )
        var rejectedEmptyMatch = false
        try {
            engine.buildPlan(
                catalog = emptyMatchCatalog,
                manufacturer = "Xiaomi",
                brand = "POCO",
                sdkInt = 34,
                physicalRamMb = 8192L,
                installedGamePackages = listOf("com.mobile.legends")
            )
        } catch (_: IllegalArgumentException) {
            rejectedEmptyMatch = true
        }
        assertTrue("Blank manufacturerMatches must be rejected", rejectedEmptyMatch)

        // 2. Non-allowlisted setting keys, leading-dash flags, and injected packages are dropped
        val maliciousCatalog = base.copy(
            oemProfiles = base.oemProfiles + (
                "samsung" to samsung.copy(
                    performanceSettings = samsung.performanceSettings + listOf(
                        PerformanceSettingRule("global", "adb_enabled", "0"),
                        PerformanceSettingRule("global", "ram_expand_size", "--flag")
                    )
                )
                )
        )

        val plan = engine.buildPlan(
            catalog = maliciousCatalog,
            manufacturer = "Xiaomi",
            brand = "POCO",
            sdkInt = 34,
            physicalRamMb = 8192L,
            installedGamePackages = listOf("com.mobile.legends; rm -rf /", "com.mobile.legends")
        )
        assertEquals("xiaomi", plan.oemKey)
        assertTrue(plan.nativeGuideActions.any { it.kind == BeastActionKind.NATIVE_SETTINGS_GUIDE })
        assertTrue(plan.defaultSafeActions.none { it.command!!.contains("rm -rf") })

        val samsungPlan = engine.buildPlan(
            catalog = maliciousCatalog,
            manufacturer = "samsung",
            sdkInt = 31,
            physicalRamMb = 8000L,
            installedGamePackages = listOf("com.mobile.legends")
        )
        val cmds = samsungPlan.actions.mapNotNull { it.command }
        assertTrue(cmds.none { it.contains("adb_enabled") || it.contains("--flag") })
    }

    @Test
    fun `rollback handles literal null semantic defaults user-0 appops and device mismatch guard`() {
        val catalog = loadBundledRules()
        val snapshot = BeastRollbackSnapshot(
            capturedAtEpochMs = 1_700_000_000_000L,
            deviceModel = "SM-G975F",
            sdkInt = 31,
            oemKey = "samsung",
            settings = listOf(
                BeastSettingState("global", "ram_expand_size", "4096", "0"),
                BeastSettingState("global", "cached_apps_freezer", "null", "enabled"),
                BeastSettingState("global", "window_animation_scale", null, "0.5"),
                BeastSettingState("global", "updatable_driver_production_opt_in_apps", "null", "com.mobile.legends"),
                BeastSettingState("global", "adb_enabled", "1", "0")
            ),
            deviceConfigs = listOf(
                BeastDeviceConfigState("activity_manager_native_boot", "use_freezer", "null", "true"),
                BeastDeviceConfigState("arbitrary_ns", "foo", "bar", "baz")
            ),
            packages = listOf(
                BeastPackageState(
                    packageName = "com.samsung.android.game.gos",
                    disabledByBeastMode = true,
                    previousAppOps = mapOf("RUN_ANY_IN_BACKGROUND" to "allow", "bad_op" to "allow")
                ),
                BeastPackageState(
                    packageName = "com.user.deepsleep.app",
                    originallyDeepSleeping = true,
                    disabledByBeastMode = true,
                    previousAppOps = mapOf("RUN_ANY_IN_BACKGROUND" to "ignore")
                )
            )
        )

        val mismatched = engine.buildRollbackPlan(snapshot, currentDeviceModel = "SM-S928B", currentSdkInt = 35, currentOemKey = "samsung")
        assertTrue(mismatched.skippedDueToDeviceMismatch)
        assertTrue(mismatched.commands.isEmpty())

        val rollback = engine.buildRollbackPlan(
            snapshot = snapshot,
            currentDeviceModel = "SM-G975F",
            currentSdkInt = 31,
            currentOemKey = "samsung",
            ruleCatalog = catalog
        )
        assertTrue(rollback.requiresReboot)
        assertEquals(
            listOf(
                "settings put global ram_expand_size 4096",
                "settings put global cached_apps_freezer device_default",
                "settings put global window_animation_scale 1.0",
                "settings delete global updatable_driver_production_opt_in_apps",
                "cmd device_config delete activity_manager_native_boot use_freezer",
                "cmd appops set --user 0 com.samsung.android.game.gos RUN_ANY_IN_BACKGROUND allow",
                "pm enable --user 0 com.samsung.android.game.gos",
                "cmd appops set --user 0 com.user.deepsleep.app RUN_ANY_IN_BACKGROUND ignore"
            ),
            rollback.commandStrings
        )
    }

    @Test
    fun `QuickGameBoost omits am kill-all and respects SDHM SDK gate`() {
        val catalog = loadBundledRules()
        val samsung = catalog.oemProfiles.getValue("samsung")

        val s10Quick = engine.buildQuickGameBoostCommands(catalog, samsung, sdkInt = 31, includeThrottlerForceStop = true)
            .map { it.command }
        assertTrue("am force-stop com.samsung.android.game.gos" in s10Quick)
        assertTrue("pm trim-caches 999G" in s10Quick)
        assertTrue("sm fstrim" in s10Quick)
        assertTrue(s10Quick.none { it.contains("am kill-all") })

        val s24Quick = engine.buildQuickGameBoostCommands(catalog, samsung, sdkInt = 35, includeThrottlerForceStop = true)
            .map { it.command }
        assertTrue(s24Quick.none { it.contains("gos") })
    }

    @Test
    fun `allows CSV package lists longer than 512 chars`() {
        val packages = (1..30).map { "com.example.gamepack$it" }
        val csv = packages.joinToString(",")
        assertTrue(csv.length > 512)
        assertTrue(BeastModeRuleEngine.isValidPackageCsv(csv))
    }

    @Test
    fun `detects packages whose ART dexopt state reverted after Play Store updates`() {
        val reverted = engine.detectRecompileNeededPackages(
            dexoptStatusByPackage = mapOf(
                "com.mobile.legends" to "extract",
                "com.android.vending" to "speed",
                "com.tencent.ig" to "speed-profile",
                "com.roblox.client" to "verify"
            ),
            priorityPackages = setOf("com.mobile.legends", "com.android.vending", "com.tencent.ig", "com.roblox.client")
        )

        assertEquals(listOf("com.mobile.legends", "com.roblox.client", "com.tencent.ig"), reverted)
    }
}
