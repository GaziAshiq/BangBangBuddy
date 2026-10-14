package com.drafteye.mlbb.feature.draft

import android.content.res.Configuration
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.ui.components.HeroPortrait
import com.drafteye.mlbb.feature.draft.engine.DraftPhase
import com.drafteye.mlbb.feature.draft.engine.DraftState
import com.drafteye.mlbb.feature.draft.engine.Lane
import com.drafteye.mlbb.feature.draft.engine.Side
import com.drafteye.mlbb.feature.draft.engine.Suggestion

private val LANES = listOf(Lane.ANY, Lane.ROAM, Lane.JUNGLE, Lane.MID, Lane.GOLD, Lane.EXP)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraftRoute(viewModel: DraftViewModel = hiltViewModel()) {
    val ui by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Draft") },
                actions = {
                    val ready = ui as? DraftUiState.Ready
                    if (ready != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            Text(
                                ready.state.rank.label,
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
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val s = ui) {
                DraftUiState.Loading -> CenteredSpinner()
                is DraftUiState.Ready -> when (s.state.phase) {
                    DraftPhase.SETUP -> SetupContent(
                        state = s.state,
                        onSide = viewModel::setSide,
                        onLane = viewModel::setLane,
                        onStart = viewModel::startDraft,
                    )
                    DraftPhase.COMPLETED -> CompletedContent(
                        state = s.state,
                        onReset = viewModel::resetDraft,
                    )
                    else -> ActiveDraftContent(
                        state = s.state,
                        suggestions = s.suggestions,
                        poolReady = s.poolReady,
                        heroByName = s.heroByName,
                        onHeroPick = viewModel::pickHero,
                        onUndo = viewModel::clearLastSlot,
                        onReset = viewModel::resetDraft,
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupContent(
    state: DraftState,
    onSide: (Side) -> Unit,
    onLane: (Lane) -> Unit,
    onStart: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Rank: ${state.rank.label}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Lock rank in Settings before starting. " +
                        "${state.rank.totalBansPerSide} bans + 5 picks per side.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Your side", style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                Side.entries.forEachIndexed { idx, side ->
                    SegmentedButton(
                        selected = state.userSide == side,
                        onClick = { onSide(side) },
                        shape = SegmentedButtonDefaults.itemShape(idx, Side.entries.size),
                    ) { Text(side.label) }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Your lane", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LANES.forEach { lane ->
                    FilterChip(
                        selected = state.userLane == lane,
                        onClick = { onLane(lane) },
                        label = { Text(lane.label) },
                    )
                }
            }
        }

        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Start draft") }
    }
}

@Composable
private fun ActiveDraftContent(
    state: DraftState,
    suggestions: List<Suggestion>,
    poolReady: Boolean,
    heroByName: Map<String, Hero>,
    onHeroPick: (String) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    if (isLandscape) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(0.55f).fillMaxSize()) {
                BoardPanel(state = state, heroByName = heroByName, onUndo = onUndo, onReset = onReset)
            }
            Box(modifier = Modifier.weight(0.45f).fillMaxSize()) {
                SuggestionPanel(state = state, suggestions = suggestions, poolReady = poolReady, onPick = onHeroPick)
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(0.55f).fillMaxWidth()) {
                BoardPanel(state = state, heroByName = heroByName, onUndo = onUndo, onReset = onReset)
            }
            Box(modifier = Modifier.weight(0.45f).fillMaxWidth()) {
                SuggestionPanel(state = state, suggestions = suggestions, poolReady = poolReady, onPick = onHeroPick)
            }
        }
    }
}

