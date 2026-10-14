package com.drafteye.mlbb.feature.meta

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.Tier
import com.drafteye.mlbb.core.ui.components.CyberCard
import com.drafteye.mlbb.core.ui.components.HeroPortrait
import com.drafteye.mlbb.core.ui.components.PortraitShape
import com.drafteye.mlbb.core.ui.components.RoleChip
import com.drafteye.mlbb.core.ui.components.TacticalBadge
import com.drafteye.mlbb.core.ui.components.TierBadge
import com.drafteye.mlbb.core.ui.theme.CyberBackground
import com.drafteye.mlbb.core.ui.theme.CyberCrimson
import com.drafteye.mlbb.core.ui.theme.CyberCyan
import com.drafteye.mlbb.core.ui.theme.CyberCyanContainer
import com.drafteye.mlbb.core.ui.theme.CyberCyanDark
import com.drafteye.mlbb.core.ui.theme.CyberEmerald
import com.drafteye.mlbb.core.ui.theme.CyberGold
import com.drafteye.mlbb.core.ui.theme.CyberNeonTrace
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceHigh
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceLow
import com.drafteye.mlbb.core.ui.theme.CyberTextMuted
import com.drafteye.mlbb.core.ui.theme.CyberTextPrimary

private val ROLES = listOf("All", "EXP", "Gold", "Mid", "Roam", "Jungle", "Tank", "Fighter", "Assassin", "Mage", "Marksman", "Support")
private val RANK_TIERS = listOf("All Tiers", "Legend+", "Mythic", "Mythical Honor", "Glory / Immortal")

