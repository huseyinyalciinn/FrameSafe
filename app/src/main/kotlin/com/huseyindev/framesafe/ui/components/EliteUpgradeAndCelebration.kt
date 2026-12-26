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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.draw.clip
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
import com.huseyindev.framesafe.data.billing.LivePlanOffer
import com.huseyindev.framesafe.domain.pro.AppLauncherIcon
import com.huseyindev.framesafe.domain.pro.EliteTheme
import com.huseyindev.framesafe.domain.pro.MembershipTier
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog
import com.huseyindev.framesafe.domain.pro.ProgressiveEliteCatalog
import com.huseyindev.framesafe.ui.theme.FrameSafeColors
import kotlin.math.sin

/** Google Play price when known, otherwise null. */
private fun liveElitePrice(
    plan: ProPlanCatalog,
    liveOffersBySku: Map<String, LivePlanOffer>,
    livePricesBySku: Map<String, String>
): String? {
    return liveOffersBySku[plan.skuId]?.recurringFormattedPrice?.takeIf { it.isNotBlank() }
        ?: livePricesBySku[plan.skuId]?.takeIf { it.isNotBlank() }
}

@Composable
internal fun elitePlanLabel(plan: ProPlanCatalog): String = when (plan) {
    ProPlanCatalog.PRO_MONTHLY -> stringResource(R.string.elite_plan_label_monthly)
    ProPlanCatalog.PRO_SEASON_3M,
    ProPlanCatalog.BEAST_SEASON_3M -> stringResource(R.string.elite_plan_label_season)
    ProPlanCatalog.PRO_LIFETIME,
    ProPlanCatalog.BEAST_LIFETIME -> stringResource(R.string.elite_plan_label_lifetime)
}

/**
 * Price text that always discloses the billing period. Live Play prices carry only the amount,
 * so the plan label is appended; the bundled fallback prices already include the period.
 */
@Composable
internal fun elitePriceWithPeriod(
    plan: ProPlanCatalog,
    languageCode: String,
    liveOffersBySku: Map<String, LivePlanOffer>,
    livePricesBySku: Map<String, String>
): String {
    val livePrice = liveElitePrice(plan, liveOffersBySku, livePricesBySku)
    return if (livePrice != null) {
        "$livePrice · ${elitePlanLabel(plan)}"
    } else {
        plan.fallbackPriceForLocale(languageCode)
    }
}

@Composable
internal fun eliteMetallicBrush(): Brush = Brush.linearGradient(
    colors = listOf(
        FrameSafeColors.EliteGold,
        Color(0xFFFFF0C2),
        FrameSafeColors.BeastOrange,
        FrameSafeColors.EliteGold
    )
)

