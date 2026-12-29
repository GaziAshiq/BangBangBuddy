package io.github.gaziashiq.buddy.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Hero
import io.github.gaziashiq.buddy.data.Lane
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.Rank
import io.github.gaziashiq.buddy.data.Tier
import io.github.gaziashiq.buddy.ui.AppIcon
import io.github.gaziashiq.buddy.ui.LanguageButton
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.NotDownloaded
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.SuggestionRow
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.Waiting
import io.github.gaziashiq.buddy.ui.tr
import kotlinx.coroutines.launch

/** Divides evenly into the three S portraits, the four A portraits and full-width rows. */
private const val COLUMNS = 12
private val Edge = 16.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onLanguage: (Language) -> Unit,
    onHeroClick: (Int) -> Unit,
    /** Sits above My heroes and the list of all heroes. */
    patch: @Composable () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val updateFailed by viewModel.updateFailed.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onShown() }

    Column(Modifier.fillMaxSize().background(Palette.Night).statusBarsPadding()) {
        TopRow(state.filter, viewModel::onRank, viewModel::onQuery, onLanguage)
        LaneRow(state.filter, viewModel::onMine, viewModel::onLane)
        PullToRefreshBox(refreshing, viewModel::onPullToRefresh, Modifier.fillMaxSize()) {
            when (val content = state.content) {
                HomeContent.Loading ->
                    if (updateFailed) NotDownloaded(onRetry = viewModel::onPullToRefresh) else Waiting()
                else -> HeroGrid(state, content, updateFailed, viewModel, onHeroClick, patch)
            }
        }
    }
}

@Composable
private fun HeroGrid(
    state: HomeState,
    content: HomeContent,
    updateFailed: Boolean,
    viewModel: HomeViewModel,
    onHeroClick: (Int) -> Unit,
    patch: @Composable () -> Unit,
) {
    val filter = state.filter
    val grid = rememberLazyGridState()
    // A new list starts at its top, but coming back from a hero keeps the place.
    var shown by rememberSaveable { mutableStateOf(filter.toString()) }
    LaunchedEffect(filter) {
        if (shown != filter.toString()) {
            shown = filter.toString()
            grid.scrollToItem(0)
        }
    }
    var openHero by rememberSaveable { mutableStateOf<Int?>(null) }
    val messages = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val language = LocalLanguage.current
    val removeStar: (Hero) -> Unit = { hero ->
        viewModel.onStar(hero.id)
        openHero = null
        scope.launch {
            messages.currentSnackbarData?.dismiss()
            val result = messages.showSnackbar(
                language.say("Removed ${hero.name}", "${hero.name} সরানো হয়েছে"), language.say("Undo", "ফিরিয়ে আনো"),
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.onStar(hero.id)
        }
    }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(COLUMNS),
            state = grid,
            contentPadding = PaddingValues(
                start = Edge, end = Edge,
                bottom = 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            full("status") { StatusRow(state.dataDay, updateFailed, filter, viewModel::onSort) }
            if (filter.query.isBlank() && (filter.mine || filter.lane == null)) full("patch") { patch() }
            when (content) {
                is HomeContent.Tiers -> tiers(content, filter, viewModel::onLane, onHeroClick)
                is HomeContent.Mine -> mine(
                    content, openHero, { openHero = if (openHero == it) null else it },
                    viewModel::onBanLane, viewModel::onMoveLane, removeStar, viewModel::onStar, onHeroClick,
                )
                is HomeContent.Ranked -> {
                    if (content.heroes.isEmpty()) {
                        full("empty") {
                            Text(
                                tr(
                                    "No hero called \u201c${filter.query.trim()}\u201d. Check the spelling.",
                                    "\u201c${filter.query.trim()}\u201d নামে কোনো hero নেই। বানান দেখে নাও।",
                                ),
                                style = Type.Text, color = Palette.Haze)
                        }
                    }
                    val showPlace = filter.query.isBlank()
                    itemsIndexed(
                        content.heroes,
                        key = { _, it -> it.hero.id },
                        span = { _, _ -> GridItemSpan(maxLineSpan) },
                        contentType = { _, _ -> "row" },
                    ) { index, standing ->
                        HeroRow(standing, filter.sort, place = if (showPlace) index + 1 else null, onHeroClick)
                    }
                }
                HomeContent.Loading -> Unit
            }
        }
        SnackbarHost(messages, Modifier.align(Alignment.BottomCenter))
    }
}

