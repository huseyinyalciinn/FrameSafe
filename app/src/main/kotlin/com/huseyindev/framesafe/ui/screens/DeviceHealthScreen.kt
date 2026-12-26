package com.huseyindev.framesafe.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.beast.BeastBottleneck
import com.huseyindev.framesafe.data.beast.BeastBottleneckKind
import com.huseyindev.framesafe.data.beast.BeastBottleneckSeverity
import com.huseyindev.framesafe.data.beast.BeastDiagnosticSnapshot
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.domain.resolver.DeviceClassification
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.TextButton
import com.huseyindev.framesafe.data.session.SessionReportLogic
import com.huseyindev.framesafe.data.session.ThermalVerdict
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import com.huseyindev.framesafe.domain.pro.ThermalFpsStaminaEstimator
import com.huseyindev.framesafe.ui.SessionHistoryUiState
import com.huseyindev.framesafe.ui.common.formatAppTemp
import com.huseyindev.framesafe.ui.common.formatAppTempDelta
import com.huseyindev.framesafe.ui.common.formatGiBFree
import com.huseyindev.framesafe.ui.common.formatGiBRatio
import com.huseyindev.framesafe.ui.common.formatLocalePercent
import com.huseyindev.framesafe.ui.common.formatPowerWattsValue
import com.huseyindev.framesafe.ui.common.formatThermalHeadroomValue
import com.huseyindev.framesafe.ui.common.rememberLiveDisplayFramePacing
import com.huseyindev.framesafe.ui.components.FpsPalAnimatedSectionHost
import com.huseyindev.framesafe.ui.components.FpsPalAutoFitText
import com.huseyindev.framesafe.ui.components.FpsPalSegmentedSubTabs
import com.huseyindev.framesafe.ui.components.FpsPalThermalArcGauge
import com.huseyindev.framesafe.ui.common.readableSocName
import com.huseyindev.framesafe.ui.common.thermalLabel
import com.huseyindev.framesafe.ui.common.thermalStatusColor
import com.huseyindev.framesafe.ui.common.tierLabel
import com.huseyindev.framesafe.ui.theme.FrameSafeColors
import java.util.Locale

