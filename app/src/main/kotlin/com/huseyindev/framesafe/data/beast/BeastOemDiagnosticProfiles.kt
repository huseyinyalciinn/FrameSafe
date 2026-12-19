package com.huseyindev.framesafe.data.beast

import java.util.Locale

/**
 * Pure-Kotlin, Play-safe read-only OEM Virtual RAM diagnostic profiles for Katman 1.
 * Contains ZERO privileged commands or package lists.
 */
object BeastOemDiagnosticProfiles {
    const val MIN_PHYSICAL_RAM_MB_FOR_VRAM_DISABLE = 5200
    const val GENERIC_OEM_KEY = "aosp_generic"

    private val TOKEN_SPLIT_REGEX = Regex("""[^a-z0-9]+""")

    private val profiles: Map<String, OemDiagnosticProfile> = linkedMapOf(
        "samsung" to OemDiagnosticProfile(
            manufacturerMatches = listOf("samsung"),
            virtualRamSetting = VirtualRamSettingRule(
                namespace = "global",
                key = "ram_expand_size",
                disableValueWhenHighRam = "0",
                safeValueWhenLowRam = "2048",
                requiresRebootForKernelTeardown = true,
                isSystemPropertyOnlyHint = false,
                isBooleanFlag = false,
                nativeSettingsHint = "Settings > Device care > Memory > RAM Plus"
            )
        ),
        "xiaomi" to OemDiagnosticProfile(
            manufacturerMatches = listOf("xiaomi", "redmi", "poco"),
            virtualRamSetting = VirtualRamSettingRule(
                namespace = "global",
                key = "miui_extm_enable",
                disableValueWhenHighRam = "0",
                safeValueWhenLowRam = "1",
                requiresRebootForKernelTeardown = true,
                isSystemPropertyOnlyHint = true,
                isBooleanFlag = true,
                nativeSettingsHint = "Settings > Additional settings > Memory extension"
            )
        ),
        "oppo_realme_oneplus" to OemDiagnosticProfile(
            manufacturerMatches = listOf("oppo", "realme", "oneplus"),
            virtualRamSetting = VirtualRamSettingRule(
                namespace = "global",
                key = "oplus_customize_ram_expand_size",
                disableValueWhenHighRam = "0",
                safeValueWhenLowRam = "2048",
                requiresRebootForKernelTeardown = true,
                isSystemPropertyOnlyHint = false,
                isBooleanFlag = false,
                nativeSettingsHint = "Settings > About device > RAM > RAM Expansion"
            )
        ),
        "vivo" to OemDiagnosticProfile(
            manufacturerMatches = listOf("vivo", "iqoo"),
            virtualRamSetting = VirtualRamSettingRule(
                namespace = "global",
                key = "ram_expand_size",
                disableValueWhenHighRam = "0",
                safeValueWhenLowRam = "2048",
                requiresRebootForKernelTeardown = true,
                isSystemPropertyOnlyHint = true,
                isBooleanFlag = false,
                nativeSettingsHint = "Settings > RAM & storage space > RAM"
            )
        ),
        GENERIC_OEM_KEY to OemDiagnosticProfile(
            manufacturerMatches = listOf("google", "motorola", "asus", "sony", "nothing", "honor", "huawei", "*"),
            virtualRamSetting = null
        )
    )

    fun resolve(manufacturer: String, brand: String = ""): Pair<String, OemDiagnosticProfile> {
        val mfgNorm = manufacturer.trim().lowercase(Locale.ROOT)
        val brandNorm = brand.trim().lowercase(Locale.ROOT)
        val mfgTokens = mfgNorm.split(TOKEN_SPLIT_REGEX).filter { it.isNotEmpty() }.toSet()
        val brandTokens = brandNorm.split(TOKEN_SPLIT_REGEX).filter { it.isNotEmpty() }.toSet()

        for ((key, profile) in profiles) {
            if (key == GENERIC_OEM_KEY) continue
            val matched = profile.manufacturerMatches.any { raw ->
                val p = raw.trim().lowercase(Locale.ROOT)
                p.isNotEmpty() && p != "*" && (mfgNorm == p || (brandNorm.isNotEmpty() && brandNorm == p))
            }
            if (matched) return key to profile
        }

        for ((key, profile) in profiles) {
            if (key == GENERIC_OEM_KEY) continue
            val matched = profile.manufacturerMatches.any { raw ->
                val p = raw.trim().lowercase(Locale.ROOT)
                p.isNotEmpty() && p != "*" && (p in mfgTokens || p in brandTokens)
            }
            if (matched) return key to profile
        }

        return GENERIC_OEM_KEY to profiles.getValue(GENERIC_OEM_KEY)
    }
}
