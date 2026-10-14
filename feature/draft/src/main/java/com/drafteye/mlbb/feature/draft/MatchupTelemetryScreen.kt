package com.drafteye.mlbb.feature.draft

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drafteye.mlbb.core.ui.components.CyberCard
import com.drafteye.mlbb.core.ui.components.DualAdvantageMeter
import com.drafteye.mlbb.core.ui.components.HeroPortrait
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
import com.drafteye.mlbb.core.ui.theme.CyberNeonTrace
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceHigh
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceLow
import com.drafteye.mlbb.core.ui.theme.CyberTextMuted
import com.drafteye.mlbb.core.ui.theme.CyberTextPrimary

/**
 * Screen 2: Direct Matchup Telemetry (from Stitch 32a8ea1aceb145abbbb5996a54b4d110)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchupTelemetryScreen(
    allyHeroName: String = "Dyrroth",
    enemyHeroName: String = "Esmeralda",
    laneName: String = "EXP Lane",
    onBack: (() -> Unit)? = null,
    onLockPick: (() -> Unit)? = null,
) {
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CyberBackground,
                ),
            )
        },
        containerColor = CyberBackground,
        bottomBar = {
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
                            text = "DRAFT RECOMMENDATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberTextMuted,
                        )
                        Text(
                            text = "Lock in $allyHeroName",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CyberCyan,
                        )
                    }

                    Button(
                        onClick = { onLockPick?.invoke() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = CyberCyanDark,
                        ),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CONFIRM S5", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
    ) { innerPadding ->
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
                        text = "LIVE OCR STREAM: VERIFIED",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberCyan,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "MYTHICAL GLORY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberGold,
                    )
                    Text("•", color = CyberTextMuted)
                    Text(
                        text = "RED S5 ADVANTAGE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberCyan,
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
                            text = "$laneName 1v1 Dominance",
                            textColor = CyberCyan,
                            bgColor = CyberCyanContainer.copy(alpha = 0.3f),
                        )
                        TacticalBadge(
                            text = "Hard Counter • Pick S5",
                            textColor = CyberGold,
                            bgColor = CyberGold.copy(alpha = 0.15f),
                            borderColor = CyberGold.copy(alpha = 0.6f),
                        )
                    }

                    // VS Grid
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // Ally Box
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CyberSurfaceHigh)
                                    .border(1.dp, CyberCyan.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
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
                                        url = null,
                                        shape = PortraitShape.RoundedSquare,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(4.dp)
                                            .background(CyberBackground.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            "ALLY REC",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = CyberCyan,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = allyHeroName.uppercase(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CyberCyan,
                                )
                                Text(
                                    text = "Fighter • Burst Shred",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyberTextMuted,
                                )
                            }

                            // Enemy Box
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CyberSurfaceHigh)
                                    .border(1.dp, CyberCrimson.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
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
                                        url = null,
                                        shape = PortraitShape.RoundedSquare,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .background(CyberCrimsonDark.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            "ENEMY LOCK",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = CyberCrimsonLight,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = enemyHeroName.uppercase(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CyberCrimson,
                                )
                                Text(
                                    text = "Mage/Tank • Shield",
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
                        allyRatio = 0.68f,
                        allyLabel = "High Kill Pressure (Lv. 2+)",
                        enemyLabel = "Shield Exploitation Risk",
                    )

                    // Last Pick Advantage text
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
                                text = "LAST PICK S5 ADVANTAGE DELTA",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberCyan,
                            )
                            TacticalBadge("100% Info Lock", textColor = CyberCyan)
                        }
                        Text(
                            text = "Locked after enemy showed $enemyHeroName (EXP) and Ling (Jungle). Complete lane control with physical armor dissolution prevents enemy dual-dive reset synergy.",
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
                        text = "COUNTER MECHANICS",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberTextPrimary,
                    )
                }

                MechanicRow(
                    title = "Skill 2: Specter Step",
                    tag = "-75% DEF",
                    description = "Reduces 75% Physical Defense instantly. $enemyHeroName relies on heavy base armor to fortify active shields; shredded armor bypasses and melts her barrier.",
                    icon = Icons.Outlined.Shield,
                    tagColor = CyberCyan,
                )

                MechanicRow(
                    title = "Wrath of the Abyss + S1",
                    tag = "BURST STRIKE",
                    description = "High-velocity dual physical bursts overwhelm her shield stacking before Frostmoon Shield can sustain the damage over continuous trades.",
                    icon = Icons.Outlined.FlashOn,
                    tagColor = CyberGold,
                )

                MechanicRow(
                    title = "Ultimate: Abysm Strike",
                    tag = "EXECUTE",
                    description = "Deals massive damage scaled with lost target HP. When $enemyHeroName's shield temporarily drops or decays, she is instantly executed from ~35% HP.",
                    icon = Icons.Outlined.Bolt,
                    tagColor = CyberCrimson,
                )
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

                CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.3f)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SpikeMilestone(
                            badge = "LV. 1-3",
                            badgeColor = CyberCyan,
                            title = "Wave Zone Supremacy",
                            body = "Lock Skill 2 first. Contest minion wave immediately; $enemyHeroName cannot trade without passive stacks.",
                        )
                        SpikeMilestone(
                            badge = "LV. 4-8",
                            badgeColor = CyberGold,
                            title = "Lethal Kill Windows",
                            body = "Dominant with Fury Strike and anti-heal components. Look for dive or turtle contest isolation.",
                        )
                        SpikeMilestone(
                            badge = "LV. 12+",
                            badgeColor = CyberCrimson,
                            title = "Teamfight Caution",
                            body = "$enemyHeroName scales late sustain. Avoid sustained front-to-back brawling; dive backline or burst $enemyHeroName on flank CC.",
                        )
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
                        text = "COUNTER EQUIPMENT & SETUP",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberTextPrimary,
                    )
                }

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
                            Column {
                                Text(
                                    "Sea Halberd / Dominance Ice",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CyberTextPrimary,
                                )
                                Text(
                                    "Cuts shield generation & HP regen by 50%",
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
                                Text("Petrify / Flicker", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = CyberCyan)
                                Text("Guarantees Ultimate hit during dash animations", style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("LEVELING PRIORITY", style = MaterialTheme.typography.labelSmall, color = CyberTextMuted)
                                Text("Skill 2 > S1 > Ult", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = CyberEmerald)
                                Text("Max armor shred scaling first for early kills", style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
                            }
                        }
                    }
                }
            }
        }
    }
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
    ) {
        TacticalBadge(
            text = badge,
            textColor = badgeColor,
            bgColor = badgeColor.copy(alpha = 0.15f),
            borderColor = badgeColor.copy(alpha = 0.5f),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = CyberTextPrimary)
            Text(body, style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
        }
    }
}