@Composable
fun DeviceHealthScreen(
    hardware: HardwareScanResult,
    classification: DeviceClassification?,
    onRefresh: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    modifier: Modifier = Modifier,
    sessionHistory: SessionHistoryUiState = SessionHistoryUiState(),
    beastDiagnostics: BeastDiagnosticSnapshot? = null,
    onClearSessionHistory: () -> Unit = {},
    onOpenStorageSettings: () -> Unit = {},
    onOpenDeveloperSettings: () -> Unit = {},
    onOpenGeneralSettings: () -> Unit = {},
    onOpenBeastCompanionGuide: () -> Unit = {},
    selectedSubTab: Int = 0,
    onSelectSubTab: (Int) -> Unit = {}
) {
    val unknown = stringResource(R.string.hw_unknown)
    val socName = readableSocName(hardware, classification, unknown)
    val tempColor = thermalStatusColor(hardware.thermal.severity, hardware.battery.temperatureCelsius)
    val activeLocale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val liveTabActive = selectedSubTab.coerceIn(0, 2) == 0
    val framePacing = rememberLiveDisplayFramePacing(enabled = liveTabActive)
    val cooldownMin = ThermalFpsStaminaEstimator.estimateCooldownMinutes(hardware.battery.temperatureCelsius)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "health_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.nav_device_health),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_refresh_scan),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item(key = "health_sub_tabs") {
            FpsPalSegmentedSubTabs(
                tabs = listOf(
                    stringResource(R.string.health_tab_live),
                    stringResource(R.string.health_tab_specs),
                    stringResource(R.string.health_tab_history)
                ),
                selectedIndex = selectedSubTab.coerceIn(0, 2),
                onSelect = onSelectSubTab
            )
        }

        item(key = "health_animated_section") {
            FpsPalAnimatedSectionHost(selectedIndex = selectedSubTab.coerceIn(0, 2)) { page ->
                when (page) {
                    0 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, tempColor.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_ui_thermostat),
                                            contentDescription = null,
                                            tint = tempColor
                                        )
                                        Text(
                                            text = stringResource(R.string.health_monitor_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    FpsPalThermalArcGauge(
                                        tempCelsius = hardware.battery.temperatureCelsius,
                                        formattedTemp = formatAppTemp(hardware.battery.temperatureCelsius),
                                        statusLabel = thermalLabel(hardware.thermal.severity),
                                        accentColor = tempColor,
                                        subCaption = if (cooldownMin > 0) {
                                            stringResource(R.string.health_cooldown_est_format, cooldownMin)
                                        } else {
                                            null
                                        }
                                    )

                                    // Live 3-Tile Silicon, Electrical Power & Display Pacing Telemetry Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val watts = hardware.battery.estimatedPowerWatts
                                        val powerText = watts?.let { formatPowerWattsValue(it, activeLocale) }
                                            ?: stringResource(R.string.hw_unknown)
                                        val powerSub = if (hardware.battery.isWirelessCharging) {
                                            stringResource(R.string.health_power_wireless)
                                        } else if (hardware.battery.currentNowMilliamps != null) {
                                            String.format(activeLocale, "%.0f mA", kotlin.math.abs(hardware.battery.currentNowMilliamps))
                                        } else {
                                            stringResource(R.string.health_power_sensor_note)
                                        }
                                        LiveTelemetryMiniTile(
                                            label = stringResource(R.string.health_tile_power),
                                            value = powerText,
                                            sub = powerSub,
                                            accent = if (watts != null && watts >= 5.5f) FrameSafeColors.Warning else FrameSafeColors.Info,
                                            modifier = Modifier.weight(1f)
                                        )

                                        val maxSupportedHz = hardware.display.supportedRefreshRatesHz.maxOrNull()
                                            ?: hardware.display.currentRefreshRateHz
                                        val isHzCapped = maxSupportedHz >= 90 && hardware.display.currentRefreshRateHz <= 60
                                        val fpsVal = if (framePacing.sampleCount >= 12) {
                                            "${framePacing.measuredFps} FPS"
                                        } else {
                                            "${hardware.display.currentRefreshRateHz} Hz"
                                        }
                                        val fpsSub = if (isHzCapped) {
                                            stringResource(R.string.health_hz_capped_short, maxSupportedHz)
                                        } else if (framePacing.sampleCount >= 12) {
                                            formatLocalePercent(framePacing.smoothnessPercent, activeLocale)
                                        } else {
                                            "${hardware.display.currentRefreshRateHz} Hz"
                                        }
                                        LiveTelemetryMiniTile(
                                            label = stringResource(R.string.health_tile_display_fps),
                                            value = fpsVal,
                                            sub = fpsSub,
                                            accent = if (isHzCapped) FrameSafeColors.Warning else FrameSafeColors.Success,
                                            modifier = Modifier.weight(1f)
                                        )

                                        val coresText = if (hardware.cpuTopology.totalCores > 0) {
                                            stringResource(R.string.health_cores_format, hardware.cpuTopology.totalCores)
                                        } else {
                                            unknown
                                        }
                                        val topGhz = hardware.cpuTopology.clusters.firstOrNull()?.maxFreqMhz?.let {
                                            String.format(activeLocale, "%.2f GHz", it / 1000f)
                                        } ?: socName
                                        LiveTelemetryMiniTile(
                                            label = stringResource(R.string.health_tile_cpu),
                                            value = coresText,
                                            sub = topGhz,
                                            accent = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    HorizontalDivider(color = FrameSafeColors.OutlineSubtle)

                                    val batteryText = if (hardware.battery.isCharging) {
                                        stringResource(R.string.hw_battery_charging, hardware.battery.levelPercent)
                                    } else {
                                        stringResource(R.string.hw_battery_discharging, hardware.battery.levelPercent)
                                    }
                                    HealthSpecRow(
                                        label = stringResource(R.string.hw_battery),
                                        value = batteryText
                                    )
                                    HealthSpecRow(
                                        label = stringResource(R.string.hw_ram),
                                        value = stringResource(
                                            R.string.hw_ram_format,
                                            hardware.memory.availableGb,
                                            hardware.memory.totalGb
                                        )
                                    )
                                    val clusterLine = hardware.cpuTopology.formatSummary(activeLocale)
                                    if (clusterLine.isNotBlank()) {
                                        HealthSpecRow(
                                            label = stringResource(R.string.hw_cpu_clusters),
                                            value = clusterLine
                                        )
                                    }
                                    hardware.thermal.thermalHeadroom?.let { headroom ->
                                        HealthSpecRow(
                                            label = stringResource(R.string.hw_thermal_headroom),
                                            value = formatThermalHeadroomValue(
                                                headroom = headroom,
                                                forecastSeconds = hardware.thermal.headroomForecastSeconds,
                                                locale = activeLocale
                                            )
                                        )
                                    }
                                }
                            }

                            beastDiagnostics?.let { diag ->
                                BeastDiagnosticCard(
                                    diagnostics = diag,
                                    locale = activeLocale,
                                    onOpenStorageSettings = onOpenStorageSettings,
                                    onOpenDeveloperSettings = onOpenDeveloperSettings,
                                    onOpenGeneralSettings = onOpenGeneralSettings,
                                    onOpenBeastCompanionGuide = onOpenBeastCompanionGuide
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.health_shortcuts_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = onOpenDisplaySettings,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_ui_brightness_6),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = stringResource(R.string.shortcut_display_settings))
                                }
                                OutlinedButton(
                                    onClick = onOpenBatterySettings,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_ui_battery_charging_full),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = stringResource(R.string.shortcut_battery_settings))
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }

                    1 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_ui_memory),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(R.string.health_identity_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    HealthSpecRow(
                                        label = stringResource(R.string.hw_device),
                                        value = hardware.identity.displayTitle.ifBlank { unknown }
                                    )
                                    HealthSpecRow(
                                        label = stringResource(R.string.hw_codename),
                                        value = hardware.identity.deviceCodeName.ifBlank { unknown }
                                    )
                                    HealthSpecRow(
                                        label = stringResource(R.string.hw_soc),
                                        value = socName
                                    )
                                    val clusterSummary = hardware.cpuTopology.formatSummary(activeLocale)
                                    if (clusterSummary.isNotBlank()) {
                                        HealthSpecRow(
                                            label = stringResource(R.string.hw_cpu_clusters),
                                            value = clusterSummary
                                        )
                                    }
                                    HealthSpecRow(
                                        label = stringResource(R.string.hw_gpu),
                                        value = hardware.gpu.renderer.ifBlank { unknown }
                                    )
                                    HealthSpecRow(
                                        label = stringResource(R.string.hw_display),
                                        value = stringResource(
                                            R.string.hw_display_format,
                                            hardware.display.currentRefreshRateHz,
                                            hardware.display.widthPx,
                                            hardware.display.heightPx
                                        )
                                    )
                                    if (hardware.display.supportedRefreshRatesHz.isNotEmpty()) {
                                        HealthSpecRow(
                                            label = stringResource(R.string.hw_supported_hz),
                                            value = hardware.display.supportedRefreshRatesHz.joinToString(" / ") { "${it} Hz" }
                                        )
                                    }
                                    HealthSpecRow(
                                        label = stringResource(R.string.hw_android),
                                        value = "Android ${hardware.identity.androidRelease} (API ${hardware.identity.sdkInt})"
                                    )
                                    classification?.let { cls ->
                                        HealthSpecRow(
                                            label = stringResource(R.string.hw_tier),
                                            value = tierLabel(cls.effectiveTier)
                                        )
                                    }
                                }
                            }

                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_ui_health_and_safety),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = stringResource(R.string.health_guide_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    listOf(
                                        R.string.health_guide_tip_1,
                                        R.string.health_guide_tip_2,
                                        R.string.health_guide_tip_3,
                                        R.string.health_guide_tip_4
                                    ).forEach { tipRes ->
                                        Text(
                                            text = "• ${stringResource(tipRes)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (sessionHistory.visible.isEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.history_empty_state),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.history_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(onClick = onClearSessionHistory) {
                                            Text(
                                                text = stringResource(R.string.history_clear),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }

                                    sessionHistory.visible.take(5).forEach { entry ->
                                        val verdict = SessionReportLogic.verdict(entry)
                                        val dotColor = when (verdict) {
                                            ThermalVerdict.COOL -> FrameSafeColors.Success
                                            ThermalVerdict.WARM -> FrameSafeColors.Warning
                                            ThermalVerdict.HOT -> FrameSafeColors.Danger
                                            ThermalVerdict.UNKNOWN -> MaterialTheme.colorScheme.primary
                                        }
                                        val tempPart = if (entry.deltaTempCelsius != null) {
                                            formatAppTempDelta(entry.deltaTempCelsius)
                                        } else {
                                            stringResource(R.string.hw_unknown)
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(dotColor, CircleShape)
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.history_row,
                                                    entry.gameTitle,
                                                    entry.durationMinutes,
                                                    tempPart
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    sessionHistory.stats.take(3).forEach { stat ->
                                        val avgStr = stat.avgDeltaCelsius?.let { formatAppTempDelta(it) }
                                            ?: stringResource(R.string.hw_unknown)
                                        Text(
                                            text = stringResource(
                                                R.string.history_game_stats,
                                                stat.gameTitle,
                                                stat.sessions,
                                                avgStr
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Text(
                                        text = stringResource(R.string.history_window_note, sessionHistory.windowDays),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (!sessionHistory.isPro) {
                                        Text(
                                            text = stringResource(R.string.history_pro_teaser),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else if (sessionHistory.visible.isNotEmpty()) {
                                        ProHeatTrendBarChart(entries = sessionHistory.visible.take(12).reversed())
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTelemetryMiniTile(
    label: String,
    value: String,
    sub: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            FpsPalAutoFitText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            FpsPalAutoFitText(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                textAlign = TextAlign.Center
            )
            FpsPalAutoFitText(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BeastDiagnosticCard(
    diagnostics: BeastDiagnosticSnapshot,
    locale: Locale,
    onOpenStorageSettings: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenGeneralSettings: () -> Unit,
    onOpenBeastCompanionGuide: () -> Unit
) {
    val hasIssues = diagnostics.hasActionableBottlenecks
    val accentColor = when {
        diagnostics.highSeverityCount > 0 -> FrameSafeColors.Danger
        hasIssues -> FrameSafeColors.Warning
        else -> FrameSafeColors.Success
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ui_tune),
                        contentDescription = null,
                        tint = accentColor
                    )
                    Text(
                        text = stringResource(R.string.beast_xray_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = accentColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (hasIssues) {
                            stringResource(R.string.beast_xray_badge_issues, diagnostics.bottlenecks.size)
                        } else {
                            stringResource(R.string.beast_xray_badge_clean)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.beast_xray_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = FrameSafeColors.OutlineSubtle)

            val ramAvailGb = diagnostics.memInfo.memAvailableMb / 1024f
            val ramTotalGb = diagnostics.memInfo.memTotalMb / 1024f
            HealthSpecRow(
                label = stringResource(R.string.beast_xray_metric_ram),
                value = formatGiBRatio(ramAvailGb, ramTotalGb, locale = locale)
            )

            val swapText = if (diagnostics.memInfo.swapTotalKb > 0L) {
                formatGiBRatio(
                    usedOrAvailGb = diagnostics.memInfo.swapUsedMb / 1024f,
                    totalGb = diagnostics.memInfo.swapTotalMb / 1024f,
                    percent = (diagnostics.memInfo.swapUsedRatio * 100f).toInt(),
                    locale = locale
                )
            } else {
                stringResource(R.string.beast_xray_swap_off)
            }
            HealthSpecRow(
                label = stringResource(R.string.beast_xray_metric_swap),
                value = swapText
            )

            val storageFreePct = (diagnostics.storage.freeRatio * 100f).toInt()
            HealthSpecRow(
                label = stringResource(R.string.beast_xray_metric_storage),
                value = formatGiBFree(diagnostics.storage.availableGb, storageFreePct, locale = locale)
            )

            if (!hasIssues) {
                Surface(
                    color = FrameSafeColors.Success.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.beast_xray_all_clear_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = FrameSafeColors.Success,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    diagnostics.bottlenecks.forEach { item ->
                        BeastBottleneckRow(
                            bottleneck = item,
                            oemKey = diagnostics.matchedOemKey,
                            onOpenStorageSettings = onOpenStorageSettings,
                            onOpenDeveloperSettings = onOpenDeveloperSettings,
                            onOpenGeneralSettings = onOpenGeneralSettings
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenBeastCompanionGuide,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_ui_security),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.beast_xray_pc_companion_cta))
            }

            Text(
                text = stringResource(R.string.beast_xray_pro_teaser),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun BeastBottleneckRow(
    bottleneck: BeastBottleneck,
    oemKey: String,
    onOpenStorageSettings: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenGeneralSettings: () -> Unit
) {
    val dotColor = when (bottleneck.severity) {
        BeastBottleneckSeverity.HIGH -> FrameSafeColors.Danger
        BeastBottleneckSeverity.MEDIUM -> FrameSafeColors.Warning
        BeastBottleneckSeverity.LOW -> MaterialTheme.colorScheme.primary
    }

    val titleRes = when (bottleneck.kind) {
        BeastBottleneckKind.VIRTUAL_RAM_HIGH_RAM_DEVICE -> R.string.beast_bn_vram_title
        BeastBottleneckKind.HIGH_SWAP_PRESSURE -> R.string.beast_bn_swap_title
        BeastBottleneckKind.LOW_AVAILABLE_MEMORY -> R.string.beast_bn_ram_title
        BeastBottleneckKind.LOW_FREE_STORAGE -> R.string.beast_bn_storage_title
        BeastBottleneckKind.FREEZER_NOT_ENABLED -> R.string.beast_bn_freezer_title
        BeastBottleneckKind.DEFAULT_ANIMATION_SCALES -> R.string.beast_bn_anim_title
        BeastBottleneckKind.HIGH_THERMAL_PRESSURE -> R.string.beast_bn_thermal_title
    }

    val descRes = when (bottleneck.kind) {
        BeastBottleneckKind.VIRTUAL_RAM_HIGH_RAM_DEVICE -> R.string.beast_bn_vram_desc
        BeastBottleneckKind.HIGH_SWAP_PRESSURE -> R.string.beast_bn_swap_desc
        BeastBottleneckKind.LOW_AVAILABLE_MEMORY -> R.string.beast_bn_ram_desc
        BeastBottleneckKind.LOW_FREE_STORAGE -> R.string.beast_bn_storage_desc
        BeastBottleneckKind.FREEZER_NOT_ENABLED -> R.string.beast_bn_freezer_desc
        BeastBottleneckKind.DEFAULT_ANIMATION_SCALES -> R.string.beast_bn_anim_desc
        BeastBottleneckKind.HIGH_THERMAL_PRESSURE -> R.string.beast_bn_thermal_desc
    }

    val localizedOemPath = when {
        bottleneck.nativeSettingsHint.isNullOrBlank() -> null
        oemKey == "samsung" -> stringResource(R.string.beast_oem_path_samsung)
        oemKey == "xiaomi" -> stringResource(R.string.beast_oem_path_xiaomi)
        oemKey == "oppo_realme_oneplus" -> stringResource(R.string.beast_oem_path_oplus)
        oemKey == "vivo" -> stringResource(R.string.beast_oem_path_vivo)
        else -> bottleneck.nativeSettingsHint
    }

    val settingsAction: (() -> Unit)? = when (bottleneck.kind) {
        BeastBottleneckKind.LOW_FREE_STORAGE -> onOpenStorageSettings
        BeastBottleneckKind.DEFAULT_ANIMATION_SCALES,
        BeastBottleneckKind.FREEZER_NOT_ENABLED -> onOpenDeveloperSettings
        BeastBottleneckKind.VIRTUAL_RAM_HIGH_RAM_DEVICE,
        BeastBottleneckKind.HIGH_SWAP_PRESSURE -> if (localizedOemPath != null) onOpenGeneralSettings else null
        else -> null
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(dotColor, CircleShape)
                    )
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = bottleneck.metricValue,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = dotColor
                )
            }

            Text(
                text = stringResource(descRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (localizedOemPath != null) {
                Text(
                    text = stringResource(R.string.beast_xray_settings_path, localizedOemPath),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (bottleneck.requiresReboot) {
                Text(
                    text = stringResource(R.string.beast_xray_reboot_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = FrameSafeColors.Warning
                )
            }

            if (settingsAction != null) {
                OutlinedButton(
                    onClick = settingsAction,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(text = stringResource(R.string.beast_xray_open_settings))
                }
            }
        }
    }
}

@Composable
private fun ProHeatTrendBarChart(
    entries: List<com.huseyindev.framesafe.data.session.SessionThermalSummary>
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.history_pro_chart_title),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(vertical = 4.dp)
        ) {
            val count = entries.size.coerceAtLeast(1)
            val gap = 8f
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(10f)
            entries.forEachIndexed { idx, entry ->
                val verdict = SessionReportLogic.verdict(entry)
                val barColor = when (verdict) {
                    ThermalVerdict.COOL -> FrameSafeColors.Success
                    ThermalVerdict.WARM -> FrameSafeColors.Warning
                    ThermalVerdict.HOT -> FrameSafeColors.Danger
                    ThermalVerdict.UNKNOWN -> FrameSafeColors.Info
                }
                val delta = (entry.deltaTempCelsius ?: 1.0f).coerceIn(0.4f, 8.0f)
                val heightFrac = (delta / 8.0f).coerceIn(0.22f, 1.0f)
                val barHeight = size.height * heightFrac
                val left = idx * (barWidth + gap)
                drawRoundRect(
                    color = barColor,
                    topLeft = androidx.compose.ui.geometry.Offset(left, size.height - barHeight),
                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                )
            }
        }
    }
}

@Composable
private fun HealthSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.55f)
        )
    }
}
