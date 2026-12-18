package com.huseyindev.framesafe.ui.screens

import androidx.compose.foundation.BorderStroke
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
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.domain.resolver.DeviceClassification
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.TextButton
import com.huseyindev.framesafe.data.session.SessionReportLogic
import com.huseyindev.framesafe.data.session.ThermalVerdict
import com.huseyindev.framesafe.ui.SessionHistoryUiState
import com.huseyindev.framesafe.ui.common.formatTempDeltaCelsius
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
    sessionHistory: SessionHistoryUiState = SessionHistoryUiState(),
    onClearSessionHistory: () -> Unit = {},
    onRefresh: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unknown = stringResource(R.string.hw_unknown)
    val socName = readableSocName(hardware, classification, unknown)
    val tempColor = thermalStatusColor(hardware.thermal.severity, hardware.battery.temperatureCelsius)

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

        item(key = "live_thermal_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, tempColor.copy(alpha = 0.5f)),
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = hardware.battery.temperatureCelsius?.let {
                                stringResource(R.string.hw_temp_format, it)
                            } ?: unknown,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = tempColor
                        )
                        Surface(
                            color = tempColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = thermalLabel(hardware.thermal.severity),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = tempColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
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
                    hardware.thermal.thermalHeadroom?.let { headroom ->
                        HealthSpecRow(
                            label = stringResource(R.string.hw_thermal_headroom),
                            value = String.format(
                                Locale.US,
                                "%.2f (%ds)",
                                headroom,
                                hardware.thermal.headroomForecastSeconds
                            )
                        )
                    }
                }
            }
        }

        item(key = "hardware_identity_card") {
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
                    HealthSpecRow(
                        label = stringResource(R.string.hw_soc_source),
                        value = hardware.soc.source.name
                    )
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
        }

        item(key = "comfort_guide_card") {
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

        item(key = "system_shortcuts") {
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

        if (sessionHistory.visible.isNotEmpty()) {
            item(key = "session_history_card") {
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
                                formatTempDeltaCelsius(entry.deltaTempCelsius)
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
                            val avgStr = stat.avgDeltaCelsius?.let { formatTempDeltaCelsius(it) }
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
                        }
                    }
                }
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
