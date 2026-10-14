package com.drafteye.mlbb.feature.meta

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drafteye.mlbb.core.model.CounterRelation
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.ui.components.HeroPortrait
import com.drafteye.mlbb.core.ui.components.PortraitShape
import com.drafteye.mlbb.core.ui.components.RoleChip
import com.drafteye.mlbb.core.ui.components.StatCard
import com.drafteye.mlbb.core.ui.components.TierBadge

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
        topBar = {
            TopAppBar(
                title = { Text(heroName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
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
    onCounterClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Portrait hero image, 16:9
        HeroPortrait(
            url = hero.imageUrl,
            shape = PortraitShape.RoundedSquare,
            contentDescription = hero.name,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
        )

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TierBadge(hero.tier)
            Text(hero.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }

        if (hero.roles.isNotEmpty()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                hero.roles.forEach { RoleChip(it) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatCard("Win", "%.1f%%".format(hero.winRate), modifier = Modifier.weight(1f))
            StatCard("Pick", "%.1f%%".format(hero.pickRate), modifier = Modifier.weight(1f))
            StatCard("Ban", "%.1f%%".format(hero.banRate), modifier = Modifier.weight(1f))
        }

        CounterSection(
            title = "Best counters",
            subtitle = "Heroes that win against ${hero.name}",
            items = bestCounters,
            onClick = onCounterClick,
        )
        CounterSection(
            title = "Strong against",
            subtitle = "${hero.name} wins against these",
            items = strongAgainst,
            onClick = onCounterClick,
        )
    }
}

@Composable
private fun CounterSection(
    title: String,
    subtitle: String,
    items: List<CounterRelation>,
    onClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (items.isEmpty()) {
            Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items.take(5), key = { it.heroName }) { rel ->
                    CounterTile(rel, onClick)
                }
            }
        }
    }
}

@Composable
private fun CounterTile(rel: CounterRelation, onClick: (String) -> Unit) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .clickable { onClick(rel.heroName) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        HeroPortrait(
            url = null,
            modifier = Modifier.size(64.dp),
            contentDescription = rel.heroName,
        )
        Text(
            rel.heroName,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
        Text(
            "%.1f%%".format(rel.score),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CenteredSpinner() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun CenteredMessage(msg: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(msg, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
