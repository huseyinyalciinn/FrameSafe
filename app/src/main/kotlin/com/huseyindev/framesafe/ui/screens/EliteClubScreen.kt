package com.huseyindev.framesafe.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.account.ConnectedGoogleAccount
import com.huseyindev.framesafe.domain.pro.AppLauncherIcon
import com.huseyindev.framesafe.domain.pro.EliteTheme
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.ui.components.FpsPalChoiceChip
import com.huseyindev.framesafe.ui.components.FpsPalDynamicBrandCrest
import com.huseyindev.framesafe.ui.components.FpsPalVectors
import com.huseyindev.framesafe.ui.theme.FrameSafeColors

/**
 * Dedicated 4th tab ("Elit Kulüp") matching iOS 4-tab parity:
 * - Dynamic Home Screen App Icon Studio (Classic / Champion Gold / Cyber Emerald / Beast Crimson)
 * - Live AMOLED & 4x2 Widget Theme Studio
 * - Transparent Free vs Elit Pro vs Canavar Modu Pro comparison table
 * - Seamless Google Account backup & 1-tap Restore Purchases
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
    modifier: Modifier = Modifier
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

        // Dynamic Home Screen App Icon Studio
        item(key = "app_icon_studio") {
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
        }

        // AMOLED & 4x2 Widget Theme Studio
        item(key = "theme_studio") {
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

        // Transparent Free vs Elit Pro vs Canavar Modu Pro Table
        item(key = "comparison_table") {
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
                    Text(
                        text = stringResource(R.string.elite_compare_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    CompareRow(
                        feature = stringResource(R.string.elite_compare_core),
                        free = "✓",
                        pro = "✓",
                        beast = "✓"
                    )
                    HorizontalDivider(color = FrameSafeColors.OutlineSubtle)
                    CompareRow(
                        feature = stringResource(R.string.elite_compare_icons),
                        free = "1",
                        pro = "3",
                        beast = "4"
                    )
                    HorizontalDivider(color = FrameSafeColors.OutlineSubtle)
                    CompareRow(
                        feature = stringResource(R.string.elite_compare_widget_themes),
                        free = "—",
                        pro = "✓",
                        beast = "✓"
                    )
                    HorizontalDivider(color = FrameSafeColors.OutlineSubtle)
                    CompareRow(
                        feature = stringResource(R.string.elite_compare_history),
                        free = stringResource(R.string.elite_compare_val_7d),
                        pro = stringResource(R.string.elite_compare_val_90d_coach),
                        beast = stringResource(R.string.elite_compare_val_90d_coach)
                    )
                    HorizontalDivider(color = FrameSafeColors.OutlineSubtle)
                    CompareRow(
                        feature = stringResource(R.string.elite_compare_custom_games),
                        free = "1",
                        pro = "50",
                        beast = "50"
                    )
                    HorizontalDivider(color = FrameSafeColors.OutlineSubtle)
                    CompareRow(
                        feature = stringResource(R.string.elite_compare_competitive),
                        free = "1",
                        pro = "✓",
                        beast = stringResource(R.string.elite_compare_val_beast_plus)
                    )
                }
            }
        }

        // Account & Restore Footer
        item(key = "elite_footer_actions") {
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
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CompareRow(
    feature: String,
    free: String,
    pro: String,
    beast: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = feature,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1.7f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = free,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.6f)
        )
        Text(
            text = pro,
            style = MaterialTheme.typography.labelSmall,
            color = FrameSafeColors.EliteGold,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.8f)
        )
        Text(
            text = beast,
            style = MaterialTheme.typography.labelSmall,
            color = FrameSafeColors.BeastOrange,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.9f)
        )
    }
}
