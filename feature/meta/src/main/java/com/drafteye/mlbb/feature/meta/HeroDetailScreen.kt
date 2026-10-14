package com.drafteye.mlbb.feature.meta

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drafteye.mlbb.core.model.CounterRelation
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.ui.components.CyberCard
import com.drafteye.mlbb.core.ui.components.HeroPortrait
import com.drafteye.mlbb.core.ui.components.PortraitShape
import com.drafteye.mlbb.core.ui.components.TacticalBadge
import com.drafteye.mlbb.core.ui.components.TierBadge
import com.drafteye.mlbb.core.ui.theme.CyberBackground
import com.drafteye.mlbb.core.ui.theme.CyberCrimson
import com.drafteye.mlbb.core.ui.theme.CyberCyan
import com.drafteye.mlbb.core.ui.theme.CyberEmerald
import com.drafteye.mlbb.core.ui.theme.CyberGold
import com.drafteye.mlbb.core.ui.theme.CyberNeonTrace
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceHigh
import com.drafteye.mlbb.core.ui.theme.CyberTextMuted
import com.drafteye.mlbb.core.ui.theme.CyberTextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeroDetailScreen(
    heroName: String,
    onBack: () -> Unit,
    onCounterClick: (String) -> Unit,
    viewModel: HeroDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = CyberBackground,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = heroName.uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            ),
                            color = CyberTextPrimary,
                        )
                        TacticalBadge("META TELEMETRY", textColor = CyberCyan)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = CyberCyan,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CyberBackground,
                ),
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                HeroDetailUiState.Loading -> CenteredSpinner()
                is HeroDetailUiState.Error -> CenteredMessage(s.message)
                is HeroDetailUiState.Loaded -> HeroDetailBody(
                    hero = s.hero,
                    bestCounters = s.bestCounters,
                    strongAgainst = s.strongAgainst,
                    heroByName = s.heroByName,
                    onCounterClick = onCounterClick,
                )
            }
        }
    }
}

@Composable
private fun HeroDetailBody(
    hero: Hero,
    bestCounters: List<CounterRelation>,
    strongAgainst: List<CounterRelation>,
    heroByName: Map<String, Hero>,
    onCounterClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Portrait hero splash banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, CyberNeonTrace, RoundedCornerShape(12.dp)),
        ) {
            HeroPortrait(
                url = hero.imageUrl,
                shape = PortraitShape.RoundedSquare,
                contentDescription = hero.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                color = CyberBackground.copy(alpha = 0.85f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TierBadge(hero.tier)
                    Text(
                        hero.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CyberTextPrimary,
                    )
                }
            }
        }

        // Roles
        if (hero.roles.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                hero.roles.forEach { role ->
                    TacticalBadge(role, textColor = CyberCyan)
                }
            }
        }

        // Tactical 3-Stat Card
        CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.4f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TacticalStatColumn(
                    label = "WIN RATE",
                    value = "%.1f%%".format(hero.winRate),
                    valueColor = if (hero.winRate >= 50.0) CyberEmerald else CyberCrimson,
                )
                TacticalStatColumn(
                    label = "PICK RATE",
                    value = "%.1f%%".format(hero.pickRate),
                    valueColor = CyberGold,
                )
                TacticalStatColumn(
                    label = "BAN RATE",
                    value = "%.1f%%".format(hero.banRate),
                    valueColor = CyberCrimson,
                )
            }
        }

        // Best Counters
        CounterSection(
            title = "BEST COUNTERS (THREAT DELTA)",
            subtitle = "Heroes that consistently outperform ${hero.name}",
            items = bestCounters,
            heroByName = heroByName,
            isThreat = true,
            onClick = onCounterClick,
        )

        // Strong Against
        CounterSection(
            title = "VICTORY MATCHUPS (HIGH WIN-DELTA)",
            subtitle = "${hero.name} directly counters and suppresses these heroes",
            items = strongAgainst,
            heroByName = heroByName,
            isThreat = false,
            onClick = onCounterClick,
        )
    }
}

@Composable
private fun TacticalStatColumn(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = CyberTextMuted,
        )
        Text(
            value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}

@Composable
private fun CounterSection(
    title: String,
    subtitle: String,
    items: List<CounterRelation>,
    heroByName: Map<String, Hero>,
    isThreat: Boolean,
    onClick: (String) -> Unit,
) {
    CyberCard(borderColor = if (isThreat) CyberCrimson.copy(alpha = 0.35f) else CyberEmerald.copy(alpha = 0.35f)) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                    color = if (isThreat) CyberCrimson else CyberEmerald,
                )
                TacticalBadge(
                    if (isThreat) "DANGER" else "ADVANTAGE",
                    textColor = if (isThreat) CyberCrimson else CyberEmerald,
                )
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)

            if (items.isEmpty()) {
                Text(
                    "No direct telemetry recorded in current patch matrix.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextMuted,
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(items.take(8), key = { it.heroName }) { rel ->
                        CounterTile(
                            rel = rel,
                            hero = heroByName[rel.heroName],
                            isThreat = isThreat,
                            onClick = onClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CounterTile(
    rel: CounterRelation,
    hero: Hero?,
    isThreat: Boolean,
    onClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(CyberSurfaceHigh)
            .clickable { onClick(rel.heroName) }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        HeroPortrait(
            url = hero?.imageUrl,
            shape = PortraitShape.RoundedSquare,
            modifier = Modifier.size(56.dp),
            contentDescription = rel.heroName,
        )
        Text(
            rel.heroName,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            color = CyberTextPrimary,
        )
        Text(
            "%.1f%%".format(rel.score),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isThreat) CyberCrimson else CyberEmerald,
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
private fun CenteredMessage(msg: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(msg, color = CyberCrimson, style = MaterialTheme.typography.bodyLarge)
    }
}
