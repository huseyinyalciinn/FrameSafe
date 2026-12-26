package com.huseyindev.framesafe.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.account.ConnectedGoogleAccount
import com.huseyindev.framesafe.data.billing.LivePlanOffer
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.session.SessionThermalSummary
import com.huseyindev.framesafe.domain.pro.AppLauncherIcon
import com.huseyindev.framesafe.domain.pro.EliteTheme
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog
import com.huseyindev.framesafe.domain.pro.ProgressiveEliteCatalog
import com.huseyindev.framesafe.ui.components.EliteDiscreteLegalFooter
import com.huseyindev.framesafe.ui.components.EliteMetallicButton
import com.huseyindev.framesafe.ui.components.FpsPalAnimatedSectionHost
import com.huseyindev.framesafe.ui.components.FpsPalAutoFitText
import com.huseyindev.framesafe.ui.components.FpsPalChoiceChip
import com.huseyindev.framesafe.ui.components.FpsPalDynamicBrandCrest
import com.huseyindev.framesafe.ui.components.FpsPalSegmentedSubTabs
import com.huseyindev.framesafe.ui.components.FpsPalVectors
import com.huseyindev.framesafe.ui.components.eliteMetallicBrush
import com.huseyindev.framesafe.ui.components.elitePlanLabel
import com.huseyindev.framesafe.ui.components.elitePriceWithPeriod
import com.huseyindev.framesafe.ui.share.SessionShareCardRenderer
import com.huseyindev.framesafe.ui.theme.FrameSafeColors

