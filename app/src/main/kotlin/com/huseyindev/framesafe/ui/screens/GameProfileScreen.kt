package com.huseyindev.framesafe.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.domain.pro.ProCompetitiveAdvisor
import com.huseyindev.framesafe.domain.pro.ThermalFpsStaminaEstimator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.SettingRecommendation
import com.huseyindev.framesafe.data.prefs.RecipeChecklistCodec
import com.huseyindev.framesafe.data.system.DndStatus
import com.huseyindev.framesafe.data.voting.CommunityConfidenceEvaluator
import com.huseyindev.framesafe.data.voting.VoteChoice
import com.huseyindev.framesafe.data.voting.VoteDisplayScope
import com.huseyindev.framesafe.domain.resolver.ResolvedGameProfile
import com.huseyindev.framesafe.domain.resolver.RuntimeAdjustmentType
import com.huseyindev.framesafe.ui.CommunityVoteUiState
import com.huseyindev.framesafe.ui.common.comfortModeLabel
import com.huseyindev.framesafe.ui.common.readableSocName
import com.huseyindev.framesafe.ui.common.thermalLabel
import com.huseyindev.framesafe.ui.common.thermalStatusColor
import com.huseyindev.framesafe.ui.common.tierLabel
import com.huseyindev.framesafe.ui.components.FpsPalVectors
import com.huseyindev.framesafe.ui.components.VoteChoiceButtonsRow
import com.huseyindev.framesafe.ui.theme.FrameSafeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameProfileScreen(
    resolved: ResolvedGameProfile,
    hardware: HardwareScanResult,
    languageCode: String,
    installedPackageName: String?,
    checkedRecipeEntries: Set<String>,
    dndStatus: DndStatus,
    dndEnabledByFrameSafe: Boolean,
    communityVote: CommunityVoteUiState,
    onBack: () -> Unit,
    onRefreshPreFlight: () -> Unit,
    onOpenFeedback: () -> Unit,
    onSelectMode: (ComfortMode) -> Unit,
    onVoteProfile: (VoteChoice) -> Unit,
    onToggleChecklistItem: (profileId: String, settingKey: String) -> Unit,
    onResetChecklist: (profileId: String) -> Unit,
    onToggleDnd: (enable: Boolean) -> Unit,
    onLaunchGame: (packageName: String) -> Unit,
    onOpenPlayStore: (packageName: String) -> Unit,
    modifier: Modifier = Modifier,
    membershipTier: MembershipTier = MembershipTier.FREE,
    onOpenUpgradeSheet: () -> Unit = {},
    onMarkAllChecklist: (profileId: String, settingKeys: List<String>) -> Unit = { _, _ -> }
) {
    val profile = resolved.profile
    val settingKeys = profile.settings.map { it.key }
    val checkedCount = RecipeChecklistCodec.checkedCountForProfile(
        checkedEntries = checkedRecipeEntries,
        profileId = profile.profileId,
        settingKeys = settingKeys
    )
    val totalSettings = profile.settings.size

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = resolved.game.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = resolved.game.genre,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.profile_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenFeedback, modifier = Modifier.size(48.dp)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ui_feedback),
                            contentDescription = stringResource(R.string.feedback_sheet_title),
                            tint = FrameSafeColors.Warning
                        )
                    }
                    IconButton(onClick = onRefreshPreFlight, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_refresh_scan),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (dndEnabledByFrameSafe && dndStatus.isDndEnabled) {
                item(key = "dnd_return_banner") {
                    DndReturnBanner(onTurnOff = { onToggleDnd(false) })
                }
            }

            item(key = "compatibility_summary") {
                CompatibilitySummaryCard(
                    resolved = resolved,
                    hardware = hardware,
                    languageCode = languageCode
                )
            }

            item(key = "mode_selector") {
                ComfortModeSelector(
                    selectedMode = resolved.requestedMode,
                    recommendedMode = resolved.recommendedMode,
                    onSelectMode = onSelectMode
                )
            }

            if (resolved.adjustments.isNotEmpty()) {
                item(key = "runtime_adjustments") {
                    RuntimeAdjustmentsCard(
                        resolved = resolved,
                        languageCode = languageCode
                    )
                }
            }

            item(key = "how_to_apply_mini_guide") {
                var expanded by remember { mutableStateOf(false) }
                Surface(
                    onClick = { expanded = !expanded },
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ui_lightbulb),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.profile_how_to_apply_toggle),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (expanded) {
                            Text(
                                text = stringResource(R.string.profile_how_to_apply_steps),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(key = "recipe_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.profile_recipe_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(
                                    R.string.profile_checklist_progress,
                                    checkedCount,
                                    totalSettings
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (checkedCount == totalSettings && totalSettings > 0) {
                                    FrameSafeColors.Success
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            if (checkedCount < totalSettings && totalSettings > 0) {
                                TextButton(onClick = { onMarkAllChecklist(profile.profileId, settingKeys) }) {
                                    Text(
                                        text = stringResource(R.string.profile_checklist_mark_all),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (checkedCount > 0) {
                                TextButton(onClick = { onResetChecklist(profile.profileId) }) {
                                    Text(text = stringResource(R.string.profile_checklist_reset))
                                }
                            }
                        }
                    }
                    if (totalSettings > 0) {
                        LinearProgressIndicator(
                            progress = { checkedCount.toFloat() / totalSettings.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = FrameSafeColors.Success,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        val isAllReady = checkedCount == totalSettings
                        val readinessText = when {
                            isAllReady -> stringResource(
                                R.string.profile_fps_readiness_ready,
                                resolved.effectiveTargetFps
                            )
                            checkedCount > 0 -> stringResource(
                                R.string.profile_fps_readiness_partial,
                                checkedCount,
                                totalSettings,
                                resolved.effectiveTargetFps
                            )
                            else -> stringResource(
                                R.string.profile_fps_readiness_hint,
                                resolved.effectiveTargetFps
                            )
                        }
                        Surface(
                            color = if (checkedCount > 0) {
                                FrameSafeColors.Success.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (checkedCount > 0) {
                                    FrameSafeColors.Success.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = readinessText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (checkedCount > 0) {
                                    FrameSafeColors.Success
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            items(profile.settings, key = { "${profile.profileId}_${it.key}" }) { setting ->
                val isChecked = RecipeChecklistCodec.isChecked(
                    checkedEntries = checkedRecipeEntries,
                    profileId = profile.profileId,
                    settingKey = setting.key
                )
                SettingChecklistCard(
                    setting = setting,
                    languageCode = languageCode,
                    isChecked = isChecked,
                    onToggle = { onToggleChecklistItem(profile.profileId, setting.key) }
                )
            }

            val competitiveTips = ProCompetitiveAdvisor.tipsForGenre(resolved.game.genre)
            if (competitiveTips.isNotEmpty()) {
                val visibleTips = if (membershipTier.isPaidTier) competitiveTips else competitiveTips.take(1)
                val lockedTipCount = (competitiveTips.size - visibleTips.size).coerceAtLeast(0)
                item(key = "pro_competitive_advisor") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, FrameSafeColors.EliteGold.copy(alpha = 0.5f)),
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
                                    imageVector = FpsPalVectors.Crown,
                                    contentDescription = null,
                                    tint = FrameSafeColors.EliteGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.profile_competitive_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = FrameSafeColors.EliteGold
                                )
                            }
                            visibleTips.forEach { tip ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "• ${tip.title(languageCode)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = tip.detail(languageCode),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (lockedTipCount > 0) {
                                OutlinedButton(
                                    onClick = onOpenUpgradeSheet,
                                    border = BorderStroke(1.dp, FrameSafeColors.EliteGold.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.profile_competitive_unlock_cta,
                                            lockedTipCount
                                        ),
                                        color = FrameSafeColors.EliteGold,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val tips = profile.tips.resolve(languageCode)
            if (tips.isNotEmpty()) {
                item(key = "profile_tips") {
                    ProfileTipsCard(tips = tips)
                }
            }

            item(key = "community_feedback") {
                CommunityFeedbackCard(
                    resolved = resolved,
                    hardware = hardware,
                    communityVote = communityVote,
                    onVote = onVoteProfile
                )
            }

            item(key = "preflight_check") {
                PreFlightCheckCard(
                    hardware = hardware,
                    dndStatus = dndStatus,
                    onToggleDnd = onToggleDnd
                )
            }

            item(key = "primary_cta") {
                val primaryPackage = installedPackageName ?: resolved.game.packageNames.firstOrNull().orEmpty()
                if (installedPackageName != null) {
                    Button(
                        onClick = { onLaunchGame(installedPackageName) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_launch_game),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { onOpenPlayStore(primaryPackage) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ui_shop),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_view_play_store),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DndReturnBanner(onTurnOff: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_ui_do_not_disturb_on),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = stringResource(R.string.dnd_return_banner),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onTurnOff) {
                Text(
                    text = stringResource(R.string.dnd_turn_off_action),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CompatibilitySummaryCard(
    resolved: ResolvedGameProfile,
    hardware: HardwareScanResult,
    languageCode: String
) {
    val unknown = stringResource(R.string.hw_unknown)
    val socName = readableSocName(hardware, resolved.classification, unknown)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = tierLabel(resolved.classification.effectiveTier),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    color = FrameSafeColors.Success.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, FrameSafeColors.Success.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.target_fps_format, resolved.effectiveTargetFps),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = FrameSafeColors.Success,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = resolved.profile.summary.resolve(languageCode),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            val staminaMinutes = ThermalFpsStaminaEstimator.estimateMinutes(
                startTempC = hardware.battery.temperatureCelsius,
                severity = hardware.thermal.severity,
                tier = resolved.classification.effectiveTier,
                mode = resolved.requestedMode
            )
            if (staminaMinutes > 0) {
                Text(
                    text = stringResource(
                        R.string.profile_fps_stamina_line,
                        staminaMinutes,
                        resolved.effectiveTargetFps
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FrameSafeColors.Info
                )
            }

            Text(
                text = "${hardware.identity.displayTitle.ifBlank { unknown }} · $socName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ComfortModeSelector(
    selectedMode: ComfortMode,
    recommendedMode: ComfortMode,
    onSelectMode: (ComfortMode) -> Unit
) {
    val modes = listOf(
        ComfortMode.COOL_BATTERY,
        ComfortMode.BALANCED,
        ComfortMode.MAX_STABLE
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.mode_selector_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${stringResource(R.string.mode_recommended_badge)}: ${comfortModeLabel(recommendedMode)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            modes.forEach { mode ->
                val selected = selectedMode == mode
                Surface(
                    selected = selected,
                    onClick = { onSelectMode(mode) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            FrameSafeColors.OutlineSubtle
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = comfortModeLabel(mode),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuntimeAdjustmentsCard(
    resolved: ResolvedGameProfile,
    languageCode: String
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.profile_adjustments_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = FrameSafeColors.Warning
            )
            resolved.adjustments.forEach { adj ->
                val tint = when (adj.type) {
                    RuntimeAdjustmentType.THERMAL_ADVISORY -> FrameSafeColors.Danger
                    RuntimeAdjustmentType.RAM_TIER_STEP_DOWN,
                    RuntimeAdjustmentType.DEVICE_OVERRIDE_NOTE -> FrameSafeColors.Warning
                    RuntimeAdjustmentType.DISPLAY_HZ_FPS_CAP -> FrameSafeColors.Info
                }
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = adj.message.resolve(languageCode),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingChecklistCard(
    setting: SettingRecommendation,
    languageCode: String,
    isChecked: Boolean,
    onToggle: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isChecked) {
                FrameSafeColors.Success.copy(alpha = 0.11f)
            } else {
                FrameSafeColors.SurfaceElevated
            }
        ),
        border = BorderStroke(
            width = if (isChecked) 1.5.dp else 1.dp,
            color = if (isChecked) {
                FrameSafeColors.Success.copy(alpha = 0.72f)
            } else {
                FrameSafeColors.OutlineSubtle
            }
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = isChecked,
                onCheckedChange = { onToggle() }
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = setting.label.resolve(languageCode),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isChecked) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = if (isChecked) {
                            FrameSafeColors.Success.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        border = if (isChecked) {
                            BorderStroke(1.dp, FrameSafeColors.Success.copy(alpha = 0.65f))
                        } else {
                            null
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        val rawVal = setting.value.resolve(languageCode)
                        Text(
                            text = if (isChecked) "✓ $rawVal" else rawVal,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isChecked) {
                                FrameSafeColors.Success
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = setting.reason.resolve(languageCode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ProfileTipsCard(tips: List<String>) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_ui_lightbulb),
                    contentDescription = null,
                    tint = FrameSafeColors.Warning,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.profile_tips_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            tips.forEach { tip ->
                Text(
                    text = "• $tip",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CommunityFeedbackCard(
    resolved: ResolvedGameProfile,
    hardware: HardwareScanResult,
    communityVote: CommunityVoteUiState,
    onVote: (VoteChoice) -> Unit
) {
    val unknown = stringResource(R.string.hw_unknown)
    val socLabel = readableSocName(hardware, resolved.classification, unknown)
    val tierText = tierLabel(resolved.classification.effectiveTier)
    val report = communityVote.summary?.let { CommunityConfidenceEvaluator.evaluate(it) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.community_vote_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            val summaryLine = when {
                communityVote.isLoadingSummary && report == null ->
                    stringResource(R.string.community_vote_loading)

                report == null || report.scope == VoteDisplayScope.NO_VOTES_YET ->
                    stringResource(R.string.community_vote_empty)

                report.scope == VoteDisplayScope.EARLY_SAMPLES_SOC ->
                    stringResource(
                        R.string.community_vote_early_soc,
                        report.stableCount,
                        report.heatedCount,
                        socLabel
                    )

                report.scope == VoteDisplayScope.EARLY_SAMPLES_TIER ->
                    stringResource(
                        R.string.community_vote_early_tier,
                        report.stableCount,
                        report.heatedCount,
                        tierText
                    )

                report.scope == VoteDisplayScope.SAME_SOC ->
                    stringResource(
                        R.string.community_vote_percent_soc,
                        report.stablePercent ?: 0,
                        report.totalCount,
                        socLabel
                    )

                else ->
                    stringResource(
                        R.string.community_vote_percent_tier,
                        report.stablePercent ?: 0,
                        report.totalCount,
                        tierText
                    )
            }

            Text(
                text = summaryLine,
                style = MaterialTheme.typography.bodyMedium,
                color = if (report?.stablePercent != null && report.stablePercent >= 70) {
                    FrameSafeColors.Success
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontWeight = if (report?.stablePercent != null) FontWeight.SemiBold else FontWeight.Normal
            )

            if (report?.isBayesianBlended == true && report.bayesianStablePercent != null) {
                Text(
                    text = stringResource(
                        R.string.community_vote_bayesian_estimate,
                        report.bayesianStablePercent,
                        tierText
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (report?.shouldWarnThermal == true && resolved.requestedMode != ComfortMode.COOL_BATTERY) {
                Surface(
                    color = FrameSafeColors.Warning.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = FrameSafeColors.Warning,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.community_vote_thermal_advisory),
                            style = MaterialTheme.typography.bodySmall,
                            color = FrameSafeColors.Warning
                        )
                    }
                }
            }

            VoteChoiceButtonsRow(
                selectedVote = communityVote.userVote,
                enabled = !communityVote.isSubmitting,
                onVote = onVote
            )

            if (communityVote.isQueuedOffline) {
                Text(
                    text = stringResource(R.string.community_vote_queued_offline),
                    style = MaterialTheme.typography.labelSmall,
                    color = FrameSafeColors.Info
                )
            }

            Text(
                text = stringResource(R.string.community_vote_privacy_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PreFlightCheckCard(
    hardware: HardwareScanResult,
    dndStatus: DndStatus,
    onToggleDnd: (Boolean) -> Unit
) {
    val preFlight = hardware.preFlight
    val unknown = stringResource(R.string.hw_unknown)
    val tempColor = thermalStatusColor(hardware.thermal.severity, hardware.battery.temperatureCelsius)
    val tempText = hardware.battery.temperatureCelsius?.let {
        stringResource(R.string.hw_temp_format, it)
    } ?: unknown

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.preflight_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Live Temp + Thermal
            PreFlightStatusRow(
                painter = painterResource(R.drawable.ic_ui_thermostat),
                tint = tempColor,
                label = stringResource(R.string.hw_battery_temp),
                value = "$tempText · ${thermalLabel(hardware.thermal.severity)}"
            )

            // Battery & Charging
            val batteryText = if (hardware.battery.isCharging) {
                stringResource(R.string.hw_battery_charging, hardware.battery.levelPercent)
            } else {
                stringResource(R.string.hw_battery_discharging, hardware.battery.levelPercent)
            }
            if (preFlight.hasChargingWarning) {
                PreFlightStatusRow(
                    painter = painterResource(R.drawable.ic_ui_battery_alert),
                    tint = FrameSafeColors.Warning,
                    label = stringResource(R.string.hw_battery),
                    value = batteryText
                )
            } else {
                PreFlightStatusRow(
                    icon = Icons.Rounded.CheckCircle,
                    tint = FrameSafeColors.Success,
                    label = stringResource(R.string.hw_battery),
                    value = batteryText
                )
            }

            // Free RAM
            PreFlightStatusRow(
                painter = painterResource(R.drawable.ic_ui_memory),
                tint = if (preFlight.hasLowMemoryWarning) FrameSafeColors.Warning else FrameSafeColors.Info,
                label = stringResource(R.string.hw_ram),
                value = stringResource(
                    R.string.hw_ram_format,
                    hardware.memory.availableGb,
                    hardware.memory.totalGb
                )
            )

            // Actionable warnings or all-clear
            if (!preFlight.hasHeatWarning && !preFlight.hasChargingWarning && !preFlight.hasLowMemoryWarning) {
                Text(
                    text = stringResource(R.string.preflight_all_clear),
                    style = MaterialTheme.typography.bodySmall,
                    color = FrameSafeColors.Success
                )
            } else {
                if (preFlight.hasHeatWarning) {
                    WarningLine(
                        text = stringResource(
                            R.string.preflight_heat_warning,
                            hardware.battery.temperatureCelsius ?: 40f
                        ),
                        color = FrameSafeColors.Danger
                    )
                }
                if (preFlight.hasChargingWarning) {
                    WarningLine(
                        text = stringResource(R.string.preflight_charging_warning),
                        color = FrameSafeColors.Warning
                    )
                }
                if (preFlight.hasLowMemoryWarning) {
                    WarningLine(
                        text = stringResource(R.string.preflight_low_ram_warning),
                        color = FrameSafeColors.Warning
                    )
                }
            }

            Text(
                text = stringResource(R.string.preflight_brightness_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = FrameSafeColors.OutlineSubtle)

            // Optional DND switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleDnd(!dndStatus.isDndEnabled) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.action_toggle_dnd),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when {
                            !dndStatus.hasPolicyAccess -> stringResource(R.string.dnd_subtitle_needs_access)
                            dndStatus.isDndEnabled -> stringResource(R.string.dnd_subtitle_active)
                            else -> stringResource(R.string.dnd_subtitle_ready)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = dndStatus.hasPolicyAccess && dndStatus.isDndEnabled,
                    onCheckedChange = { enable -> onToggleDnd(enable) }
                )
            }
        }
    }
}

@Composable
private fun PreFlightStatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PreFlightStatusRow(
    painter: Painter,
    tint: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            painter = painter,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun WarningLine(text: String, color: Color) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = color
        )
    }
}
