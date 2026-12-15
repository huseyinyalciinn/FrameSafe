package com.huseyindev.framesafe.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.catalog.CatalogSource
import com.huseyindev.framesafe.data.hardware.HardwareScanResult
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.model.GameCatalogEntry
import com.huseyindev.framesafe.data.model.ProfileCatalog
import com.huseyindev.framesafe.domain.resolver.DeviceClassification
import com.huseyindev.framesafe.domain.resolver.ProfileResolver
import com.huseyindev.framesafe.ui.common.readableSocName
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
    onGameClick: (String) -> Unit,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolver = remember { ProfileResolver() }
    val installedGames = remember(catalog, installedPackageByGameId) {
        catalog.games.filter { it.id in installedPackageByGameId }
    }
    val otherGames = remember(catalog, installedPackageByGameId) {
        catalog.games.filter { it.id !in installedPackageByGameId }
    }

    LazyColumn(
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
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

        item(key = "device_chip") {
            CompactDeviceSummaryCard(
                hardware = hardware,
                classification = classification
            )
        }

        item(key = "installed_section_title") {
            SectionTitle(
                title = stringResource(R.string.section_installed_games),
                count = installedGames.size
            )
        }

        if (installedGames.isEmpty()) {
            item(key = "installed_empty") {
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
            }
        } else {
            items(installedGames, key = { "inst_${it.id}" }) { game ->
                val resolved = remember(catalog, game.id, hardware) {
                    resolver.resolveForGame(catalog, game, hardware, ComfortMode.BALANCED)
                }
                GameListCard(
                    game = game,
                    isInstalled = true,
                    targetFps = resolved?.effectiveTargetFps,
                    onClick = { onGameClick(game.id) }
                )
            }
        }

        if (otherGames.isNotEmpty()) {
            item(key = "catalog_section_title") {
                Spacer(modifier = Modifier.height(4.dp))
                SectionTitle(
                    title = stringResource(R.string.section_catalog_games),
                    count = otherGames.size
                )
            }

            items(otherGames, key = { "cat_${it.id}" }) { game ->
                val resolved = remember(catalog, game.id, hardware) {
                    resolver.resolveForGame(catalog, game, hardware, ComfortMode.BALANCED)
                }
                GameListCard(
                    game = game,
                    isInstalled = false,
                    targetFps = resolved?.effectiveTargetFps,
                    onClick = { onGameClick(game.id) }
                )
            }
        }

        item(key = "catalog_footer") {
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
                    imageVector = Icons.Rounded.VerifiedUser,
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

@Composable
private fun CompactDeviceSummaryCard(
    hardware: HardwareScanResult,
    classification: DeviceClassification?
) {
    val unknown = stringResource(R.string.hw_unknown)
    val socName = readableSocName(hardware, classification, unknown)
    val tempColor = thermalStatusColor(hardware.thermal.severity, hardware.battery.temperatureCelsius)
    val tempText = hardware.battery.temperatureCelsius?.let {
        stringResource(R.string.hw_temp_format, it)
    } ?: unknown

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
                        imageVector = Icons.Rounded.Memory,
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
private fun GameListCard(
    game: GameCatalogEntry,
    isInstalled: Boolean,
    targetFps: Int?,
    onClick: () -> Unit
) {
    val cardAlpha = if (isInstalled) 1f else 0.72f
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isInstalled) {
                FrameSafeColors.SurfaceElevated
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isInstalled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                FrameSafeColors.OutlineSubtle
            }
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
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
                color = if (isInstalled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = if (isInstalled) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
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
                        color = if (isInstalled) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (isInstalled) {
                                stringResource(R.string.badge_ready_to_tune)
                            } else {
                                stringResource(R.string.badge_not_installed)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isInstalled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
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
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