@Composable
internal fun EliteMetallicButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color(0xFF1A1200)
        ),
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(eliteMetallicBrush())
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    onManageSubscriptions: () -> Unit = {},
    liveOffersBySku: Map<String, LivePlanOffer> = emptyMap(),
    isPlayStoreReady: Boolean = false,
    allowPreviewFallback: Boolean = false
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
                        text = if (currentTier.isBeast) {
                            stringResource(R.string.elite_banner_active_beast)
                        } else {
                            stringResource(R.string.elite_sheet_title)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (currentTier.isBeast) {
                            FrameSafeColors.BeastOrange
                        } else {
                            FrameSafeColors.EliteGold
                        }
                    )
                    if (!currentTier.isBeast) {
                        Text(
                            text = stringResource(R.string.elite_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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

            if (currentTier.isBeast) {
                EliteVipConfirmationCard()
            } else {
                if (pendingEarlyAccessPlan != null) {
                    EarlyAccessConfirmCard(
                        plan = pendingEarlyAccessPlan,
                        onConfirmEarlyAccess = onConfirmEarlyAccess,
                        onCancelEarlyAccess = onCancelEarlyAccess
                    )
                }

                // The timeline copy promises Beast features, so it is tied to the Beast season offer.
                val timelinePlan = ProPlanCatalog.BEAST_SEASON_3M
                val timelineTrialDays = ProgressiveEliteCatalog.resolveTrialDaysForDisplay(
                    plan = timelinePlan,
                    currentTier = currentTier,
                    isPlayStoreReady = isPlayStoreReady,
                    liveTrialDays = liveOffersBySku[timelinePlan.skuId]?.freeTrialDays,
                    allowPreviewFallback = allowPreviewFallback
                )
                if (timelineTrialDays > 0) {
                    EliteTrialTimeline(
                        trialDays = timelineTrialDays,
                        priceText = elitePriceWithPeriod(
                            plan = timelinePlan,
                            languageCode = languageCode,
                            liveOffersBySku = liveOffersBySku,
                            livePricesBySku = livePricesBySku
                        )
                    )
                }

                ProgressiveEliteCatalog.upgradeSheetTiersFor(currentTier).forEach { tier ->
                    if (tier.isBeast) {
                        val isProUpgrade = currentTier == MembershipTier.PRO
                        val beastOptions = listOf(
                            ProPlanCatalog.BEAST_SEASON_3M,
                            ProPlanCatalog.BEAST_LIFETIME
                        ).map { plan ->
                            elitePlanOption(
                                plan = plan,
                                currentTier = currentTier,
                                languageCode = languageCode,
                                livePricesBySku = livePricesBySku,
                                liveOffersBySku = liveOffersBySku,
                                isPlayStoreReady = isPlayStoreReady,
                                allowPreviewFallback = allowPreviewFallback
                            )
                        }
                        ElitePlanCard(
                            badgeText = if (isProUpgrade) {
                                stringResource(R.string.elite_pro_to_beast_kicker)
                            } else {
                                stringResource(R.string.elite_badge_most_popular)
                            },
                            title = stringResource(R.string.elite_plan_beast_title),
                            perks = if (isProUpgrade) {
                                listOf(
                                    stringResource(R.string.elite_pro_to_beast_keeps_note),
                                    stringResource(R.string.elite_perk_beast_exclusive)
                                )
                            } else {
                                listOf(
                                    stringResource(R.string.elite_beast_price_bridge_note),
                                    stringResource(R.string.elite_perk_beast_exclusive),
                                    stringResource(R.string.elite_perk_themes),
                                    stringResource(R.string.elite_perk_90d_chart),
                                    stringResource(R.string.elite_perk_unlimited_games),
                                    stringResource(R.string.elite_perk_gold_card)
                                )
                            },
                            accentColor = FrameSafeColors.BeastOrange,
                            isSpotlight = true,
                            options = beastOptions,
                            currentTier = currentTier,
                            onSelectPlan = onSelectPlan
                        )
                    } else {
                        val proOptions = listOf(
                            ProPlanCatalog.PRO_SEASON_3M,
                            ProPlanCatalog.PRO_MONTHLY,
                            ProPlanCatalog.PRO_LIFETIME
                        ).map { plan ->
                            elitePlanOption(
                                plan = plan,
                                currentTier = currentTier,
                                languageCode = languageCode,
                                livePricesBySku = livePricesBySku,
                                liveOffersBySku = liveOffersBySku,
                                isPlayStoreReady = isPlayStoreReady,
                                allowPreviewFallback = allowPreviewFallback
                            )
                        }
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
                            isSpotlight = false,
                            options = proOptions,
                            currentTier = currentTier,
                            onSelectPlan = onSelectPlan
                        )
                    }
                }
            }

            EliteDiscreteLegalFooter(
                currentTier = currentTier,
                onRestorePurchases = onRestorePurchases,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onOpenTermsOfUse = onOpenTermsOfUse,
                onManageSubscriptions = onManageSubscriptions
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun EarlyAccessConfirmCard(
    plan: ProPlanCatalog,
    onConfirmEarlyAccess: (ProPlanCatalog) -> Unit,
    onCancelEarlyAccess: () -> Unit
) {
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
                onClick = { onConfirmEarlyAccess(plan) },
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

/** Calm confirmation for Beast members: no price and no purchase action. */
@Composable
private fun EliteVipConfirmationCard() {
    val beast = FrameSafeColors.BeastOrange
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        border = BorderStroke(1.dp, beast.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FpsPalDynamicBrandCrest(icon = AppLauncherIcon.BEAST_CRIMSON, size = 56.dp)
            Text(
                text = stringResource(R.string.elite_vip_sanctuary_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.elite_vip_sanctuary_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Surface(
                color = FrameSafeColors.Success.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.elite_plan_active_badge),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = FrameSafeColors.Success,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/** Transparent three-step explanation of how the free trial turns into a paid plan. */
@Composable
private fun EliteTrialTimeline(
    trialDays: Int,
    priceText: String
) {
    val beast = FrameSafeColors.BeastOrange
    val steps = listOf(
        stringResource(R.string.elite_trial_step_today) to FrameSafeColors.Success,
        stringResource(R.string.elite_trial_step_days, trialDays) to FrameSafeColors.EliteGold,
        // The paid period starts on the day after the trial ends.
        stringResource(R.string.elite_trial_step_after, trialDays + 1, priceText) to beast
    )

    Surface(
        color = beast.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, beast.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.elite_trial_timeline_title, trialDays),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            steps.forEachIndexed { index, (text, color) ->
                val isLast = index == steps.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .weight(1f)
                                    .background(color.copy(alpha = 0.35f))
                            )
                        }
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (isLast) 0.dp else 12.dp)
                    )
                }
            }
        }
    }
}

private data class ElitePlanOption(
    val plan: ProPlanCatalog,
    val label: String,
    val trialDays: Int
)

@Composable
private fun elitePlanOption(
    plan: ProPlanCatalog,
    currentTier: MembershipTier,
    languageCode: String,
    livePricesBySku: Map<String, String>,
    liveOffersBySku: Map<String, LivePlanOffer>,
    isPlayStoreReady: Boolean,
    allowPreviewFallback: Boolean
): ElitePlanOption {
    val price = liveElitePrice(plan, liveOffersBySku, livePricesBySku)
        ?: plan.fallbackPriceForLocale(languageCode)
    val label = when (plan) {
        ProPlanCatalog.PRO_MONTHLY -> stringResource(R.string.elite_buy_monthly_format, price)
        ProPlanCatalog.PRO_SEASON_3M,
        ProPlanCatalog.BEAST_SEASON_3M -> stringResource(R.string.elite_buy_season_format, price)
        ProPlanCatalog.PRO_LIFETIME,
        ProPlanCatalog.BEAST_LIFETIME -> stringResource(R.string.elite_buy_lifetime_format, price)
    }
    return ElitePlanOption(
        plan = plan,
        label = label,
        trialDays = ProgressiveEliteCatalog.resolveTrialDaysForDisplay(
            plan = plan,
            currentTier = currentTier,
            isPlayStoreReady = isPlayStoreReady,
            liveTrialDays = liveOffersBySku[plan.skuId]?.freeTrialDays,
            allowPreviewFallback = allowPreviewFallback
        )
    )
}

@Composable
private fun ElitePlanCard(
    badgeText: String,
    title: String,
    perks: List<String>,
    accentColor: Color,
    isSpotlight: Boolean,
    options: List<ElitePlanOption>,
    currentTier: MembershipTier,
    onSelectPlan: (ProPlanCatalog) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        border = if (isSpotlight) {
            BorderStroke(2.dp, eliteMetallicBrush())
        } else {
            BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
        },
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
            options.forEachIndexed { index, option ->
                ElitePlanOptionAction(
                    option = option,
                    accentColor = accentColor,
                    isPrimary = index == 0,
                    isSpotlight = isSpotlight,
                    currentTier = currentTier,
                    onSelectPlan = onSelectPlan
                )
            }
        }
    }
}

