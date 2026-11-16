package com.drafteye.mlbb.feature.draft

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.ui.components.CyberCard
import com.drafteye.mlbb.core.ui.components.HeroPortrait
import com.drafteye.mlbb.core.ui.components.HeroSelectionDialog
import com.drafteye.mlbb.core.ui.components.PortraitShape
import com.drafteye.mlbb.core.ui.components.TacticalBadge
import com.drafteye.mlbb.core.ui.components.TacticalTelemetryBanner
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
import com.drafteye.mlbb.feature.draft.engine.DraftPhase
import com.drafteye.mlbb.feature.draft.engine.DraftState
import com.drafteye.mlbb.feature.draft.engine.Lane
import com.drafteye.mlbb.feature.draft.engine.RankTier
import com.drafteye.mlbb.feature.draft.engine.Side
import com.drafteye.mlbb.feature.draft.engine.Suggestion

private val LANES = listOf(Lane.ANY, Lane.ROAM, Lane.JUNGLE, Lane.MID, Lane.GOLD, Lane.EXP)

/**
 * Screen 1: Live Automated Draft HUD (from Stitch e9ea68b0a5b54be484fbfe0e15d9233c)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraftRoute(
    viewModel: DraftViewModel = hiltViewModel(),
    onNavigateToMatchup: ((ally: String, enemy: String) -> Unit)? = null,
    onLaunchOverlay: (() -> Unit)? = null,
    onStartPerception: ((resultCode: Int, data: Intent) -> Unit)? = null,
    onStopPerception: (() -> Unit)? = null,
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var viewingMatchupFor by remember { mutableStateOf<Pair<String, String>?>(null) }
    var overlaySimulationActive by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val mediaProjectionManager = remember {
        context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
    }
    val captureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            onStartPerception?.invoke(result.resultCode, result.data!!)
        }
    }

    if (viewingMatchupFor != null) {
        val (ally, enemy) = viewingMatchupFor!!
        MatchupTelemetryScreen(
            allyHeroName = ally,
            enemyHeroName = enemy,
            laneName = (ui as? DraftUiState.Ready)?.state?.userLane?.label ?: "EXP Lane",
            onBack = { viewingMatchupFor = null },
            onLockPick = {
                (ui as? DraftUiState.Ready)?.let {
                    viewModel.pickHero(ally)
                }
                viewingMatchupFor = null
            },
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "SMART DRAFT HUD",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                            ),
                            color = CyberTextPrimary,
                        )
                        Text(
                            text = "COCKPIT & TACTICAL TELEMETRY",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = CyberCyan,
                        )
                    }
                },
                actions = {
                    if (onLaunchOverlay != null) {
                        Surface(
                            onClick = onLaunchOverlay,
                            shape = RoundedCornerShape(6.dp),
                            color = CyberCyanContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                            modifier = Modifier.padding(end = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(CyberEmerald)
                                )
                                Text(
                                    "HUD",
                                    color = CyberCyan,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }

                    val ready = ui as? DraftUiState.Ready
                    if (ready != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CyberCyanContainer.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            Text(
                                ready.state.rank.label.uppercase(),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = CyberCyan,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberBackground),
            )
        },
        containerColor = CyberBackground,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val s = ui) {
                DraftUiState.Loading -> CenteredSpinner()
                is DraftUiState.Ready -> when (s.state.phase) {
                    DraftPhase.SETUP -> SetupContent(
                        state = s.state,
                        isScanning = s.isScanning,
                        onSide = viewModel::setSide,
                        onRank = viewModel::setRank,
                        onLane = viewModel::setLane,
                        onStart = {
                            viewModel.startDraft()
                            if (mediaProjectionManager != null && onStartPerception != null) {
                                captureLauncher.launch(mediaProjectionManager.createScreenCaptureIntent())
                            }
                        },
                    )
                    DraftPhase.COMPLETED -> CompletedContent(
                        state = s.state,
                        heroByName = s.heroByName,
                        onReset = {
                            viewModel.resetDraft()
                            onStopPerception?.invoke()
                        },
                    )
                    else -> LiveDraftCockpit(
                        state = s.state,
                        suggestions = s.suggestions,
                        heroByName = s.heroByName,
                        poolReady = s.poolReady,
                        isScanning = s.isScanning,
                        overlaySimulationActive = overlaySimulationActive,
                        onToggleOverlaySimulation = { overlaySimulationActive = !overlaySimulationActive },
                        onHeroPick = viewModel::pickHero,
                        onUndo = viewModel::clearLastSlot,
                        onReset = {
                            viewModel.resetDraft()
                            onStopPerception?.invoke()
                        },
                        onViewMatchup = { ally, enemy ->
                            if (onNavigateToMatchup != null) {
                                onNavigateToMatchup(ally, enemy)
                            } else {
                                viewingMatchupFor = ally to enemy
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupContent(
    state: DraftState,
    isScanning: Boolean,
    onSide: (Side) -> Unit,
    onRank: (RankTier) -> Unit,
    onLane: (Lane) -> Unit,
    onStart: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TacticalTelemetryBanner(
            title = if (isScanning) "AUTO-DETECTION PIPELINE: SCANNING" else "AUTO-DETECTION PIPELINE: READY",
            subtitle = if (isScanning) "MediaProjection • 500ms cycle (Passive)" else "com.mobile.legends • 120ms cycle",
            rightTag = if (isScanning) "Active (Read Only)" else "Zero Input (Anti-Cheat Safe)",
        )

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
                    Text(
                        "DRAFT SETUP TELEMETRY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberCyan,
                    )
                    TacticalBadge(
                        text = if (state.rank == RankTier.EPIC) "6-BAN FORMAT" else if (state.rank == RankTier.LEGEND) "8-BAN FORMAT" else "10-BAN FORMAT",
                        textColor = CyberGold,
                        bgColor = CyberGold.copy(alpha = 0.15f),
                        borderColor = CyberGold.copy(alpha = 0.5f),
                    )
                }

                Text(
                    "Competitive Rank Tier",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyberTextPrimary,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RankTier.entries.forEach { tier ->
                        val isSelected = state.rank == tier
                        FilterChip(
                            selected = isSelected,
                            onClick = { onRank(tier) },
                            label = {
                                Text(
                                    when (tier) {
                                        RankTier.EPIC -> "Epic (6-Ban)"
                                        RankTier.LEGEND -> "Legend (8-Ban)"
                                        RankTier.MYTHIC -> "Mythic (10-Ban)"
                                        RankTier.MYTHICAL_HONOR -> "Honor"
                                        RankTier.ALL -> "All Tiers"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberCyan,
                                selectedLabelColor = CyberCyanDark,
                                containerColor = CyberSurfaceHigh,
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
                    Spacer(Modifier.width(8.dp))
                }

                Text(
                    "Configured for ${state.rank.totalBansPerSide} bans + 5 picks per side with real-time lane delta weighting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextMuted,
                )
            }
        }

        CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.3f)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "ALLIED SIDE SELECTION",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyberTextPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Side.entries.forEach { side ->
                        val selected = state.userSide == side
                        Button(
                            onClick = { onSide(side) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) {
                                    if (side == Side.BLUE) CyberCyan else CyberCrimson
                                } else CyberSurfaceHigh,
                                contentColor = if (selected) {
                                    if (side == Side.BLUE) CyberCyanDark else Color.White
                                } else CyberTextMuted,
                            ),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(side.label.uppercase(), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.3f)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "ASSIGNED USER LANE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyberTextPrimary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LANES.forEach { lane ->
                        val isSelected = state.userLane == lane
                        FilterChip(
                            selected = isSelected,
                            onClick = { onLane(lane) },
                            label = { Text(lane.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberCyan,
                                selectedLabelColor = CyberCyanDark,
                                containerColor = CyberSurfaceHigh,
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
                    Spacer(Modifier.width(8.dp))
                }
            }
        }

        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isScanning) CyberEmerald else CyberCyan,
                contentColor = CyberCyanDark,
            ),
            shape = RoundedCornerShape(8.dp),
        ) {
            Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isScanning) "SCAN IN PROGRESS • MONITORING SCREEN" else "INITIALIZE LIVE DRAFT SCAN", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LiveDraftCockpit(
    state: DraftState,
    suggestions: List<Suggestion>,
    heroByName: Map<String, Hero>,
    poolReady: Boolean,
    isScanning: Boolean,
    overlaySimulationActive: Boolean,
    onToggleOverlaySimulation: () -> Unit,
    onHeroPick: (String) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onViewMatchup: (ally: String, enemy: String) -> Unit,
) {
    val phaseTitle = when (state.phase) {
        DraftPhase.BAN1 -> "BAN PHASE 1"
        DraftPhase.BAN2 -> "BAN PHASE 2"
        DraftPhase.PICK1 -> "SNAKE TURN: PICK 1 (FIRST PICK)"
        DraftPhase.PICK2 -> "SNAKE TURN: ALLY PICK 2 & 3"
        DraftPhase.PICK3 -> "SNAKE TURN: ENEMY PICK 2 & 3"
        DraftPhase.PICK4 -> "SNAKE TURN: ALLY PICK 4 & 5"
        DraftPhase.PICK5 -> "SNAKE TURN: ENEMY PICK 4 & 5"
        DraftPhase.PICK6 -> "FINAL PICK CONFIRMATION"
        else -> "DRAFT ACTIVE"
    }

    val totalSlots = 10 + state.rank.totalBansPerSide * 2
    val filledSlots = state.bluePicks.size + state.redPicks.size + state.blueBans.size + state.redBans.size
    val draftProgressFraction = (filledSlots.toFloat() / totalSlots.toFloat()).coerceIn(0.05f, 1.0f)

    var showManualHeroPicker by remember { mutableStateOf(false) }

    if (showManualHeroPicker && heroByName.isNotEmpty()) {
        val availableHeroes = remember(heroByName, state.unavailable) {
            heroByName.values.filter { it.name !in state.unavailable }
        }
        HeroSelectionDialog(
            title = if (state.phase.isBan) "SELECT HERO TO BAN" else "SELECT HERO TO PICK",
            heroes = availableHeroes,
            accentColor = if (state.phase.isBan) CyberCrimson else CyberCyan,
            onDismissRequest = { showManualHeroPicker = false },
            onSelectHero = {
                onHeroPick(it.name)
                showManualHeroPicker = false
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Top Telemetry Banner
        item(key = "telemetry_banner") {
            TacticalTelemetryBanner(
                title = if (isScanning) "AUTO-DETECTION PIPELINE: SCANNING" else "AUTO-DETECTION PIPELINE: ACTIVE",
                subtitle = if (isScanning) "MediaProjection • 500ms cycle (Passive)" else "com.mobile.legends • 120ms cycle",
                rightTag = if (isScanning) "Zero Input (Anti-Cheat Safe)" else "Manual Step Mode",
            )
        }

        // 2. Draft Phase Tactical Cockpit Card with 30s Countdown
        item(key = "cockpit_card") {
            CyberCard(borderColor = if (state.phase.isBan) CyberCrimson.copy(alpha = 0.6f) else CyberCyan.copy(alpha = 0.6f)) {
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
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (state.phase.isBan) CyberCrimsonDark else CyberCyanDark)
                                    .border(1.dp, (if (state.phase.isBan) CyberCrimson else CyberCyan).copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Timer, contentDescription = null, tint = if (state.phase.isBan) CyberCrimsonLight else CyberCyan, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text(
                                    if (state.phase.isBan) "BAN PHASE TELEMETRY" else "PICK STAGE TELEMETRY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (state.phase.isBan) CyberCrimson else CyberCyan,
                                )
                                Text(
                                    phaseTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CyberTextPrimary,
                                )
                                Text(
                                    "ADVANTAGE: ${state.currentSide.name} • ${state.userLane.label.uppercase()} ACTIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = CyberCyan,
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "20",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (state.phase.isBan) CyberCrimson else CyberCyan,
                                    softWrap = false,
                                )
                                Text(
                                    " SEC",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (state.phase.isBan) CyberCrimsonLight else CyberCyan,
                                    softWrap = false,
                                )
                            }
                            Text(
                                "Ticking Down",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                color = CyberTextMuted,
                                softWrap = false,
                            )
                        }
                    }

                    // Linear draft progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(CyberSurfaceHigh),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(draftProgressFraction)
                                .background(if (state.phase.isBan) CyberCrimson else CyberCyan),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { showManualHeroPicker = true },
                            colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                                contentColor = CyberCyan,
                            ),
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("MANUAL HERO SELECT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }

                        Row {
                            TextButton(onClick = onUndo) {
                                Text("Undo", color = CyberTextMuted, style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = onReset) {
                                Text("Reset Draft", color = CyberCrimson, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // 3. Bans Section (Blue Bans & Red Bans)
        item(key = "bans_section") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Blue Bans
                val totalBans = state.rank.totalBansPerSide
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CyberSurfaceLow)
                        .border(1.dp, CyberCyan.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("BLUE BANS (${state.blueBans.size}/$totalBans)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = CyberCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(totalBans) { i ->
                            val heroName = state.blueBans.getOrNull(i)
                            BanSlotPill(heroName = heroName, hero = heroName?.let { heroByName[it] }, isBlue = true)
                        }
                    }
                }

                // Red Bans
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CyberSurfaceLow)
                        .border(1.dp, CyberCrimson.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("RED BANS (${state.redBans.size}/$totalBans)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = CyberCrimson)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(totalBans) { i ->
                            val heroName = state.redBans.getOrNull(i)
                            BanSlotPill(heroName = heroName, hero = heroName?.let { heroByName[it] }, isBlue = false)
                        }
                    }
                }
            }
        }

        // 4. 5v5 Roster Grid: Blue Alliance vs Red Adversary
        item(key = "roster_grid") {
            CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.3f)) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TacticalBadge("BLUE ALLIANCE", textColor = CyberCyan)
                        Text("5 VS 5 ROSTER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = CyberTextMuted)
                        TacticalBadge("RED ADVERSARY", textColor = CyberCrimson)
                    }

                    repeat(5) { idx ->
                        val blueHeroName = state.bluePicks.getOrNull(idx)
                        val redHeroName = state.redPicks.getOrNull(idx)
                        val isUserSlot = (state.userSide == Side.BLUE && idx == state.bluePicks.size) ||
                            (state.userSide == Side.RED && idx == state.redPicks.size)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Blue Slot
                            RosterSlotCard(
                                modifier = Modifier.weight(1f),
                                slotIndex = idx + 1,
                                heroName = blueHeroName,
                                hero = blueHeroName?.let { heroByName[it] },
                                isAlly = true,
                                isHighlightUserSlot = isUserSlot && state.userSide == Side.BLUE,
                                roleDefault = when (idx) { 0 -> "ROAM"; 1 -> "MID"; 2 -> "EXP"; 3 -> "GOLD"; else -> "JUNGLE" },
                            )

                            // Red Slot
                            RosterSlotCard(
                                modifier = Modifier.weight(1f),
                                slotIndex = idx + 1,
                                heroName = redHeroName,
                                hero = redHeroName?.let { heroByName[it] },
                                isAlly = false,
                                isHighlightUserSlot = isUserSlot && state.userSide == Side.RED,
                                roleDefault = when (idx) { 0 -> "JUNGLE"; 1 -> "EXP"; 2 -> "GOLD"; 3 -> "ROAM"; else -> "MID" },
                            )
                        }
                    }
                }
            }
        }

        // 5. Recommendations Drawer
        item(key = "counters_header") {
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
                        if (state.phase.isBan) Icons.Outlined.Warning else Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = if (state.phase.isBan) CyberCrimson else CyberGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        if (state.phase.isBan) "HIGH-PRIORITY BANS: ${state.userLane.label.uppercase()}"
                        else "TOP PICKS: ${state.userLane.label.uppercase()}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberTextPrimary,
                    )
                }
                TacticalBadge(
                    if (state.phase.isBan) "BAN PHASE" else "OPTIMIZED COMP",
                    textColor = if (state.phase.isBan) CyberCrimson else CyberCyan,
                )
            }
        }

        // Suggestions List
        items(suggestions.take(5), key = { it.hero.heroId }) { s ->
            val opponent = if (state.userSide == Side.BLUE) {
                state.redPicks.firstOrNull() ?: "Esmeralda"
            } else {
                state.bluePicks.firstOrNull() ?: "Esmeralda"
            }
            SuggestionCounterCard(
                suggestion = s,
                isBan = state.phase.isBan,
                enemyHeroName = opponent,
                onPick = { onHeroPick(s.hero.name) },
                onViewMatchup = {
                    onViewMatchup(s.hero.name, opponent)
                },
            )
        }

        // 6. Tactical Alert Card
        item(key = "tactical_alert") {
            CyberCard(
                borderColor = CyberGold.copy(alpha = 0.5f),
                backgroundColor = CyberGoldDark.copy(alpha = 0.2f),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Warning, contentDescription = null, tint = CyberGold, modifier = Modifier.size(24.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "TACTICAL CORE REQUISITE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberGold,
                        )
                        Text(
                            "ALERT: Rush Dominance Ice or Sea Halberd to hit core item decimation against enemy healing/shield stacks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberTextPrimary,
                        )
                    }
                }
            }
        }

        // 7. In-Game Floating HUD Simulator Card
        item(key = "hud_sim_card") {
            CyberCard(borderColor = CyberCyan.copy(alpha = 0.5f)) {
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
                            Icon(Icons.Outlined.Layers, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                            Text(
                                "IN-GAME FLOATING HUD SIMULATION",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberCyan,
                            )
                        }
                        TacticalBadge(if (overlaySimulationActive) "PILL EXPANDED" else "ACTIVE DISPLAY", textColor = CyberEmerald)
                    }

                    Text(
                        "This companion is non-invasive and click-through transparent inside MLBB landscape mode. Tap below to preview the overlay expansion drawer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTextMuted,
                    )

                    Button(
                        onClick = onToggleOverlaySimulation,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = CyberCyanDark,
                        ),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            if (overlaySimulationActive) "COLLAPSE OVERLAY PILL" else "TOGGLE PILL-ONLY OVERLAY",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BanSlotPill(heroName: String?, hero: Hero?, isBlue: Boolean) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(CyberSurfaceHigh)
            .border(
                1.dp,
                if (heroName != null) (if (isBlue) CyberCyan else CyberCrimson) else CyberNeonTrace.copy(alpha = 0.2f),
                RoundedCornerShape(4.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (hero?.imageUrl != null) {
            HeroPortrait(url = hero.imageUrl, modifier = Modifier.fillMaxSize())
        } else if (heroName != null) {
            Text(heroName.take(2), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
        } else {
            Text("-", color = CyberTextMuted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun RosterSlotCard(
    modifier: Modifier = Modifier,
    slotIndex: Int,
    heroName: String?,
    hero: Hero?,
    isAlly: Boolean,
    isHighlightUserSlot: Boolean,
    roleDefault: String,
) {
    val borderColor = when {
        isHighlightUserSlot -> CyberCyan
        heroName != null -> if (isAlly) CyberCyan.copy(alpha = 0.5f) else CyberCrimson.copy(alpha = 0.5f)
        else -> CyberNeonTrace.copy(alpha = 0.2f)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isHighlightUserSlot) CyberCyanContainer.copy(alpha = 0.25f) else CyberSurfaceLow)
            .border(if (isHighlightUserSlot) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(6.dp))
            .padding(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HeroPortrait(
                url = hero?.imageUrl,
                shape = PortraitShape.RoundedSquare,
                modifier = Modifier.size(32.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = heroName ?: "Slot S$slotIndex",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (heroName != null) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (heroName != null) CyberTextPrimary else CyberTextMuted,
                    maxLines = 1,
                )
                Text(
                    text = "S$slotIndex • ${hero?.roles?.firstOrNull() ?: roleDefault} • ${if (heroName != null) "LOCKED" else "RESERVED"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (heroName != null) (if (isAlly) CyberCyan else CyberCrimsonLight) else CyberTextMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SuggestionCounterCard(
    suggestion: Suggestion,
    isBan: Boolean,
    enemyHeroName: String,
    onPick: () -> Unit,
    onViewMatchup: () -> Unit,
) {
    val deltaPercent = if (isBan) {
        "+${suggestion.banThreatScore.toInt()}%"
    } else {
        "+${suggestion.overallScore.toInt()}%"
    }

    val deltaLabel = if (isBan) "BAN THREAT" else "COUNTER DELTA"
    val accentColor = if (isBan) CyberCrimson else CyberCyan

    CyberCard(borderColor = if (isBan) CyberCrimson.copy(alpha = 0.5f) else CyberNeonTrace.copy(alpha = 0.4f)) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HeroPortrait(
                        url = suggestion.hero.imageUrl,
                        shape = PortraitShape.RoundedSquare,
                        modifier = Modifier.size(44.dp),
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                suggestion.hero.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = CyberTextPrimary,
                            )
                            TacticalBadge(
                                if (isBan) "HIGH THREAT" else "S-TIER",
                                textColor = if (isBan) CyberCrimson else CyberGold,
                            )
                        }
                        Text(
                            "${suggestion.hero.roles.joinToString(" • ").ifEmpty { "Hero" }} • ${(suggestion.hero.winRate).toInt()}% WR",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberTextMuted,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        deltaPercent,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isBan) CyberCrimson else CyberGold,
                    )
                    Text(deltaLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = CyberTextMuted)
                }
            }

            // Quick matchup badge pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isBan) {
                    TacticalBadge("Ban Threat: ${suggestion.banThreatScore.toInt()}%", textColor = CyberCrimson)
                    TacticalBadge("Meta WR: ${String.format("%.1f", suggestion.hero.winRate)}%", textColor = CyberGold)
                    TacticalBadge("Ban Rate: ${String.format("%.1f", suggestion.hero.banRate)}%", textColor = CyberCyan)
                } else {
                    TacticalBadge("Direct Matchup vs $enemyHeroName: +${suggestion.counterScore.toInt()}%", textColor = CyberCyan)
                    TacticalBadge("Synergy Score: +${suggestion.synergyScore.toInt()}%", textColor = CyberEmerald)
                    TacticalBadge("Lane Fit: +${suggestion.laneFitScore.toInt()}%", textColor = CyberGold)
                }
            }

            val tacticalTip = remember(suggestion.hero.name, enemyHeroName) {
                getTacticalCounterTip(suggestion.hero.name, enemyHeroName)
            }
            val counterItems = remember(suggestion.hero.name, enemyHeroName) {
                getCounterItems(suggestion.hero.name, enemyHeroName)
            }

            Text(
                text = if (isBan) {
                    "High meta priority ban. Denying ${suggestion.hero.name} eliminates high-threat pick flexibility and shields team from adverse lane control."
                } else {
                    tacticalTip
                },
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextMuted,
            )

            if (!isBan && counterItems.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "CORE COUNTER ITEMS:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                        color = CyberCyan,
                    )
                    counterItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = CyberSurfaceHigh,
                            border = BorderStroke(0.5.dp, CyberCyan.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = CyberTextPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onViewMatchup,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                ) {
                    Icon(Icons.Outlined.Psychology, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("HERO DETAILS", color = CyberCyan, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }

                Button(
                    onClick = onPick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = if (isBan) Color.White else CyberCyanDark,
                    ),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Icon(
                        if (isBan) Icons.Outlined.Warning else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isBan) "CONFIRM BAN" else "CONFIRM PICK",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletedContent(
    state: DraftState,
    heroByName: Map<String, Hero>,
    onReset: () -> Unit,
) {
    val totalBans = state.rank.totalBansPerSide * 2
    val allyPicks = if (state.userSide == Side.BLUE) state.bluePicks else state.redPicks
    val enemyPicks = if (state.userSide == Side.BLUE) state.redPicks else state.bluePicks

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CyberCard(borderColor = CyberEmerald) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = CyberEmerald,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    "DRAFT SEQUENCE COMPLETE",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CyberTextPrimary,
                )
                TacticalBadge(
                    text = "${state.rank.label} (${totalBans}-BAN FORMAT)",
                    textColor = CyberEmerald,
                    bgColor = CyberEmerald.copy(alpha = 0.15f),
                )
                Text(
                    "All $totalBans bans and 10 picks confirmed. Perception pipeline terminated to preserve 0% CPU overhead in-game.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }

        // Final Lineups Summary Card
        CyberCard(borderColor = CyberCyan.copy(alpha = 0.5f)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "FINALIZED COMBAT LINEUPS",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = CyberCyan,
                )

                // Allied Team
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "ALLIED SQUAD (${state.userSide.name})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberCyan,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        allyPicks.forEach { name ->
                            val hero = heroByName[name]
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f),
                            ) {
                                HeroPortrait(
                                    url = hero?.imageUrl,
                                    modifier = Modifier.size(48.dp),
                                    shape = PortraitShape.RoundedSquare,
                                    contentDescription = name,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = CyberTextPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = CyberCyan.copy(alpha = 0.2f))

                // Enemy Team
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "ENEMY SQUAD (${state.userSide.opponent.name})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberCrimson,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        enemyPicks.forEach { name ->
                            val hero = heroByName[name]
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f),
                            ) {
                                HeroPortrait(
                                    url = hero?.imageUrl,
                                    modifier = Modifier.size(48.dp),
                                    shape = PortraitShape.RoundedSquare,
                                    contentDescription = name,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = CyberTextPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = onReset,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = CyberCyanDark),
            shape = RoundedCornerShape(8.dp),
        ) {
            Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("START NEW DRAFT SESSION", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CenteredSpinner() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = CyberCyan)
    }
}

private fun getTacticalCounterTip(heroName: String, enemyHeroName: String): String {
    if (enemyHeroName.isBlank() || enemyHeroName == "None Locked") {
        return "Optimal blind pick: High early lane clear, sustained survivability, and independent objective control."
    }
    return when (enemyHeroName.lowercase()) {
        "esmeralda", "uranus", "estes", "angela", "floryn", "yu zhong", "ruby", "alice", "khaleed" ->
            "Direct Counter: Dominance Ice / Sea Halberd shreds ${enemyHeroName}'s massive shield & healing regen."
        "fanny", "ling", "hayabusa", "lancelot", "nolan", "gusion" ->
            "Mobility Shutdown: Heavy lock-down crowd control pins down ${enemyHeroName}'s hyper-mobility."
        "eudora", "aurora", "kadita", "kagura", "vale", "lunox", "cecilion", "xavier" ->
            "Burst Dampener: Rush Athena's Shield or Radiant Armor to survive ${enemyHeroName}'s 1-shot rotation."
        "tigreal", "atlas", "minotaur", "khufra", "akai" ->
            "Anti-Engage: Purify or zoning skills completely disarm ${enemyHeroName}'s 5-man set."
        "claude", "wanwan", "miya", "moskov", "karrie", "bruno" ->
            "Armor & Anti-DPS: Blade Armor & Dominance Ice neutralize ${enemyHeroName}'s sustained attack speed."
        else ->
            "$heroName exerts dominant lane pressure and wins damage trades across $enemyHeroName's power spikes."
    }
}

private fun getCounterItems(heroName: String, enemyHeroName: String): List<String> {
    return when (enemyHeroName.lowercase()) {
        "esmeralda", "uranus", "estes", "angela", "floryn", "yu zhong", "ruby", "alice", "khaleed" ->
            listOf("Dominance Ice", "Sea Halberd", "Glowing Wand")
        "eudora", "aurora", "kadita", "kagura", "vale", "lunox", "cecilion", "xavier" ->
            listOf("Athena's Shield", "Radiant Armor", "Rose Gold Meteor")
        "claude", "wanwan", "miya", "moskov", "karrie", "bruno", "layla" ->
            listOf("Blade Armor", "Dominance Ice", "Wind of Nature")
        "tigreal", "atlas", "khufra", "hylos", "baxia", "fredrinn" ->
            listOf("Malefic Roar", "Demon Hunter Sword", "Glowing Wand")
        else ->
            listOf("Immortality", "Blade of Despair", "Winter Crown")
    }
}