/**
 * Dedicated 4th tab ("Elit Kulüp") with progressive simplification:
 * - FREE: Beast spotlight, Elit Pro, compact Standard strip and a 3-column comparison
 * - PRO: Beast spotlight, compact active membership and a 2-column "real differences" comparison
 * - BEAST_PRO: calm VIP sanctuary without any sales, upgrade or comparison element
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun EliteClubScreen(
    membershipTier: MembershipTier,
    selectedTheme: EliteTheme,
    selectedAppIcon: AppLauncherIcon,
    connectedAccount: ConnectedGoogleAccount?,
    onSelectAppIcon: (AppLauncherIcon) -> Unit,
    onSelectTheme: (EliteTheme) -> Unit,
    onOpenUpgradeSheet: () -> Unit,
    onConnectGoogle: () -> Unit,
    onRestorePurchases: () -> Unit,
    onManageSubscriptions: () -> Unit,
    modifier: Modifier = Modifier,
    languageCode: String = "en",
    livePricesBySku: Map<String, String> = emptyMap(),
    lastThermalSummary: SessionThermalSummary? = null,
    deviceLabel: String = "",
    selectedSubTab: Int = 0,
    onSelectSubTab: (Int) -> Unit = {},
    onShareCard: (SessionThermalSummary, MembershipTier) -> Unit = { _, _ -> },
    activeSkuId: String = "",
    liveOffersBySku: Map<String, LivePlanOffer> = emptyMap(),
    isPlayStoreReady: Boolean = false,
    allowPreviewStageSwitch: Boolean = false,
    onPreviewStageSelect: (MembershipTier) -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTermsOfUse: () -> Unit = {}
) {
    val accent = when {
        membershipTier.isBeast -> FrameSafeColors.BeastOrange
        membershipTier.isPaidTier -> FrameSafeColors.EliteGold
        else -> MaterialTheme.colorScheme.primary
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "elite_hero") {
            EliteHeroCard(
                membershipTier = membershipTier,
                selectedAppIcon = selectedAppIcon,
                accent = accent,
                onOpenUpgradeSheet = onOpenUpgradeSheet,
                onSelectSubTab = onSelectSubTab
            )
        }

        item(key = "elite_sub_tabs") {
            FpsPalSegmentedSubTabs(
                tabs = listOf(
                    if (membershipTier.isBeast) {
                        stringResource(R.string.elite_tab_my_vip)
                    } else {
                        stringResource(R.string.elite_tab_plans)
                    },
                    stringResource(R.string.elite_tab_card),
                    stringResource(R.string.elite_tab_studio)
                ),
                selectedIndex = selectedSubTab.coerceIn(0, 2),
                onSelect = onSelectSubTab,
                accentColor = accent
            )
        }

        item(key = "elite_animated_section") {
            FpsPalAnimatedSectionHost(selectedIndex = selectedSubTab.coerceIn(0, 2)) { page ->
                when (page) {
                    0 -> {
                        if (membershipTier.isBeast) {
                            BeastVipSanctuaryCard(activeSkuId = activeSkuId)
                        } else {
                            ProgressivePlansSection(
                                membershipTier = membershipTier,
                                activeSkuId = activeSkuId,
                                languageCode = languageCode,
                                livePricesBySku = livePricesBySku,
                                liveOffersBySku = liveOffersBySku,
                                isPlayStoreReady = isPlayStoreReady,
                                allowPreviewFallback = allowPreviewStageSwitch,
                                onOpenUpgradeSheet = onOpenUpgradeSheet
                            )
                        }
                    }

                    1 -> {
                        ShareCardShowcaseCard(
                            membershipTier = membershipTier,
                            lastThermalSummary = lastThermalSummary,
                            deviceLabel = deviceLabel,
                            onShareCard = onShareCard,
                            onOpenUpgradeSheet = onOpenUpgradeSheet
                        )
                    }

                    else -> {
                        AppearanceStudioSection(
                            membershipTier = membershipTier,
                            selectedTheme = selectedTheme,
                            selectedAppIcon = selectedAppIcon,
                            accent = accent,
                            onSelectAppIcon = onSelectAppIcon,
                            onSelectTheme = onSelectTheme,
                            onOpenUpgradeSheet = onOpenUpgradeSheet
                        )
                    }
                }
            }
        }

        item(key = "elite_legal_footer") {
            EliteDiscreteLegalFooter(
                currentTier = membershipTier,
                onRestorePurchases = onRestorePurchases,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onOpenTermsOfUse = onOpenTermsOfUse,
                onManageSubscriptions = onManageSubscriptions
            )
        }

        if (allowPreviewStageSwitch) {
            item(key = "elite_preview_stage") {
                PreviewStageBar(
                    membershipTier = membershipTier,
                    onPreviewStageSelect = onPreviewStageSelect
                )
            }
        }

        item(key = "elite_bottom_space") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun EliteHeroCard(
    membershipTier: MembershipTier,
    selectedAppIcon: AppLauncherIcon,
    accent: Color,
    onOpenUpgradeSheet: () -> Unit,
    onSelectSubTab: (Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FpsPalDynamicBrandCrest(icon = selectedAppIcon, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            membershipTier.isBeast -> stringResource(R.string.elite_banner_active_beast)
                            membershipTier.isPaidTier -> stringResource(R.string.elite_banner_active_pro)
                            else -> stringResource(R.string.elite_sheet_title)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                    if (!membershipTier.isBeast) {
                        Text(
                            text = stringResource(R.string.elite_club_hero_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (membershipTier) {
                MembershipTier.FREE -> {
                    Button(
                        onClick = onOpenUpgradeSheet,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF1A1200)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.elite_banner_cta),
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // The Beast spotlight right below already carries the single upgrade action.
                MembershipTier.PRO -> Unit

                MembershipTier.BEAST_PRO -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VipShortcutButton(
                            label = stringResource(R.string.elite_vip_quick_studio),
                            accent = accent,
                            onClick = { onSelectSubTab(2) },
                            modifier = Modifier.weight(1f)
                        )
                        VipShortcutButton(
                            label = stringResource(R.string.elite_vip_quick_card),
                            accent = accent,
                            onClick = { onSelectSubTab(1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VipShortcutButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        FpsPalAutoFitText(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ProgressivePlansSection(
    membershipTier: MembershipTier,
    activeSkuId: String,
    languageCode: String,
    livePricesBySku: Map<String, String>,
    liveOffersBySku: Map<String, LivePlanOffer>,
    isPlayStoreReady: Boolean,
    allowPreviewFallback: Boolean,
    onOpenUpgradeSheet: () -> Unit
) {
    val beastPlan = ProPlanCatalog.BEAST_SEASON_3M
    val beastTrialDays = ProgressiveEliteCatalog.resolveTrialDaysForDisplay(
        plan = beastPlan,
        currentTier = membershipTier,
        isPlayStoreReady = isPlayStoreReady,
        liveTrialDays = liveOffersBySku[beastPlan.skuId]?.freeTrialDays,
        allowPreviewFallback = allowPreviewFallback
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ProgressiveEliteCatalog.visibleTiersFor(membershipTier).forEach { tier ->
            when (tier) {
                MembershipTier.BEAST_PRO -> BeastSpotlightCard(
                    membershipTier = membershipTier,
                    priceText = elitePriceWithPeriod(
                        plan = beastPlan,
                        languageCode = languageCode,
                        liveOffersBySku = liveOffersBySku,
                        livePricesBySku = livePricesBySku
                    ),
                    trialDays = beastTrialDays,
                    onOpenUpgradeSheet = onOpenUpgradeSheet
                )

                MembershipTier.PRO -> if (membershipTier == MembershipTier.PRO) {
                    ActiveProMembershipCard(activeSkuId = activeSkuId)
                } else {
                    EliteProOfferCard(
                        priceText = elitePriceWithPeriod(
                            plan = ProPlanCatalog.PRO_SEASON_3M,
                            languageCode = languageCode,
                            liveOffersBySku = liveOffersBySku,
                            livePricesBySku = livePricesBySku
                        ),
                        onOpenUpgradeSheet = onOpenUpgradeSheet
                    )
                }

                MembershipTier.FREE -> StandardActiveStrip()
            }
        }

        if (ProgressiveEliteCatalog.showComparisonMatrix(membershipTier)) {
            ProgressiveComparisonCard(
                membershipTier = membershipTier,
                onOpenUpgradeSheet = onOpenUpgradeSheet
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BeastSpotlightCard(
    membershipTier: MembershipTier,
    priceText: String,
    trialDays: Int,
    onOpenUpgradeSheet: () -> Unit
) {
    val isProUpgrade = membershipTier == MembershipTier.PRO
    val showTrial = !isProUpgrade && trialDays > 0
    val beast = FrameSafeColors.BeastOrange
    val gold = FrameSafeColors.EliteGold

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, eliteMetallicBrush()),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            beast.copy(alpha = 0.20f),
                            gold.copy(alpha = 0.07f),
                            Color.Transparent
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TierBadge(
                    text = if (isProUpgrade) {
                        stringResource(R.string.elite_pro_to_beast_kicker)
                    } else {
                        stringResource(R.string.elite_badge_most_popular)
                    },
                    accent = beast
                )
                if (showTrial) {
                    TierBadge(
                        text = stringResource(R.string.elite_trial_badge_format, trialDays),
                        accent = gold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FpsPalDynamicBrandCrest(icon = AppLauncherIcon.BEAST_CRIMSON, size = 52.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.elite_plan_beast_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = priceText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = beast
                    )
                }
            }

            Text(
                text = stringResource(R.string.elite_segment_top_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (isProUpgrade) {
                    stringResource(R.string.elite_pro_to_beast_keeps_note)
                } else {
                    stringResource(R.string.elite_beast_price_bridge_note)
                },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isProUpgrade) gold else beast
            )

            EliteMetallicButton(
                label = when {
                    isProUpgrade -> stringResource(R.string.elite_upgrade_to_beast_cta)
                    showTrial -> stringResource(R.string.elite_trial_cta_format, trialDays)
                    else -> stringResource(R.string.elite_segment_choose_beast)
                },
                onClick = onOpenUpgradeSheet
            )
            QuietCaption(
                text = if (showTrial) {
                    stringResource(R.string.elite_trial_sub_caption_format, trialDays, priceText)
                } else {
                    stringResource(R.string.elite_cancel_anytime_reassurance)
                }
            )
        }
    }
}

@Composable
private fun EliteProOfferCard(
    priceText: String,
    onOpenUpgradeSheet: () -> Unit
) {
    val gold = FrameSafeColors.EliteGold
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TierBadge(
                text = stringResource(R.string.elite_segment_mid_badge),
                accent = gold
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.elite_plan_pro_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = priceText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = gold
                )
            }
            Text(
                text = stringResource(R.string.elite_segment_mid_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onOpenUpgradeSheet,
                border = BorderStroke(1.dp, gold.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.elite_segment_choose_pro),
                    fontWeight = FontWeight.Bold,
                    color = gold,
                    textAlign = TextAlign.Center
                )
            }
            QuietCaption(text = stringResource(R.string.elite_cancel_anytime_reassurance))
        }
    }
}

/** Compact two-line strip: the free tier stays visible for free users without competing for attention. */
@Composable
private fun StandardActiveStrip() {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.elite_col_standard) + " · " +
                        stringResource(R.string.elite_active_col_pill),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = FrameSafeColors.Success,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.elite_price_free),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = stringResource(R.string.elite_segment_standard_summary),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActiveProMembershipCard(activeSkuId: String) {
    val gold = FrameSafeColors.EliteGold
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, gold.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.elite_your_active_membership),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.elite_plan_pro_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            TierBadge(
                text = activePlanLabel(activeSkuId, MembershipTier.PRO)
                    ?: stringResource(R.string.elite_active_col_pill),
                accent = gold
            )
        }
    }
}

