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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.account.ConnectedGoogleAccount
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.session.SessionThermalSummary
import com.huseyindev.framesafe.domain.pro.AppLauncherIcon
import com.huseyindev.framesafe.domain.pro.EliteTheme
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog
import com.huseyindev.framesafe.ui.components.FpsPalAnimatedSectionHost
import com.huseyindev.framesafe.ui.components.FpsPalChoiceChip
import com.huseyindev.framesafe.ui.components.FpsPalDynamicBrandCrest
import com.huseyindev.framesafe.ui.components.FpsPalSegmentedSubTabs
import com.huseyindev.framesafe.ui.components.FpsPalVectors
import com.huseyindev.framesafe.ui.share.SessionShareCardRenderer
import com.huseyindev.framesafe.ui.theme.FrameSafeColors

/**
 * Dedicated 4th tab ("Elit Kulüp"):
 * - 3-Segment Package Showcase (Standart · Orta Segment Elit Pro · Üst Segment Canavar Pro)
 * - Outlined 3-Column Comparison Matrix with live "Şu an buradasınız" active column indicator
 * - Live Interactive Esports S+ Share Card Preview (Standart / Elit Altın / Canavar VIP)
 * - Dynamic Home Screen App Icon Studio & Live AMOLED + 4x2 Widget Theme Studio
 */