/**
 * Screen 4: Official Meta Intelligence & Engine Sync (from Stitch b0d2e0b54bfb411f8d281be73871cefe)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MetaDashboardScreen(
    onHeroClick: (String) -> Unit,
    viewModel: MetaDashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var selectedRankTier by remember { mutableStateOf("Glory / Immortal") }
    var syncWifiOnly by remember { mutableStateOf(true) }
    var autoCacheOffline by remember { mutableStateOf(true) }
    var patchNotifications by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "META INTELLIGENCE SYNC",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                            ),
                            color = CyberTextPrimary,
                        )
                        Text(
                            text = "OFFICIAL MOONTON DATA PIPELINE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = CyberCyan,
                        )
                    }
                },
                actions = {
                    Surface(
                        modifier = Modifier.padding(end = 12.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = CyberCyanContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(CyberEmerald))
                            Text(
                                text = "LIVE API",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                ),
                                color = CyberEmerald,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberBackground),
            )
        },
        containerColor = CyberBackground,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (val s = state) {
                MetaUiState.Loading -> CenteredSpinner()
                is MetaUiState.Error -> ErrorCard(message = s.message, onRetry = viewModel::onRetry)
                is MetaUiState.Loaded -> {
                    PullToRefreshBox(
                        isRefreshing = s.isRefreshing,
                        onRefresh = viewModel::onRefresh,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // 1. Moonton Data Pipeline Card
                            item(key = "moonton_pipeline") {
                                MoontonPipelineCard(
                                    isRefreshing = s.isRefreshing,
                                    onRefresh = viewModel::onRefresh,
                                )
                            }

                            // 2. Rank Tier Filter Row
                            item(key = "rank_tier_filter") {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            "RANK TIER FILTER",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = CyberTextMuted,
                                        )
                                        Text(
                                            "Mythical Glory Active",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = CyberCyan,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        RANK_TIERS.forEach { tier ->
                                            FilterChip(
                                                selected = selectedRankTier == tier,
                                                onClick = { selectedRankTier = tier },
                                                label = { Text(tier, style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = CyberCyan,
                                                    selectedLabelColor = CyberCyanDark,
                                                    containerColor = CyberSurfaceLow,
                                                    labelColor = CyberTextPrimary,
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = selectedRankTier == tier,
                                                    borderColor = CyberNeonTrace,
                                                    selectedBorderColor = CyberCyan,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }

                            // 3. Role / Lane Filter Row
                            item(key = "role_filter") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ROLES.forEach { label ->
                                        val isSelected = if (label == "All") s.roleFilter == null else s.roleFilter == label
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.onRoleFilterChange(if (label == "All") null else label) },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = CyberCyan,
                                                selectedLabelColor = CyberCyanDark,
                                                containerColor = CyberSurfaceLow,
                                                labelColor = CyberTextPrimary,
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = isSelected,
                                                borderColor = CyberNeonTrace.copy(alpha = 0.5f),
                                                selectedBorderColor = CyberCyan,
                                            ),
                                        )
                                    }
                                }
                            }

                            // 4. Algorithmic Weight Model Card
                            item(key = "weight_model") {
                                AlgorithmicWeightModelCard()
                            }

                            // 5. Ingested Performers Section Header
                            item(key = "performers_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "TOP INGESTED PERFORMERS",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CyberTextPrimary,
                                    )
                                    TacticalBadge("1.0.92 Delta Impact", textColor = CyberCyan)
                                }
                            }

                            // 6. Ingested Hero List
                            s.heroesByTier.forEach { (tier, heroes) ->
                                item(key = "tier_section_$tier") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(top = 8.dp),
                                    ) {
                                        TierBadge(Tier.valueOf(tier))
                                        Text(
                                            "Tier $tier Metas",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = CyberTextPrimary,
                                        )
                                    }
                                }

                                items(heroes, key = { it.heroId }) { hero ->
                                    HeroCyberCard(hero = hero, onClick = { onHeroClick(hero.name) })
                                }
                            }

                            // 7. Zero-Overhead Ingestion Policy Card
                            item(key = "ingestion_policy") {
                                CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.3f)) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            "ZERO-OVERHEAD INGESTION POLICY",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp,
                                            ),
                                            color = CyberCyan,
                                        )

                                        PolicySwitch(
                                            title = "Background Sync on Wi-Fi Only",
                                            subtitle = "Prevents cellular data burn during active ranked sessions",
                                            checked = syncWifiOnly,
                                            onCheckedChange = { syncWifiOnly = it },
                                        )

                                        PolicySwitch(
                                            title = "Auto-Cache Offline Matrix",
                                            subtitle = "Zero latency during draft screen; no live HTTP calls needed",
                                            checked = autoCacheOffline,
                                            onCheckedChange = { autoCacheOffline = it },
                                        )

                                        PolicySwitch(
                                            title = "Deep Patch Delta Notifications",
                                            subtitle = "Instant ping when hero counter WR swings >2.5% post-patch",
                                            checked = patchNotifications,
                                            onCheckedChange = { patchNotifications = it },
                                        )
                                    }
                                }
                            }

                            // 8. Footer Parser Note
                            item(key = "footer") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "MOONTON PARSER BUILD 2026.10-PROD • ALL ASSETS ENCRYPTED",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            letterSpacing = 1.sp,
                                        ),
                                        color = CyberTextMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoontonPipelineCard(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
) {
    CyberCard(borderColor = CyberNeonTrace) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(CyberCyan))
                    Text(
                        "MOONTON DATA PIPELINE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberCyan,
                    )
                }
                TacticalBadge("v1.0-1.2 SYNCED", textColor = CyberEmerald)
            }

            Text(
                "m.mobilelegends.com/rank (Moonton Rank API)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = CyberTextPrimary,
            )
            Text(
                "Weekly cadence (Mon 00:00 UTC) • Synced 4h 12m ago",
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextMuted,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("ENGINE MANIFEST", style = MaterialTheme.typography.labelSmall, color = CyberTextMuted)
                    Text("v18.82-PROD.742", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = CyberCyan)
                }

                Button(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan,
                        contentColor = CyberCyanDark,
                    ),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = CyberCyanDark,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("SYNCING...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PULL LIVE UPDATE", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlgorithmicWeightModelCard() {
    CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.4f)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                    Text(
                        "ALGORITHMIC WEIGHT MODEL",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberTextPrimary,
                    )
                }
                TacticalBadge("ROG ACTIVE", textColor = CyberCyan)
            }

            Text(
                "Counter recommendation matrix calibrates real-time coefficients based on Mythical Glory weekly delta shifts.",
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextMuted,
            )

            // 4-Segment Proportional Weight Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(CyberSurfaceHigh),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxHeight().weight(0.40f).background(CyberCyan))
                    Box(modifier = Modifier.fillMaxHeight().weight(0.30f).background(CyberGold))
                    Box(modifier = Modifier.fillMaxHeight().weight(0.15f).background(CyberCrimson))
                    Box(modifier = Modifier.fillMaxHeight().weight(0.15f).background(CyberEmerald))
                }
            }

            // Legend Grid
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    WeightLegendItem("Direct Counter", "40%", CyberCyan)
                    WeightLegendItem("Meta Win Rate", "30%", CyberGold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    WeightLegendItem("Ban Pressure", "15%", CyberCrimson)
                    WeightLegendItem("Team Synergy", "15%", CyberEmerald)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "124 Hero Matchup Tensors Ingested",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextMuted,
                )
                Text(
                    "Tune Weights",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyberCyan,
                    modifier = Modifier.clickable { },
                )
            }
        }
    }
}

@Composable
private fun WeightLegendItem(label: String, percent: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(
            text = "$label: $percent",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = CyberTextPrimary,
        )
    }
}

@Composable
private fun HeroCyberCard(hero: Hero, onClick: () -> Unit) {
    CyberCard(
        borderColor = CyberNeonTrace.copy(alpha = 0.25f),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HeroPortrait(
                url = hero.imageUrl,
                modifier = Modifier.size(48.dp),
                shape = PortraitShape.RoundedSquare,
                contentDescription = hero.name,
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        hero.name,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = CyberTextPrimary,
                    )
                    if (hero.roles.isNotEmpty()) {
                        TacticalBadge(hero.roles.first(), textColor = CyberCyan)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "WR ${"%.1f".format(hero.winRate)}%",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (hero.winRate >= 50.0) CyberEmerald else CyberCrimson,
                    )
                    Text("•", color = CyberTextMuted)
                    Text(
                        "Ban ${"%.1f".format(hero.banRate)}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTextMuted,
                    )
                    Text("•", color = CyberTextMuted)
                    Text(
                        "Pick ${"%.1f".format(hero.pickRate)}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTextMuted,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val counterDelta = "+${((hero.winRate - 40.0) * 1.8).toInt()}%"
                TacticalBadge("DELTA $counterDelta", textColor = CyberGold)
                Text("Engine Sync", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = CyberCyan)
            }
        }
    }
}

@Composable
private fun PolicySwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = CyberTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CyberBackground,
                checkedTrackColor = CyberCyan,
            ),
        )
    }
}

@Composable
private fun CenteredSpinner() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = CyberCyan)
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        CyberCard(borderColor = CyberCrimson) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Sync Interrupted", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CyberCrimson)
                Text(message, style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = CyberCyanDark),
                ) {
                    Text("RETRY SYNC", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
