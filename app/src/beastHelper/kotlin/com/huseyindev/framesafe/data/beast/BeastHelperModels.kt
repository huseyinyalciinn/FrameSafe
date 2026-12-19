package com.huseyindev.framesafe.data.beast

import android.content.Context
import kotlinx.serialization.Serializable

/**
 * Privileged Beast Mode Helper models isolated strictly to the `beastHelper` flavor.
 * Never compiled or packaged into the `play` Play Store AAB (`C1` isolation gate).
 */
@Serializable
data class BeastRuleCatalog(
    val schemaVersion: Int,
    val catalogVersion: String,
    val safetyRedLines: SafetyRedLines,
    val universalCore: UniversalCoreRules,
    val oemProfiles: Map<String, OemBeastProfile> = emptyMap()
)

@Serializable
data class SafetyRedLines(
    val neverTouchGameDataOrObb: Boolean = true,
    val neverUseSystemAlertWindow: Boolean = true,
    val neverRunPmClearOnUserApps: Boolean = true,
    val neverEnableDeepSleepingUserApps: Boolean = true,
    val alwaysScopeUserZero: Boolean = true,
    val blockAutoRebootWhenHotspotActive: Boolean = true,
    val minPhysicalRamMbForVirtualRamDisable: Int = 5200
)

@Serializable
data class UniversalCoreRules(
    val artSpeedCompile: ArtSpeedCompileRule,
    val storageMaintenance: StorageMaintenanceRule,
    val cachedAppsFreezer: CachedAppsFreezerRule,
    val uiSnappiness: UiSnappinessRule,
    val hardwareGameDriver: HardwareGameDriverRule
)

@Serializable
data class ArtSpeedCompileRule(
    val enabled: Boolean = true,
    val minSdk: Int = 26,
    val mustInvokePerPackageWithoutStdinPipe: Boolean = true,
    val skipDeprecatedCompileLayoutsFromSdk: Int = 31,
    val alwaysIncludeSystemPackages: List<String> = emptyList()
)

@Serializable
data class StorageMaintenanceRule(
    val trimCachesCmd: String = "pm trim-caches 999G",
    val fstrimCmd: String = "sm fstrim"
)

@Serializable
data class CachedAppsFreezerRule(
    val minSdk: Int = 31,
    val deviceConfigCmd: String = "cmd device_config put activity_manager_native_boot use_freezer true",
    val globalSettingKey: String = "cached_apps_freezer",
    val globalSettingValue: String = "enabled",
    val rollbackValue: String = "device_default"
)

@Serializable
data class UiSnappinessRule(
    val animationScale: String = "0.5",
    val rollbackAnimationScale: String = "1.0"
)

@Serializable
data class HardwareGameDriverRule(
    val minSdk: Int = 29,
    val globalSettingKey: String = "updatable_driver_production_opt_in_apps",
    val legacySettingKey: String = "game_driver_opt_in_apps",
    val legacyMaxSdk: Int = 31
)

@Serializable
data class OemBeastProfile(
    val manufacturerMatches: List<String> = emptyList(),
    val virtualRamSetting: VirtualRamSettingRule? = null,
    val performanceSettings: List<PerformanceSettingRule> = emptyList(),
    val throttlerPackages: List<String> = emptyList(),
    val throttlerMaxAutoDisableSdk: Int = 33,
    val throttlerSdhmWarningFromSdk: Int = 34,
    val installScannerPackages: List<String> = emptyList(),
    val safeTelemetryBloat: List<String> = emptyList(),
    val protectedPackages: List<String> = emptyList()
)

@Serializable
data class PerformanceSettingRule(
    val namespace: String = "global",
    val key: String,
    val value: String,
    val requiresExplicitUserOptIn: Boolean = false,
    val cautionCode: String? = null
)

// --- Rollback Snapshot (Device-Only DataStore Persistence) ---

@Serializable
data class BeastRollbackSnapshot(
    val schemaVersion: Int = 1,
    val capturedAtEpochMs: Long,
    val deviceModel: String,
    val sdkInt: Int,
    val oemKey: String,
    val requiresRebootToRestoreSwap: Boolean = false,
    val settings: List<BeastSettingState> = emptyList(),
    val deviceConfigs: List<BeastDeviceConfigState> = emptyList(),
    val packages: List<BeastPackageState> = emptyList()
)

