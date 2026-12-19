package com.huseyindev.framesafe.domain.beast

import com.huseyindev.framesafe.data.beast.BeastActionKind
import com.huseyindev.framesafe.data.beast.BeastActionPlan
import com.huseyindev.framesafe.data.beast.BeastActionRisk
import com.huseyindev.framesafe.data.beast.BeastPlannedAction
import com.huseyindev.framesafe.data.beast.BeastRollbackCommand
import com.huseyindev.framesafe.data.beast.BeastRollbackPlan
import com.huseyindev.framesafe.data.beast.BeastRollbackSnapshot
import com.huseyindev.framesafe.data.beast.BeastRuleCatalog
import com.huseyindev.framesafe.data.beast.BeastRuleCatalogParser
import com.huseyindev.framesafe.data.beast.OemBeastProfile
import com.huseyindev.framesafe.data.beast.RebootGuardReason
import java.util.Locale

/**
 * Pure-Kotlin multi-OEM, RAM-tier, and Android-SDK adaptive rule engine for
 * FpsPal Canavar Modu (`Beast Mode Pro`).
 *
 * Security & Safety Guarantees:
 * - Emits both human-readable command strings and structured `argv` lists (never invoke via `sh -c`).
 * - Disallows leading `-`/`.`/`,`, enforces strict setting-key and `device_config` namespace allowlists.
 * - Never emits `pm clear`, `verifier_timeout`, `am kill-all`, `SYSTEM_ALERT_WINDOW`, or non-user-0 mutations.
 * - Never compiles via stdin pipes; never emits `--compile-layouts` on SDK 31+.
 * - Never disables protected OEM packages, self packages, or user Deep-Sleeping packages.
 * - Merges `updatable_driver_production_opt_in_apps` instead of clobbering existing user opt-ins.
 * - Protects virtual RAM on low-RAM devices (< minPhysicalRamMbForVirtualRamDisable).
 * - Gates Samsung GOS/SmartFPS on One UI 6/7 (SDK 34+) and antivirus scanners behind explicit opt-in.
 * - Blocks automatic reboot suggestions when Wi-Fi Hotspot / tethering is active.
 */
class BeastModeRuleEngine {

    fun resolveOemProfile(
        catalog: BeastRuleCatalog,
        manufacturer: String,
        brand: String = ""
    ): Pair<String, OemBeastProfile> {
        val mfgNorm = manufacturer.trim().lowercase(Locale.ROOT)
        val brandNorm = brand.trim().lowercase(Locale.ROOT)
        val mfgTokens = mfgNorm.split(TOKEN_SPLIT_REGEX).filter { it.isNotEmpty() }.toSet()
        val brandTokens = brandNorm.split(TOKEN_SPLIT_REGEX).filter { it.isNotEmpty() }.toSet()

        // 1. Exact equality match first
        for ((key, profile) in catalog.oemProfiles) {
            if (key == GENERIC_OEM_KEY) continue
            val matched = profile.manufacturerMatches.any { raw ->
                val p = raw.trim().lowercase(Locale.ROOT)
                p.isNotEmpty() && p != "*" && (mfgNorm == p || (brandNorm.isNotEmpty() && brandNorm == p))
            }
            if (matched) return key to profile
        }

        // 2. Token match fallback (prevents empty-string or accidental substring collisions)
        for ((key, profile) in catalog.oemProfiles) {
            if (key == GENERIC_OEM_KEY) continue
            val matched = profile.manufacturerMatches.any { raw ->
                val p = raw.trim().lowercase(Locale.ROOT)
                p.isNotEmpty() && p != "*" && (p in mfgTokens || p in brandTokens)
            }
            if (matched) return key to profile
        }

        // 3. Explicit wildcard fallback
        for ((key, profile) in catalog.oemProfiles) {
            if (profile.manufacturerMatches.any { it.trim() == "*" }) {
                return key to profile
            }
        }

        return GENERIC_OEM_KEY to (catalog.oemProfiles[GENERIC_OEM_KEY] ?: OemBeastProfile())
    }

