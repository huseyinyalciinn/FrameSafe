package com.huseyindev.framesafe.ui

import android.Manifest
import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import com.huseyindev.framesafe.ui.common.LocalHapticsEnabled
import com.huseyindev.framesafe.ui.common.LocalUseFahrenheit
import com.huseyindev.framesafe.ui.common.ObserveLiveThermalUpdates
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.huseyindev.framesafe.AppContainer
import com.huseyindev.framesafe.BuildConfig
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.billing.BillingLaunchOutcome
import com.huseyindev.framesafe.data.feedback.FeedbackCategory
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.session.ActiveGameSession
import com.huseyindev.framesafe.data.session.GameSessionNotificationController
import com.huseyindev.framesafe.data.session.TesterNudgeScheduler
import com.huseyindev.framesafe.data.system.AppIconManager
import com.huseyindev.framesafe.data.system.SystemShortcuts
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog
import com.huseyindev.framesafe.ui.common.readableSocName
import com.huseyindev.framesafe.ui.common.resolveLanguageCode
import com.huseyindev.framesafe.ui.common.withAppLanguage
import com.huseyindev.framesafe.ui.components.EliteCelebrationDialog
import com.huseyindev.framesafe.ui.components.EliteClubUpgradeSheet
import com.huseyindev.framesafe.ui.components.FeedbackBottomSheet
import com.huseyindev.framesafe.ui.components.InteractiveGuideDialog
import com.huseyindev.framesafe.ui.screens.DeviceHealthScreen
import com.huseyindev.framesafe.ui.screens.EliteClubScreen
import com.huseyindev.framesafe.ui.screens.GameProfileScreen
import com.huseyindev.framesafe.ui.screens.GamesScreen
import com.huseyindev.framesafe.ui.screens.SettingsScreen
import com.huseyindev.framesafe.ui.share.SessionShareLauncher
import com.posthog.PostHog
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

