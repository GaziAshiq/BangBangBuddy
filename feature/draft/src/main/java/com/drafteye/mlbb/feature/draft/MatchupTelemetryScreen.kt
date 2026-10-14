package com.drafteye.mlbb.feature.draft

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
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
import com.drafteye.mlbb.core.ui.components.CyberCard
import com.drafteye.mlbb.core.ui.components.DualAdvantageMeter
import com.drafteye.mlbb.core.ui.components.HeroPortrait
import com.drafteye.mlbb.core.ui.components.HeroSelectionDialog
import com.drafteye.mlbb.core.ui.components.PortraitShape
import com.drafteye.mlbb.core.ui.components.TacticalBadge
import com.drafteye.mlbb.core.ui.theme.CyberBackground
import com.drafteye.mlbb.core.ui.theme.CyberCrimson
import com.drafteye.mlbb.core.ui.theme.CyberCrimsonDark
import com.drafteye.mlbb.core.ui.theme.CyberCrimsonLight
import com.drafteye.mlbb.core.ui.theme.CyberCyan
import com.drafteye.mlbb.core.ui.theme.CyberCyanContainer
import com.drafteye.mlbb.core.ui.theme.CyberCyanDark
import com.drafteye.mlbb.core.ui.theme.CyberEmerald
import com.drafteye.mlbb.core.ui.theme.CyberGold
import com.drafteye.mlbb.core.ui.theme.CyberGoldDark
import com.drafteye.mlbb.core.ui.theme.CyberNeonTrace
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceHigh
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceLow
import com.drafteye.mlbb.core.ui.theme.CyberTextMuted
import com.drafteye.mlbb.core.ui.theme.CyberTextPrimary