    fun buildPlan(
        catalog: BeastRuleCatalog,
        manufacturer: String,
        brand: String = "",
        sdkInt: Int,
        physicalRamMb: Long,
        installedGamePackages: List<String>,
        extraPriorityPackages: List<String> = emptyList(),
        deepSleepingUserPackages: Set<String> = emptySet(),
        existingGameDriverOptInCsv: String? = null,
        existingLegacyDriverOptInCsv: String? = null,
        isHotspotActive: Boolean = false
    ): BeastActionPlan {
        BeastRuleCatalogParser.validateSafetyInvariants(catalog)

        val (oemKey, oemProfile) = resolveOemProfile(catalog, manufacturer, brand)
        val redLines = catalog.safetyRedLines
        val protectedSet = oemProfile.protectedPackages.map { it.trim() }.toSet() +
            BeastRuleCatalogParser.SELF_PACKAGES
        val deepSleepSet = deepSleepingUserPackages.map { it.trim() }.toSet()

        val actions = mutableListOf<BeastPlannedAction>()
        val skippedProtected = linkedSetOf<String>()
        val skippedDeepSleep = linkedSetOf<String>()

        var virtualRamProtectedLowRam = false
        var requiresRebootAfterApply = false

        // 1. Virtual RAM / Flash Swap handling (RAM-tier adaptive)
        val vramRule = oemProfile.virtualRamSetting
        if (vramRule != null && isAllowedSettingKey(vramRule.namespace, vramRule.key)) {
            if (physicalRamMb >= redLines.minPhysicalRamMbForVirtualRamDisable) {
                if (vramRule.isSystemPropertyOnlyHint) {
                    actions += BeastPlannedAction(
                        id = "vram_native_guide_$oemKey",
                        kind = BeastActionKind.NATIVE_SETTINGS_GUIDE,
                        settingNamespace = vramRule.namespace,
                        settingKey = vramRule.key,
                        settingValue = vramRule.disableValueWhenHighRam,
                        nativeSettingsHint = vramRule.nativeSettingsHint.ifBlank { null },
                        requiresReboot = vramRule.requiresRebootForKernelTeardown
                    )
                } else if (isValidScalarValue(vramRule.disableValueWhenHighRam)) {
                    val argv = listOf("settings", "put", vramRule.namespace, vramRule.key, vramRule.disableValueWhenHighRam)
                    actions += BeastPlannedAction(
                        id = "vram_disable_$oemKey",
                        kind = BeastActionKind.VIRTUAL_RAM_DISABLE,
                        command = argv.joinToString(" "),
                        argv = argv,
                        settingNamespace = vramRule.namespace,
                        settingKey = vramRule.key,
                        settingValue = vramRule.disableValueWhenHighRam,
                        nativeSettingsHint = vramRule.nativeSettingsHint.ifBlank { null },
                        requiresReboot = vramRule.requiresRebootForKernelTeardown
                    )
                    if (vramRule.requiresRebootForKernelTeardown) {
                        requiresRebootAfterApply = true
                    }
                }
            } else {
                virtualRamProtectedLowRam = true
            }
        }

        // 2. Cached Apps Freezer (Android 12+ dual-key requirement)
        val freezer = catalog.universalCore.cachedAppsFreezer
        if (sdkInt >= freezer.minSdk &&
            freezer.deviceConfigCmd == BeastRuleCatalogParser.EXPECTED_FREEZER_DEVICE_CONFIG_CMD &&
            isAllowedSettingKey("global", freezer.globalSettingKey) &&
            isValidScalarValue(freezer.globalSettingValue)
        ) {
            val dcArgv = listOf("cmd", "device_config", "put", FREEZER_NAMESPACE, "use_freezer", "true")
            actions += BeastPlannedAction(
                id = "freezer_device_config",
                kind = BeastActionKind.DEVICE_CONFIG_FREEZER,
                command = dcArgv.joinToString(" "),
                argv = dcArgv,
                settingNamespace = FREEZER_NAMESPACE,
                settingKey = "use_freezer",
                settingValue = "true"
            )
            val gsArgv = listOf("settings", "put", "global", freezer.globalSettingKey, freezer.globalSettingValue)
            actions += BeastPlannedAction(
                id = "freezer_global_setting",
                kind = BeastActionKind.GLOBAL_FREEZER_FLAG,
                command = gsArgv.joinToString(" "),
                argv = gsArgv,
                settingNamespace = "global",
                settingKey = freezer.globalSettingKey,
                settingValue = freezer.globalSettingValue
            )
        }

        // 3. Storage maintenance (strict exact slot match; no verifier_timeout weakening!)
        val storage = catalog.universalCore.storageMaintenance
        if (storage.trimCachesCmd == BeastRuleCatalogParser.EXPECTED_TRIM_CACHES_CMD) {
            val trimArgv = listOf("pm", "trim-caches", "999G")
            actions += BeastPlannedAction(
                id = "storage_trim_caches",
                kind = BeastActionKind.TRIM_CACHES,
                command = trimArgv.joinToString(" "),
                argv = trimArgv
            )
        }
        if (storage.fstrimCmd == BeastRuleCatalogParser.EXPECTED_FSTRIM_CMD) {
            val fstrimArgv = listOf("sm", "fstrim")
            actions += BeastPlannedAction(
                id = "storage_fstrim",
                kind = BeastActionKind.FSTRIM,
                command = fstrimArgv.joinToString(" "),
                argv = fstrimArgv
            )
        }

        // 4. UI Snappiness animation scales (validated finite float 0.0..2.0)
        val validAnimScale = parseValidAnimationScale(catalog.universalCore.uiSnappiness.animationScale)
        if (validAnimScale != null) {
            for (scaleKey in ANIMATION_SCALE_KEYS) {
                val argv = listOf("settings", "put", "global", scaleKey, validAnimScale)
                actions += BeastPlannedAction(
                    id = "anim_$scaleKey",
                    kind = BeastActionKind.ANIMATION_SCALE,
                    command = argv.joinToString(" "),
                    argv = argv,
                    settingNamespace = "global",
                    settingKey = scaleKey,
                    settingValue = validAnimScale
                )
            }
        }

        // 5. Hardware Game Driver opt-in (merges with existing user opt-ins; never clobbers)
        val gameDriver = catalog.universalCore.hardwareGameDriver
        val validGamePackages = installedGamePackages
            .map { it.trim() }
            .filter { isValidPackageName(it) && it !in deepSleepSet }
            .distinct()

        if (sdkInt >= gameDriver.minSdk && validGamePackages.isNotEmpty()) {
            val mergedProdCsv = mergePackageCsv(existingGameDriverOptInCsv, validGamePackages)
            if (isAllowedSettingKey("global", gameDriver.globalSettingKey) &&
                mergedProdCsv != null &&
                isValidPackageCsv(mergedProdCsv)
            ) {
                val argv = listOf("settings", "put", "global", gameDriver.globalSettingKey, mergedProdCsv)
                actions += BeastPlannedAction(
                    id = "game_driver_production",
                    kind = BeastActionKind.GAME_DRIVER_OPT_IN,
                    command = argv.joinToString(" "),
                    argv = argv,
                    settingNamespace = "global",
                    settingKey = gameDriver.globalSettingKey,
                    settingValue = mergedProdCsv
                )
            }
            if (sdkInt <= gameDriver.legacyMaxSdk &&
                isAllowedSettingKey("global", gameDriver.legacySettingKey)
            ) {
                val mergedLegacyCsv = mergePackageCsv(existingLegacyDriverOptInCsv, validGamePackages)
                if (mergedLegacyCsv != null && isValidPackageCsv(mergedLegacyCsv)) {
                    val argv = listOf("settings", "put", "global", gameDriver.legacySettingKey, mergedLegacyCsv)
                    actions += BeastPlannedAction(
                        id = "game_driver_legacy",
                        kind = BeastActionKind.GAME_DRIVER_OPT_IN,
                        command = argv.joinToString(" "),
                        argv = argv,
                        settingNamespace = "global",
                        settingKey = gameDriver.legacySettingKey,
                        settingValue = mergedLegacyCsv
                    )
                }
            }
        }

        // 6. OEM performance settings (strict allowlist + explicit opt-in cautions)
        for (perf in oemProfile.performanceSettings) {
            if (!isAllowedSettingKey(perf.namespace, perf.key) || !isValidScalarValue(perf.value)) continue
            val isCaution = perf.requiresExplicitUserOptIn
            val argv = listOf("settings", "put", perf.namespace, perf.key, perf.value)
            actions += BeastPlannedAction(
                id = "perf_${perf.namespace}_${perf.key}",
                kind = BeastActionKind.PERFORMANCE_SETTING,
                command = argv.joinToString(" "),
                argv = argv,
                settingNamespace = perf.namespace,
                settingKey = perf.key,
                settingValue = perf.value,
                requiresExplicitOptIn = isCaution,
                risk = if (isCaution) BeastActionRisk.CAUTION_THERMAL_GUARD else BeastActionRisk.SAFE_REVERSIBLE,
                cautionCode = perf.cautionCode
            )
        }

        // 7. Per-package native ARM64 (-m speed) ART compilation (never piped; no --compile-layouts on SDK 31+)
        val artRule = catalog.universalCore.artSpeedCompile
        if (artRule.enabled && sdkInt >= artRule.minSdk) {
            val compileTargets = linkedSetOf<String>()
            validGamePackages.forEach { compileTargets.add(it) }
            artRule.alwaysIncludeSystemPackages
                .map { it.trim() }
                .filter { isValidPackageName(it) }
                .forEach { compileTargets.add(it) }
            extraPriorityPackages
                .map { it.trim() }
                .filter { isValidPackageName(it) && it !in deepSleepSet }
                .forEach { compileTargets.add(it) }

            for (pkg in compileTargets) {
                val argv = listOf("cmd", "package", "compile", "-m", "speed", "-f", pkg)
                actions += BeastPlannedAction(
                    id = "art_speed_$pkg",
                    kind = BeastActionKind.ART_SPEED_COMPILE,
                    command = argv.joinToString(" "),
                    argv = argv,
                    targetPackage = pkg
                )
            }
        }

        // 8. OEM throttler packages (SDK-gated for One UI 6/7 SDHM back-throttling safety!)
        val isSdhmRisk = sdkInt >= oemProfile.throttlerSdhmWarningFromSdk
        val canAutoDisableThrottler = sdkInt <= oemProfile.throttlerMaxAutoDisableSdk && !isSdhmRisk
        addScopedDisableActions(
            packages = oemProfile.throttlerPackages,
            idPrefix = "throttler",
            protectedSet = protectedSet,
            deepSleepSet = deepSleepSet,
            skippedProtected = skippedProtected,
            skippedDeepSleep = skippedDeepSleep,
            actions = actions,
            requiresExplicitOptIn = !canAutoDisableThrottler,
            risk = if (canAutoDisableThrottler) {
                BeastActionRisk.SAFE_REVERSIBLE
            } else {
                BeastActionRisk.CAUTION_SDHM_BACK_THROTTLE
            },
            cautionCode = if (canAutoDisableThrottler) null else "sdhm_back_throttle"
        )

        // 9. Install security scanners (e.g., McAfee) — ALWAYS require explicit user opt-in!
        addScopedDisableActions(
            packages = oemProfile.installScannerPackages,
            idPrefix = "scanner",
            protectedSet = protectedSet,
            deepSleepSet = deepSleepSet,
            skippedProtected = skippedProtected,
            skippedDeepSleep = skippedDeepSleep,
            actions = actions,
            requiresExplicitOptIn = true,
            risk = BeastActionRisk.CAUTION_SECURITY_SCANNER,
            cautionCode = "security_scanner"
        )

        // 10. Verified safe OEM telemetry bloat (user 0 only, strict protected + deep-sleep shields)
        addScopedDisableActions(
            packages = oemProfile.safeTelemetryBloat,
            idPrefix = "bloat",
            protectedSet = protectedSet,
            deepSleepSet = deepSleepSet,
            skippedProtected = skippedProtected,
            skippedDeepSleep = skippedDeepSleep,
            actions = actions,
            requiresExplicitOptIn = false,
            risk = BeastActionRisk.SAFE_REVERSIBLE,
            cautionCode = null
        )

        val blockReboot = redLines.blockAutoRebootWhenHotspotActive && isHotspotActive
        return BeastActionPlan(
            oemKey = oemKey,
            sdkInt = sdkInt,
            physicalRamMb = physicalRamMb,
            virtualRamProtectedDueToLowRam = virtualRamProtectedLowRam,
            skippedProtectedPackages = skippedProtected.toList(),
            skippedDeepSleepPackages = skippedDeepSleep.toList(),
            canSuggestAutoReboot = !blockReboot,
            rebootGuardReason = if (blockReboot) RebootGuardReason.HOTSPOT_ACTIVE else RebootGuardReason.NONE,
            requiresRebootAfterApply = requiresRebootAfterApply,
            actions = actions
        )
    }

