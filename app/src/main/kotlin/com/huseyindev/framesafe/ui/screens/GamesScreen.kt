package com.huseyindev.framesafe.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.huseyindev.framesafe.ui.components.FpsPalChoiceChip
import com.huseyindev.framesafe.ui.components.VoteChoiceButtonsRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.account.ConnectedGoogleAccount
import com.huseyindev.framesafe.data.catalog.CatalogSource
import com.huseyindev.framesafe.data.custom.CustomDockGame
import com.huseyindev.framesafe.data.feedback.FeedbackCategory
import com.huseyindev.framesafe.domain.pro.AppLauncherIcon
import com.huseyindev.framesafe.domain.pro.EliteTheme
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.ui.components.FpsPalDynamicBrandCrest
import com.huseyindev.framesafe.ui.components.FpsPalVectors
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.hardware.InstalledGamesChecker
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.GameCatalogEntry
import com.huseyindev.framesafe.data.model.ProfileCatalog
import com.huseyindev.framesafe.data.session.ActiveGameSession
import com.huseyindev.framesafe.data.session.CockpitLogic
import com.huseyindev.framesafe.data.session.SessionReportLogic
import com.huseyindev.framesafe.data.session.SessionThermalSummary
import com.huseyindev.framesafe.data.session.ThermalVerdict
import com.huseyindev.framesafe.data.voting.VoteChoice
import com.huseyindev.framesafe.domain.resolver.DeviceClassification
import com.huseyindev.framesafe.domain.resolver.ProfileResolver
import com.huseyindev.framesafe.ui.common.formatAppTemp
import com.huseyindev.framesafe.ui.common.formatAppTempDelta
import com.huseyindev.framesafe.ui.common.formatTempDeltaCelsius
import com.huseyindev.framesafe.ui.components.FpsPalAnimatedSectionHost
import com.huseyindev.framesafe.ui.components.FpsPalAutoFitText
import com.huseyindev.framesafe.ui.components.FpsPalSegmentedSubTabs
import com.huseyindev.framesafe.ui.common.readableSocName
import com.huseyindev.framesafe.ui.common.shortComfortModeLabel
import com.huseyindev.framesafe.ui.common.thermalLabel
import com.huseyindev.framesafe.ui.common.thermalStatusColor
import com.huseyindev.framesafe.ui.common.tierLabel
import com.huseyindev.framesafe.ui.theme.FrameSafeColors

