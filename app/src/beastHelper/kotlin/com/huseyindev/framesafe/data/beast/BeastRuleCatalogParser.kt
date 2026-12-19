package com.huseyindev.framesafe.data.beast

import kotlinx.serialization.json.Json

/**
 * Shared parser and strict red-line validator for `assets/beast_rules_v1.json`.
 * Pure Kotlin for deterministic JVM testing.
 */
object BeastRuleCatalogParser {
    const val SUPPORTED_SCHEMA_VERSION = 1
    const val MIN_PHYSICAL_RAM_MB_FLOOR = 5200

    const val EXPECTED_TRIM_CACHES_CMD = "pm trim-caches 999G"
    const val EXPECTED_FSTRIM_CMD = "sm fstrim"
    const val EXPECTED_FREEZER_DEVICE_CONFIG_CMD =
        "cmd device_config put activity_manager_native_boot use_freezer true"

    val SELF_PACKAGES: Set<String> = setOf(
        "com.huseyindev.framesafe",
        "com.huseyindev.framesafe.debug",
        "com.huseyindev.framesafe.beasthelper",
        "com.huseyindev.framesafe.beasthelper.debug"
    )

    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = false
    }

    fun decodeCatalog(rawJson: String): BeastRuleCatalog {
        val catalog = json.decodeFromString(BeastRuleCatalog.serializer(), rawJson)
        validateSafetyInvariants(catalog)
        return catalog
    }

    fun validateSafetyInvariants(catalog: BeastRuleCatalog) {
        require(catalog.schemaVersion == SUPPORTED_SCHEMA_VERSION) {
            "Unsupported beast rule schemaVersion: ${catalog.schemaVersion}"
        }
        val redLines = catalog.safetyRedLines
        require(redLines.neverTouchGameDataOrObb) {
            "Safety violation: neverTouchGameDataOrObb must remain true"
        }
        require(redLines.neverUseSystemAlertWindow) {
            "Safety violation: neverUseSystemAlertWindow must remain true"
        }
        require(redLines.neverRunPmClearOnUserApps) {
            "Safety violation: neverRunPmClearOnUserApps must remain true"
        }
        require(redLines.neverEnableDeepSleepingUserApps) {
            "Safety violation: neverEnableDeepSleepingUserApps must remain true"
        }
        require(redLines.alwaysScopeUserZero) {
            "Safety violation: alwaysScopeUserZero must remain true"
        }
        require(redLines.blockAutoRebootWhenHotspotActive) {
            "Safety violation: blockAutoRebootWhenHotspotActive must remain true"
        }
        require(redLines.minPhysicalRamMbForVirtualRamDisable >= MIN_PHYSICAL_RAM_MB_FLOOR) {
            "Safety violation: minPhysicalRamMbForVirtualRamDisable must be >= $MIN_PHYSICAL_RAM_MB_FLOOR MB"
        }

        val art = catalog.universalCore.artSpeedCompile
        require(art.minSdk >= 26) { "artSpeedCompile.minSdk must be >= 26" }
        require(art.mustInvokePerPackageWithoutStdinPipe) {
            "Safety violation: ART compile must invoke per package without stdin pipe"
        }
        require(art.skipDeprecatedCompileLayoutsFromSdk in 26..31) {
            "Safety violation: skipDeprecatedCompileLayoutsFromSdk must be in 26..31"
        }

        val storage = catalog.universalCore.storageMaintenance
        require(storage.trimCachesCmd == EXPECTED_TRIM_CACHES_CMD) {
            "Unexpected trimCachesCmd: ${storage.trimCachesCmd}"
        }
        require(storage.fstrimCmd == EXPECTED_FSTRIM_CMD) {
            "Unexpected fstrimCmd: ${storage.fstrimCmd}"
        }

        val freezer = catalog.universalCore.cachedAppsFreezer
        require(freezer.minSdk >= 31) { "cachedAppsFreezer.minSdk must be >= 31" }
        require(freezer.deviceConfigCmd == EXPECTED_FREEZER_DEVICE_CONFIG_CMD) {
            "Unexpected freezer deviceConfigCmd: ${freezer.deviceConfigCmd}"
        }

        val driver = catalog.universalCore.hardwareGameDriver
        require(driver.minSdk >= 29) { "hardwareGameDriver.minSdk must be >= 29" }
        require(driver.legacyMaxSdk <= 31) { "hardwareGameDriver.legacyMaxSdk must be <= 31" }

        val systemProtected = art.alwaysIncludeSystemPackages.map { it.trim() }.toSet() + SELF_PACKAGES

        for ((oemKey, profile) in catalog.oemProfiles) {
            require(profile.manufacturerMatches.isNotEmpty() && profile.manufacturerMatches.all { it.isNotBlank() }) {
                "OEM $oemKey must define non-blank manufacturerMatches"
            }

            if (profile.throttlerPackages.isNotEmpty()) {
                require(profile.throttlerMaxAutoDisableSdk < profile.throttlerSdhmWarningFromSdk) {
                    "OEM $oemKey throttlerMaxAutoDisableSdk must be < throttlerSdhmWarningFromSdk"
                }
                if (oemKey == "samsung") {
                    require(profile.throttlerMaxAutoDisableSdk <= 33 && profile.throttlerSdhmWarningFromSdk <= 34) {
                        "Samsung throttler SDK gates must protect One UI 6/7 (SDK 34+)"
                    }
                }
            }

            val protected = profile.protectedPackages.map { it.trim() }.toSet() + systemProtected
            val scanners = profile.installScannerPackages.map { it.trim() }.toSet()
            val throttlers = profile.throttlerPackages.map { it.trim() }.toSet()
            val bloat = profile.safeTelemetryBloat.map { it.trim() }.toSet()

            require(protected.intersect(scanners).isEmpty()) {
                "OEM $oemKey overlap between protected/system and installScannerPackages: ${protected.intersect(scanners)}"
            }
            require(protected.intersect(throttlers).isEmpty()) {
                "OEM $oemKey overlap between protected/system and throttlerPackages: ${protected.intersect(throttlers)}"
            }
            require(protected.intersect(bloat).isEmpty()) {
                "OEM $oemKey overlap between protected/system and safeTelemetryBloat: ${protected.intersect(bloat)}"
            }
            require(scanners.intersect(throttlers).isEmpty()) {
                "OEM $oemKey overlap between installScannerPackages and throttlerPackages: ${scanners.intersect(throttlers)}"
            }
            require(scanners.intersect(bloat).isEmpty()) {
                "OEM $oemKey overlap between installScannerPackages and safeTelemetryBloat: ${scanners.intersect(bloat)}"
            }
            require(throttlers.intersect(bloat).isEmpty()) {
                "OEM $oemKey overlap between throttlerPackages and safeTelemetryBloat: ${throttlers.intersect(bloat)}"
            }
        }
    }
}