@Composable
private fun BoardPanel(
    state: DraftState,
    heroByName: Map<String, Hero>,
    onUndo: () -> Unit,
    onReset: () -> Unit,
) {
    var showUndoDialog by remember { mutableStateOf(false) }
    val phaseLabel = when (state.phase) {
        DraftPhase.BAN1 -> "Ban round 1"
        DraftPhase.BAN2 -> "Ban round 2"
        DraftPhase.PICK1, DraftPhase.PICK2, DraftPhase.PICK3,
        DraftPhase.PICK4, DraftPhase.PICK5, DraftPhase.PICK6 -> "Pick — ${state.currentSide.label}"
        else -> ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(phaseLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onReset) { Text("Reset") }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SideColumn(
                modifier = Modifier.weight(1f),
                title = "Blue",
                titleColor = Color(0xFF3D7BFD),
                bans = state.blueBans,
                picks = state.bluePicks,
                state = state,
                heroByName = heroByName,
                isThisSide = Side.BLUE,
                onLongPressLast = { showUndoDialog = true },
            )
            SideColumn(
                modifier = Modifier.weight(1f),
                title = "Red",
                titleColor = Color(0xFFD64545),
                bans = state.redBans,
                picks = state.redPicks,
                state = state,
                heroByName = heroByName,
                isThisSide = Side.RED,
                onLongPressLast = { showUndoDialog = true },
            )
        }
    }

    if (showUndoDialog) {
        AlertDialog(
            onDismissRequest = { showUndoDialog = false },
            title = { Text("Clear last slot?") },
            text = { Text("This removes the most recently filled slot.") },
            confirmButton = {
                TextButton(onClick = {
                    showUndoDialog = false
                    onUndo()
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showUndoDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SideColumn(
    modifier: Modifier,
    title: String,
    titleColor: Color,
    bans: List<String>,
    picks: List<String>,
    state: DraftState,
    heroByName: Map<String, Hero>,
    isThisSide: Side,
    onLongPressLast: () -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = titleColor, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

        // Ban round 1 slots
        BanRow(
            label = "Ban 1",
            count = state.rank.ban1,
            filled = bans.take(state.rank.ban1),
            isActiveRound = state.phase == DraftPhase.BAN1 && state.currentSide == isThisSide,
            activeIndex = if (state.phase == DraftPhase.BAN1 && state.currentSide == isThisSide) bans.size else -1,
            heroByName = heroByName,
            onLongPressLast = onLongPressLast,
        )
        BanRow(
            label = "Ban 2",
            count = state.rank.ban2,
            filled = bans.drop(state.rank.ban1),
            isActiveRound = state.phase == DraftPhase.BAN2 && state.currentSide == isThisSide,
            activeIndex = if (state.phase == DraftPhase.BAN2 && state.currentSide == isThisSide) bans.size - state.rank.ban1 else -1,
            heroByName = heroByName,
            onLongPressLast = onLongPressLast,
        )

        Spacer(Modifier.height(4.dp))
        Text("Picks", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        repeat(5) { idx ->
            val name = picks.getOrNull(idx)
            val isActive = state.phase.isPick && state.currentSide == isThisSide && idx == picks.size
            PickSlot(
                index = idx + 1,
                name = name,
                portrait = name?.let { heroByName[it] },
                isActive = isActive,
                isLastFilled = name != null && idx == picks.size - 1,
                onLongPress = onLongPressLast,
            )
        }
    }
}

@Composable
private fun BanRow(
    label: String,
    count: Int,
    filled: List<String>,
    isActiveRound: Boolean,
    activeIndex: Int,
    heroByName: Map<String, Hero>,
    onLongPressLast: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(count) { i ->
                val name = filled.getOrNull(i)
                val active = isActiveRound && i == activeIndex
                BanCell(
                    name = name,
                    portrait = name?.let { heroByName[it] },
                    active = active,
                    isLastFilled = name != null && i == filled.size - 1,
                    onLongPress = onLongPressLast,
                )
            }
        }
    }
}

@Composable
private fun BanCell(
    name: String?,
    portrait: Hero?,
    active: Boolean,
    isLastFilled: Boolean,
    onLongPress: () -> Unit,
) {
    val borderColor = when {
        active -> pulsingBorderColor()
        name != null -> MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .border(2.dp, borderColor, RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
            .pointerInput(name) {
                detectTapGestures(onLongPress = { if (isLastFilled) onLongPress() })
            },
        contentAlignment = Alignment.Center,
    ) {
        if (portrait != null) {
            HeroPortrait(
                url = portrait.imageUrl,
                modifier = Modifier.size(36.dp).alpha(0.6f),
                contentDescription = portrait.name,
            )
            Text("X", color = Color.Red, fontWeight = FontWeight.Black)
        } else if (name != null) {
            Text(name.take(2), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PickSlot(
    index: Int,
    name: String?,
    portrait: Hero?,
    isActive: Boolean,
    isLastFilled: Boolean,
    onLongPress: () -> Unit,
) {
    val borderColor = when {
        isActive -> pulsingBorderColor()
        name != null -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(6.dp)
            .pointerInput(name) {
                detectTapGestures(onLongPress = { if (isLastFilled) onLongPress() })
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "$index",
            modifier = Modifier.width(16.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (portrait != null) {
            HeroPortrait(
                url = portrait.imageUrl,
                modifier = Modifier.size(36.dp),
                contentDescription = portrait.name,
            )
            Text(
                portrait.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
            )
        } else if (name != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
            )
            Text(name, style = MaterialTheme.typography.bodySmall)
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), CircleShape),
            )
            Text(
                "Empty",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun pulsingBorderColor(): Color {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )
    return MaterialTheme.colorScheme.tertiary.copy(alpha = alpha)
}

@Composable
private fun SuggestionPanel(
    state: DraftState,
    suggestions: List<Suggestion>,
    poolReady: Boolean,
    onPick: (String) -> Unit,
) {
    val header = if (state.phase.isBan) "Top bans" else "Top picks"
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp),
        ) {
            Text(header, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            AssistChip(
                onClick = {},
                label = { Text("${suggestions.size}") },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
            )
            Spacer(Modifier.weight(1f))
            OutlinedButton(
                enabled = false,
                onClick = {},
            ) { Text("Enhance with AI") }
        }
        Text(
            "AI suggestions arrive in Phase 10.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        when {
            !poolReady -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Loading hero pool…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            suggestions.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No candidates available.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(suggestions, key = { it.hero.heroId }) { sug ->
                    SuggestionCard(sug = sug, isBanPhase = state.phase.isBan, onClick = { onPick(sug.hero.name) })
                }
            }
        }
    }
}

@Composable
private fun SuggestionCard(sug: Suggestion, isBanPhase: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HeroPortrait(
                url = sug.hero.imageUrl,
                modifier = Modifier.size(48.dp),
                contentDescription = sug.hero.name,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(sug.hero.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                if (isBanPhase) {
                    BarRow("Threat", sug.banThreatScore, MaterialTheme.colorScheme.error)
                    BarRow("Lane fit", sug.laneFitScore, MaterialTheme.colorScheme.tertiary)
                } else {
                    BarRow("Counter", sug.counterScore, MaterialTheme.colorScheme.error)
                    BarRow("Synergy", sug.synergyScore, MaterialTheme.colorScheme.primary)
                    BarRow("Meta", sug.metaScore, MaterialTheme.colorScheme.secondary)
                    BarRow("Lane", sug.laneFitScore, MaterialTheme.colorScheme.tertiary)
                    BarRow("Comp", sug.compBalanceScore, MaterialTheme.colorScheme.primary)
                }
            }
            Surface(
                shape = CircleShape,
                color = scoreColor(sug.overallScore),
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "${sug.overallScore.toInt()}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun BarRow(label: String, score: Double, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(48.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(3.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (score / 100.0).toFloat().coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(color, RoundedCornerShape(3.dp)),
            )
        }
        Text(
            "${score.toInt()}",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(24.dp),
        )
    }
}

private fun scoreColor(score: Double): Color = when {
    score >= 75 -> Color(0xFF2E7D32)
    score >= 60 -> Color(0xFF558B2F)
    score >= 45 -> Color(0xFFEF6C00)
    else -> Color(0xFF8E0000)
}

@Composable
private fun CompletedContent(state: DraftState, onReset: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Draft summary", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Blue", color = Color(0xFF3D7BFD), fontWeight = FontWeight.Bold)
                state.bluePicks.forEachIndexed { i, name ->
                    Text("${i + 1}. $name", style = MaterialTheme.typography.bodyMedium)
                }
                Text("Bans: ${state.blueBans.joinToString()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Red", color = Color(0xFFD64545), fontWeight = FontWeight.Bold)
                state.redPicks.forEachIndexed { i, name ->
                    Text("${i + 1}. $name", style = MaterialTheme.typography.bodyMedium)
                }
                Text("Bans: ${state.redBans.joinToString()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Button(onClick = onReset, modifier = Modifier.fillMaxWidth()) { Text("Reset draft") }
    }
}

@Composable
private fun CenteredSpinner() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