@OptIn(ExperimentalLayoutApi::class)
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
    onShareCard: (SessionThermalSummary, MembershipTier) -> Unit = { _, _ -> }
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
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            Text(
                                text = stringResource(R.string.elite_club_hero_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onOpenUpgradeSheet,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF1A1200)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = if (membershipTier.isPaidTier) {
                                stringResource(R.string.elite_manage_plans)
                            } else {
                                stringResource(R.string.elite_banner_cta)
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        item(key = "elite_sub_tabs") {
            FpsPalSegmentedSubTabs(
                tabs = listOf(
                    stringResource(R.string.elite_tab_plans),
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
                        val proSeasonPrice = livePricesBySku[ProPlanCatalog.PRO_SEASON_3M.skuId]
                            ?: ProPlanCatalog.PRO_SEASON_3M.fallbackPriceForLocale(languageCode)
                        val beastSeasonPrice = livePricesBySku[ProPlanCatalog.BEAST_SEASON_3M.skuId]
                            ?: ProPlanCatalog.BEAST_SEASON_3M.fallbackPriceForLocale(languageCode)

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = stringResource(R.string.elite_segments_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            SegmentTierCard(
                                segmentBadge = stringResource(R.string.elite_segment_standard_badge),
                                title = stringResource(R.string.elite_col_standard),
                                priceText = stringResource(R.string.elite_price_free),
                                summary = stringResource(R.string.elite_segment_standard_summary),
                                accentColor = FrameSafeColors.Success,
                                isCurrentTier = membershipTier == MembershipTier.FREE,
                                bridgeNote = null,
                                ctaText = null,
                                onCtaClick = {}
                            )
                            SegmentTierCard(
                                segmentBadge = stringResource(R.string.elite_segment_mid_badge),
                                title = stringResource(R.string.elite_plan_pro_title),
                                priceText = proSeasonPrice,
                                summary = stringResource(R.string.elite_segment_mid_summary),
                                accentColor = FrameSafeColors.EliteGold,
                                isCurrentTier = membershipTier == MembershipTier.PRO,
                                bridgeNote = null,
                                ctaText = if (membershipTier == MembershipTier.FREE) {
                                    stringResource(R.string.elite_segment_choose_pro)
                                } else {
                                    null
                                },
                                onCtaClick = onOpenUpgradeSheet
                            )
                            SegmentTierCard(
                                segmentBadge = stringResource(R.string.elite_badge_most_popular),
                                title = stringResource(R.string.elite_plan_beast_title),
                                priceText = beastSeasonPrice,
                                summary = stringResource(R.string.elite_segment_top_summary),
                                accentColor = FrameSafeColors.BeastOrange,
                                isCurrentTier = membershipTier == MembershipTier.BEAST_PRO,
                                bridgeNote = stringResource(R.string.elite_beast_price_bridge_note),
                                ctaText = if (membershipTier != MembershipTier.BEAST_PRO) {
                                    stringResource(R.string.elite_segment_choose_beast)
                                } else {
                                    null
                                },
                                onCtaClick = onOpenUpgradeSheet
                            )

                            OutlinedThreeTierComparisonCard(
                                membershipTier = membershipTier,
                                onOpenUpgradeSheet = onOpenUpgradeSheet
                            )

                            // Account, Restore & Subscription Management always accessible under Plans
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (connectedAccount == null) {
                                        OutlinedButton(
                                            onClick = onConnectGoogle,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                        ) {
                                            Text(text = stringResource(R.string.account_connect_full))
                                        }
                                    } else {
                                        Text(
                                            text = stringResource(R.string.elite_linked_account_note, connectedAccount.email),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = FrameSafeColors.Success
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onRestorePurchases,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text(text = stringResource(R.string.elite_restore_action))
                                        }
                                        if (membershipTier.isPaidTier) {
                                            TextButton(
                                                onClick = onManageSubscriptions,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(text = stringResource(R.string.elite_manage_play_subs_action))
                                            }
                                        }
                                    }
                                }
                            }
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val iconChoices = listOf(
                                            AppLauncherIcon.DEFAULT to stringResource(R.string.icon_label_classic),
                                            AppLauncherIcon.ELITE_GOLD to stringResource(R.string.icon_label_gold),
                                            AppLauncherIcon.CYBER_EMERALD to stringResource(R.string.icon_label_cyber),
                                            AppLauncherIcon.BEAST_CRIMSON to stringResource(R.string.icon_label_beast)
                                        )
                                        iconChoices.forEach { (icon, label) ->
                                            val isSelected = selectedAppIcon == icon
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
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable {
                                                        if (isUnlocked) {
                                                            onSelectAppIcon(icon)
                                                        } else {
                                                            onOpenUpgradeSheet()
                                                        }
                                                    }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    FpsPalDynamicBrandCrest(icon = icon, size = 40.dp)
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        if (!isUnlocked) {
                                                            Icon(
                                                                imageVector = FpsPalVectors.Lock,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 1
                                                        )
                                                    }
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
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SegmentTierCard(
    segmentBadge: String,
    title: String,
    priceText: String,
    summary: String,
    accentColor: Color,
    isCurrentTier: Boolean,
    bridgeNote: String?,
    ctaText: String?,
    onCtaClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentTier) {
                accentColor.copy(alpha = 0.11f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isCurrentTier) 2.dp else 1.dp,
            color = if (isCurrentTier) accentColor else accentColor.copy(alpha = 0.45f)
        ),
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
                Surface(
                    color = accentColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = segmentBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (isCurrentTier) {
                    Surface(
                        color = accentColor,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.elite_you_are_here_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0A1014),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = priceText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
            }

            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!bridgeNote.isNullOrBlank()) {
                Surface(
                    color = FrameSafeColors.BeastOrange.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, FrameSafeColors.BeastOrange.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = bridgeNote,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = FrameSafeColors.BeastOrange,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            if (ctaText != null) {
                Button(
                    onClick = onCtaClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color(0xFF1A1200)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(text = ctaText, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun OutlinedThreeTierComparisonCard(
    membershipTier: MembershipTier,
    onOpenUpgradeSheet: () -> Unit
) {
    val activeCol = when (membershipTier) {
        MembershipTier.FREE -> 0
        MembershipTier.PRO -> 1
        MembershipTier.BEAST_PRO -> 2
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, FrameSafeColors.OutlineSubtle),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.elite_compare_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Column Header Row with "Şu an buradasınız" Ribbon over active column
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Spacer(modifier = Modifier.weight(1.45f))
                Spacer(modifier = Modifier.width(4.dp))
                TierColumnHeaderCell(
                    label = stringResource(R.string.elite_col_standard),
                    accent = FrameSafeColors.Success,
                    isActive = activeCol == 0,
                    modifier = Modifier.weight(0.75f)
                )
                TierColumnHeaderCell(
                    label = stringResource(R.string.elite_col_pro),
                    accent = FrameSafeColors.EliteGold,
                    isActive = activeCol == 1,
                    modifier = Modifier
                        .weight(0.8f)
                        .clickable { if (activeCol != 1) onOpenUpgradeSheet() }
                )
                TierColumnHeaderCell(
                    label = stringResource(R.string.elite_col_beast),
                    accent = FrameSafeColors.BeastOrange,
                    isActive = activeCol == 2,
                    modifier = Modifier
                        .weight(0.85f)
                        .clickable { if (activeCol != 2) onOpenUpgradeSheet() }
                )
            }

            HorizontalDivider(color = FrameSafeColors.OutlineSubtle)

            val rows = listOf(
                Triple(stringResource(R.string.elite_compare_core), "✓", Pair("✓", "✓")),
                Triple(
                    stringResource(R.string.elite_compare_fps_stamina),
                    stringResource(R.string.elite_compare_val_basic),
                    Pair(
                        stringResource(R.string.elite_compare_val_3modes),
                        stringResource(R.string.elite_compare_val_3modes_xray)
                    )
                ),
                Triple(
                    stringResource(R.string.elite_compare_competitive),
                    "1",
                    Pair("✓", stringResource(R.string.elite_compare_val_beast_plus))
                ),
                Triple(
                    stringResource(R.string.elite_compare_history),
                    stringResource(R.string.elite_compare_val_7d),
                    Pair(
                        stringResource(R.string.elite_compare_val_90d_coach),
                        stringResource(R.string.elite_compare_val_90d_coach)
                    )
                ),
                Triple(stringResource(R.string.elite_compare_custom_games), "1", Pair("50", "50")),
                Triple(stringResource(R.string.elite_compare_icons), "1", Pair("3", "4")),
                Triple(stringResource(R.string.elite_compare_widget_themes), "—", Pair("✓", "✓")),
                Triple(
                    stringResource(R.string.elite_compare_share_card),
                    stringResource(R.string.elite_col_standard),
                    Pair(
                        stringResource(R.string.elite_compare_val_gold_card),
                        stringResource(R.string.elite_compare_val_holo_card)
                    )
                )
            )

            rows.forEachIndexed { idx, (feature, freeVal, pair) ->
                val (proVal, beastVal) = pair
                CompareMatrixRow(
                    feature = feature,
                    free = freeVal,
                    pro = proVal,
                    beast = beastVal,
                    activeCol = activeCol
                )
                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = FrameSafeColors.OutlineSubtle.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun TierColumnHeaderCell(
    label: String,
    accent: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
            .background(if (isActive) accent.copy(alpha = 0.18f) else Color.Transparent)
            .border(
                width = if (isActive) 1.5.dp else 0.dp,
                color = if (isActive) accent else Color.Transparent,
                shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (isActive) {
            Surface(
                color = accent,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.elite_you_are_here_short),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0A1014),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun CompareMatrixRow(
    feature: String,
    free: String,
    pro: String,
    beast: String,
    activeCol: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = feature,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1.45f)
        )
        Spacer(modifier = Modifier.width(4.dp))
        MatrixValueCell(
            value = free,
            textColor = if (activeCol == 0) FrameSafeColors.Success else MaterialTheme.colorScheme.onSurfaceVariant,
            accent = FrameSafeColors.Success,
            isActive = activeCol == 0,
            modifier = Modifier.weight(0.75f)
        )
        MatrixValueCell(
            value = pro,
            textColor = FrameSafeColors.EliteGold,
            accent = FrameSafeColors.EliteGold,
            isActive = activeCol == 1,
            modifier = Modifier.weight(0.8f)
        )
        MatrixValueCell(
            value = beast,
            textColor = FrameSafeColors.BeastOrange,
            accent = FrameSafeColors.BeastOrange,
            isActive = activeCol == 2,
            modifier = Modifier.weight(0.85f)
        )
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
            .background(if (isActive) accent.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = if (isActive) 1.dp else 0.dp,
                color = if (isActive) accent.copy(alpha = 0.55f) else Color.Transparent
            )
            .padding(horizontal = 3.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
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
private fun ShareCardShowcaseCard(
    membershipTier: MembershipTier,
    lastThermalSummary: SessionThermalSummary?,
    deviceLabel: String,
    onShareCard: (SessionThermalSummary, MembershipTier) -> Unit,
    onOpenUpgradeSheet: () -> Unit
) {
    val localizedContext = LocalContext.current
    var previewTier by remember(membershipTier) { mutableStateOf(membershipTier) }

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

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val tiers = listOf(
                    MembershipTier.FREE to stringResource(R.string.elite_col_standard),
                    MembershipTier.PRO to stringResource(R.string.elite_compare_val_gold_card),
                    MembershipTier.BEAST_PRO to stringResource(R.string.elite_compare_val_holo_card)
                )
                tiers.forEach { (tier, label) ->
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
