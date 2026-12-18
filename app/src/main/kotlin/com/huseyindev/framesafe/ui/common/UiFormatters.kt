package com.huseyindev.framesafe.ui.common

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.hardware.ThermalSeverity
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.ComfortTier
import com.huseyindev.framesafe.data.prefs.AppLanguage
import com.huseyindev.framesafe.domain.resolver.DeviceClassification
import com.huseyindev.framesafe.ui.theme.FrameSafeColors
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Resolves the active UI language tag ("tr", "en", "id", "pt-BR", or "es") for localized
 * formatting and JSON [com.huseyindev.framesafe.data.model.LocalizedText] fallback lookup.
 */
fun resolveLanguageCode(language: AppLanguage, systemLocale: Locale = Locale.getDefault()): String {
    return when (language) {
        AppLanguage.TURKISH -> "tr"
        AppLanguage.ENGLISH -> "en"
        AppLanguage.INDONESIAN -> "id"
        AppLanguage.PORTUGUESE_BR -> "pt-BR"
        AppLanguage.SPANISH -> "es"
        AppLanguage.SYSTEM -> {
            val sysLang = systemLocale.language.lowercase(Locale.ROOT)
            when {
                sysLang.startsWith("tr") -> "tr"
                sysLang == "id" || sysLang == "in" -> "id"
                sysLang.startsWith("pt") -> "pt-BR"
                sysLang.startsWith("es") -> "es"
                else -> "en"
            }
        }
    }
}

/**
 * Creates a localized [Context] for instant in-app language switching across API 26–36.
 */
fun Context.withAppLanguage(language: AppLanguage): Context {
    val targetCode = language.code ?: return this
    val locale = Locale.forLanguageTag(targetCode)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    return createConfigurationContext(config)
}

fun readableSocName(
    hardware: HardwareScanResult,
    classification: DeviceClassification?,
    unknownFallback: String
): String {
    val matched = classification?.matchedSoc?.displayName
    if (!matched.isNullOrBlank()) return matched

    val raw = listOf(hardware.soc.manufacturer, hardware.soc.primaryCode)
        .filter { it.isNotBlank() }
        .joinToString(" ")
    return raw.ifBlank { unknownFallback }
}

fun formatEpochTimestamp(epochMs: Long, languageCode: String): String {
    val normalized = languageCode.lowercase(Locale.ROOT)
    val locale = when {
        normalized.startsWith("tr") -> Locale.forLanguageTag("tr-TR")
        normalized == "id" || normalized == "in" -> Locale.forLanguageTag("id-ID")
        normalized.startsWith("pt") -> Locale.forLanguageTag("pt-BR")
        normalized.startsWith("es") -> Locale.forLanguageTag("es-419")
        else -> Locale.US
    }
    val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale)
    return fmt.format(Date(epochMs))
}

@Composable
fun thermalLabel(severity: ThermalSeverity): String = when (severity) {
    ThermalSeverity.NONE -> stringResource(R.string.thermal_none)
    ThermalSeverity.LIGHT -> stringResource(R.string.thermal_light)
    ThermalSeverity.MODERATE -> stringResource(R.string.thermal_moderate)
    ThermalSeverity.SEVERE -> stringResource(R.string.thermal_severe)
    ThermalSeverity.CRITICAL -> stringResource(R.string.thermal_critical)
    ThermalSeverity.UNSUPPORTED -> stringResource(R.string.thermal_unsupported)
}

fun thermalStatusColor(severity: ThermalSeverity, tempCelsius: Float?): Color {
    return when {
        severity.level >= ThermalSeverity.SEVERE.level || (tempCelsius != null && tempCelsius >= 42f) -> FrameSafeColors.Danger
        severity.level >= ThermalSeverity.MODERATE.level || (tempCelsius != null && tempCelsius >= 39f) -> FrameSafeColors.Warning
        else -> FrameSafeColors.Success
    }
}

@Composable
fun tierLabel(tier: ComfortTier): String = when (tier) {
    ComfortTier.TIER_S -> stringResource(R.string.tier_s)
    ComfortTier.TIER_A -> stringResource(R.string.tier_a)
    ComfortTier.TIER_B -> stringResource(R.string.tier_b)
    ComfortTier.TIER_C -> stringResource(R.string.tier_c)
    ComfortTier.TIER_D -> stringResource(R.string.tier_d)
}

@Composable
fun comfortModeLabel(mode: ComfortMode): String = when (mode) {
    ComfortMode.COOL_BATTERY -> stringResource(R.string.mode_cool_battery)
    ComfortMode.BALANCED -> stringResource(R.string.mode_balanced)
    ComfortMode.MAX_STABLE -> stringResource(R.string.mode_max_stable)
}

@Composable
fun shortComfortModeLabel(mode: ComfortMode): String = when (mode) {
    ComfortMode.COOL_BATTERY -> stringResource(R.string.mode_short_cool)
    ComfortMode.BALANCED -> stringResource(R.string.mode_short_balanced)
    ComfortMode.MAX_STABLE -> stringResource(R.string.mode_short_max)
}

fun formatTempDeltaCelsius(deltaCelsius: Float, locale: Locale = Locale.getDefault()): String {
    val sign = when {
        deltaCelsius > 0.05f -> "+"
        deltaCelsius < -0.05f -> "-"
        else -> "±"
    }
    return String.format(locale, "%s%.1f°C", sign, abs(deltaCelsius))
}