private fun LazyGridScope.tiers(
    content: HomeContent.Tiers,
    filter: HomeFilter,
    onLane: (Lane) -> Unit,
    onHeroClick: (Int) -> Unit,
) {
    if (content.lanes.isNotEmpty()) full("lanes") { BestLanes(content.lanes, onLane) }
    full("top") { TopPick(content.top, filter.lane, onHeroClick) }
    for ((tier, heroes) in content.groups) {
        full("tier-${tier.name}", type = "tier") { TierHeading(tier) }
        val perRow = when (tier) {
            Tier.S -> 3
            Tier.A -> 4
            else -> 1
        }
        items(
            heroes,
            key = { it.hero.id },
            span = { GridItemSpan(COLUMNS / perRow) },
            contentType = { "x$perRow" },
        ) { standing ->
            if (perRow == 1) HeroRow(standing, Sort.TIER, place = null, onHeroClick)
            else HeroTile(standing, large = tier == Tier.S, onHeroClick)
        }
    }
}

private fun LazyGridScope.mine(
    content: HomeContent.Mine,
    openHero: Int?,
    onToggle: (Int) -> Unit,
    onBanLane: (Lane) -> Unit,
    onMoveLane: (Lane, Lane) -> Unit,
    onRemove: (Hero) -> Unit,
    onStar: (Int) -> Unit,
    onHeroClick: (Int) -> Unit,
) {
    val played = content.pools.filter { it.heroes.isNotEmpty() }
    if (played.isEmpty()) full("intro") { MineIntro() }
    // One lane has nothing to be compared with.
    if (content.lanes.size > 1) full("my-lanes") { MyBestLane(content.lanes) }
    val banLane = content.banLane
    if (banLane != null) {
        full("bans") {
            BestBans(
                content.bans, banLane, played.map { it.lane },
                starred = played.first { it.lane == banLane }.heroes.size, onBanLane, onHeroClick,
            )
        }
    }
    played.forEachIndexed { index, pool ->
        item("lane-${pool.lane.name}", span = { GridItemSpan(maxLineSpan) }, contentType = "lane") {
            val above = played.getOrNull(index - 1)?.lane
            MineHeading(pool.lane.officialTitle, Modifier.animateItem(), above?.let { { onMoveLane(pool.lane, it) } })
        }
        items(
            pool.heroes,
            key = { it.standing.hero.id },
            span = { GridItemSpan(maxLineSpan) },
            contentType = { "mine" },
        ) { mine ->
            val id = mine.standing.hero.id
            MyHeroItem(
                mine, content.meta, open = id == openHero, onToggle = { onToggle(id) },
                onRemove = { onRemove(mine.standing.hero) }, onStar, onHeroClick, Modifier.animateItem(),
            )
        }
    }
    val open = content.pools.filter { it.suggestion != null }
    if (open.isNotEmpty() && played.isNotEmpty()) full("open", type = "lane") { MineHeading(tr("Lanes still open", "কোন lane এখনো খালি")) }
    for (pool in open) {
        full("start-${pool.lane.name}", type = "suggestion") {
            SuggestionRow(pool.suggestion!!, pool.lane, onStar, onHeroClick)
        }
    }
}

private fun LazyGridScope.full(key: String, type: String = key, content: @Composable () -> Unit) =
    item(key, span = { GridItemSpan(maxLineSpan) }, contentType = type) { content() }

@Composable
private fun TopRow(
    filter: HomeFilter,
    onRank: (Rank) -> Unit,
    onQuery: (String) -> Unit,
    onLanguage: (Language) -> Unit,
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    val close = { searching = false; onQuery("") }
    BackHandler(enabled = searching, onBack = close)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = Edge, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (searching) {
            SearchField(onQuery, Modifier.weight(1f))
            IconButton(close) { AppIcon(R.drawable.ic_close, tr("Close search", "Search বন্ধ করো")) }
        } else {
            Picker(
                label = filter.rank.label,
                options = Rank.entries,
                name = { it.label },
                onPick = onRank,
                style = Type.Title,
                action = tr("Change rank", "Rank বদলাও"),
            )
            Spacer(Modifier.weight(1f))
            LanguageButton(onLanguage)
            IconButton({ searching = true }) { AppIcon(R.drawable.ic_search, tr("Search heroes", "Hero খোঁজো")) }
        }
    }
}

