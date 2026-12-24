package io.github.gaziashiq.buddy.ui.detail

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Armory
import io.github.gaziashiq.buddy.data.Build
import io.github.gaziashiq.buddy.data.Lane
import io.github.gaziashiq.buddy.data.Perk
import io.github.gaziashiq.buddy.data.RARE_SETUP
import io.github.gaziashiq.buddy.data.Setup
import io.github.gaziashiq.buddy.ui.AppIcon
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.home.LaneTab
import io.github.gaziashiq.buddy.ui.items.Effects
import io.github.gaziashiq.buddy.ui.items.ItemSheet
import io.github.gaziashiq.buddy.ui.items.ItemTile
import io.github.gaziashiq.buddy.ui.items.RoundIcon
import io.github.gaziashiq.buddy.ui.percent
import io.github.gaziashiq.buddy.ui.rankPhrase
import io.github.gaziashiq.buddy.ui.tr

private val CardShape = RoundedCornerShape(topStart = 24.dp, topEnd = 6.dp, bottomEnd = 24.dp, bottomStart = 6.dp)

internal fun LazyListScope.buildPage(state: DetailState, onRetryTexts: () -> Unit, onRetryBuilds: () -> Unit) {
    val gear = state.gear
    val builds = gear?.builds
    when {
        gear == null -> item("waiting") { WaitOrRetry(state.failed.texts, onRetryTexts) }
        builds == null -> item("waiting") { WaitOrRetry(state.failed.builds, onRetryBuilds) }
        else -> item("builds") { Builds(state, gear, builds) }
    }
}

@Composable
private fun Builds(state: DetailState, gear: Gear, builds: Map<Lane, List<Build>>) {
    val lanes = state.standing.hero.lanes.filter { !builds[it].isNullOrEmpty() }
    var chosen by rememberSaveable { mutableStateOf(gear.lane) }
    val lane = chosen?.takeIf { it in lanes } ?: lanes.firstOrNull()
    var openItem by rememberSaveable { mutableStateOf<Int?>(null) }
    val rank = state.meta.rank
    val where = rankPhrase(rank.buildRank, LocalLanguage.current)
    Section(
        tr("Most used core items", "সবচেয়ে বেশি ব্যবহার করা core item"),
        tr(
            "What players buy $where. Boots are not in this data, so choose a pair that fits the enemy. " +
                "Compare win rates between builds only: players who finish these items are often already winning.",
            "Player-রা $where যা কেনে। এই data-তে boots নেই, তাই enemy দেখে boots বেছে নাও। " +
                "Win rate শুধু এক build-এর সাথে আরেক build-এর তুলনা করো: যারা এই item-গুলো শেষ করতে পারে, তারা প্রায়ই আগে থেকেই জিতছে।",
        ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (rank.buildRank != rank) {
                Text(
                    tr(
                        "These are ${rank.buildRank.label} builds. There are none for ${rank.label} in the app.",
                        "এগুলো ${rank.buildRank.label}-এর build। App-এ ${rank.label}-এর আলাদা build নেই।",
                    ),
                    style = Type.Text, color = Palette.Sunrise,
                )
            }
            if (lanes.size > 1) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup()) {
                    lanes.forEach { LaneTab(it.label, it == lane) { chosen = it } }
                }
            }
            builds[lane].orEmpty().forEach { BuildCard(it, gear.armory) { id -> openItem = id } }
            if (lanes.isEmpty()) {
                Text(tr("No builds for this hero yet.", "এই hero-র জন্য এখনো কোনো build নেই।"), style = Type.Text, color = Palette.Haze)
            }
        }
    }
    openItem?.let { id -> ItemSheet(gear.armory, id, { openItem = it }, { openItem = null }) }
}

@Composable
private fun BuildCard(build: Build, armory: Armory, onItem: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(CardShape).background(Palette.Raised).padding(vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            build.itemIds.mapNotNull(armory::item).forEach { ItemTile(it, 56.dp, onItem, Modifier.weight(1f)) }
        }
        build.setups.forEach { SetupRow(it, armory) }
    }
}

/** A spell and emblem choice for the items above. Opens to explain both. */
@Composable
private fun SetupRow(setup: Setup, armory: Armory) {
    var open by rememberSaveable(setup.spellId, setup.emblem, setup.talentIds.toString()) { mutableStateOf(false) }
    val spell = armory.spell(setup.spellId)
    val talents = setup.talentIds.mapNotNull(armory::talent)
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            Modifier.fillMaxWidth()
                .clickable(onClickLabel = tr("Explain spell and emblem", "Spell আর emblem বুঝে নাও")) { open = !open }
                .heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (spell != null) RoundIcon(spell.iconUrl, 40.dp)
            Column(Modifier.weight(1f)) {
                Text(spell?.name.orEmpty(), style = Type.Name, color = Palette.Moonlight, maxLines = 1)
                val used = percent(setup.pick)
                Text(
                    tr("${emblem(setup.emblem)}\n$used use it", "${emblem(setup.emblem)}\n$used ব্যবহার করে"),
                    style = Type.Small, color = Palette.Haze,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(percent(setup.win), style = Type.Figure, color = Palette.Moonlight)
                // Two setups can differ only in their talents.
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { talents.forEach { RoundIcon(it.iconUrl, 20.dp) } }
            }
            AppIcon(if (open) R.drawable.ic_up else R.drawable.ic_down, null, Palette.Haze)
        }
        if (open) {
            Column(
                Modifier.padding(horizontal = 14.dp).padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (setup.pick < RARE_SETUP) {
                    Text(
                        tr(
                            "Few players use exactly this, so its win rate is less certain.",
                            "খুব কম player ঠিক এটা ব্যবহার করে, তাই এর win rate কম নির্ভরযোগ্য।",
                        ),
                        style = Type.Small, color = Palette.Sunrise,
                    )
                }
                if (spell != null) PerkText(spell, armory)
                talents.forEach { PerkText(it, armory) }
            }
        }
    }
}

/** The service calls the basic emblem, open to every role, "All". */
private fun emblem(name: String) = if (name == "All") "Common emblem" else "$name emblem"

@Composable
private fun PerkText(perk: Perk, armory: Armory) {
    val language = LocalLanguage.current
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RoundIcon(perk.iconUrl, 36.dp)
        Column(Modifier.weight(1f)) {
            Text(perk.name, style = Type.Name, color = Palette.Moonlight)
            Effects(perk.effects.map { armory.effect(it, language) })
        }
    }
}