@Serializable
data class BeastSettingState(
    val namespace: String,
    val key: String,
    val previousValue: String? = null,
    val appliedValue: String
)

@Serializable
data class BeastDeviceConfigState(
    val namespace: String,
    val key: String,
    val previousValue: String? = null,
    val appliedValue: String
)

@Serializable
data class BeastPackageState(
    val packageName: String,
    val originallyDeepSleeping: Boolean = false,
    val wasAlreadyDisabled: Boolean = false,
    val disabledByBeastMode: Boolean = false,
    val previousAppOps: Map<String, String> = emptyMap()
)

sealed interface BeastRollbackLoadResult {
    data object Missing : BeastRollbackLoadResult
    data class Loaded(val snapshot: BeastRollbackSnapshot) : BeastRollbackLoadResult
    data class Corrupt(val rawLength: Int) : BeastRollbackLoadResult
}

data class BeastRollbackCommand(
    val command: String,
    val argv: List<String>
)

data class BeastRollbackPlan(
    val commands: List<BeastRollbackCommand>,
    val requiresReboot: Boolean,
    val skippedDueToDeviceMismatch: Boolean = false
) {
    val commandStrings: List<String> get() = commands.map { it.command }
}

// --- Adaptive Rule Engine Output Models ---

enum class BeastActionKind {
    VIRTUAL_RAM_DISABLE,
    NATIVE_SETTINGS_GUIDE,
    ART_SPEED_COMPILE,
    TRIM_CACHES,
    FSTRIM,
    DEVICE_CONFIG_FREEZER,
    GLOBAL_FREEZER_FLAG,
    ANIMATION_SCALE,
    GAME_DRIVER_OPT_IN,
    PERFORMANCE_SETTING,
    DISABLE_PACKAGE
}

enum class BeastActionRisk {
    SAFE_REVERSIBLE,
    CAUTION_SDHM_BACK_THROTTLE,
    CAUTION_SECURITY_SCANNER,
    CAUTION_THERMAL_GUARD
}

enum class RebootGuardReason {
    NONE,
    HOTSPOT_ACTIVE
}

data class BeastPlannedAction(
    val id: String,
    val kind: BeastActionKind,
    val command: String? = null,
    val argv: List<String> = emptyList(),
    val targetPackage: String? = null,
    val settingNamespace: String? = null,
    val settingKey: String? = null,
    val settingValue: String? = null,
    val nativeSettingsHint: String? = null,
    val requiresReboot: Boolean = false,
    val requiresExplicitOptIn: Boolean = false,
    val risk: BeastActionRisk = BeastActionRisk.SAFE_REVERSIBLE,
    val cautionCode: String? = null
)

data class BeastActionPlan(
    val oemKey: String,
    val sdkInt: Int,
    val physicalRamMb: Long,
    val virtualRamProtectedDueToLowRam: Boolean,
    val skippedProtectedPackages: List<String>,
    val skippedDeepSleepPackages: List<String>,
    val canSuggestAutoReboot: Boolean,
    val rebootGuardReason: RebootGuardReason,
    val requiresRebootAfterApply: Boolean,
    val actions: List<BeastPlannedAction>
) {
    val defaultSafeActions: List<BeastPlannedAction>
        get() = actions.filter { !it.requiresExplicitOptIn && it.command != null }

    val optInCautionActions: List<BeastPlannedAction>
        get() = actions.filter { it.requiresExplicitOptIn }

    val nativeGuideActions: List<BeastPlannedAction>
        get() = actions.filter { it.kind == BeastActionKind.NATIVE_SETTINGS_GUIDE }
}

/**
 * Loads the `beastHelper`-only `assets/beast_rules_v1.json` catalog without network access.
 */
class AndroidBeastRuleLoader(
    private val context: Context
) {
    @Volatile
    private var cachedCatalog: BeastRuleCatalog? = null

    fun loadBundledCatalog(): BeastRuleCatalog {
        cachedCatalog?.let { return it }
        val raw = context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        return BeastRuleCatalogParser.decodeCatalog(raw).also { cachedCatalog = it }
    }

    companion object {
        const val ASSET_NAME = "beast_rules_v1.json"
    }
}
