package com.drafteye.mlbb.core.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.DialogProperties
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.ui.theme.CyberBackground
import com.drafteye.mlbb.core.ui.theme.CyberCyan
import com.drafteye.mlbb.core.ui.theme.CyberCyanContainer
import com.drafteye.mlbb.core.ui.theme.CyberGold
import com.drafteye.mlbb.core.ui.theme.CyberNeonTrace
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceHigh
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceLow
import com.drafteye.mlbb.core.ui.theme.CyberTextMuted
import com.drafteye.mlbb.core.ui.theme.CyberTextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeroSelectionDialog(
    title: String = "SELECT HERO",
    heroes: List<Hero>,
    accentColor: Color = CyberCyan,
    onDismissRequest: () -> Unit,
    onSelectHero: (Hero) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf<String?>(null) }

    val roles = listOf("All", "Tank", "Fighter", "Assassin", "Mage", "Marksman", "Support")

    val filteredHeroes = remember(heroes, searchQuery, selectedRole) {
        heroes.filter { hero ->
            val matchesQuery = searchQuery.isBlank() || hero.name.contains(searchQuery.trim(), ignoreCase = true)
            val matchesRole = selectedRole == null || selectedRole == "All" ||
                hero.roles.any { it.equals(selectedRole, ignoreCase = true) }
            matchesQuery && matchesRole
        }.sortedByDescending { it.winRate }
    }

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .fillMaxHeight(0.85f),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CyberBackground,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accentColor),
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            ),
                            color = CyberTextPrimary,
                        )
                    }

                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = CyberTextMuted)
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by hero name...", color = CyberTextMuted) },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = accentColor)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = CyberTextMuted)
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = CyberNeonTrace.copy(alpha = 0.4f),
                        focusedContainerColor = CyberSurfaceLow,
                        unfocusedContainerColor = CyberSurfaceLow,
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary,
                    ),
                    shape = RoundedCornerShape(8.dp),
                )

                // Role Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    roles.forEach { role ->
                        val isSelected = (selectedRole == null && role == "All") || selectedRole == role
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedRole = if (role == "All") null else role },
                            label = {
                                Text(
                                    role.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.2f),
                                selectedLabelColor = accentColor,
                                containerColor = CyberSurfaceLow,
                                labelColor = CyberTextMuted,
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) accentColor else CyberNeonTrace.copy(alpha = 0.2f),
                            ),
                        )
                    }
                }

                // Count info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "${filteredHeroes.size} HEROES AVAILABLE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = CyberTextMuted,
                    )
                    Text(
                        "SORTED BY WIN RATE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = CyberCyan,
                    )
                }

                // Heroes List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filteredHeroes, key = { it.heroId }) { hero ->
                        HeroDialogItem(
                            hero = hero,
                            accentColor = accentColor,
                            onClick = { onSelectHero(hero) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroDialogItem(
    hero: Hero,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = CyberSurfaceLow,
        border = BorderStroke(1.dp, CyberNeonTrace.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeroPortrait(
                url = hero.imageUrl,
                shape = PortraitShape.RoundedSquare,
                modifier = Modifier.size(44.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        hero.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = CyberTextPrimary,
                    )
                    TierBadge(hero.tier)
                }
                Text(
                    hero.roles.joinToString(" • ").ifEmpty { "Hero" },
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberTextMuted,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    String.format(java.util.Locale.US, "%.1f%%", hero.winRate),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = CyberGold,
                )
                Text(
                    "WIN RATE",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = CyberTextMuted,
                )
            }
        }
    }
}
