package com.huseyindev.framesafe.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.huseyindev.framesafe.AppContainer
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.system.SystemShortcuts
import com.huseyindev.framesafe.ui.common.resolveLanguageCode
import com.huseyindev.framesafe.ui.common.withAppLanguage
import com.huseyindev.framesafe.ui.screens.DeviceHealthScreen
import com.huseyindev.framesafe.ui.screens.GameProfileScreen
import com.huseyindev.framesafe.ui.screens.GamesScreen
import com.huseyindev.framesafe.ui.screens.SettingsScreen

@Composable
fun FrameSafeRoot(
    viewModel: MainViewModel,
    container: AppContainer
) {
    val state by viewModel.uiState.collectAsState()
    val baseContext = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh live thermal/battery/RAM & DND status when returning from a game or Android settings
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDndStatus()
                if (!viewModel.uiState.value.isLoading) {
                    viewModel.refreshHardwareAndStatus()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val localizedContext = remember(baseContext, state.preferences.language) {
        baseContext.withAppLanguage(state.preferences.language)
    }
    val languageCode = remember(state.preferences.language) {
        resolveLanguageCode(state.preferences.language)
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration
    ) {
        val launchErrorMsg = stringResource(R.string.launch_error_message)

        if (state.selectedGameId != null) {
            BackHandler {
                viewModel.closeGame()
            }
        }

        val resolvedGame = state.resolvedSelectedGame
        val hardware = state.hardwareScan
        val catalog = state.catalog

        if (resolvedGame != null && hardware != null) {
            GameProfileScreen(
                resolved = resolvedGame,
                hardware = hardware,
                languageCode = languageCode,
                installedPackageName = state.installedPackageByGameId[resolvedGame.game.id],
                checkedRecipeEntries = state.preferences.checkedRecipeEntries,
                dndStatus = state.dndStatus,
                dndEnabledByFrameSafe = state.preferences.dndEnabledByFrameSafe,
                communityVote = state.communityVote,
                onBack = { viewModel.closeGame() },
                onRefreshPreFlight = { viewModel.refreshHardwareAndStatus() },
                onSelectMode = { mode -> viewModel.selectComfortMode(mode) },
                onVoteProfile = { choice -> viewModel.submitProfileVote(choice) },
                onToggleChecklistItem = { profileId, key ->
                    viewModel.toggleChecklistItem(profileId, key)
                },
                onResetChecklist = { profileId -> viewModel.clearChecklist(profileId) },
                onToggleDnd = { enable ->
                    val applied = viewModel.toggleDnd(enable)
                    if (!applied) {
                        SystemShortcuts.safeStartActivity(
                            baseContext,
                            container.dndController.buildAccessSettingsIntent()
                        )
                    }
                },
                onLaunchGame = { pkg ->
                    val ok = SystemShortcuts.launchInstalledGame(
                        context = baseContext,
                        checker = container.installedGamesChecker,
                        packageName = pkg
                    )
                    if (!ok) {
                        Toast.makeText(localizedContext, launchErrorMsg, Toast.LENGTH_SHORT).show()
                    }
                },
                onOpenPlayStore = { pkg ->
                    val ok = SystemShortcuts.openPlayStore(
                        context = baseContext,
                        checker = container.installedGamesChecker,
                        packageName = pkg
                    )
                    if (!ok) {
                        Toast.makeText(localizedContext, launchErrorMsg, Toast.LENGTH_SHORT).show()
                    }
                }
            )
            return@CompositionLocalProvider
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = state.selectedTab == BottomNavTab.GAMES,
                        onClick = { viewModel.selectTab(BottomNavTab.GAMES) },
                        icon = { Icon(Icons.Rounded.SportsEsports, contentDescription = null) },
                        label = { Text(text = stringResource(R.string.nav_games)) }
                    )
                    NavigationBarItem(
                        selected = state.selectedTab == BottomNavTab.DEVICE_HEALTH,
                        onClick = { viewModel.selectTab(BottomNavTab.DEVICE_HEALTH) },
                        icon = { Icon(Icons.Rounded.MonitorHeart, contentDescription = null) },
                        label = { Text(text = stringResource(R.string.nav_device_health)) }
                    )
                    NavigationBarItem(
                        selected = state.selectedTab == BottomNavTab.SETTINGS,
                        onClick = { viewModel.selectTab(BottomNavTab.SETTINGS) },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                        label = { Text(text = stringResource(R.string.nav_settings)) }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when {
                    state.isLoading || hardware == null || catalog == null -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (state.errorMessage != null) {
                                Text(
                                    text = state.errorMessage.orEmpty(),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = { viewModel.refreshHardwareAndStatus() }) {
                                    Text(text = stringResource(R.string.action_refresh_scan))
                                }
                            } else {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    state.selectedTab == BottomNavTab.GAMES -> {
                        GamesScreen(
                            hardware = hardware,
                            catalog = catalog,
                            catalogSource = state.catalogSource,
                            classification = state.classification,
                            installedPackageByGameId = state.installedPackageByGameId,
                            onGameClick = { gameId -> viewModel.openGame(gameId) },
                            onRefreshClick = { viewModel.refreshHardwareAndStatus() }
                        )
                    }

                    state.selectedTab == BottomNavTab.DEVICE_HEALTH -> {
                        DeviceHealthScreen(
                            hardware = hardware,
                            classification = state.classification,
                            onRefresh = { viewModel.refreshHardwareAndStatus() },
                            onOpenDisplaySettings = {
                                SystemShortcuts.openDisplaySettings(baseContext)
                            },
                            onOpenBatterySettings = {
                                SystemShortcuts.openBatterySettings(baseContext)
                            }
                        )
                    }

                    state.selectedTab == BottomNavTab.SETTINGS -> {
                        SettingsScreen(
                            selectedLanguage = state.preferences.language,
                            languageCode = languageCode,
                            catalogVersion = catalog.catalogVersion,
                            catalogSource = state.catalogSource,
                            lastCheckEpochMs = state.preferences.lastCatalogCheckEpochMs,
                            updateState = state.updateState,
                            onSelectLanguage = { lang -> viewModel.setLanguage(lang) },
                            onCheckUpdates = { viewModel.checkForCatalogUpdates(force = true) },
                            onOpenFeedback = { SystemShortcuts.openFeedbackPage(baseContext) },
                            onOpenPrivacyPolicy = { SystemShortcuts.openPrivacyPolicy(baseContext) }
                        )
                    }
                }
            }
        }
    }
}