/** One purchase button together with the reassurance text that belongs to its billing type. */
@Composable
private fun ElitePlanOptionAction(
    option: ElitePlanOption,
    accentColor: Color,
    isPrimary: Boolean,
    isSpotlight: Boolean,
    currentTier: MembershipTier,
    onSelectPlan: (ProPlanCatalog) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        when {
            isPrimary && isSpotlight -> EliteMetallicButton(
                label = option.label,
                onClick = { onSelectPlan(option.plan) }
            )

            isPrimary -> Button(
                onClick = { onSelectPlan(option.plan) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color(0xFF1F1200)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = option.label,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            else -> OutlinedButton(
                onClick = { onSelectPlan(option.plan) },
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = option.label,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (option.plan.isSubscription) {
            val cancelNote = stringResource(R.string.elite_cancel_anytime_reassurance)
            ElitePlanCaption(
                text = if (option.trialDays > 0) {
                    stringResource(R.string.elite_trial_badge_format, option.trialDays) + " · " + cancelNote
                } else {
                    cancelNote
                }
            )
        } else {
            ElitePlanCaption(text = stringResource(R.string.elite_lifetime_reassurance))
            if (currentTier == MembershipTier.PRO) {
                ElitePlanCaption(text = stringResource(R.string.elite_lifetime_sub_warning))
            }
        }
    }
}

@Composable
private fun ElitePlanCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Quiet legal footer: billing note, restore, privacy, terms and (for paid tiers) subscription management. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EliteDiscreteLegalFooter(
    currentTier: MembershipTier,
    onRestorePurchases: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfUse: () -> Unit,
    onManageSubscriptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quietColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.elite_play_billing_note),
            style = MaterialTheme.typography.labelSmall,
            color = quietColor,
            textAlign = TextAlign.Center
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally)
        ) {
            EliteFooterLink(
                label = stringResource(R.string.elite_restore_action),
                color = quietColor,
                onClick = onRestorePurchases
            )
            EliteFooterLink(
                label = stringResource(R.string.settings_privacy_action),
                color = quietColor,
                onClick = onOpenPrivacyPolicy
            )
            EliteFooterLink(
                label = stringResource(R.string.settings_terms_action),
                color = quietColor,
                onClick = onOpenTermsOfUse
            )
            if (currentTier.isPaidTier) {
                EliteFooterLink(
                    label = stringResource(R.string.elite_manage_play_subs_action),
                    color = quietColor,
                    onClick = onManageSubscriptions
                )
            }
        }
    }
}

@Composable
private fun EliteFooterLink(
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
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
