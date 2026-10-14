package com.drafteye.mlbb.feature.meta

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.Tier
import com.drafteye.mlbb.core.ui.components.HeroPortrait
import com.drafteye.mlbb.core.ui.components.RoleChip
import com.drafteye.mlbb.core.ui.components.RoleFilterChip
import com.drafteye.mlbb.core.ui.components.TierBadge

private val ROLES = listOf("All", "Tank", "Fighter", "Assassin", "Mage", "Marksman", "Support")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MetaDashboardScreen(
    onHeroClick: (String) -> Unit,
    viewModel: MetaDashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Meta") },
                actions = {
                    val rank = (state as? MetaUiState.Loaded)?.rankLevel?.label ?: ""
                    if (rank.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            Text(
                                rank,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            RoleFilterRow(
                selected = (state as? MetaUiState.Loaded)?.roleFilter,
                onSelect = viewModel::onRoleFilterChange,
            )

            when (val s = state) {
                MetaUiState.Loading -> CenteredSpinner()
                is MetaUiState.Error -> ErrorCard(message = s.message, onRetry = viewModel::onRetry)
                is MetaUiState.Loaded -> {
                    PullToRefreshBox(
                        isRefreshing = s.isRefreshing,
                        onRefresh = viewModel::onRefresh,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        HeroTierList(s.heroesByTier, onHeroClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleFilterRow(selected: String?, onSelect: (String?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ROLES.forEach { label ->
            val isSelected = if (label == "All") selected == null else selected == label
            RoleFilterChip(
                label = label,
                selected = isSelected,
                onClick = { onSelect(if (label == "All") null else label) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeroTierList(
    groups: Map<String, List<Hero>>,
    onHeroClick: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
    ) {
        groups.forEach { (tier, list) ->
            stickyHeader(key = "header-$tier") { TierHeader(tier) }
            items(list, key = { it.heroId }) { hero ->
                HeroRow(hero = hero, onClick = { onHeroClick(hero.name) })
            }
        }
        if (groups.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("No heroes match the current filter.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun TierHeader(tier: String) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TierBadge(Tier.valueOf(tier))
            Text("Tier $tier", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun HeroRow(hero: Hero, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HeroPortrait(
            url = hero.imageUrl,
            modifier = Modifier.size(48.dp),
            contentDescription = hero.name,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(hero.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (hero.roles.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    hero.roles.take(2).forEach { RoleChip(it) }
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("WR ${"%.1f".format(hero.winRate)}%", style = MaterialTheme.typography.labelMedium)
            Text("PR ${"%.1f".format(hero.pickRate)}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("BR ${"%.1f".format(hero.banRate)}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CenteredSpinner() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Couldn't sync", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                Button(onClick = onRetry) { Text("Retry") }
            }
        }
    }
}
