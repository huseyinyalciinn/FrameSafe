package com.huseyindev.framesafe.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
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
import com.huseyindev.framesafe.ui.common.formatAppTemp
import com.huseyindev.framesafe.ui.common.readableSocName
import com.huseyindev.framesafe.ui.common.rememberCockpitHaptic
import com.huseyindev.framesafe.ui.common.shortComfortModeLabel
import com.huseyindev.framesafe.ui.common.thermalLabel
import com.huseyindev.framesafe.ui.common.thermalStatusColor
import com.huseyindev.framesafe.ui.common.tierLabel
import com.huseyindev.framesafe.ui.components.FpsPalAnimatedSectionHost
import com.huseyindev.framesafe.ui.components.FpsPalSegmentedSubTabs
import com.huseyindev.framesafe.ui.components.FpsPalVectors
import com.huseyindev.framesafe.ui.components.VoteChoiceButtonsRow
import com.huseyindev.framesafe.ui.theme.FrameSafeColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var selectedSection by rememberSaveable(resolved.game.id) { mutableIntStateOf(0) }
    var showHowToApply by rememberSaveable(resolved.game.id) { mutableStateOf(false) }
    val performHaptic = rememberCockpitHaptic()
    val primaryPackage = installedPackageName ?: resolved.game.packageNames.firstOrNull().orEmpty()
    val isDndActive = dndStatus.hasPolicyAccess && dndStatus.isDndEnabled

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = resolved.game.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = resolved.game.genre,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (isDndActive) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.background
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isDndActive) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                FrameSafeColors.OutlineSubtle
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .toggleable(
                                value = isDndActive,
                                role = Role.Switch,
                                onValueChange = {
                                    performHaptic()
                                    onToggleDnd(!isDndActive)
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ui_do_not_disturb_on),
                                contentDescription = null,
                                tint = if (isDndActive) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isDndActive) {
                                    stringResource(R.string.profile_dnd_short_on)
                                } else {
                                    stringResource(R.string.profile_dnd_short_off)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDndActive) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                    }

                    if (installedPackageName != null) {
                        Button(
                            onClick = {
                                performHaptic()
                                onLaunchGame(installedPackageName)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_launch_game),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onOpenPlayStore(primaryPackage) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ui_shop),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_view_play_store),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (dndEnabledByFrameSafe && dndStatus.isDndEnabled) {
                item(key = "dnd_return_banner") {
                    DndReturnBanner(onTurnOff = { onToggleDnd(false) })
                }
            }

            item(key = "compact_cockpit_hero") {
                CompatibilitySummaryCard(
                    resolved = resolved,
                    hardware = hardware
                )
            }

            item(key = "mode_selector") {
                ComfortModeSelector(
                    selectedMode = resolved.requestedMode,
                    recommendedMode = resolved.recommendedMode,
                    onSelectMode = { mode ->
                        performHaptic()
                        onSelectMode(mode)
                    }
                )
            }

            if (resolved.adjustments.isNotEmpty()) {
                item(key = "top_thermal_alert_strip") {
                    val firstAdj = resolved.adjustments.first()
                    Surface(
                        color = FrameSafeColors.Warning.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, FrameSafeColors.Warning.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedSection = 1 }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = FrameSafeColors.Warning,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = firstAdj.message.resolve(languageCode),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item(key = "profile_sub_tabs") {
                FpsPalSegmentedSubTabs(
                    tabs = listOf(
                        stringResource(R.string.profile_tab_settings_format, checkedCount, totalSettings),
                        stringResource(R.string.profile_tab_preflight),
                        stringResource(R.string.profile_tab_community)
                    ),
                    selectedIndex = selectedSection,
                    onSelect = { selectedSection = it }
                )
            }

            item(key = "profile_animated_section") {
                FpsPalAnimatedSectionHost(selectedIndex = selectedSection) { page ->
                    when (page) {
                        0 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // Overflow-proof single-row/wrapping action bar (zero vertical crush!)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (checkedCount < totalSettings && totalSettings > 0) {
                                        Surface(
                                            onClick = {
                                                performHaptic()
                                                onMarkAllChecklist(profile.profileId, settingKeys)
                                            },
                                            color = FrameSafeColors.Success.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, FrameSafeColors.Success.copy(alpha = 0.65f)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.heightIn(min = 38.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.profile_checklist_mark_all),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = FrameSafeColors.Success,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                            )
                                        }
                                    }
                                    if (checkedCount > 0) {
                                        Surface(
                                            onClick = {
                                                performHaptic()
                                                onResetChecklist(profile.profileId)
                                            },
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.heightIn(min = 38.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.profile_checklist_reset),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { showHowToApply = !showHowToApply },
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.heightIn(min = 38.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_ui_lightbulb),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.profile_how_to_apply_toggle),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = showHowToApply) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = stringResource(R.string.profile_how_to_apply_steps),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                if (totalSettings > 0) {
                                    LinearProgressIndicator(
                                        progress = { checkedCount.toFloat() / totalSettings.toFloat() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = FrameSafeColors.Success,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    val readinessText = when {
                                        checkedCount == totalSettings -> stringResource(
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
                                    Text(
                                        text = readinessText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (checkedCount > 0) {
                                            FrameSafeColors.Success
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                profile.settings.forEach { setting ->
                                    val isChecked = RecipeChecklistCodec.isChecked(
                                        checkedEntries = checkedRecipeEntries,
                                        profileId = profile.profileId,
                                        settingKey = setting.key
                                    )
                                    SettingChecklistCard(
                                        setting = setting,
                                        profileId = profile.profileId,
                                        languageCode = languageCode,
                                        isChecked = isChecked,
                                        onToggle = {
                                            performHaptic()
                                            onToggleChecklistItem(profile.profileId, setting.key)
                                        }
                                    )
                                }
                            }
                        }

                        1 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (resolved.adjustments.isNotEmpty()) {
                                    RuntimeAdjustmentsCard(
                                        resolved = resolved,
                                        languageCode = languageCode
                                    )
                                }
                                PreFlightCheckCard(
                                    hardware = hardware,
                                    dndStatus = dndStatus,
                                    onToggleDnd = onToggleDnd
                                )
                                val competitiveTips = ProCompetitiveAdvisor.tipsForGenre(resolved.game.genre)
                                if (competitiveTips.isNotEmpty()) {
                                    val visibleTips = if (membershipTier.isPaidTier) competitiveTips else competitiveTips.take(1)
                                    val lockedTipCount = (competitiveTips.size - visibleTips.size).coerceAtLeast(0)
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, FrameSafeColors.EliteGold.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(16.dp),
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
                                                    imageVector = FpsPalVectors.Crown,
                                                    contentDescription = null,
                                                    tint = FrameSafeColors.EliteGold,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.profile_competitive_title),
                                                    style = MaterialTheme.typography.titleSmall,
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
                                val tips = profile.tips.resolve(languageCode)
                                if (tips.isNotEmpty()) {
                                    ProfileTipsCard(tips = tips)
                                }
                            }
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CommunityFeedbackCard(
                                    resolved = resolved,
                                    hardware = hardware,
                                    communityVote = communityVote,
                                    onVote = onVoteProfile
                                )
                                OutlinedButton(
                                    onClick = onOpenFeedback,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_ui_feedback),
                                        contentDescription = null,
                                        tint = FrameSafeColors.Warning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.feedback_sheet_title),
                                        fontWeight = FontWeight.SemiBold
                                    )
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
    hardware: HardwareScanResult
) {
    val unknown = stringResource(R.string.hw_unknown)
    val socName = readableSocName(hardware, resolved.classification, unknown)
    val tempText = formatAppTemp(hardware.battery.temperatureCelsius)
    val tempColor = thermalStatusColor(hardware.thermal.severity, hardware.battery.temperatureCelsius)
    val staminaMinutes = ThermalFpsStaminaEstimator.estimateMinutes(
        startTempC = hardware.battery.temperatureCelsius,
        severity = hardware.thermal.severity,
        tier = resolved.classification.effectiveTier,
        mode = resolved.requestedMode
    )

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = FrameSafeColors.Success.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, FrameSafeColors.Success.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.target_fps_format, resolved.effectiveTargetFps),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = FrameSafeColors.Success,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = tempColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = tempText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tempColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = tierLabel(resolved.classification.effectiveTier),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (staminaMinutes > 0) {
                Text(
                    text = stringResource(
                        R.string.profile_fps_stamina_line,
                        staminaMinutes,
                        resolved.effectiveTargetFps
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = FrameSafeColors.Info,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "${hardware.identity.displayTitle.ifBlank { unknown }} · $socName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        modes.forEach { mode ->
            val selected = selectedMode == mode
            val isRecommended = recommendedMode == mode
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
                    width = if (selected) 1.5.dp else 1.dp,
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = shortComfortModeLabel(mode),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isRecommended) {
                        Text(
                            text = stringResource(R.string.mode_recommended_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                FrameSafeColors.Success
                            },
                            maxLines = 1,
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
    profileId: String,
    languageCode: String,
    isChecked: Boolean,
    onToggle: () -> Unit
) {
    var showReason by rememberSaveable(profileId, setting.key) { mutableStateOf(false) }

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
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .toggleable(
                            value = isChecked,
                            role = Role.Checkbox,
                            onValueChange = { onToggle() }
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = setting.label.resolve(languageCode),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isChecked) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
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
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.widthIn(max = 152.dp)
                    ) {
                        val rawVal = setting.value.resolve(languageCode)
                        Text(
                            text = if (isChecked) "✓ $rawVal" else rawVal,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isChecked) {
                                FrameSafeColors.Success
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { showReason = !showReason },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "${setting.label.resolve(languageCode)}: ${stringResource(R.string.profile_setting_why_desc)}",
                        tint = if (showReason) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            AnimatedVisibility(visible = showReason) {
                Text(
                    text = setting.reason.resolve(languageCode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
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
    val tempColor = thermalStatusColor(hardware.thermal.severity, hardware.battery.temperatureCelsius)
    val tempText = formatAppTemp(hardware.battery.temperatureCelsius)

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
                            formatAppTemp(hardware.battery.temperatureCelsius)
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
            val isDndOn = dndStatus.hasPolicyAccess && dndStatus.isDndEnabled
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = isDndOn,
                        role = Role.Switch,
                        onValueChange = { enable -> onToggleDnd(enable) }
                    )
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
                    checked = isDndOn,
                    onCheckedChange = null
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