@Composable
fun FrameSafeRoot(
    viewModel: MainViewModel,
    container: AppContainer,
    externalCommand: ExternalLaunchCommand? = null,
    onConsumeExternalCommand: (Long) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val livePricesBySku by container.playBillingManager.livePricesBySku.collectAsState()
    val liveOffersBySku by container.playBillingManager.liveOffersBySku.collectAsState()
    val isPlayStoreReady by container.playBillingManager.isPlayStoreReady.collectAsState()
    val baseContext = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(container.playBillingManager) {
        container.playBillingManager.setOnPlanUnlockedListener { plan, purchaseToken, fromPlay ->
            viewModel.activatePlan(
                plan = plan,
                purchaseToken = purchaseToken,
                isPreview = false,
                showCelebration = fromPlay
            )
            if (fromPlay) {
                PostHog.capture(
                    event = "membership_purchased",
                    properties = mapOf(
                        "sku_id" to plan.skuId,
                        "membership_tier" to plan.targetTier.name,
                        "product_type" to plan.productType
                    )
                )
                GameSessionNotificationController.showEliteWelcomeNotification(
                    context = baseContext,
                    tier = plan.targetTier,
                    displayName = viewModel.uiState.value.preferences.connectedAccount?.displayName
                )
            }
        }
        container.playBillingManager.connectAndRefresh()
        TesterNudgeScheduler.ensureNextSlotScheduled(baseContext)
    }

    val googleAccountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!email.isNullOrBlank()) {
                viewModel.onGoogleAccountSelected(email)
            }
        }
    }

    val customGamePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val chosenIntent = result.data
            val component = chosenIntent?.component
            val pkg = component?.packageName
            if (!pkg.isNullOrBlank() && pkg != baseContext.packageName) {
                val pm = baseContext.packageManager
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg)
                viewModel.addCustomDockGame(pkg, label)
            }
        }
    }

    fun launchGoogleAccountPicker() {
        val intent = AccountManager.newChooseAccountIntent(
            null,
            null,
            arrayOf("com.google"),
            null,
            null,
            null,
            null
        )
        runCatching { googleAccountPickerLauncher.launch(intent) }
    }

    fun launchCustomGamePicker() {
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pickIntent = Intent(Intent.ACTION_PICK_ACTIVITY).apply {
            putExtra(Intent.EXTRA_INTENT, mainIntent)
        }
        runCatching { customGamePickerLauncher.launch(pickIntent) }
    }

    var askedNotificationPermissionOnce by rememberSaveable { mutableStateOf(false) }
    var gamesSubTab by rememberSaveable { mutableIntStateOf(0) }
    val gamesListState = rememberLazyListState()
    var healthSubTab by rememberSaveable { mutableIntStateOf(0) }
    var eliteSubTab by rememberSaveable { mutableIntStateOf(0) }
    var pendingSessionAfterPerm by remember { mutableStateOf<ActiveGameSession?>(null) }
    var hasHomeWidgetInstalled by remember {
        mutableStateOf(SystemShortcuts.hasInstalledQuickLaunchWidget(baseContext))
    }

    val localizedContext = remember(baseContext, state.preferences.language) {
        baseContext.withAppLanguage(state.preferences.language)
    }
    val languageCode = remember(state.preferences.language) {
        resolveLanguageCode(state.preferences.language)
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val session = pendingSessionAfterPerm
        pendingSessionAfterPerm = null
        if (session != null) {
            if (granted) {
                GameSessionNotificationController.showOrUpdate(baseContext, session)
            }
            val ok = SystemShortcuts.launchInstalledGame(
                context = baseContext,
                checker = container.installedGamesChecker,
                packageName = session.packageName
            )
            if (!ok) {
                Toast.makeText(
                    localizedContext,
                    localizedContext.getString(R.string.launch_error_message),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Keep launcher alias synchronized with membership entitlement (auto-reverts on FREE downgrade)
    LaunchedEffect(state.preferences.appIcon, state.preferences.membershipTier) {
        AppIconManager.applyIcon(
            context = baseContext,
            desired = state.preferences.appIcon,
            tier = state.preferences.membershipTier
        )
    }

    // Refresh live thermal/battery/RAM, DND, widget status & status-bar mode changes on resume
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    viewModel.onAppBackgrounded()
                }
                Lifecycle.Event.ON_RESUME -> {
                    hasHomeWidgetInstalled = SystemShortcuts.hasInstalledQuickLaunchWidget(baseContext)
                    GameSessionNotificationController.cancelSessionReport(baseContext)
                    viewModel.reconcileOnResume()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Live foreground thermal/battery reactive stream (throttled >= 4s, zero background drain)
    ObserveLiveThermalUpdates {
        if (!viewModel.uiState.value.isLoading) {
            viewModel.refreshHardwareAndStatus()
        }
    }

    // Keep active notification localized whenever language changes (widget refresh runs after setLanguage finishes)
    LaunchedEffect(state.preferences.language) {
        state.preferences.activeSession?.let { active ->
            GameSessionNotificationController.showOrUpdate(baseContext, active)
        }
    }

    fun executeGameLaunchWithCockpit(
        gameId: String,
        modeOverride: ComfortMode?,
        launchErrorMsg: String
    ) {
        val session = viewModel.prepareGameLaunchSession(gameId, modeOverride)
        if (session == null) {
            Toast.makeText(localizedContext, launchErrorMsg, Toast.LENGTH_SHORT).show()
            return
        }

        val needsRuntimeNotifPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotificationPermissionOnce &&
            ContextCompat.checkSelfPermission(
                baseContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED

        if (needsRuntimeNotifPrompt) {
            askedNotificationPermissionOnce = true
            pendingSessionAfterPerm = session
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }

        GameSessionNotificationController.showOrUpdate(baseContext, session)
        val ok = SystemShortcuts.launchInstalledGame(
            context = baseContext,
            checker = container.installedGamesChecker,
            packageName = session.packageName
        )
        if (!ok) {
            Toast.makeText(localizedContext, launchErrorMsg, Toast.LENGTH_SHORT).show()
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalUseFahrenheit provides state.preferences.useFahrenheit,
        LocalHapticsEnabled provides state.preferences.hapticsEnabled
    ) {
        val launchErrorMsg = stringResource(R.string.launch_error_message)
        val widgetPinHintMsg = stringResource(R.string.widget_pin_unsupported_toast)
        val feedbackOnlineMsg = stringResource(R.string.feedback_sent_success)
        val feedbackOfflineMsg = stringResource(R.string.feedback_sent_offline)
        val unknownHwLabel = stringResource(R.string.hw_unknown)

        // Handle widget & status-bar notification deep-links once catalog is ready
        LaunchedEffect(externalCommand, state.isLoading, state.catalog) {
            val cmd = externalCommand ?: return@LaunchedEffect
            if (state.isLoading || state.catalog == null) return@LaunchedEffect

            when (cmd) {
                is ExternalLaunchCommand.DirectLaunchGame -> {
                    onConsumeExternalCommand(cmd.id)
                    if (cmd.gameId in state.installedPackageByGameId) {
                        executeGameLaunchWithCockpit(
                            gameId = cmd.gameId,
                            modeOverride = null,
                            launchErrorMsg = launchErrorMsg
                        )
                    } else {
                        viewModel.openGame(cmd.gameId)
                    }
                }

                is ExternalLaunchCommand.OpenGameRecipe -> {
                    onConsumeExternalCommand(cmd.id)
                    viewModel.openGame(cmd.gameId, cmd.modeOverride)
                }

                is ExternalLaunchCommand.OpenQuickPicker -> {
                    onConsumeExternalCommand(cmd.id)
                    gamesSubTab = 0
                    viewModel.selectTab(BottomNavTab.GAMES)
                }

                is ExternalLaunchCommand.OpenSessionReport -> {
                    onConsumeExternalCommand(cmd.id)
                    viewModel.selectTab(BottomNavTab.GAMES)
                }
            }
        }

        // Toast confirmation for zero-friction feedback submissions
        LaunchedEffect(state.feedbackToast) {
            val toastEvent = state.feedbackToast ?: return@LaunchedEffect
            val text = when (toastEvent) {
                FeedbackToastEvent.SENT_ONLINE -> feedbackOnlineMsg
                FeedbackToastEvent.QUEUED_OFFLINE -> feedbackOfflineMsg
            }
            Toast.makeText(localizedContext, text, Toast.LENGTH_LONG).show()
            viewModel.consumeFeedbackToast()
        }

        if (state.selectedGameId != null) {
            BackHandler {
                viewModel.closeGame()
            }
        }

        val resolvedGame = state.resolvedSelectedGame
        val hardware = state.hardwareScan
        val catalog = state.catalog

        // Elite & Beast Mode Upgrade Sheet (Google Play Billing v7 + Zero-Error Early Access)
        if (state.isUpgradeSheetOpen) {
            EliteClubUpgradeSheet(
                languageCode = languageCode,
                currentTier = state.preferences.membershipTier,
                connectedAccount = state.preferences.connectedAccount,
                livePricesBySku = livePricesBySku,
                liveOffersBySku = liveOffersBySku,
                isPlayStoreReady = isPlayStoreReady,
                allowPreviewFallback = BuildConfig.ALLOW_CLOSED_TEST_PREVIEW,
                pendingEarlyAccessPlan = state.pendingEarlyAccessPlan,
                onSelectPlan = { plan ->
                    val activity = baseContext as? Activity
                    if (activity != null) {
                        when (
                            val outcome = container.playBillingManager.launchPurchase(
                                activity = activity,
                                plan = plan,
                                obfuscatedAccountId = viewModel.currentObfuscatedAccountId()
                            )
                        ) {
                            BillingLaunchOutcome.LaunchedGooglePlaySheet -> {
                                PostHog.capture(
                                    event = "purchase_flow_started",
                                    properties = mapOf(
                                        "sku_id" to plan.skuId,
                                        "membership_tier" to plan.targetTier.name,
                                        "product_type" to plan.productType
                                    )
                                )
                            }
                            BillingLaunchOutcome.AlreadyOwned,
                            BillingLaunchOutcome.UserCanceled -> Unit
                            is BillingLaunchOutcome.EarlyAccessPreviewReady -> {
                                viewModel.showEarlyAccessConfirmation(outcome.plan)
                            }
                            BillingLaunchOutcome.BillingUnavailable -> {
                                Toast.makeText(
                                    localizedContext,
                                    localizedContext.getString(R.string.elite_billing_unavailable_toast),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    } else if (BuildConfig.ALLOW_CLOSED_TEST_PREVIEW) {
                        viewModel.showEarlyAccessConfirmation(plan)
                    } else {
                        Toast.makeText(
                            localizedContext,
                            localizedContext.getString(R.string.elite_billing_unavailable_toast),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                onConfirmEarlyAccess = { plan ->
                    viewModel.activatePlan(plan, purchaseToken = "", isPreview = true, showCelebration = true)
                    PostHog.capture(
                        event = "membership_preview_activated",
                        properties = mapOf(
                            "sku_id" to plan.skuId,
                            "membership_tier" to plan.targetTier.name
                        )
                    )
                    GameSessionNotificationController.showEliteWelcomeNotification(
                        context = baseContext,
                        tier = plan.targetTier,
                        displayName = state.preferences.connectedAccount?.displayName
                    )
                },
                onCancelEarlyAccess = { viewModel.clearEarlyAccessConfirmation() },
                onConnectGoogle = { launchGoogleAccountPicker() },
                onRestorePurchases = {
                    container.playBillingManager.restorePurchases { foundCount, billingReady ->
                        val msgRes = when {
                            !billingReady -> R.string.elite_billing_unavailable_toast
                            foundCount > 0 -> R.string.elite_restore_found_toast
                            else -> R.string.elite_restore_empty_toast
                        }
                        Toast.makeText(
                            localizedContext,
                            localizedContext.getString(msgRes),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                onOpenPrivacyPolicy = { SystemShortcuts.openPrivacyPolicy(baseContext) },
                onOpenTermsOfUse = { SystemShortcuts.openTermsOfUse(baseContext) },
                onManageSubscriptions = { SystemShortcuts.openManageSubscriptions(baseContext) },
                onDismiss = { viewModel.dismissUpgradeSheet() }
            )
        }

        // Interactive 3-Step Visual Guide (first open & anytime via "? Guide")
        if (state.showInteractiveGuide && !state.isLoading) {
            InteractiveGuideDialog(
                hardware = hardware,
                classification = state.classification,
                appIcon = state.preferences.appIcon,
                hapticsEnabled = state.preferences.hapticsEnabled,
                onComplete = { viewModel.completeInteractiveGuide() },
                onDismiss = { viewModel.completeInteractiveGuide() }
            )
        }

        // Full-Screen Animated Elite Thank-You & Welcome Celebration
        if (state.showEliteCelebration && state.preferences.membershipTier.isPaidTier) {
            EliteCelebrationDialog(
                tier = state.preferences.membershipTier,
                selectedTheme = state.preferences.eliteTheme,
                connectedAccount = state.preferences.connectedAccount,
                onSelectTheme = { theme -> viewModel.selectEliteTheme(theme) },
                onDismiss = { viewModel.dismissEliteCelebration() }
            )
        }

        // Feedback Bottom Sheet (accessible from GamesScreen, GameProfileScreen, and SettingsScreen)
        if (state.feedbackSheet.isOpen) {
            val deviceSummary = if (hardware != null) {
                val soc = readableSocName(hardware, state.classification, unknownHwLabel)
                "${hardware.identity.displayTitle} · $soc"
            } else {
                ""
            }
            val tooShortMsg = if (state.feedbackSheet.showTooShortError) {
                stringResource(R.string.feedback_error_too_short)
            } else {
                null
            }
            FeedbackBottomSheet(
                initialCategory = state.feedbackSheet.initialCategory,
                contextGameTitle = state.feedbackSheet.contextGameTitle,
                deviceSummaryLabel = deviceSummary,
                isSubmitting = state.feedbackSheet.isSubmitting,
                errorMessage = tooShortMsg,
                onDismiss = { viewModel.dismissFeedbackSheet() },
                onSubmit = { category, message ->
                    viewModel.submitFeedback(
                        category = category,
                        message = message,
                        languageCode = languageCode
                    )
                }
            )
        }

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
                onOpenFeedback = {
                    viewModel.openFeedbackSheet(
                        initialCategory = FeedbackCategory.RECIPE_TUNE,
                        contextGameId = resolvedGame.game.id,
                        contextGameTitle = resolvedGame.game.title
                    )
                },
                onSelectMode = { mode ->
                    viewModel.selectComfortMode(mode)
                    val active = state.preferences.activeSession
                    if (active != null && active.gameId == resolvedGame.game.id) {
                        GameSessionNotificationController.showOrUpdate(
                            baseContext,
                            active.withMode(mode)
                        )
                    }
                },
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
                    } else {
                        state.preferences.activeSession?.let { active ->
                            GameSessionNotificationController.showOrUpdate(baseContext, active)
                        }
                    }
                },
                onLaunchGame = { _ ->
                    executeGameLaunchWithCockpit(
                        gameId = resolvedGame.game.id,
                        modeOverride = resolvedGame.requestedMode,
                        launchErrorMsg = launchErrorMsg
                    )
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
                },
                membershipTier = state.preferences.membershipTier,
                onOpenUpgradeSheet = { viewModel.openUpgradeSheet() },
                onMarkAllChecklist = { profileId, keys ->
                    viewModel.markAllChecklistItems(profileId, keys)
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
                        icon = { Icon(painterResource(R.drawable.ic_ui_sports_esports), contentDescription = null) },
                        label = { Text(text = stringResource(R.string.nav_games), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationBarItem(
                        selected = state.selectedTab == BottomNavTab.DEVICE_HEALTH,
                        onClick = { viewModel.selectTab(BottomNavTab.DEVICE_HEALTH) },
                        icon = { Icon(painterResource(R.drawable.ic_ui_monitor_heart), contentDescription = null) },
                        label = { Text(text = stringResource(R.string.nav_device_health), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationBarItem(
                        selected = state.selectedTab == BottomNavTab.ELITE_CLUB,
                        onClick = { viewModel.selectTab(BottomNavTab.ELITE_CLUB) },
                        icon = { Icon(painterResource(R.drawable.ic_ui_verified_user), contentDescription = null) },
                        label = { Text(text = stringResource(R.string.nav_elite_club), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationBarItem(
                        selected = state.selectedTab == BottomNavTab.SETTINGS,
                        onClick = { viewModel.selectTab(BottomNavTab.SETTINGS) },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                        label = { Text(text = stringResource(R.string.nav_settings), maxLines = 1, overflow = TextOverflow.Ellipsis) }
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
                        val shareScope = rememberCoroutineScope()
                        GamesScreen(
                            hardware = hardware,
                            catalog = catalog,
                            catalogSource = state.catalogSource,
                            classification = state.classification,
                            installedPackageByGameId = state.installedPackageByGameId,
                            installedGamesChecker = container.installedGamesChecker,
                            savedModeByGameId = state.preferences.savedModeByGameId,
                            recentGameIds = state.preferences.recentGameIds,
                            activeSession = state.preferences.activeSession,
                            showSessionEndPrompt = state.showSessionEndPrompt,
                            lastThermalSummary = state.preferences.lastThermalSummary,
                            showWidgetPinCard = !hasHomeWidgetInstalled &&
                                !state.preferences.widgetPromoDismissed,
                            connectedAccount = state.preferences.connectedAccount,
                            showGoogleConnectBanner = state.preferences.connectedAccount == null &&
                                !state.preferences.googlePromptDismissed,
                            membershipTier = state.preferences.membershipTier,
                            selectedEliteTheme = state.preferences.eliteTheme,
                            selectedAppIcon = state.preferences.appIcon,
                            customDockGames = state.preferences.customDockGames,
                            onOpenGuide = { viewModel.openInteractiveGuide() },
                            onConnectGoogle = { launchGoogleAccountPicker() },
                            onDismissGoogleBanner = { viewModel.dismissGoogleConnectPrompt() },
                            onOpenUpgradeSheet = { viewModel.openUpgradeSheet() },
                            onSelectEliteTheme = { theme -> viewModel.selectEliteTheme(theme) },
                            onAddCustomGame = { launchCustomGamePicker() },
                            onRemoveCustomGame = { pkg -> viewModel.removeCustomDockGame(pkg) },
                            onLaunchCustomGame = { customGame ->
                                val session = viewModel.prepareCustomGameLaunchSession(customGame)
                                GameSessionNotificationController.showOrUpdate(baseContext, session)
                                val ok = SystemShortcuts.launchInstalledGame(
                                    context = baseContext,
                                    checker = container.installedGamesChecker,
                                    packageName = customGame.packageName
                                )
                                if (!ok) {
                                    Toast.makeText(localizedContext, launchErrorMsg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onGameClick = { gameId -> viewModel.openGame(gameId) },
                            onQuickLaunchGame = { gameId ->
                                executeGameLaunchWithCockpit(
                                    gameId = gameId,
                                    modeOverride = null,
                                    launchErrorMsg = launchErrorMsg
                                )
                            },
                            onCycleGameMode = { gameId ->
                                val maybeUpdatedSession = viewModel.cycleModeForInstalledGame(gameId)
                                if (maybeUpdatedSession != null) {
                                    GameSessionNotificationController.showOrUpdate(
                                        baseContext,
                                        maybeUpdatedSession
                                    )
                                }
                            },
                            onSwitchActiveSessionMode = { mode ->
                                val updated = viewModel.switchActiveSessionMode(mode)
                                if (updated != null) {
                                    GameSessionNotificationController.showOrUpdate(
                                        baseContext,
                                        updated
                                    )
                                }
                            },
                            onEndActiveSession = {
                                viewModel.endActiveSession()
                                GameSessionNotificationController.cancel(baseContext)
                            },
                            onDismissSessionEndPrompt = {
                                viewModel.dismissSessionEndPrompt()
                            },
                            onVoteSessionSummary = { choice ->
                                viewModel.voteCompletedSession(choice)
                            },
                            onShareSessionSummary = { summary ->
                                val socLabel = readableSocName(hardware, state.classification, unknownHwLabel)
                                val deviceLabel = "$socLabel · ${hardware.identity.displayTitle}"
                                shareScope.launch {
                                    SessionShareLauncher.share(
                                        context = baseContext,
                                        localizedContext = localizedContext,
                                        summary = summary,
                                        deviceLabel = deviceLabel,
                                        membershipTier = state.preferences.membershipTier
                                    )
                                }
                            },
                            onDismissSessionSummary = {
                                viewModel.dismissLastThermalSummary()
                            },
                            onRequestPinWidget = {
                                val requested = SystemShortcuts.requestPinQuickLaunchWidget(baseContext)
                                if (!requested) {
                                    Toast.makeText(
                                        localizedContext,
                                        widgetPinHintMsg,
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            onDismissWidgetPinCard = { viewModel.dismissWidgetPromo() },
                            onOpenFeedback = { category ->
                                viewModel.openFeedbackSheet(initialCategory = category)
                            },
                            onRefreshClick = {
                                viewModel.refreshHardwareAndStatus(alsoRefreshWidget = true)
                            },
                            selectedSubTab = gamesSubTab,
                            onSelectSubTab = { gamesSubTab = it },
                            listState = gamesListState
                        )
                    }

                    state.selectedTab == BottomNavTab.DEVICE_HEALTH -> {
                        DeviceHealthScreen(
                            hardware = hardware,
                            classification = state.classification,
                            sessionHistory = state.sessionHistory,
                            beastDiagnostics = state.beastDiagnostics,
                            onClearSessionHistory = { viewModel.clearSessionHistory() },
                            onRefresh = { viewModel.refreshHardwareAndStatus() },
                            onOpenDisplaySettings = {
                                SystemShortcuts.openDisplaySettings(baseContext)
                            },
                            onOpenBatterySettings = {
                                SystemShortcuts.openBatterySettings(baseContext)
                            },
                            onOpenStorageSettings = {
                                SystemShortcuts.openStorageSettings(baseContext)
                            },
                            onOpenDeveloperSettings = {
                                SystemShortcuts.openDeveloperOrGeneralSettings(baseContext)
                            },
                            onOpenGeneralSettings = {
                                SystemShortcuts.openGeneralSettings(baseContext)
                            },
                            onOpenBeastCompanionGuide = {
                                SystemShortcuts.openBeastCompanionGuide(baseContext)
                            },
                            selectedSubTab = healthSubTab,
                            onSelectSubTab = { healthSubTab = it }
                        )
                    }

                    state.selectedTab == BottomNavTab.ELITE_CLUB -> {
                        val eliteShareScope = rememberCoroutineScope()
                        val eliteDeviceLabel = "${readableSocName(hardware, state.classification, unknownHwLabel)} · ${hardware.identity.displayTitle}"
                        EliteClubScreen(
                            membershipTier = state.preferences.membershipTier,
                            selectedTheme = state.preferences.eliteTheme,
                            selectedAppIcon = state.preferences.appIcon,
                            connectedAccount = state.preferences.connectedAccount,
                            languageCode = languageCode,
                            livePricesBySku = livePricesBySku,
                            activeSkuId = state.preferences.activeSkuId,
                            liveOffersBySku = liveOffersBySku,
                            isPlayStoreReady = isPlayStoreReady,
                            allowPreviewStageSwitch = BuildConfig.DEBUG && BuildConfig.ALLOW_CLOSED_TEST_PREVIEW,
                            onPreviewStageSelect = { targetTier ->
                                if (BuildConfig.DEBUG && BuildConfig.ALLOW_CLOSED_TEST_PREVIEW) {
                                    when (targetTier) {
                                        MembershipTier.FREE -> viewModel.resetToFreePreview()
                                        MembershipTier.PRO -> viewModel.activatePlan(
                                            plan = ProPlanCatalog.PRO_SEASON_3M,
                                            purchaseToken = "",
                                            isPreview = true,
                                            showCelebration = false
                                        )
                                        MembershipTier.BEAST_PRO -> viewModel.activatePlan(
                                            plan = ProPlanCatalog.BEAST_SEASON_3M,
                                            purchaseToken = "",
                                            isPreview = true,
                                            showCelebration = false
                                        )
                                    }
                                }
                            },
                            onOpenPrivacyPolicy = { SystemShortcuts.openPrivacyPolicy(baseContext) },
                            onOpenTermsOfUse = { SystemShortcuts.openTermsOfUse(baseContext) },
                            lastThermalSummary = state.preferences.lastThermalSummary,
                            deviceLabel = eliteDeviceLabel,
                            selectedSubTab = eliteSubTab,
                            onSelectSubTab = { eliteSubTab = it },
                            onShareCard = { summary, chosenTier ->
                                eliteShareScope.launch {
                                    SessionShareLauncher.share(
                                        context = baseContext,
                                        localizedContext = localizedContext,
                                        summary = summary,
                                        deviceLabel = eliteDeviceLabel,
                                        membershipTier = chosenTier
                                    )
                                }
                            },
                            onSelectAppIcon = { icon ->
                                val applied = viewModel.selectAppIcon(icon)
                                AppIconManager.applyIcon(
                                    context = baseContext,
                                    desired = applied,
                                    tier = state.preferences.membershipTier
                                )
                                Toast.makeText(
                                    localizedContext,
                                    localizedContext.getString(R.string.elite_icon_changed_toast),
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onSelectTheme = { theme -> viewModel.selectEliteTheme(theme) },
                            onOpenUpgradeSheet = { viewModel.openUpgradeSheet() },
                            onConnectGoogle = { launchGoogleAccountPicker() },
                            onRestorePurchases = {
                                container.playBillingManager.restorePurchases { foundCount, billingReady ->
                                    val msgRes = when {
                                        !billingReady -> R.string.elite_billing_unavailable_toast
                                        foundCount > 0 -> R.string.elite_restore_found_toast
                                        else -> R.string.elite_restore_empty_toast
                                    }
                                    Toast.makeText(
                                        localizedContext,
                                        localizedContext.getString(msgRes),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            onManageSubscriptions = { SystemShortcuts.openManageSubscriptions(baseContext) }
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
                            connectedAccount = state.preferences.connectedAccount,
                            membershipTier = state.preferences.membershipTier,
                            selectedEliteTheme = state.preferences.eliteTheme,
                            isAccountSyncing = state.isAccountSyncing,
                            useFahrenheit = state.preferences.useFahrenheit,
                            hapticsEnabled = state.preferences.hapticsEnabled,
                            recordedVoteCount = state.preferences.recordedVotes.size,
                            onOpenGuide = { viewModel.openInteractiveGuide() },
                            onToggleFahrenheit = { viewModel.setUseFahrenheit(it) },
                            onToggleHaptics = { viewModel.setHapticsEnabled(it) },
                            onWithdrawVotes = {
                                viewModel.withdrawCommunityVotes { ok ->
                                    val msgRes = if (ok) {
                                        R.string.settings_votes_cleared_toast
                                    } else {
                                        R.string.settings_votes_withdraw_offline_toast
                                    }
                                    Toast.makeText(
                                        localizedContext,
                                        localizedContext.getString(msgRes),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            onConnectGoogle = { launchGoogleAccountPicker() },
                            onSyncAccountNow = { viewModel.syncConnectedAccountNow() },
                            onDeleteAccount = { viewModel.deleteConnectedAccount() },
                            onOpenUpgradeSheet = { viewModel.openUpgradeSheet() },
                            onSelectEliteTheme = { theme -> viewModel.selectEliteTheme(theme) },
                            onResetToFreePreview = { viewModel.resetToFreePreview() },
                            onSelectLanguage = { lang -> viewModel.setLanguage(lang) },
                            onCheckUpdates = { viewModel.checkForCatalogUpdates(force = true) },
                            onOpenFeedback = {
                                viewModel.openFeedbackSheet(
                                    initialCategory = FeedbackCategory.IDEA
                                )
                            },
                            onOpenPrivacyPolicy = { SystemShortcuts.openPrivacyPolicy(baseContext) },
                            onOpenTermsOfUse = { SystemShortcuts.openTermsOfUse(baseContext) },
                            onOpenSupport = { SystemShortcuts.openSupportPage(baseContext) },
                            onManageSubscriptions = { SystemShortcuts.openManageSubscriptions(baseContext) }
                        )
                    }
                }
            }
        }
    }
}
