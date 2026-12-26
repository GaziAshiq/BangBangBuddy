package io.github.gaziashiq.buddy.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.gaziashiq.buddy.data.Advice
import io.github.gaziashiq.buddy.data.Ban
import io.github.gaziashiq.buddy.data.Hero
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.PairEffect
import io.github.gaziashiq.buddy.data.RankMeta
import io.github.gaziashiq.buddy.ui.Change
import io.github.gaziashiq.buddy.ui.InsteadRow
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Portrait
import io.github.gaziashiq.buddy.ui.PortraitShape
import io.github.gaziashiq.buddy.ui.SuggestionRow
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.adviceUnless
import io.github.gaziashiq.buddy.ui.oftenBanned
import io.github.gaziashiq.buddy.ui.items.ItemSheet
import io.github.gaziashiq.buddy.ui.items.ItemTile
import io.github.gaziashiq.buddy.ui.popularity
import io.github.gaziashiq.buddy.ui.skillText
import io.github.gaziashiq.buddy.ui.tr

internal fun LazyListScope.matchupsPage(
    state: DetailState,
    language: Language,
    onStar: (Int) -> Unit,
    onHeroClick: (Int) -> Unit,
) {
    val name = state.standing.hero.name
    val learning = state.learning
    val guide = learning?.guide
    val together = learning?.together
    /** Official advice, left out when this week's numbers say the opposite. */
    fun tip(against: List<PairEffect>, advice: Advice?): String? =
        advice?.let { adviceUnless(against, it, state.meta) }?.let { learning?.say(it, language) }
    val worst = state.standing.pairs.worst.filter { it.change < 0 }
    val best = state.standing.pairs.best.filter { it.change > 0 }
    val facing = language.say(
        "Change in $name\u2019s win rate, in points, when facing them.",
        "এদের বিরুদ্ধে খেললে $name-এর win rate কত point বদলায়।",
    )
    if (state.bans.isNotEmpty()) {
        item("bans") {
            Section(
                language.say("Best bans", "যাদের ban করবে"),
                language.say(
                    "Enemies who hurt $name and are picked often enough to matter.",
                    "যারা $name-কে ভোগায়, আবার প্রায়ই pick-ও হয়।",
                ),
            ) {
                Column { state.bans.forEach { BanRow(it, onHeroClick) } }
            }
        }
    }
    pairSection(
        "weak", language.say("Avoid against", "এদের সামনে নিও না"), facing,
        tip(best, guide?.weak), worst, state.meta, onHeroClick,
    )
    state.gear?.takeIf { it.counters.knows(state.standing.hero) }?.let { gear ->
        item("counter-items") { ItemsAgainst(state.standing.hero, gear) }
    }
    item("instead") { PickInstead(state, onStar, onHeroClick) }
    pairSection(
        "strong", language.say("Pick into", "এদের সামনে নাও"), facing,
        tip(worst, guide?.strong), best, state.meta, onHeroClick,
    )
    if (guide != null && together != null) {
        pairSection(
            "partners", language.say("Play with", "এদের সাথে ভালো জমে"),
            language.say(
                "Change in $name\u2019s win rate, in points, on the same team.",
                "এরা একই টিমে থাকলে $name-এর win rate কত point বদলায়।",
            ),
            tip(together.worst.filter { it.change < 0 }, guide.partners),
            together.best.filter { it.change > 0 }, state.meta, onHeroClick,
        )
    }
}

@Composable
private fun BanRow(ban: Ban, onHeroClick: (Int) -> Unit) {
    val enemy = ban.enemy
    Row(
        Modifier.fillMaxWidth().clip(PortraitShape).clickable { onHeroClick(enemy.hero.id) }
            .heightIn(min = 60.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Portrait(enemy.hero, 48.dp)
        Column(Modifier.weight(1f)) {
            Text(enemy.hero.name, style = Type.Name, color = Palette.Moonlight)
            Text(tr(
                    "Picks: ${popularity(enemy.rates.pick).lowercase()}",
                    "Pick: ${popularity(enemy.rates.pick, Language.BANGLA)}",
                ), style = Type.Small, color = Palette.Haze)
        }
        oftenBanned(enemy, LocalLanguage.current)?.let { Text(it, style = Type.Label, color = Palette.Haze) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemsAgainst(hero: Hero, gear: Gear) {
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    val groups = remember(gear, hero) { gear.counters.against(hero) }
    if (groups.isEmpty()) return
    Section(
        tr("Items against ${hero.name}", "${hero.name}-এর বিরুদ্ধে item"),
        tr("Buy the one that fits your role. BangBangBuddy's advice, not official.", "তোমার role-এর সাথে যেটা যায়, সেটা কেনো। এটা BangBangBuddy-এর tip, official না।"),
    ) {
        Column {
            groups.forEach { (threat, items) ->
                Text(threat.say(LocalLanguage.current), style = Type.Label, color = Palette.Sunrise, modifier = Modifier.padding(top = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.mapNotNull(gear.armory::item).forEach { ItemTile(it, 48.dp, { id -> open = id }, Modifier.width(80.dp)) }
                }
            }
        }
    }
    open?.let { id -> ItemSheet(gear.armory, id, { open = it }, { open = null }) }
}

/** The same advice as the card in My heroes, for any hero. */
@Composable
private fun PickInstead(state: DetailState, onStar: (Int) -> Unit, onHeroClick: (Int) -> Unit) {
    val plan = state.plan
    val hero = state.standing.hero
    val lane = hero.lanes.first().label
    Section(
        tr("Pick instead", "তার বদলে নাও"),
        if (plan.backup != null) tr("From your starred $lane heroes.", "তোমার star দেওয়া $lane hero থেকেই।")
        else tr("You have no other $lane hero starred. One to learn:", "আর কোনো $lane hero-তে star দাওনি। একে শিখে রাখো:"),
    ) {
        Column {
            plan.backup?.let { InsteadRow(it, tr("If ${hero.name} is banned", "${hero.name} ban হলে"), null, onHeroClick) }
            plan.answers.forEach { answer ->
                val threat = state.meta[answer.threatId]?.hero ?: return@forEach
                InsteadRow(answer.pick, tr("Against ${threat.name}", "${threat.name}-এর বিরুদ্ধে"), answer.change, onHeroClick)
            }
            plan.suggestion?.let { SuggestionRow(it, null, onStar, onHeroClick) }
        }
    }
}

private fun LazyListScope.pairSection(
    key: String,
    title: String,
    note: String,
    advice: String?,
    pairs: List<PairEffect>,
    meta: RankMeta,
    onHeroClick: (Int) -> Unit,
) {
    item(key) {
        Section(title, note) {
            Column {
                pairs.forEach { PairRow(it, meta, onHeroClick) }
                if (pairs.isEmpty()) Text(tr("No clear result this week.", "এই সপ্তাহের data-তে তেমন কিছু বোঝা যাচ্ছে না।"), style = Type.Text, color = Palette.Haze)
                if (!advice.isNullOrBlank()) {
                    Text(remember(advice) { skillText(advice) }, style = Type.Text, color = Palette.Moonlight, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }
    }
}

@Composable
private fun PairRow(pair: PairEffect, meta: RankMeta, onHeroClick: (Int) -> Unit) {
    val hero = meta[pair.heroId]?.hero ?: return
    Row(
        Modifier.fillMaxWidth().clip(PortraitShape).clickable { onHeroClick(hero.id) }
            .heightIn(min = 60.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Portrait(hero, 48.dp)
        Text(hero.name, style = Type.Name, color = Palette.Moonlight, modifier = Modifier.weight(1f))
        Change(pair.change, Type.Figure)
    }
}