    /**
     * Detects packages whose ART dexopt state reverted from `speed` (e.g., after a Play Store update).
     */
    fun detectRecompileNeededPackages(
        dexoptStatusByPackage: Map<String, String>,
        priorityPackages: Set<String>
    ): List<String> {
        return priorityPackages
            .filter { isValidPackageName(it) }
            .filter { pkg ->
                val status = dexoptStatusByPackage[pkg]?.trim()?.lowercase(Locale.ROOT) ?: return@filter false
                status !in OPTIMAL_DEXOPT_STATES && status in DEGRADED_DEXOPT_STATES
            }
            .sorted()
    }

    /**
     * Generates deterministic, strictly user-0 scoped rollback commands from a saved snapshot.
     * - Verifies device identity when caller passes current device metadata (blocks cross-device restore).
     * - Treats both `null`, blank, and Android's literal `"null"` output as unset.
     * - Uses semantic defaults for known settings (`cached_apps_freezer`, animation scales) when unset.
     * - Restores only recorded `previousAppOps` entries with `--user 0`.
     * - Never enables packages that were originally deep-sleeping or already disabled.
     */
    fun buildRollbackPlan(
        snapshot: BeastRollbackSnapshot,
        currentDeviceModel: String? = null,
        currentSdkInt: Int? = null,
        currentOemKey: String? = null,
        ruleCatalog: BeastRuleCatalog? = null
    ): BeastRollbackPlan {
        if ((currentDeviceModel != null && snapshot.deviceModel != currentDeviceModel) ||
            (currentSdkInt != null && snapshot.sdkInt != currentSdkInt) ||
            (currentOemKey != null && snapshot.oemKey != currentOemKey)
        ) {
            return BeastRollbackPlan(
                commands = emptyList(),
                requiresReboot = false,
                skippedDueToDeviceMismatch = true
            )
        }

        val cmds = mutableListOf<BeastRollbackCommand>()
        var requiresReboot = snapshot.requiresRebootToRestoreSwap

        for (setting in snapshot.settings) {
            if (!isAllowedSettingKey(setting.namespace, setting.key)) continue
            if (setting.key in VIRTUAL_RAM_KEYS) requiresReboot = true

            val rawPrev = setting.previousValue?.trim()
            val isUnset = rawPrev.isNullOrEmpty() || rawPrev.equals("null", ignoreCase = true)
            if (isUnset) {
                val fallbackDefault = resolveSemanticRollbackDefault(setting.key, ruleCatalog)
                if (fallbackDefault != null) {
                    val argv = listOf("settings", "put", setting.namespace, setting.key, fallbackDefault)
                    cmds += BeastRollbackCommand(argv.joinToString(" "), argv)
                } else {
                    val argv = listOf("settings", "delete", setting.namespace, setting.key)
                    cmds += BeastRollbackCommand(argv.joinToString(" "), argv)
                }
            } else {
                val isValid = if (setting.key in CSV_SETTING_KEYS) {
                    isValidPackageCsv(rawPrev)
                } else {
                    isValidScalarValue(rawPrev)
                }
                if (isValid) {
                    val argv = listOf("settings", "put", setting.namespace, setting.key, rawPrev)
                    cmds += BeastRollbackCommand(argv.joinToString(" "), argv)
                }
            }
        }

        for (cfg in snapshot.deviceConfigs) {
            if (cfg.namespace != FREEZER_NAMESPACE || cfg.key != "use_freezer") continue
            val rawPrev = cfg.previousValue?.trim()
            val isUnset = rawPrev.isNullOrEmpty() || rawPrev.equals("null", ignoreCase = true)
            val argv = if (isUnset) {
                listOf("cmd", "device_config", "delete", cfg.namespace, cfg.key)
            } else if (isValidScalarValue(rawPrev)) {
                listOf("cmd", "device_config", "put", cfg.namespace, cfg.key, rawPrev)
            } else {
                continue
            }
            cmds += BeastRollbackCommand(argv.joinToString(" "), argv)
        }

        for (pkgState in snapshot.packages) {
            val pkg = pkgState.packageName.trim()
            if (!isValidPackageName(pkg)) continue

            // Restore only the exact previously recorded AppOps (scoped strictly to --user 0)
            for ((opName, prevMode) in pkgState.previousAppOps) {
                val cleanOp = opName.trim()
                val cleanMode = prevMode.trim().lowercase(Locale.ROOT)
                if (isValidAppOpName(cleanOp) && cleanMode in ALLOWED_APPOP_MODES) {
                    val argv = listOf("cmd", "appops", "set", "--user", "0", pkg, cleanOp, cleanMode)
                    cmds += BeastRollbackCommand(argv.joinToString(" "), argv)
                }
            }

            // Never enable packages that were originally deep-sleeping or already disabled before Beast Mode
            if (!pkgState.originallyDeepSleeping && !pkgState.wasAlreadyDisabled && pkgState.disabledByBeastMode) {
                val argv = listOf("pm", "enable", "--user", "0", pkg)
                cmds += BeastRollbackCommand(argv.joinToString(" "), argv)
            }
        }

        return BeastRollbackPlan(
            commands = cmds,
            requiresReboot = requiresReboot,
            skippedDueToDeviceMismatch = false
        )
    }