/**
 * Screen 2: Direct Matchup Telemetry (from Stitch 32a8ea1aceb145abbbb5996a54b4d110)
 * Fully interactive 1v1 telemetry engine with official portrait rendering and live hero selection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchupTelemetryScreen(
    allyHeroName: String = "Dyrroth",
    enemyHeroName: String = "Esmeralda",
    laneName: String = "EXP Lane",
    onBack: (() -> Unit)? = null,
    onLockPick: (() -> Unit)? = null,
    viewModel: MatchupViewModel = hiltViewModel(),
) {
    LaunchedEffect(allyHeroName, enemyHeroName) {
        viewModel.setMatchup(allyHeroName, enemyHeroName)
    }

    val ui by viewModel.state.collectAsStateWithLifecycle()

    var showAllyPicker by remember { mutableStateOf(false) }
    var showEnemyPicker by remember { mutableStateOf(false) }

    if (showAllyPicker && ui.allHeroes.isNotEmpty()) {
        HeroSelectionDialog(
            title = "SELECT ALLY HERO",
            heroes = ui.allHeroes,
            accentColor = CyberCyan,
            onDismissRequest = { showAllyPicker = false },
            onSelectHero = {
                viewModel.selectAlly(it.name)
                showAllyPicker = false
            },
        )
    }

    if (showEnemyPicker && ui.allHeroes.isNotEmpty()) {
        HeroSelectionDialog(
            title = "SELECT ENEMY HERO",
            heroes = ui.allHeroes,
            accentColor = CyberCrimson,
            onDismissRequest = { showEnemyPicker = false },
            onSelectHero = {
                viewModel.selectEnemy(it.name)
                showEnemyPicker = false
            },
        )
    }

    val ally = ui.allyHero
    val enemy = ui.enemyHero
    val currentAllyName = ally?.name ?: allyHeroName
    val currentEnemyName = enemy?.name ?: enemyHeroName

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "HERO MATCHUP TELEMETRY",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            ),
                            color = CyberTextPrimary,
                        )
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = CyberCyan,
                            )
                        }
                    }
                },
                actions = {
                    TacticalBadge("INTERACTIVE", textColor = CyberCyan, modifier = Modifier.padding(end = 12.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CyberBackground,
                ),
            )
        },
        containerColor = CyberBackground,
        bottomBar = {
            if (onLockPick != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CyberSurfaceLow,
                    border = BorderStroke(1.dp, CyberNeonTrace),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "MATCHUP COCKPIT SELECTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberTextMuted,
                            )
                            Text(
                                text = "Lock in $currentAllyName",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = CyberCyan,
                            )
                        }

                        Button(
                            onClick = { onLockPick.invoke() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = CyberCyanDark,
                            ),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CONFIRM PICK", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (ui.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = CyberCyan)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Status Ribbon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(CyberSurfaceLow)
                        .border(1.dp, CyberNeonTrace.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(CyberCyan))
                        Text(
                            text = "OCR VERIFIED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberCyan,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "MOONTON DATA",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberGold,
                        )
                        Text("•", color = CyberTextMuted)
                        Text(
                            text = if (ui.isCounter) "COUNTER" else "FAVORABLE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (ui.isCounter) CyberEmerald else CyberCyan,
                        )
                    }
                }

                // Head-to-Head Card
                CyberCard(
                    borderColor = CyberNeonTrace,
                    backgroundColor = CyberSurfaceLow,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Header badges
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TacticalBadge(
                                text = "$laneName Matchup Delta",
                                textColor = CyberCyan,
                                bgColor = CyberCyanContainer.copy(alpha = 0.3f),
                            )
                            TacticalBadge(
                                text = if (ui.isCounter) "Hard Counter • Advantage" else "Calculated Advantage",
                                textColor = CyberGold,
                                bgColor = CyberGold.copy(alpha = 0.15f),
                                borderColor = CyberGold.copy(alpha = 0.6f),
                            )
                        }

                        // VS Grid (Tappable to pick heroes!)
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                // Ally Box (Clickable)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CyberSurfaceHigh)
                                        .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                        .clickable { showAllyPicker = true }
                                        .padding(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(CyberBackground),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        HeroPortrait(
                                            url = ally?.imageUrl,
                                            shape = PortraitShape.RoundedSquare,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(4.dp)
                                                .background(CyberBackground.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                "ALLY (TAP TO CHANGE)",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                                color = CyberCyan,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = currentAllyName.uppercase(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CyberCyan,
                                    )
                                    Text(
                                        text = "${ally?.roles?.joinToString(" • ") ?: "Hero"} • ${(ally?.winRate ?: 50.0).toInt()}% WR",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CyberTextMuted,
                                    )
                                }

                                // Enemy Box (Clickable)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CyberSurfaceHigh)
                                        .border(1.dp, CyberCrimson.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                        .clickable { showEnemyPicker = true }
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.End,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(CyberBackground),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        HeroPortrait(
                                            url = enemy?.imageUrl,
                                            shape = PortraitShape.RoundedSquare,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp)
                                                .background(CyberCrimsonDark.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                "ENEMY (TAP TO CHANGE)",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                                color = CyberCrimsonLight,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = currentEnemyName.uppercase(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CyberCrimson,
                                    )
                                    Text(
                                        text = "${enemy?.roles?.joinToString(" • ") ?: "Opponent"} • ${(enemy?.winRate ?: 50.0).toInt()}% WR",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CyberTextMuted,
                                    )
                                }
                            }

                            // Centered VS Pill
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CyberSurfaceLow)
                                    .border(1.dp, CyberCyan.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "VS",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CyberCyan,
                                )
                            }
                        }

                        // Dual Advantage Meter
                        DualAdvantageMeter(
                            allyRatio = ui.allyAdvantageRatio,
                            allyLabel = "$currentAllyName Advantage (${(ui.allyAdvantageRatio * 100).toInt()}%)",
                            enemyLabel = "$currentEnemyName Pressure (${((1f - ui.allyAdvantageRatio) * 100).toInt()}%)",
                        )

                        // Tactical Advantage Delta Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberSurfaceHigh.copy(alpha = 0.6f))
                                .border(1.dp, CyberNeonTrace.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "LIVE MATCHUP DELTA",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CyberCyan,
                                )
                                TacticalBadge(
                                    text = "+${ui.matchupAdvantagePct.toInt()}% Win Delta",
                                    textColor = CyberEmerald,
                                )
                            }
                            Text(
                                text = buildAdvantageAnalysis(currentAllyName, ally, currentEnemyName, enemy, ui.isCounter),
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberTextMuted,
                            )
                        }
                    }
                }

                // Counter Mechanics
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Outlined.Psychology, contentDescription = null, tint = CyberCyan)
                        Text(
                            text = "COUNTER MECHANICS & COMBAT PLAN",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberTextPrimary,
                        )
                    }

                    val mechanics = buildDynamicMechanics(currentAllyName, ally, currentEnemyName, enemy)
                    mechanics.forEach { mech ->
                        MechanicRow(
                            title = mech.title,
                            tag = mech.tag,
                            description = mech.description,
                            icon = mech.icon,
                            tagColor = mech.tagColor,
                        )
                    }
                }

                // Power Spike Trajectory
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Outlined.Timeline, contentDescription = null, tint = CyberCyan)
                        Text(
                            text = "POWER SPIKE TRAJECTORY",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberTextPrimary,
                        )
                    }

                    val spikes = buildDynamicSpikes(currentAllyName, ally, currentEnemyName)
                    CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.3f)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            spikes.forEach { spike ->
                                SpikeMilestone(
                                    badge = spike.badge,
                                    badgeColor = spike.color,
                                    title = spike.title,
                                    body = spike.body,
                                )
                            }
                        }
                    }
                }

                // Counter Equipment Rush Priorities
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = CyberCyan)
                        Text(
                            text = "COUNTER EQUIPMENT & LOADOUT",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberTextPrimary,
                        )
                    }

                    val equipment = buildDynamicEquipment(currentAllyName, ally, currentEnemyName, enemy)
                    CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.3f)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        equipment.primaryItem,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CyberTextPrimary,
                                    )
                                    Text(
                                        equipment.primaryItemReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CyberTextMuted,
                                    )
                                }
                                TacticalBadge("RUSH #1", textColor = CyberGold)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("BATTLE SPELL", style = MaterialTheme.typography.labelSmall, color = CyberTextMuted)
                                    Text(equipment.battleSpell, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = CyberCyan)
                                    Text(equipment.battleSpellReason, style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("LEVELING PRIORITY", style = MaterialTheme.typography.labelSmall, color = CyberTextMuted)
                                    Text(equipment.levelingPriority, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = CyberEmerald)
                                    Text(equipment.levelingReason, style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class DynamicMechanic(
    val title: String,
    val tag: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tagColor: Color,
)

private data class DynamicSpike(
    val badge: String,
    val color: Color,
    val title: String,
    val body: String,
)

private data class DynamicEquipment(
    val primaryItem: String,
    val primaryItemReason: String,
    val battleSpell: String,
    val battleSpellReason: String,
    val levelingPriority: String,
    val levelingReason: String,
)

private fun buildAdvantageAnalysis(
    allyName: String,
    ally: Hero?,
    enemyName: String,
    enemy: Hero?,
    isCounter: Boolean,
): String {
    val allyRole = ally?.roles?.firstOrNull() ?: "Fighter"
    val enemyRole = enemy?.roles?.firstOrNull() ?: "Opponent"
    return if (isCounter) {
        "Verified Moonton counter: $allyName ($allyRole) possesses kit attributes that systematically neutralize $enemyName ($enemyRole). Dominates trades and controls objective tempo."
    } else {
        "$allyName establishes favorable trading patterns against $enemyName. Prioritize short trades and leverage power spike windows to deny enemy creep farm."
    }
}

private fun buildDynamicMechanics(
    allyName: String,
    ally: Hero?,
    enemyName: String,
    enemy: Hero?,
): List<DynamicMechanic> {
    val allyRoles = ally?.roles.orEmpty()
    val enemyRoles = enemy?.roles.orEmpty()

    val isAllyBurst = allyRoles.any { it in listOf("Assassin", "Fighter", "Mage") }
    val isEnemyTanky = enemyRoles.any { it in listOf("Tank", "Fighter") }
    val isEnemyMage = enemyRoles.any { it in listOf("Mage", "Support") }

    return listOf(
        DynamicMechanic(
            title = "Lane Phase Trade Advantage",
            tag = if (isEnemyTanky) "-DEF SHRED" else "BURST PRESSURE",
            description = "$allyName initiates short aggressive trades against $enemyName. Exploit cooldown gaps to deplete enemy HP before neutral wave resets.",
            icon = Icons.Outlined.Shield,
            tagColor = CyberCyan,
        ),
        DynamicMechanic(
            title = "Zone Control & Isolation",
            tag = "TEMPO LOCK",
            description = "Force $enemyName to concede early river vision. Coordinate with Roam to intercept enemy rotations into the turtle pit.",
            icon = Icons.Outlined.FlashOn,
            tagColor = CyberGold,
        ),
        DynamicMechanic(
            title = "Execution Window & All-in",
            tag = "KILL WINDOW",
            description = "When $enemyName drops below 40% health, trigger full burst combo with battle spell to secure the solo shutdown.",
            icon = Icons.Outlined.Bolt,
            tagColor = CyberCrimson,
        ),
    )
}

private fun buildDynamicSpikes(
    allyName: String,
    ally: Hero?,
    enemyName: String,
): List<DynamicSpike> {
    val isEarlyHero = ally?.roles?.any { it in listOf("Fighter", "Assassin") } == true

    return listOf(
        DynamicSpike(
            badge = "LV. 1-3",
            color = CyberCyan,
            title = if (isEarlyHero) "Early Wave Supremacy" else "Safe Wave Farming",
            body = "Contest the first minion wave. Maintain superior positioning and deny $enemyName last-hit gold bonuses.",
        ),
        DynamicSpike(
            badge = "LV. 4-8",
            color = CyberGold,
            title = "Ultimate Lethal Window",
            body = "Unlocking Ultimate grants immediate solo-kill potential. Look for dive opportunities or rotate to secure the first Turtle.",
        ),
        DynamicSpike(
            badge = "LV. 12+",
            color = CyberCrimson,
            title = "Lord Teamfight Decimation",
            body = "Group with team for 5v5 teamfights. Focus high-value targets while zoning $enemyName from backline disruption.",
        ),
    )
}

private fun buildDynamicEquipment(
    allyName: String,
    ally: Hero?,
    enemyName: String,
    enemy: Hero?,
): DynamicEquipment {
    val enemyRoles = enemy?.roles.orEmpty()
    val isEnemyMagic = enemyRoles.contains("Mage") || enemyName in listOf("Esmeralda", "Guinevere", "Silvanna", "Gloo")
    val isEnemyShieldRegen = enemyName in listOf("Esmeralda", "Uranus", "Yu Zhong", "Ruby", "Harith", "Estes", "Floryn")
    val isEnemyBurst = enemyRoles.contains("Assassin") || enemyRoles.contains("Marksman")

    val primaryItem = when {
        isEnemyShieldRegen -> "Dominance Ice / Sea Halberd"
        isEnemyMagic -> "Athena's Shield / Radiant Armor"
        isEnemyBurst -> "Blade Armor / Antique Cuirass"
        else -> "Hunter Strike / War Axe"
    }

    val primaryItemReason = when {
        isEnemyShieldRegen -> "Cuts $enemyName's shield generation & HP regeneration by 50%"
        isEnemyMagic -> "Provides vital magic defense and damage dampening against $enemyName's magic poke"
        isEnemyBurst -> "Reduces physical attack and reflects basic attack damage"
        else -> "Maximizes physical cooldown reduction and sustained brawling damage"
    }

    val battleSpell = when {
        ally?.roles?.contains("Fighter") == true -> "Petrify / Flicker"
        ally?.roles?.contains("Mage") == true -> "Flicker / Purify"
        ally?.roles?.contains("Assassin") == true -> "Retribution / Execute"
        ally?.roles?.contains("Marksman") == true -> "Flicker / Inspire"
        else -> "Flicker"
    }

    val battleSpellReason = "Guarantees skill confirmation and safe repositioning during combat trades"

    return DynamicEquipment(
        primaryItem = primaryItem,
        primaryItemReason = primaryItemReason,
        battleSpell = battleSpell,
        battleSpellReason = battleSpellReason,
        levelingPriority = "Max Primary Combat Skill > Ult",
        levelingReason = "Prioritizes highest damage scaling and cooldown reduction for early kill pressure",
    )
}

@Composable
private fun MechanicRow(
    title: String,
    tag: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tagColor: Color,
) {
    CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.25f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CyberSurfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tagColor, modifier = Modifier.size(20.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = CyberTextPrimary,
                    )
                    TacticalBadge(tag, textColor = tagColor)
                }
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextMuted,
                )
            }
        }
    }
}

@Composable
private fun SpikeMilestone(
    badge: String,
    badgeColor: Color,
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        TacticalBadge(badge, textColor = badgeColor)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = CyberTextPrimary,
            )
            Text(
                body,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = CyberTextMuted,
            )
        }
    }
}