@Composable
internal fun SearchField(onQuery: (String) -> Unit, modifier: Modifier, autoFocus: Boolean = true, style: TextStyle = Type.Title) {
    // Kept here because the filter comes back a moment later, which scrambles fast typing.
    var text by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { if (autoFocus) focus.requestFocus() }
    BasicTextField(
        value = text,
        onValueChange = { text = it; onQuery(it) },
        singleLine = true,
        textStyle = style.copy(color = Palette.Moonlight),
        cursorBrush = SolidColor(Palette.Sunrise),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions { focusManager.clearFocus() },
        modifier = modifier.focusRequester(focus),
        decorationBox = { field ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) Text(tr("Hero name", "Hero-র নাম"), style = style, color = Palette.Haze)
                field()
            }
        },
    )
}

@Composable
private fun LaneRow(filter: HomeFilter, onMine: () -> Unit, onLane: (Lane?) -> Unit) {
    val selected = filter.lane
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp).selectableGroup(),
    ) {
        LaneTab("My heroes", filter.mine, onMine)
        LaneTab("All", !filter.mine && selected == null) { onLane(null) }
        Lane.entries.forEach { lane -> LaneTab(lane.label, !filter.mine && selected == lane) { onLane(lane) } }
    }
}

@Composable
internal fun LaneTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.selectable(selected, role = Role.Tab, onClick = onClick)
            .heightIn(min = 48.dp).padding(vertical = 5.dp)
            .background(if (selected) Palette.Moonlight else Color.Transparent, RoundedCornerShape(19.dp))
            .heightIn(min = 38.dp).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = Type.Label, color = if (selected) Palette.Night else Palette.Haze, maxLines = 1)
    }
}

@Composable
private fun StatusRow(dataDay: String, updateFailed: Boolean, filter: HomeFilter, onSort: (Sort) -> Unit) {
    val mine = filter.mine && filter.query.isBlank()
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = when {
                updateFailed -> tr("Could not update. Week to $dataDay", "Update হয়নি। $dataDay পর্যন্ত 7 দিনের data")
                mine -> tr("Week to $dataDay. Trend: this week vs the month", "$dataDay পর্যন্ত 7 দিন। Trend: এই সপ্তাহ বনাম পুরো মাস")
                filter.sort == Sort.RISING -> tr("Win rate, this week against the last 30 days", "Win rate: এই সপ্তাহ বনাম গত 30 দিন")
                else -> tr("Week to $dataDay", "$dataDay পর্যন্ত 7 দিনের data")
            },
            style = Type.Small,
            color = if (updateFailed) Palette.Down else Palette.Haze,
            modifier = Modifier.weight(1f),
        )
        if (!mine) {
            Spacer(Modifier.width(12.dp))
            Picker(filter.sort.label, Sort.entries, { it.label }, onSort, Type.Label, tr("Change order", "অন্যভাবে সাজাও"))
        }
    }
}

@Composable
private fun <T> Picker(
    label: String,
    options: List<T>,
    name: (T) -> String,
    onPick: (T) -> Unit,
    style: TextStyle,
    action: String,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(8.dp))
                .clickable(onClickLabel = action, role = Role.DropdownList) { open = true }
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = style, color = Palette.Moonlight)
            AppIcon(R.drawable.ic_down, null, Palette.Sunrise)
        }
        DropdownMenu(open, { open = false }) {
            options.forEach { option ->
                val current = name(option) == label
                DropdownMenuItem(
                    text = { Text(name(option), style = Type.Label, color = if (current) Palette.Sunrise else Palette.Moonlight) },
                    onClick = { open = false; onPick(option) },
                )
            }
        }
    }
}

@Composable
private fun TierHeading(tier: Tier) {
    Row(
        Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 10.dp).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(tier.name, style = Type.Title, color = Palette.tier(tier))
        Text(tr(tier.meaning, tier.banglaMeaning), style = Type.Text, color = Palette.Haze)
    }
}
