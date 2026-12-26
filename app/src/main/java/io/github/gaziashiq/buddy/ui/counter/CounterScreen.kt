package io.github.gaziashiq.buddy.ui.counter

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Armory
import io.github.gaziashiq.buddy.data.CounterItem
import io.github.gaziashiq.buddy.data.Counters
import io.github.gaziashiq.buddy.data.Hero
import io.github.gaziashiq.buddy.data.HeroRepository
import io.github.gaziashiq.buddy.data.PlayRole
import io.github.gaziashiq.buddy.data.Preferences
import io.github.gaziashiq.buddy.ui.AppIcon
import io.github.gaziashiq.buddy.ui.Downloaded
import io.github.gaziashiq.buddy.ui.LanguageButton
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Portrait
import io.github.gaziashiq.buddy.ui.PortraitShape
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.Waiting
import io.github.gaziashiq.buddy.ui.home.LaneTab
import io.github.gaziashiq.buddy.ui.home.SearchField
import io.github.gaziashiq.buddy.ui.items.ItemSheet
import io.github.gaziashiq.buddy.ui.items.RoundIcon
import io.github.gaziashiq.buddy.ui.sectionStyle
import io.github.gaziashiq.buddy.ui.skillText
import io.github.gaziashiq.buddy.ui.tr

/** Choose the enemy team, then see what to buy against it. */
@Composable
fun CounterScreen(repository: HeroRepository, preferences: Preferences) {
    val meta by repository.meta.collectAsStateWithLifecycle()
    val role by preferences.role.collectAsStateWithLifecycle()
    var chosen by rememberSaveable { mutableStateOf(listOf<Int>()) }
    var picking by rememberSaveable { mutableStateOf(true) }
    /** Counts the matches, so that a new one also starts with an empty search. */
    var match by rememberSaveable { mutableIntStateOf(0) }
    val enemies = remember(meta, chosen) { chosen.mapNotNull { meta?.get(it)?.hero } }

    BackHandler(enabled = picking && chosen.isNotEmpty()) { picking = false }
    Column(Modifier.fillMaxSize().background(Palette.Night).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Counter items", style = Type.Title, color = Palette.Moonlight, modifier = Modifier.weight(1f).semantics { heading() })
            if (chosen.isNotEmpty()) {
                NewMatchButton {
                    chosen = emptyList()
                    picking = true
                    match++
                }
            }
            LanguageButton(preferences::setLanguage)
        }
        EnemySlots(enemies, onRemove = { id -> chosen = chosen - id; if (chosen.isEmpty()) picking = true }, onAdd = { picking = true })
        if (meta == null) {
            // The Heroes tab is downloading the same data, so this waits for it or tries once more.
            Downloaded({ repository.refresh(preferences.rank, force = false) }) { Waiting() }
        } else if (picking) {
            // The most picked heroes first: they are the likeliest enemies.
            val heroes = remember(meta) { meta?.standings.orEmpty().sortedByDescending { it.rates.pick }.map { it.hero } }
            key(match) {
                Picker(heroes, chosen, onDone = { picking = false }) { id ->
                    if (id in chosen) chosen = chosen - id
                    else if (chosen.size < Counters.MAX_ENEMIES) {
                        chosen = chosen + id
                        if (chosen.size == Counters.MAX_ENEMIES) picking = false
                    }
                }
            }
        } else {
            Downloaded({ repository.counters() to repository.armory() }) { (counters, armory) ->
                Results(enemies, role, counters, armory, preferences::setRole)
            }
        }
    }
}