    /**
     * Produces safe, short pre-game refresh commands (`QuickGameBoost`).
     * Excludes blunt `am kill-all` (avoids cold-restart CPU spikes / placebo behavior).
     */
    fun buildQuickGameBoostCommands(
        catalog: BeastRuleCatalog,
        oemProfile: OemBeastProfile,
        sdkInt: Int,
        includeThrottlerForceStop: Boolean = false
    ): List<BeastRollbackCommand> {
        val cmds = mutableListOf<BeastRollbackCommand>()
        val protectedSet = oemProfile.protectedPackages.map { it.trim() }.toSet() +
            BeastRuleCatalogParser.SELF_PACKAGES
        val isSdhmRisk = sdkInt >= oemProfile.throttlerSdhmWarningFromSdk
        if (includeThrottlerForceStop && sdkInt <= oemProfile.throttlerMaxAutoDisableSdk && !isSdhmRisk) {
            for (pkg in oemProfile.throttlerPackages) {
                val clean = pkg.trim()
                if (isValidPackageName(clean) && clean !in protectedSet) {
                    val argv = listOf("am", "force-stop", clean)
                    cmds += BeastRollbackCommand(argv.joinToString(" "), argv)
                }
            }
        }
        val storage = catalog.universalCore.storageMaintenance
        if (storage.trimCachesCmd == BeastRuleCatalogParser.EXPECTED_TRIM_CACHES_CMD) {
            val argv = listOf("pm", "trim-caches", "999G")
            cmds += BeastRollbackCommand(argv.joinToString(" "), argv)
        }
        if (storage.fstrimCmd == BeastRuleCatalogParser.EXPECTED_FSTRIM_CMD) {
            val argv = listOf("sm", "fstrim")
            cmds += BeastRollbackCommand(argv.joinToString(" "), argv)
        }
        return cmds
    }