@Composable
fun GamesScreen(
    hardware: HardwareScanResult,
    catalog: ProfileCatalog,
    catalogSource: CatalogSource,
    classification: DeviceClassification?,
    installedPackageByGameId: Map<String, String>,
    installedGamesChecker: InstalledGamesChecker,
    savedModeByGameId: Map<String, ComfortMode>,
    recentGameIds: List<String>,
    activeSession: ActiveGameSession?,
    showSessionEndPrompt: Boolean,
    lastThermalSummary: SessionThermalSummary?,
    showWidgetPinCard: Boolean,
    onGameClick: (String) -> Unit,
    onQuickLaunchGame: (String) -> Unit,
    onCycleGameMode: (String) -> Unit,
    onSwitchActiveSessionMode: (ComfortMode) -> Unit,
    onEndActiveSession: () -> Unit,
    onDismissSessionEndPrompt: () -> Unit,
    onVoteSessionSummary: (VoteChoice) -> Unit,
    onShareSessionSummary: (SessionThermalSummary) -> Unit,
    onDismissSessionSummary: () -> Unit,
    onRequestPinWidget: () -> Unit,
    onDismissWidgetPinCard: () -> Unit,
    onOpenFeedback: (FeedbackCategory) -> Unit,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier,
    connectedAccount: ConnectedGoogleAccount? = null,
    showGoogleConnectBanner: Boolean = false,
    membershipTier: MembershipTier = MembershipTier.FREE,
    selectedEliteTheme: EliteTheme = EliteTheme.CLASSIC,
    selectedAppIcon: AppLauncherIcon = AppLauncherIcon.DEFAULT,
    customDockGames: List<CustomDockGame> = emptyList(),
    onOpenGuide: () -> Unit = {},
    onConnectGoogle: () -> Unit = {},
    onDismissGoogleBanner: () -> Unit = {},
    onOpenUpgradeSheet: () -> Unit = {},
    onSelectEliteTheme: (EliteTheme) -> Unit = {},
    onAddCustomGame: () -> Unit = {},
    onRemoveCustomGame: (String) -> Unit = {},
    onLaunchCustomGame: (CustomDockGame) -> Unit = {},
    selectedSubTab: Int = 0,
    onSelectSubTab: (Int) -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    val resolver = remember { ProfileResolver() }
    val defaultMode = if (
        hardware.preFlight.recommendCoolMode || hardware.preFlight.hasHeatWarning
    ) {
        ComfortMode.COOL_BATTERY
    } else {
        ComfortMode.BALANCED
    }

    val installedGames = remember(catalog, installedPackageByGameId, recentGameIds) {
        val orderedIds = CockpitLogic.orderInstalledGameIds(
            catalogOrderIds = catalog.games.map { it.id },
            installedGameIds = installedPackageByGameId.keys,
            recentGameIds = recentGameIds
        )
        val byId = catalog.games.associateBy { it.id }
        orderedIds.mapNotNull { byId[it] }
    }
    val otherGames = remember(catalog, installedPackageByGameId) {
        catalog.games.filter { it.id !in installedPackageByGameId }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FpsPalDynamicBrandCrest(icon = selectedAppIcon, size = 32.dp)
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (membershipTier.isPaidTier) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable(onClick = onOpenUpgradeSheet)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    if (membershipTier.isBeast) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_ui_whatshot),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = FpsPalVectors.Crown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    FpsPalAutoFitText(
                                        text = if (membershipTier.isBeast) {
                                            stringResource(R.string.icon_label_beast).uppercase()
                                        } else {
                                            stringResource(R.string.elite_badge_pro)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = if (connectedAccount != null) {
                            stringResource(R.string.header_welcome_user, connectedAccount.displayName)
                        } else {
                            stringResource(R.string.app_tagline)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onOpenGuide,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        FpsPalAutoFitText(
                            text = stringResource(R.string.guide_toolbar_button),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = { onOpenFeedback(FeedbackCategory.IDEA) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ui_feedback),
                            contentDescription = stringResource(R.string.feedback_sheet_title),
                            tint = FrameSafeColors.Warning
                        )
                    }
                    IconButton(
                        onClick = onRefreshClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_refresh_scan),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (activeSession != null) {
            item(key = "active_cockpit_banner") {
                ActiveSessionCockpitCard(
                    session = activeSession,
                    showEndPrompt = showSessionEndPrompt,
                    onSwitchMode = onSwitchActiveSessionMode,
                    onOpenRecipe = { onGameClick(activeSession.gameId) },
                    onEndSession = onEndActiveSession,
                    onDismissEndPrompt = onDismissSessionEndPrompt
                )
            }
        } else if (lastThermalSummary != null) {
            item(key = "last_thermal_summary") {
                SessionThermalSummaryCard(
                    summary = lastThermalSummary,
                    onVote = onVoteSessionSummary,
                    onShare = { onShareSessionSummary(lastThermalSummary) },
                    onDismiss = onDismissSessionSummary
                )
            }
        }

        // Single smart tip at a time (Elite Club now lives in its dedicated 4th bottom tab!)
        if (showGoogleConnectBanner) {
            item(key = "google_connect_banner") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.account_banner_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.account_banner_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onConnectGoogle,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.account_connect_short), fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onDismissGoogleBanner, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "games_sub_tabs") {
            val myGamesCount = installedGames.size + customDockGames.size
            FpsPalSegmentedSubTabs(
                tabs = listOf(
                    stringResource(R.string.games_tab_my_games_format, myGamesCount),
                    stringResource(R.string.games_tab_discover_format, otherGames.size)
                ),
                selectedIndex = selectedSubTab.coerceIn(0, 1),
                onSelect = onSelectSubTab
            )
        }

        item(key = "games_animated_section") {
            FpsPalAnimatedSectionHost(selectedIndex = selectedSubTab.coerceIn(0, 1)) { page ->
                if (page == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactDeviceSummaryCard(
                            hardware = hardware,
                            classification = classification
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (installedGames.isNotEmpty() || customDockGames.isNotEmpty()) {
                                        stringResource(R.string.quick_launch_headline)
                                    } else {
                                        stringResource(R.string.section_installed_games)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onAddCustomGame,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.custom_game_add_action),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (installedGames.isNotEmpty() || customDockGames.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.quick_launch_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        customDockGames.forEach { customGame ->
                            val iconBitmap = remember(customGame.packageName) {
                                installedGamesChecker.loadAppIconBitmap(customGame.packageName, sizePx = 112)?.asImageBitmap()
                            }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap,
                                            contentDescription = customGame.label,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_ui_sports_esports),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = customGame.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(R.string.custom_game_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveCustomGame(customGame.packageName) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.custom_game_remove_desc, customGame.label),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Button(
                                        onClick = { onLaunchCustomGame(customGame) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = stringResource(R.string.action_quick_play), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (installedGames.isEmpty() && customDockGames.isEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.empty_installed_games),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            installedGames.forEach { game ->
                                val activeModeForCard = if (activeSession?.gameId == game.id) {
                                    activeSession.mode
                                } else {
                                    savedModeByGameId[game.id] ?: defaultMode
                                }
                                val resolved = remember(catalog, game.id, hardware, activeModeForCard) {
                                    resolver.resolveForGame(catalog, game, hardware, activeModeForCard)
                                }
                                val pkg = installedPackageByGameId[game.id].orEmpty()
                                val iconBitmap = remember(pkg) {
                                    if (pkg.isNotEmpty()) {
                                        installedGamesChecker.loadAppIconBitmap(pkg, sizePx = 112)?.asImageBitmap()
                                    } else {
                                        null
                                    }
                                }
                                QuickLaunchInstalledGameCard(
                                    game = game,
                                    iconBitmap = iconBitmap,
                                    selectedMode = activeModeForCard,
                                    targetFps = resolved?.effectiveTargetFps,
                                    isCurrentlyRunning = activeSession?.gameId == game.id,
                                    onOpenRecipe = { onGameClick(game.id) },
                                    onCycleMode = { onCycleGameMode(game.id) },
                                    onQuickPlay = { onQuickLaunchGame(game.id) }
                                )
                            }
                        }

                        if (showWidgetPinCard) {
                            WidgetPinPromoCard(
                                onAddWidget = onRequestPinWidget,
                                onDismiss = onDismissWidgetPinCard
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (otherGames.isNotEmpty()) {
                            SectionTitle(
                                title = stringResource(R.string.section_catalog_games),
                                count = otherGames.size
                            )
                            otherGames.forEach { game ->
                                val resolved = remember(catalog, game.id, hardware) {
                                    resolver.resolveForGame(catalog, game, hardware, ComfortMode.BALANCED)
                                }
                                CatalogGameListCard(
                                    game = game,
                                    targetFps = resolved?.effectiveTargetFps,
                                    onClick = { onGameClick(game.id) }
                                )
                            }
                        }
                        QuickFeedbackPromptCard(
                            onClick = { onOpenFeedback(FeedbackCategory.GAME_REQUEST) }
                        )
                        val sourceLabel = when (catalogSource) {
                            CatalogSource.BUNDLED -> stringResource(R.string.catalog_source_bundled)
                            CatalogSource.CACHED_CDN -> stringResource(R.string.catalog_source_cdn)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ui_verified_user),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.catalog_footer_format,
                                    catalog.catalogVersion,
                                    sourceLabel
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveSessionCockpitCard(
    session: ActiveGameSession,
    showEndPrompt: Boolean,
    onSwitchMode: (ComfortMode) -> Unit,
    onOpenRecipe: () -> Unit,
    onEndSession: () -> Unit,
    onDismissEndPrompt: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onOpenRecipe),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.active_session_banner_title, session.gameTitle),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.active_session_banner_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onEndSession) {
                    Text(
                        text = stringResource(R.string.notif_action_end_session),
                        fontWeight = FontWeight.Bold,
                        color = FrameSafeColors.Warning
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ComfortMode.entries.forEach { mode ->
                    val fpsSuffix = session.targetFpsByMode[mode]?.let { " · $it FPS" }.orEmpty()
                    FpsPalChoiceChip(
                        selected = session.mode == mode,
                        onClick = { onSwitchMode(mode) },
                        label = {
                            Text(
                                text = "${shortComfortModeLabel(mode)}$fpsSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )
                }
            }

            if (showEndPrompt) {
                val elapsedMinutes = (((System.currentTimeMillis() - session.startedAtEpochMs).coerceAtLeast(60_000L)) / 60_000L).toInt().coerceAtLeast(1)
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.session_end_prompt_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.session_end_prompt_body, elapsedMinutes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onEndSession,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(text = stringResource(R.string.session_end_prompt_confirm))
                            }
                            TextButton(
                                onClick = onDismissEndPrompt,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(text = stringResource(R.string.session_end_prompt_continue))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionThermalSummaryCard(
    summary: SessionThermalSummary,
    onVote: (VoteChoice) -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val verdict = SessionReportLogic.verdict(summary)
    val accent = when (verdict) {
        ThermalVerdict.COOL -> FrameSafeColors.Success
        ThermalVerdict.WARM -> FrameSafeColors.Warning
        ThermalVerdict.HOT -> FrameSafeColors.Danger
        ThermalVerdict.UNKNOWN -> MaterialTheme.colorScheme.primary
    }
    val verdictLabel = when (verdict) {
        ThermalVerdict.COOL -> stringResource(R.string.session_verdict_cool)
        ThermalVerdict.WARM -> stringResource(R.string.session_verdict_warm)
        ThermalVerdict.HOT -> stringResource(R.string.session_verdict_hot)
        ThermalVerdict.UNKNOWN -> stringResource(R.string.session_verdict_unknown)
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        painter = painterResource(R.drawable.ic_ui_thermostat),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.session_summary_title, summary.gameTitle),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = verdictLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            val metaLine = if (
                summary.startTempCelsius != null &&
                summary.endTempCelsius != null &&
                summary.deltaTempCelsius != null
            ) {
                stringResource(
                    R.string.session_summary_meta_temp,
                    summary.durationMinutes,
                    shortComfortModeLabel(summary.mode),
                    formatAppTemp(summary.startTempCelsius),
                    formatAppTemp(summary.endTempCelsius),
                    formatAppTempDelta(summary.deltaTempCelsius)
                )
            } else {
                stringResource(
                    R.string.session_summary_meta_plain,
                    summary.durationMinutes,
                    shortComfortModeLabel(summary.mode)
                )
            }

            Text(
                text = metaLine,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )

            Text(
                text = stringResource(R.string.session_report_temp_source),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = if (summary.votedChoice != null) {
                    stringResource(R.string.session_summary_vote_saved)
                } else {
                    stringResource(R.string.session_summary_vote_prompt)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (summary.votedChoice != null) {
                    FrameSafeColors.Success
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            VoteChoiceButtonsRow(
                selectedVote = summary.votedChoice,
                onVote = onVote
            )

            OutlinedButton(
                onClick = onShare,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.session_report_share))
            }
        }
    }
}

@Composable
private fun QuickLaunchInstalledGameCard(
    game: GameCatalogEntry,
    iconBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    selectedMode: ComfortMode,
    targetFps: Int?,
    isCurrentlyRunning: Boolean,
    onOpenRecipe: () -> Unit,
    onCycleMode: () -> Unit,
    onQuickPlay: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = FrameSafeColors.SurfaceElevated
        ),
        border = BorderStroke(
            width = if (isCurrentlyRunning) 1.5.dp else 1.dp,
            color = if (isCurrentlyRunning) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            }
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenRecipe)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = game.title,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ui_sports_esports),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onCycleMode),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_ui_tune),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                val modeAndFps = if (targetFps != null) {
                                    "${shortComfortModeLabel(selectedMode)} · ${stringResource(R.string.target_fps_format, targetFps)}"
                                } else {
                                    shortComfortModeLabel(selectedMode)
                                }
                                Text(
                                    text = modeAndFps,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.action_open_recipe),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onQuickPlay,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.action_quick_play),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WidgetPinPromoCard(
    onAddWidget: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ui_add_to_home_screen),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.widget_pin_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.widget_pin_card_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onAddWidget,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.widget_pin_card_action),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun QuickFeedbackPromptCard(
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_ui_feedback),
                    contentDescription = null,
                    tint = FrameSafeColors.Warning,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.games_feedback_banner_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.games_feedback_banner_action),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_ui_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EliteHomeBannerCard(
    membershipTier: MembershipTier,
    selectedEliteTheme: EliteTheme,
    onOpenUpgradeSheet: () -> Unit,
    onSelectEliteTheme: (EliteTheme) -> Unit
) {
    val accent = if (membershipTier.isBeast) FrameSafeColors.BeastOrange else FrameSafeColors.EliteGold
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, accent.copy(alpha = if (membershipTier.isPaidTier) 0.85f else 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenUpgradeSheet)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (membershipTier.isPaidTier) {
                            stringResource(
                                if (membershipTier.isBeast) R.string.elite_banner_active_beast else R.string.elite_banner_active_pro
                            )
                        } else {
                            stringResource(R.string.elite_banner_free_title)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                    Text(
                        text = if (membershipTier.isPaidTier) {
                            stringResource(R.string.elite_banner_active_subtitle)
                        } else {
                            stringResource(R.string.elite_banner_free_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!membershipTier.isPaidTier) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onOpenUpgradeSheet,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = androidx.compose.ui.graphics.Color(0xFF1F1200)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.elite_banner_cta),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            if (membershipTier.isPaidTier) {
                val themes = listOf(
                    EliteTheme.BEAST_CRIMSON to stringResource(R.string.theme_beast_crimson),
                    EliteTheme.ELITE_GOLD to stringResource(R.string.theme_elite_gold),
                    EliteTheme.CYBER_EMERALD to stringResource(R.string.theme_cyber_emerald),
                    EliteTheme.CLASSIC to stringResource(R.string.theme_classic)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    themes.forEach { (theme, label) ->
                        FpsPalChoiceChip(
                            selected = selectedEliteTheme == theme,
                            onClick = { onSelectEliteTheme(theme) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactDeviceSummaryCard(
    hardware: HardwareScanResult,
    classification: DeviceClassification?
) {
    val unknown = stringResource(R.string.hw_unknown)
    val socName = readableSocName(hardware, classification, unknown)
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
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ui_memory),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = hardware.identity.displayTitle.ifBlank { unknown },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                classification?.let { cls ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = cls.effectiveTier.name.replace('_', ' '),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            val ramCompact = stringResource(R.string.hw_ram_compact_format, hardware.memory.totalGb)
            val hzText = "${hardware.display.currentRefreshRateHz} Hz"
            Text(
                text = "$socName · $ramCompact · $hzText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tempColor)
                )
                Text(
                    text = "$tempText (${thermalLabel(hardware.thermal.severity)})",
                    style = MaterialTheme.typography.labelMedium,
                    color = tempColor,
                    fontWeight = FontWeight.Medium
                )
                classification?.let { cls ->
                    Text(
                        text = "· ${tierLabel(cls.effectiveTier)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CatalogGameListCard(
    game: GameCatalogEntry,
    targetFps: Int?,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = FrameSafeColors.OutlineSubtle
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(0.76f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ui_sports_esports),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = game.genre,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.badge_not_installed),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (targetFps != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.target_fps_format, targetFps),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }

            Icon(
                painter = painterResource(R.drawable.ic_ui_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
