package com.huseyindev.framesafe.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.account.ConnectedGoogleAccount
import com.huseyindev.framesafe.domain.pro.AppLauncherIcon
import com.huseyindev.framesafe.domain.pro.EliteTheme
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog
import com.huseyindev.framesafe.ui.theme.FrameSafeColors
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EliteClubUpgradeSheet(
    languageCode: String,
    currentTier: MembershipTier,
    connectedAccount: ConnectedGoogleAccount?,
    livePricesBySku: Map<String, String>,
    pendingEarlyAccessPlan: ProPlanCatalog?,
    onSelectPlan: (ProPlanCatalog) -> Unit,
    onConfirmEarlyAccess: (ProPlanCatalog) -> Unit,
    onCancelEarlyAccess: () -> Unit,
    onConnectGoogle: () -> Unit,
    onRestorePurchases: () -> Unit,
    onDismiss: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTermsOfUse: () -> Unit = {},
    onManageSubscriptions: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    LaunchedEffect(pendingEarlyAccessPlan) {
        if (pendingEarlyAccessPlan != null) {
            scrollState.animateScrollTo(0)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.elite_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = FrameSafeColors.EliteGold
                    )
                    Text(
                        text = stringResource(R.string.elite_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.profile_back)
                    )
                }
            }

            if (connectedAccount == null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.elite_connect_google_hint),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = onConnectGoogle) {
                            Text(
                                text = stringResource(R.string.account_connect_short),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.elite_linked_account_note, connectedAccount.email),
                    style = MaterialTheme.typography.labelMedium,
                    color = FrameSafeColors.Success
                )
            }

            if (pendingEarlyAccessPlan != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.5.dp, FrameSafeColors.EliteGold),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.elite_early_access_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FrameSafeColors.EliteGold
                        )
                        Text(
                            text = stringResource(R.string.elite_early_access_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(
                            onClick = { onConfirmEarlyAccess(pendingEarlyAccessPlan) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FrameSafeColors.EliteGold,
                                contentColor = Color(0xFF1F1600)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.elite_early_access_confirm),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        TextButton(
                            onClick = onCancelEarlyAccess,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(text = stringResource(R.string.profile_back))
                        }
                    }
                }
            }

            // Beast Mode Pro Card (Flagship)
            ElitePlanCard(
                badgeText = stringResource(R.string.elite_badge_most_popular),
                title = stringResource(R.string.elite_plan_beast_title),
                perks = listOf(
                    stringResource(R.string.elite_beast_price_bridge_note),
                    stringResource(R.string.elite_perk_beast_exclusive),
                    stringResource(R.string.elite_perk_themes),
                    stringResource(R.string.elite_perk_90d_chart),
                    stringResource(R.string.elite_perk_unlimited_games),
                    stringResource(R.string.elite_perk_gold_card)
                ),
                accentColor = FrameSafeColors.BeastOrange,
                primaryPlan = ProPlanCatalog.BEAST_LIFETIME,
                primaryLabel = stringResource(
                    R.string.elite_buy_lifetime_format,
                    livePricesBySku[ProPlanCatalog.BEAST_LIFETIME.skuId]
                        ?: ProPlanCatalog.BEAST_LIFETIME.fallbackPriceForLocale(languageCode)
                ),
                secondaryPlan = ProPlanCatalog.BEAST_SEASON_3M,
                secondaryLabel = stringResource(
                    R.string.elite_buy_season_format,
                    livePricesBySku[ProPlanCatalog.BEAST_SEASON_3M.skuId]
                        ?: ProPlanCatalog.BEAST_SEASON_3M.fallbackPriceForLocale(languageCode)
                ),
                isAlreadyOwned = currentTier == MembershipTier.BEAST_PRO,
                onSelectPlan = onSelectPlan
            )

            // Standard FpsPal Pro Card (Mid-Tier Bridge)
            ElitePlanCard(
                badgeText = stringResource(R.string.elite_segment_mid_badge),
                title = stringResource(R.string.elite_plan_pro_title),
                perks = listOf(
                    stringResource(R.string.elite_perk_themes),
                    stringResource(R.string.elite_perk_90d_chart),
                    stringResource(R.string.elite_perk_unlimited_games),
                    stringResource(R.string.elite_perk_gold_card)
                ),
                accentColor = FrameSafeColors.EliteGold,
                primaryPlan = ProPlanCatalog.PRO_SEASON_3M,
                primaryLabel = stringResource(
                    R.string.elite_buy_season_format,
                    livePricesBySku[ProPlanCatalog.PRO_SEASON_3M.skuId]
                        ?: ProPlanCatalog.PRO_SEASON_3M.fallbackPriceForLocale(languageCode)
                ),
                secondaryPlan = ProPlanCatalog.PRO_MONTHLY,
                secondaryLabel = stringResource(
                    R.string.elite_buy_monthly_format,
                    livePricesBySku[ProPlanCatalog.PRO_MONTHLY.skuId]
                        ?: ProPlanCatalog.PRO_MONTHLY.fallbackPriceForLocale(languageCode)
                ),
                tertiaryPlan = ProPlanCatalog.PRO_LIFETIME,
                tertiaryLabel = stringResource(
                    R.string.elite_buy_lifetime_format,
                    livePricesBySku[ProPlanCatalog.PRO_LIFETIME.skuId]
                        ?: ProPlanCatalog.PRO_LIFETIME.fallbackPriceForLocale(languageCode)
                ),
                isAlreadyOwned = currentTier.isPaidTier,
                onSelectPlan = onSelectPlan
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.elite_play_billing_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onRestorePurchases) {
                    Text(
                        text = stringResource(R.string.elite_restore_action),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = onOpenPrivacyPolicy) {
                    Text(
                        text = stringResource(R.string.settings_privacy_action),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                TextButton(onClick = onOpenTermsOfUse) {
                    Text(
                        text = stringResource(R.string.settings_terms_action),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                if (currentTier.isPaidTier) {
                    TextButton(onClick = onManageSubscriptions) {
                        Text(
                            text = stringResource(R.string.elite_manage_play_subs_action),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ElitePlanCard(
    badgeText: String,
    title: String,
    perks: List<String>,
    accentColor: Color,
    primaryPlan: ProPlanCatalog,
    primaryLabel: String,
    secondaryPlan: ProPlanCatalog,
    secondaryLabel: String,
    tertiaryPlan: ProPlanCatalog? = null,
    tertiaryLabel: String? = null,
    isAlreadyOwned: Boolean,
    onSelectPlan: (ProPlanCatalog) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.75f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.18f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            perks.forEach { perk ->
                Text(
                    text = "✓ $perk",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isAlreadyOwned) {
                Surface(
                    color = FrameSafeColors.Success.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.elite_plan_active_badge),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = FrameSafeColors.Success,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            } else {
                Button(
                    onClick = { onSelectPlan(primaryPlan) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color(0xFF1F1200)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(text = primaryLabel, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onSelectPlan(secondaryPlan) },
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(text = secondaryLabel, color = accentColor, fontWeight = FontWeight.SemiBold)
                }
                if (tertiaryPlan != null && !tertiaryLabel.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { onSelectPlan(tertiaryPlan) },
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(text = tertiaryLabel, color = accentColor, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EliteCelebrationDialog(
    tier: MembershipTier,
    selectedTheme: EliteTheme,
    connectedAccount: ConnectedGoogleAccount?,
    onSelectTheme: (EliteTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "elite_sparkle")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_phase"
    )

    val accent = if (tier.isBeast) FrameSafeColors.BeastOrange else FrameSafeColors.EliteGold
    val memberName = connectedAccount?.displayName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.elite_default_member_name)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A070D), Color(0xFF16101B), Color(0xFF090B10))
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val particles = 22
                for (i in 0 until particles) {
                    val xFrac = ((i * 37 + 13) % 100) / 100f
                    val yFrac = (1f - ((phase + i * 0.09f) % 1f))
                    val x = size.width * xFrac + sin((phase * 6.28f + i).toDouble()).toFloat() * 14f
                    val y = size.height * yFrac
                    val r = if (i % 3 == 0) 5.5f else 3.2f
                    drawCircle(
                        color = if (i % 2 == 0) accent.copy(alpha = 0.55f) else Color(0xFFFFE082).copy(alpha = 0.45f),
                        radius = r,
                        center = Offset(x, y)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = accent.copy(alpha = 0.2f),
                    border = BorderStroke(2.dp, accent),
                    shape = CircleShape,
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        FpsPalDynamicBrandCrest(
                            icon = if (tier.isBeast) AppLauncherIcon.BEAST_CRIMSON else AppLauncherIcon.ELITE_GOLD,
                            size = 56.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = stringResource(R.string.elite_welcome_title, memberName),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(
                        if (tier.isBeast) R.string.elite_welcome_body_beast else R.string.elite_welcome_body_pro
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.elite_theme_picker_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        val themes = listOf(
                            EliteTheme.BEAST_CRIMSON to stringResource(R.string.theme_beast_crimson),
                            EliteTheme.ELITE_GOLD to stringResource(R.string.theme_elite_gold),
                            EliteTheme.CYBER_EMERALD to stringResource(R.string.theme_cyber_emerald),
                            EliteTheme.CLASSIC to stringResource(R.string.theme_classic)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            themes.forEach { (theme, label) ->
                                FpsPalChoiceChip(
                                    selected = selectedTheme == theme,
                                    onClick = { onSelectTheme(theme) },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                )
                            }
                        }

                        if (connectedAccount != null) {
                            Text(
                                text = stringResource(R.string.elite_welcome_receipt_note, connectedAccount.email),
                                style = MaterialTheme.typography.labelSmall,
                                color = FrameSafeColors.Success
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF1F1200)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        text = stringResource(R.string.elite_welcome_cta),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