@Composable
private fun NewMatchButton(onClick: () -> Unit) {
    Box(
        Modifier.clip(PortraitShape)
            .clickable(onClickLabel = tr("Remove all enemies", "সব enemy বাদ দাও"), role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(tr("New match", "নতুন ম্যাচ"), style = Type.Label, color = Palette.Sunrise, maxLines = 1) }
}

@Composable
private fun EnemySlots(enemies: List<Hero>, onRemove: (Int) -> Unit, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(Counters.MAX_ENEMIES) { index ->
            val hero = enemies.getOrNull(index)
            val label = if (hero == null) tr("Add an enemy", "Enemy যোগ করো") else tr("Remove ${hero.name}", "${hero.name}-কে বাদ দাও")
            Column(
                Modifier.weight(1f).clip(PortraitShape)
                    .clickable(onClickLabel = label, role = Role.Button) { if (hero == null) onAdd() else onRemove(hero.id) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (hero == null) {
                    Box(Modifier.size(56.dp).border(1.5.dp, Palette.Line, PortraitShape), contentAlignment = Alignment.Center) {
                        Text("+", style = Type.Title, color = Palette.Haze)
                    }
                } else Portrait(hero, 56.dp)
                Text(
                    hero?.name.orEmpty(), style = Type.Small, color = Palette.Moonlight,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.Picker(heroes: List<Hero>, chosen: List<Int>, onDone: () -> Unit, onHero: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(heroes, query) { heroes.filter { it.name.contains(query.trim(), ignoreCase = true) } }
    Text(
        tr("Tap the enemy heroes, up to five.", "Enemy কাদের নিয়েছে, tap করে দাও। পাঁচজন পর্যন্ত।"),
        style = Type.Small, color = Palette.Haze, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
    )
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(PortraitShape).background(Palette.Raised).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AppIcon(R.drawable.ic_search, null, Palette.Haze, 20.dp)
        SearchField({ query = it }, Modifier.weight(1f).padding(vertical = 13.dp), autoFocus = false, style = Type.Text)
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(68.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier.weight(1f),
    ) {
        items(shown, key = { it.id }) { hero ->
            val selected = hero.id in chosen
            Column(
                Modifier.clip(PortraitShape).selectable(selected, role = Role.Checkbox) { onHero(hero.id) }.padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Portrait(hero, 56.dp, Modifier.border(3.dp, if (selected) Palette.Sunrise else Color.Transparent, PortraitShape))
                Text(
                    hero.name, style = Type.Small, color = if (selected) Palette.Sunrise else Palette.Moonlight,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    if (chosen.isNotEmpty()) {
        Button(onDone, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).heightIn(min = 50.dp), shape = PortraitShape) {
            Text(tr("Show items", "Item দেখাও"), style = Type.Label)
        }
    }
}

@Composable
private fun Results(enemies: List<Hero>, role: PlayRole, counters: Counters, armory: Armory, onRole: (PlayRole) -> Unit) {
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    val items = remember(enemies, role, counters) { counters.against(enemies, role) }
    val unknown = enemies.filterNot(counters::knows)
    Text(tr("You play", "তুমি খেলছ"), style = Type.Small, color = Palette.Haze, modifier = Modifier.padding(start = 16.dp, top = 10.dp))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp).selectableGroup()) {
        PlayRole.entries.forEach { LaneTab(it.label, it == role) { onRole(it) } }
    }
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), modifier = Modifier.fillMaxSize()) {
        item("title") {
            Text(
                tr("Buy against this team", "এই team-এর বিরুদ্ধে যা কিনবে"), style = sectionStyle, color = Palette.Moonlight,
                modifier = Modifier.padding(top = 14.dp).semantics { heading() },
            )
            Text(
                tr(
                    "Most useful first. Pick one or two, and keep your hero's main items. BangBangBuddy's advice, not official.",
                    "সবচেয়ে কাজের item আগে। এখান থেকে এক-দুইটা নাও, বাকিটা তোমার hero-র নিজের build। এটা BangBangBuddy-এর tip, official না।",
                ),
                style = Type.Small, color = Palette.Haze,
            )
            if (role == PlayRole.ASSASSIN) {
                Text(
                    tr("For a magic assassin such as Gusion, choose Mage.", "Gusion-এর মতো magic assassin হলে Mage বেছে নাও।"),
                    style = Type.Small, color = Palette.Sunrise,
                )
            }
        }
        items(items, key = { it.itemId }) { CounterRow(it, armory) { id -> open = id } }
        if (items.isEmpty()) item("none") {
            Text(
                tr("No special item needed. Buy your hero's usual build.", "আলাদা কিছু লাগবে না। তোমার hero-র নিয়মিত build-ই কেনো।"),
                style = Type.Text, color = Palette.Moonlight, modifier = Modifier.padding(top = 16.dp),
            )
        }
        if (unknown.isNotEmpty()) item("unknown") {
            val names = unknown.joinToString { it.name }
            Text(
                tr("No advice for $names yet.", "$names-এর জন্য এখনো কোনো tip নেই।"),
                style = Type.Small, color = Palette.Haze, modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
    open?.let { id -> ItemSheet(armory, id, { open = it }, { open = null }) }
}

@Composable
private fun CounterRow(counter: CounterItem, armory: Armory, onItem: (Int) -> Unit) {
    val item = armory.item(counter.itemId) ?: return
    val language = LocalLanguage.current
    val does = counter.does.say(language)
    Row(
        Modifier.fillMaxWidth().clip(PortraitShape).clickable { onItem(item.id) }.padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RoundIcon(item.iconUrl, 52.dp)
        Column(Modifier.weight(1f)) {
            Text(item.name, style = Type.Name, color = Palette.Moonlight)
            Text(remember(does) { skillText(does) }, style = Type.Text, color = Palette.Moonlight)
            counter.reasons.forEach { reason ->
                Text(
                    "${reason.threat.say(language)}: ${reason.enemies.joinToString { it.name }}",
                    style = Type.Small, color = Palette.Haze,
                )
            }
        }
    }
}