    private fun resolveSemanticRollbackDefault(key: String, ruleCatalog: BeastRuleCatalog?): String? {
        return when (key) {
            "cached_apps_freezer" -> ruleCatalog?.universalCore?.cachedAppsFreezer?.rollbackValue ?: "device_default"
            in ANIMATION_SCALE_KEYS -> ruleCatalog?.universalCore?.uiSnappiness?.rollbackAnimationScale ?: "1.0"
            else -> null
        }
    }

    private fun mergePackageCsv(existingCsv: String?, packagesToAdd: List<String>): String? {
        val merged = linkedSetOf<String>()
        existingCsv
            ?.takeUnless { it.isBlank() || it.trim().equals("null", ignoreCase = true) }
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { isValidPackageName(it) }
            ?.forEach { merged.add(it) }
        packagesToAdd.forEach { merged.add(it) }
        if (merged.isEmpty()) return null
        return merged.joinToString(",")
    }

    private fun addScopedDisableActions(
        packages: List<String>,
        idPrefix: String,
        protectedSet: Set<String>,
        deepSleepSet: Set<String>,
        skippedProtected: MutableSet<String>,
        skippedDeepSleep: MutableSet<String>,
        actions: MutableList<BeastPlannedAction>,
        requiresExplicitOptIn: Boolean,
        risk: BeastActionRisk,
        cautionCode: String?
    ) {
        for (rawPkg in packages) {
            val pkg = rawPkg.trim()
            if (!isValidPackageName(pkg)) continue
            if (pkg in protectedSet) {
                skippedProtected += pkg
                continue
            }
            if (pkg in deepSleepSet) {
                skippedDeepSleep += pkg
                continue
            }
            val argv = listOf("pm", "disable-user", "--user", "0", pkg)
            actions += BeastPlannedAction(
                id = "${idPrefix}_$pkg",
                kind = BeastActionKind.DISABLE_PACKAGE,
                command = argv.joinToString(" "),
                argv = argv,
                targetPackage = pkg,
                requiresExplicitOptIn = requiresExplicitOptIn,
                risk = risk,
                cautionCode = cautionCode
            )
        }
    }

