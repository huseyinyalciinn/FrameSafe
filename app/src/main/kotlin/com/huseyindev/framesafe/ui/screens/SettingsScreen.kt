package com.huseyindev.framesafe.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import com.huseyindev.framesafe.data.prefs.CockpitSyncStore
import com.huseyindev.framesafe.data.session.TesterNudgeScheduler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.huseyindev.framesafe.BuildConfig
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.account.ConnectedGoogleAccount
import com.huseyindev.framesafe.data.catalog.CatalogSource
import com.huseyindev.framesafe.data.prefs.AppLanguage
import com.huseyindev.framesafe.domain.pro.EliteTheme
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.ui.CatalogUpdateUiState
import com.huseyindev.framesafe.ui.common.formatEpochTimestamp
import com.huseyindev.framesafe.ui.components.FpsPalChoiceChip
import com.huseyindev.framesafe.ui.components.FpsPalVectors
import com.huseyindev.framesafe.ui.theme.FrameSafeColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    selectedLanguage: AppLanguage,
    languageCode: String,
    catalogVersion: String,
    catalogSource: CatalogSource,
    lastCheckEpochMs: Long,
    updateState: CatalogUpdateUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenTermsOfUse: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onManageSubscriptions: () -> Unit = {},
    connectedAccount: ConnectedGoogleAccount? = null,
    membershipTier: MembershipTier = MembershipTier.FREE,
    selectedEliteTheme: EliteTheme = EliteTheme.CLASSIC,
    isAccountSyncing: Boolean = false,
    onConnectGoogle: () -> Unit = {},
    onSyncAccountNow: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onOpenUpgradeSheet: () -> Unit = {},
    onSelectEliteTheme: (EliteTheme) -> Unit = {},
    onResetToFreePreview: () -> Unit = {},
    useFahrenheit: Boolean = false,
    hapticsEnabled: Boolean = true,
    recordedVoteCount: Int = 0,
    onOpenGuide: () -> Unit = {},
    onToggleFahrenheit: (Boolean) -> Unit = {},
    onToggleHaptics: (Boolean) -> Unit = {},
    onWithdrawVotes: () -> Unit = {}
) {
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text(text = stringResource(R.string.account_delete_dialog_title)) },
            text = { Text(text = stringResource(R.string.account_delete_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.account_delete_confirm),
                        color = FrameSafeColors.Danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text(text = stringResource(R.string.profile_back))
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_header") {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Google Account & Elite Membership Card
        item(key = "account_elite_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (membershipTier.isPaidTier) MaterialTheme.colorScheme.primary else FrameSafeColors.OutlineSubtle
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.account_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (connectedAccount != null) {
                        Text(
                            text = "${connectedAccount.displayName} · ${connectedAccount.email}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (connectedAccount.welcomeReceiptId != null) {
                            Text(
                                text = stringResource(R.string.account_receipt_label, connectedAccount.welcomeReceiptId),
                                style = MaterialTheme.typography.labelSmall,
                                color = FrameSafeColors.Success
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSyncAccountNow,
                                enabled = !isAccountSyncing,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(text = stringResource(R.string.account_sync_now))
                            }
                            OutlinedButton(
                                onClick = onConnectGoogle,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(text = stringResource(R.string.account_switch_action))
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.account_card_disconnected_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onConnectGoogle,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(text = stringResource(R.string.account_connect_full), fontWeight = FontWeight.Bold)
                        }
                    }

                    if (!membershipTier.isBeast) {
                        Button(
                            onClick = onOpenUpgradeSheet,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (membershipTier.isPaidTier) {
                                    stringResource(R.string.elite_upgrade_to_beast_cta)
                                } else {
                                    stringResource(R.string.elite_banner_cta)
                                },
                                fontWeight = FontWeight.Bold
                            )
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            themes.forEach { (theme, label) ->
                                FpsPalChoiceChip(
                                    selected = selectedEliteTheme == theme,
                                    onClick = { onSelectEliteTheme(theme) },
                                    label = { Text(text = label, style = MaterialTheme.typography.labelMedium) }
                                )
                            }
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(onClick = onManageSubscriptions) {
                                Text(
                                    text = stringResource(R.string.elite_manage_play_subs_action),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                )
                            }
                            if (BuildConfig.DEBUG && BuildConfig.ALLOW_CLOSED_TEST_PREVIEW) {
                                TextButton(onClick = onResetToFreePreview) {
                                    Text(
                                        text = stringResource(R.string.elite_reset_free_preview),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }
                    }

                    if (connectedAccount != null) {
                        TextButton(onClick = { showDeleteAccountDialog = true }) {
                            Text(
                                text = stringResource(R.string.account_delete_action),
                                color = FrameSafeColors.Danger,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        // Interactive Guide, Temperature Unit (°C/°F), Haptics & Self-Service Vote Deletion
        item(key = "experience_preferences_card") {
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
                    Text(
                        text = stringResource(R.string.settings_experience_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = onOpenGuide,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(text = stringResource(R.string.settings_open_guide_action), fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.settings_temp_unit_fahrenheit),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = useFahrenheit, onCheckedChange = onToggleFahrenheit)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.settings_haptics_toggle),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = hapticsEnabled, onCheckedChange = onToggleHaptics)
                    }
                    if (recordedVoteCount > 0) {
                        TextButton(onClick = onWithdrawVotes) {
                            Text(
                                text = stringResource(R.string.settings_withdraw_votes_action, recordedVoteCount),
                                color = FrameSafeColors.Warning,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        // Twice-daily funny gamer & tester notifications card (13:30 & 21:00)
        item(key = "fun_nudges_card") {
            val ctx = LocalContext.current
            val syncStore = remember(ctx) { CockpitSyncStore(ctx) }
            var nudgesEnabled by remember { mutableStateOf(syncStore.isFunNudgesEnabled()) }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.settings_fun_nudges_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = nudgesEnabled,
                            onCheckedChange = { checked ->
                                nudgesEnabled = checked
                                syncStore.writeFunNudgesEnabled(checked)
                                TesterNudgeScheduler.ensureNextSlotScheduled(ctx)
                                if (!checked) TesterNudgeScheduler.dismiss(ctx)
                            }
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_fun_nudges_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { TesterNudgeScheduler.showNextFunNudge(ctx, force = true) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_fun_nudges_test_cta),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Language selector
        item(key = "language_card") {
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
                            imageVector = FpsPalVectors.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.settings_language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    val options = listOf(
                        AppLanguage.SYSTEM to stringResource(R.string.settings_language_system),
                        AppLanguage.ENGLISH to stringResource(R.string.settings_language_en),
                        AppLanguage.TURKISH to stringResource(R.string.settings_language_tr),
                        AppLanguage.INDONESIAN to stringResource(R.string.settings_language_id),
                        AppLanguage.PORTUGUESE_BR to stringResource(R.string.settings_language_pt_br),
                        AppLanguage.SPANISH to stringResource(R.string.settings_language_es)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        options.forEach { (lang, label) ->
                            FpsPalChoiceChip(
                                selected = selectedLanguage == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Profile catalog & CDN updater
        item(key = "catalog_card") {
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
                            painter = painterResource(R.drawable.ic_ui_cloud_download),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = stringResource(R.string.settings_catalog_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    SettingsInfoRow(
                        label = stringResource(R.string.settings_catalog_version),
                        value = "v$catalogVersion"
                    )
                    SettingsInfoRow(
                        label = stringResource(R.string.settings_catalog_source),
                        value = when (catalogSource) {
                            CatalogSource.BUNDLED -> stringResource(R.string.catalog_source_bundled)
                            CatalogSource.CACHED_CDN -> stringResource(R.string.catalog_source_cdn)
                        }
                    )
                    SettingsInfoRow(
                        label = stringResource(R.string.settings_catalog_last_check),
                        value = if (lastCheckEpochMs > 0L) {
                            formatEpochTimestamp(lastCheckEpochMs, languageCode)
                        } else {
                            stringResource(R.string.settings_catalog_never_checked)
                        }
                    )

                    val isChecking = updateState is CatalogUpdateUiState.Checking
                    Button(
                        onClick = onCheckUpdates,
                        enabled = !isChecking,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.settings_checking_updates))
                        } else {
                            Text(text = stringResource(R.string.settings_check_updates))
                        }
                    }

                    when (updateState) {
                        is CatalogUpdateUiState.Updated -> {
                            Text(
                                text = stringResource(R.string.settings_update_updated, updateState.newVersion),
                                style = MaterialTheme.typography.bodySmall,
                                color = FrameSafeColors.Success
                            )
                        }

                        is CatalogUpdateUiState.UpToDate -> {
                            Text(
                                text = stringResource(R.string.settings_update_up_to_date, updateState.currentVersion),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        is CatalogUpdateUiState.Failed -> {
                            Text(
                                text = stringResource(R.string.settings_update_failed, updateState.reason),
                                style = MaterialTheme.typography.bodySmall,
                                color = FrameSafeColors.Warning
                            )
                        }

                        CatalogUpdateUiState.Idle,
                        CatalogUpdateUiState.Checking -> Unit
                    }
                }
            }
        }

        // Safety & Transparency commitment
        item(key = "safety_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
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
                            painter = painterResource(R.drawable.ic_ui_verified_user),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.safety_commitment_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = stringResource(R.string.safety_commitment_body),
                        style = MaterialTheme.typography.bodySmall
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ui_security),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_permissions_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_permissions_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Privacy policy (Google Play User Data policy: must be reachable in-app)
        item(key = "privacy_card") {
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
                            painter = painterResource(R.drawable.ic_ui_privacy_tip),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = stringResource(R.string.settings_privacy_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_privacy_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenPrivacyPolicy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(text = stringResource(R.string.settings_privacy_action))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenTermsOfUse,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(text = stringResource(R.string.settings_terms_action))
                        }
                        OutlinedButton(
                            onClick = onOpenSupport,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(text = stringResource(R.string.settings_support_action))
                        }
                    }
                }
            }
        }

        // v0.2 Feedback prep
        item(key = "feedback_card") {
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
                            painter = painterResource(R.drawable.ic_ui_feedback),
                            contentDescription = null,
                            tint = FrameSafeColors.Warning
                        )
                        Text(
                            text = stringResource(R.string.settings_feedback_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_feedback_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenFeedback,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(text = stringResource(R.string.settings_feedback_action))
                    }
                }
            }
        }

        item(key = "app_version_footer") {
            Text(
                text = stringResource(R.string.settings_app_version_format, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SettingsInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}