@Composable
private fun BeastVipSanctuaryCard(activeSkuId: String) {
    val beast = FrameSafeColors.BeastOrange
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, beast.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TierBadge(
                text = activePlanLabel(activeSkuId, MembershipTier.BEAST_PRO)
                    ?: stringResource(R.string.elite_plan_active_badge),
                accent = beast
            )
            Text(
                text = stringResource(R.string.elite_vip_sanctuary_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.elite_vip_sanctuary_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = FrameSafeColors.OutlineSubtle)
            Text(
                text = stringResource(R.string.elite_vip_unlocked_perks_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = beast
            )
            listOf(
                stringResource(R.string.elite_perk_beast_exclusive),
                stringResource(R.string.elite_compare_val_holo_card),
                stringResource(R.string.elite_perk_themes),
                stringResource(R.string.elite_perk_90d_chart),
                stringResource(R.string.elite_perk_unlimited_games)
            ).forEach { perk ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = beast
                    )
                    Text(
                        text = perk,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** Plan label for the active SKU, or null when the SKU is unknown or belongs to another tier. */
@Composable
private fun activePlanLabel(activeSkuId: String, tier: MembershipTier): String? {
    val plan = ProPlanCatalog.fromSkuId(activeSkuId)?.takeIf { it.targetTier == tier }
    return if (plan != null) elitePlanLabel(plan) else null
}

@Composable
private fun TierBadge(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.18f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun QuietCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun PreviewStageBar(
    membershipTier: MembershipTier,
    onPreviewStageSelect: (MembershipTier) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.elite_preview_stage_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        listOf(
            MembershipTier.FREE to "A",
            MembershipTier.PRO to "B",
            MembershipTier.BEAST_PRO to "C"
        ).forEach { (tier, label) ->
            FpsPalChoiceChip(
                selected = membershipTier == tier,
                onClick = { onPreviewStageSelect(tier) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            )
        }
    }
}

private data class CompareRow(
    val feature: String,
    val free: String,
    val pro: String,
    val beast: String
) {
    fun valueFor(tier: MembershipTier): String = when (tier) {
        MembershipTier.FREE -> free
        MembershipTier.PRO -> pro
        MembershipTier.BEAST_PRO -> beast
    }
}

@Composable
private fun tierAccent(tier: MembershipTier): Color = when (tier) {
    MembershipTier.FREE -> FrameSafeColors.Success
    MembershipTier.PRO -> FrameSafeColors.EliteGold
    MembershipTier.BEAST_PRO -> FrameSafeColors.BeastOrange
}

@Composable
private fun tierColumnLabel(tier: MembershipTier): String = when (tier) {
    MembershipTier.FREE -> stringResource(R.string.elite_col_standard)
    MembershipTier.PRO -> stringResource(R.string.elite_col_pro)
    MembershipTier.BEAST_PRO -> stringResource(R.string.elite_col_beast)
}

/** Three columns for FREE; for PRO only two columns and only the rows that really differ. */
@Composable
private fun ProgressiveComparisonCard(
    membershipTier: MembershipTier,
    onOpenUpgradeSheet: () -> Unit
) {
    val columns = ProgressiveEliteCatalog.comparisonColumnsFor(membershipTier)
    if (columns.isEmpty()) return
    val upgradeTiers = ProgressiveEliteCatalog.upgradeSheetTiersFor(membershipTier)
    val isProView = membershipTier == MembershipTier.PRO

    val staminaRow = CompareRow(
        feature = stringResource(R.string.elite_compare_fps_stamina),
        free = stringResource(R.string.elite_compare_val_basic),
        pro = stringResource(R.string.elite_compare_val_3modes),
        beast = stringResource(R.string.elite_compare_val_3modes_xray)
    )
    val iconsRow = CompareRow(
        feature = stringResource(R.string.elite_compare_icons),
        free = "1",
        pro = "3",
        beast = "4"
    )
    val shareCardRow = CompareRow(
        feature = stringResource(R.string.elite_compare_share_card),
        free = stringResource(R.string.elite_col_standard),
        pro = stringResource(R.string.elite_compare_val_gold_card),
        beast = stringResource(R.string.elite_compare_val_holo_card)
    )
    val rows = if (isProView) {
        listOf(staminaRow, iconsRow, shareCardRow)
    } else {
        listOf(
            CompareRow(
                feature = stringResource(R.string.elite_compare_core),
                free = "✓",
                pro = "✓",
                beast = "✓"
            ),
            staminaRow,
            CompareRow(
                feature = stringResource(R.string.elite_compare_competitive),
                free = "1",
                pro = "✓",
                beast = stringResource(R.string.elite_compare_val_beast_plus)
            ),
            CompareRow(
                feature = stringResource(R.string.elite_compare_history),
                free = stringResource(R.string.elite_compare_val_7d),
                pro = stringResource(R.string.elite_compare_val_90d_coach),
                beast = stringResource(R.string.elite_compare_val_90d_coach)
            ),
            CompareRow(
                feature = stringResource(R.string.elite_compare_custom_games),
                free = "1",
                pro = "50",
                beast = "50"
            ),
            iconsRow,
            CompareRow(
                feature = stringResource(R.string.elite_compare_widget_themes),
                free = "—",
                pro = "✓",
                beast = "✓"
            ),
            shareCardRow
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(if (isProView) 18.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (isProView) 12.dp else 8.dp)
        ) {
            Text(
                text = if (isProView) {
                    stringResource(R.string.elite_compare_pro_vs_beast_title)
                } else {
                    stringResource(R.string.elite_compare_title)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                columns.forEach { tier ->
                    val isActive = tier == membershipTier
                    val cellModifier = if (tier in upgradeTiers) {
                        Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenUpgradeSheet)
                    } else {
                        Modifier.weight(1f)
                    }
                    TierColumnHeaderCell(
                        label = tierColumnLabel(tier),
                        pillText = when {
                            isActive -> stringResource(R.string.elite_active_col_pill)
                            isProView && tier.isBeast -> "VIP"
                            else -> null
                        },
                        accent = tierAccent(tier),
                        isActive = isActive,
                        modifier = cellModifier
                    )
                }
            }

            HorizontalDivider(color = FrameSafeColors.OutlineSubtle)

            rows.forEachIndexed { index, row ->
                CompareMatrixRow(
                    row = row,
                    columns = columns,
                    activeTier = membershipTier
                )
                if (index < rows.lastIndex) {
                    HorizontalDivider(color = FrameSafeColors.OutlineSubtle.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun TierColumnHeaderCell(
    label: String,
    pillText: String?,
    accent: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActive) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f))
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) accent else FrameSafeColors.OutlineSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (pillText != null) {
            Surface(
                color = accent,
                shape = RoundedCornerShape(999.dp)
            ) {
                FpsPalAutoFitText(
                    text = pillText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0A1014),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        FpsPalAutoFitText(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CompareMatrixRow(
    row: CompareRow,
    columns: List<MembershipTier>,
    activeTier: MembershipTier
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = row.feature,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            columns.forEach { tier ->
                val isActive = tier == activeTier
                val accent = tierAccent(tier)
                MatrixValueCell(
                    value = row.valueFor(tier),
                    textColor = if (tier == MembershipTier.FREE && !isActive) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        accent
                    },
                    accent = accent,
                    isActive = isActive,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MatrixValueCell(
    value: String,
    textColor: Color,
    accent: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.background.copy(alpha = 0.4f))
            .border(
                width = if (isActive) 1.2.dp else 0.6.dp,
                color = if (isActive) accent.copy(alpha = 0.7f) else FrameSafeColors.OutlineSubtle.copy(alpha = 0.55f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 6.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        FpsPalAutoFitText(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceStudioSection(
    membershipTier: MembershipTier,
    selectedTheme: EliteTheme,
    selectedAppIcon: AppLauncherIcon,
    accent: Color,
    onSelectAppIcon: (AppLauncherIcon) -> Unit,
    onSelectTheme: (EliteTheme) -> Unit,
    onOpenUpgradeSheet: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    text = stringResource(R.string.elite_icon_studio_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.elite_icon_studio_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val iconChoices = listOf(
                    AppLauncherIcon.DEFAULT to stringResource(R.string.icon_label_classic),
                    AppLauncherIcon.ELITE_GOLD to stringResource(R.string.icon_label_gold),
                    AppLauncherIcon.CYBER_EMERALD to stringResource(R.string.icon_label_cyber),
                    AppLauncherIcon.BEAST_CRIMSON to stringResource(R.string.icon_label_beast)
                )
                // Spacious 2x2 luxury studio grid — zero horizontal text crushing at any font scale
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    iconChoices.chunked(2).forEach { rowPair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowPair.forEach { (icon, label) ->
                                StudioIconTile(
                                    icon = icon,
                                    label = label,
                                    membershipTier = membershipTier,
                                    isSelected = selectedAppIcon == icon,
                                    accent = accent,
                                    onSelectAppIcon = onSelectAppIcon,
                                    onOpenUpgradeSheet = onOpenUpgradeSheet,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.elite_theme_picker_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.elite_widget_theme_sync_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val themes = listOf(
                    EliteTheme.CLASSIC to stringResource(R.string.theme_classic),
                    EliteTheme.ELITE_GOLD to stringResource(R.string.theme_elite_gold),
                    EliteTheme.CYBER_EMERALD to stringResource(R.string.theme_cyber_emerald),
                    EliteTheme.BEAST_CRIMSON to stringResource(R.string.theme_beast_crimson)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    themes.forEach { (theme, label) ->
                        val allowed = theme == EliteTheme.CLASSIC || membershipTier.isPaidTier
                        FpsPalChoiceChip(
                            selected = selectedTheme == theme,
                            onClick = {
                                if (allowed) onSelectTheme(theme) else onOpenUpgradeSheet()
                            },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (!allowed) {
                                        Icon(
                                            imageVector = FpsPalVectors.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioIconTile(
    icon: AppLauncherIcon,
    label: String,
    membershipTier: MembershipTier,
    isSelected: Boolean,
    accent: Color,
    onSelectAppIcon: (AppLauncherIcon) -> Unit,
    onOpenUpgradeSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUnlocked = icon.isUnlockedFor(membershipTier)
    Surface(
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.background
        },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) accent else FrameSafeColors.OutlineSubtle
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.clickable {
            if (isUnlocked) {
                onSelectAppIcon(icon)
            } else {
                onOpenUpgradeSheet()
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                FpsPalDynamicBrandCrest(icon = icon, size = 44.dp)
                if (!isUnlocked) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(
                            imageVector = FpsPalVectors.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(3.dp)
                                .size(11.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                FpsPalAutoFitText(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface
                )
                FpsPalAutoFitText(
                    text = when {
                        isSelected -> stringResource(R.string.elite_active_col_pill)
                        // Paid members never see the "Standard" tier name on icons they own.
                        isUnlocked && membershipTier.isPaidTier -> "✓"
                        isUnlocked -> stringResource(R.string.elite_col_standard)
                        icon == AppLauncherIcon.BEAST_CRIMSON -> stringResource(R.string.elite_col_beast)
                        else -> stringResource(R.string.elite_col_pro)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShareCardShowcaseCard(
    membershipTier: MembershipTier,
    lastThermalSummary: SessionThermalSummary?,
    deviceLabel: String,
    onShareCard: (SessionThermalSummary, MembershipTier) -> Unit,
    onOpenUpgradeSheet: () -> Unit
) {
    val localizedContext = LocalContext.current
    var previewTier by remember(membershipTier) { mutableStateOf(membershipTier) }
    // FREE: all three cards, PRO: Gold + Holo S+, BEAST_PRO: empty, so the Holo S+ card is shown directly.
    val selectableTiers = ProgressiveEliteCatalog.comparisonColumnsFor(membershipTier)

    val previewSummary = remember(lastThermalSummary) {
        lastThermalSummary ?: SessionThermalSummary(
            gameId = "mlbb",
            gameTitle = "Mobile Legends: Bang Bang",
            mode = ComfortMode.MAX_STABLE,
            startedAtEpochMs = 1_700_000_000_000L,
            endedAtEpochMs = 1_700_001_440_000L,
            durationMinutes = 24,
            startTempCelsius = 33.8f,
            endTempCelsius = 34.4f,
            deltaTempCelsius = 0.6f,
            targetFps = 60
        )
    }

    val previewBitmap = remember(previewTier, previewSummary, deviceLabel, localizedContext) {
        SessionShareCardRenderer.render(
            localizedContext = localizedContext,
            summary = previewSummary,
            deviceLabel = deviceLabel.ifBlank { "FpsPal Verified Hardware" },
            membershipTier = previewTier
        )
    }
    DisposableEffect(previewBitmap) {
        onDispose {
            if (!previewBitmap.isRecycled) {
                previewBitmap.recycle()
            }
        }
    }

    val isPreviewUnlocked = when (previewTier) {
        MembershipTier.FREE -> true
        MembershipTier.PRO -> membershipTier.isPaidTier
        MembershipTier.BEAST_PRO -> membershipTier.isBeast
    }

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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.elite_share_showcase_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (lastThermalSummary == null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.elite_card_sample_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.elite_share_showcase_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (selectableTiers.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectableTiers.forEach { tier ->
                        val label = when (tier) {
                            MembershipTier.FREE -> stringResource(R.string.elite_col_standard)
                            MembershipTier.PRO -> stringResource(R.string.elite_compare_val_gold_card)
                            MembershipTier.BEAST_PRO -> stringResource(R.string.elite_compare_val_holo_card)
                        }
                        FpsPalChoiceChip(
                            selected = previewTier == tier,
                            onClick = { previewTier = tier },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.elite_share_showcase_title),
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .aspectRatio(1080f / 1350f)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(18.dp))
            )

            if (isPreviewUnlocked) {
                OutlinedButton(
                    onClick = { lastThermalSummary?.let { onShareCard(it, previewTier) } },
                    enabled = lastThermalSummary != null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.elite_share_this_card_cta),
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onOpenUpgradeSheet,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (previewTier == MembershipTier.BEAST_PRO) {
                            FrameSafeColors.BeastOrange
                        } else {
                            FrameSafeColors.EliteGold
                        },
                        contentColor = Color(0xFF1A1200)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.elite_unlock_this_card_cta),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