    companion object {
        private const val GENERIC_OEM_KEY = "aosp_generic"
        private const val FREEZER_NAMESPACE = "activity_manager_native_boot"
        private const val MAX_CSV_LENGTH = 4096

        private val TOKEN_SPLIT_REGEX = Regex("""[^a-z0-9]+""")
        private val PACKAGE_REGEX = Regex("""^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$""")
        private val SCALAR_VALUE_REGEX = Regex("""^[A-Za-z0-9][A-Za-z0-9_.-]{0,127}$""")
        private val APPOP_NAME_REGEX = Regex("""^[A-Z][A-Z0-9_]{1,63}$""")

        private val ANIMATION_SCALE_KEYS = listOf(
            "window_animation_scale",
            "transition_animation_scale",
            "animator_duration_scale"
        )
        private val VIRTUAL_RAM_KEYS = setOf(
            "ram_expand_size",
            "miui_extm_enable",
            "oplus_customize_ram_expand_size"
        )
        private val CSV_SETTING_KEYS = setOf(
            "updatable_driver_production_opt_in_apps",
            "game_driver_opt_in_apps"
        )
        private val ALLOWED_SETTING_KEYS_BY_NAMESPACE: Map<String, Set<String>> = mapOf(
            "global" to setOf(
                "ram_expand_size",
                "miui_extm_enable",
                "oplus_customize_ram_expand_size",
                "cached_apps_freezer",
                "window_animation_scale",
                "transition_animation_scale",
                "animator_duration_scale",
                "updatable_driver_production_opt_in_apps",
                "game_driver_opt_in_apps",
                "sem_enhanced_cpu_responsiveness"
            ),
            "secure" to setOf(
                "game_auto_temperature_control",
                "game_bixby_block"
            )
        )
        private val ALLOWED_APPOP_MODES = setOf("allow", "ignore", "deny", "default", "foreground")

        private val OPTIMAL_DEXOPT_STATES = setOf("speed", "everything")
        private val DEGRADED_DEXOPT_STATES = setOf(
            "extract",
            "verify",
            "quicken",
            "speed-profile",
            "run-from-apk",
            "install-dm",
            "assume-verified"
        )

        fun isValidPackageName(value: String): Boolean = PACKAGE_REGEX.matches(value)
        fun isValidPackageCsv(csv: String): Boolean {
            if (csv.isEmpty() || csv.length > MAX_CSV_LENGTH) return false
            return csv.split(',').all { isValidPackageName(it) }
        }

        private fun isAllowedSettingKey(namespace: String, key: String): Boolean {
            return ALLOWED_SETTING_KEYS_BY_NAMESPACE[namespace]?.contains(key) == true
        }

        private fun isValidScalarValue(value: String): Boolean = SCALAR_VALUE_REGEX.matches(value)
        private fun isValidAppOpName(value: String): Boolean = APPOP_NAME_REGEX.matches(value)

        private fun parseValidAnimationScale(raw: String): String? {
            val trimmed = raw.trim()
            if (!isValidScalarValue(trimmed)) return null
            val parsed = trimmed.toFloatOrNull() ?: return null
            return if (parsed.isFinite() && parsed in 0.0f..2.0f) trimmed else null
        }
    }
}
