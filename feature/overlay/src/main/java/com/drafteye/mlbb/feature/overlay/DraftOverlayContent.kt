package com.drafteye.mlbb.feature.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.drafteye.mlbb.core.ui.components.CyberCard
import com.drafteye.mlbb.core.ui.components.TacticalBadge
import com.drafteye.mlbb.core.ui.theme.CyberBackground
import com.drafteye.mlbb.core.ui.theme.CyberCrimson
import com.drafteye.mlbb.core.ui.theme.CyberCyan
import com.drafteye.mlbb.core.ui.theme.CyberCyanContainer
import com.drafteye.mlbb.core.ui.theme.CyberCyanDark
import com.drafteye.mlbb.core.ui.theme.CyberEmerald
import com.drafteye.mlbb.core.ui.theme.CyberGold
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceHigh
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceLow
import com.drafteye.mlbb.core.ui.theme.CyberTextMuted
import com.drafteye.mlbb.core.ui.theme.CyberTextPrimary
import com.drafteye.mlbb.feature.draft.DraftUiState
import com.drafteye.mlbb.feature.draft.engine.DraftPhase
import com.drafteye.mlbb.feature.draft.engine.Lane
import com.drafteye.mlbb.feature.draft.engine.Suggestion

@Composable
fun DraftOverlayContent(
    uiState: DraftUiState,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectLane: (Lane) -> Unit,
    onPickHero: (String) -> Unit,
    onClearLast: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!isExpanded) {
        CollapsedPill(
            uiState = uiState,
            onClick = onToggleExpand,
        )
    } else {
        ExpandedDrawer(
            uiState = uiState,
            onCollapse = onToggleExpand,
            onSelectLane = onSelectLane,
            onPickHero = onPickHero,
            onClearLast = onClearLast,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun CollapsedPill(
    uiState: DraftUiState,
    onClick: () -> Unit,
) {
    val ready = uiState as? DraftUiState.Ready
    val topRec = ready?.suggestions?.firstOrNull()
    val laneName = ready?.state?.userLane?.name ?: "EXP"

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = CyberBackground.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, CyberCyan),
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(CyberEmerald)
            )

            Text(
                text = laneName,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = CyberGold,
            )

            val scoreVal = if (ready?.state?.phase?.isBan == true) topRec?.banThreatScore?.toInt() else topRec?.counterScore?.toInt()
            Text(
                text = if (topRec != null) "${topRec.hero.name} ${scoreVal ?: 0}%" else "DRAFT EYE",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = CyberTextPrimary,
            )

            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Expand",
                tint = CyberCyan,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun ExpandedDrawer(
    uiState: DraftUiState,
    onCollapse: () -> Unit,
    onSelectLane: (Lane) -> Unit,
    onPickHero: (String) -> Unit,
    onClearLast: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ready = uiState as? DraftUiState.Ready
    val isBanPhase = ready?.state?.phase?.isBan == true

    CyberCard(
        modifier = Modifier.width(320.dp),
        borderColor = if (isBanPhase) CyberCrimson else CyberCyan,
        backgroundColor = CyberBackground.copy(alpha = 0.96f),
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (isBanPhase) Icons.Outlined.Shield else Icons.Outlined.Bolt,
                        contentDescription = null,
                        tint = if (isBanPhase) CyberCrimson else CyberCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "TACTICAL HUD",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        color = CyberTextPrimary,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCollapse, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Collapse", tint = CyberCyan)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Dismiss", tint = CyberCrimson)
                    }
                }
            }

            // Phase and Side Telemetry
            if (ready != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TacticalBadge(
                        text = "${ready.state.phase.name} • ${ready.state.currentSide.name}",
                        textColor = if (isBanPhase) CyberCrimson else CyberCyan,
                    )
                    Text(
                        text = "RANK: ${ready.state.rank.name}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = CyberTextMuted,
                    )
                }
            }

            // Lane Selector Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(Lane.ANY, Lane.EXP, Lane.GOLD, Lane.MID, Lane.ROAM, Lane.JUNGLE).forEach { lane ->
                    val selected = ready?.state?.userLane == lane
                    Surface(
                        onClick = { onSelectLane(lane) },
                        shape = RoundedCornerShape(4.dp),
                        color = if (selected) CyberCyan else CyberSurfaceHigh,
                        border = BorderStroke(1.dp, if (selected) CyberCyan else Color.Transparent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(modifier = Modifier.padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (lane == Lane.ANY) "ALL" else lane.name,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = if (selected) CyberCyanDark else CyberTextMuted,
                            )
                        }
                    }
                }
            }

            // Top Recommendations list
            Text(
                text = if (isBanPhase) "RECOMMENDED BANS" else "RECOMMENDED COUNTERS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
                color = if (isBanPhase) CyberCrimson else CyberCyan,
            )

            val suggestions = ready?.suggestions?.take(3).orEmpty()
            if (suggestions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (ready?.state?.phase == DraftPhase.SETUP) "Tap START DRAFT in cockpit" else "Analyzing match-ups...",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTextMuted,
                    )
                }
            } else {
                suggestions.forEach { suggestion ->
                    OverlayHeroCard(
                        suggestion = suggestion,
                        isBan = isBanPhase,
                        onLock = { onPickHero(suggestion.hero.name) },
                    )
                }
            }

            // Bottom Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val hasChoices = ready?.state?.phase != DraftPhase.SETUP &&
                    (ready?.state?.unavailable?.isNotEmpty() == true)

                if (hasChoices) {
                    Button(
                        onClick = onClearLast,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberSurfaceHigh,
                            contentColor = CyberCrimson,
                        ),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text("UNDO", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }

                Button(
                    onClick = onCollapse,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyanContainer,
                        contentColor = CyberCyan,
                    ),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text("COLLAPSE PILL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun OverlayHeroCard(
    suggestion: Suggestion,
    isBan: Boolean,
    onLock: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CyberSurfaceLow)
            .border(1.dp, if (isBan) CyberCrimson.copy(alpha = 0.4f) else CyberCyan.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AsyncImage(
            model = suggestion.hero.imageUrl,
            contentDescription = suggestion.hero.name,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(6.dp)),
            contentScale = ContentScale.Crop,
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = suggestion.hero.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = CyberTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TacticalBadge(
                    text = if (isBan) "${suggestion.banThreatScore.toInt()}%" else "${suggestion.counterScore.toInt()}%",
                    textColor = if (isBan) CyberCrimson else CyberCyan,
                )
            }

            Text(
                text = if (isBan) "High ban priority threat" else "Advantage delta • Anti-lane spike",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = CyberTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Button(
            onClick = onLock,
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isBan) CyberCrimson else CyberCyan,
                contentColor = if (isBan) CyberTextPrimary else CyberCyanDark,
            ),
            modifier = Modifier.height(28.dp),
        ) {
            Text(
                text = if (isBan) "BAN" else "PICK",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}
