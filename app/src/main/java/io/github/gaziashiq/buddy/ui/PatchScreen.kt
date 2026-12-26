package io.github.gaziashiq.buddy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.HeroStanding
import io.github.gaziashiq.buddy.data.Patch
import io.github.gaziashiq.buddy.data.PatchChange
import io.github.gaziashiq.buddy.data.RankMeta
import io.github.gaziashiq.buddy.data.Shift
import io.github.gaziashiq.buddy.data.byHero

private val Shift.color get() = when (this) {
    Shift.NEW -> Palette.Sunrise
    Shift.BUFF -> Palette.Up
    Shift.NERF -> Palette.Down
    Shift.ADJUST -> Palette.Haze
}

private val Shift.label
    @Composable get() = when (this) {
        Shift.NEW -> tr("New hero", "নতুন hero")
        Shift.BUFF -> tr("Buffed", "Buff পেয়েছে")
        Shift.NERF -> tr("Nerfed", "Nerf হয়েছে")
        Shift.ADJUST -> tr("Adjusted", "একটু বদলেছে")
    }

/** One line that opens the patch summary. It stands out until the player has opened it. */
@Composable
fun PatchRow(patches: List<Patch>, mine: List<String>, seen: Boolean, onOpen: () -> Unit) {
    val newest = patches.firstOrNull() ?: return
    val changed = remember(patches) { patches.byHero().keys }
    val own = mine.filter { it in changed }
    Row(
        Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(PortraitShape).background(Palette.Raised)
            .clickable(onClick = onOpen).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (seen) tr("Patch ${newest.version}", "Patch ${newest.version}")
                else tr("New patch ${newest.version}", "নতুন patch ${newest.version}"),
                style = Type.Label, color = if (seen) Palette.Moonlight else Palette.Sunrise,
            )
            Text(
                when (own.size) {
                    0 -> tr("${changed.size} heroes changed lately", "নতুন patch-এ ${changed.size} জন hero বদলেছে")
                    1 -> tr("Your ${own[0]} changed", "তোমার ${own[0]} বদলেছে")
                    2 -> tr("Your ${own[0]} and ${own[1]} changed", "তোমার ${own[0]} আর ${own[1]} বদলেছে")
                    else -> tr("${own.size} of your heroes changed", "তোমার ${own.size} জন hero বদলেছে")
                },
                style = Type.Small, color = Palette.Haze, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        Box(Modifier.rotate(180f)) { AppIcon(R.drawable.ic_back, null, Palette.Haze, 20.dp) }
    }
}

/** What the recent patches changed: the player's heroes, then the game, then everyone else. */
@Composable
fun PatchScreen(patches: List<Patch>, meta: RankMeta?, starred: Set<Int>, onBack: () -> Unit, onHeroClick: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().background(Palette.Night).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { AppIcon(R.drawable.ic_back, tr("Back", "ফিরে যাও")) }
            Text(
                tr("What changed", "কী বদলেছে"), style = sectionStyle, color = Palette.Moonlight,
                modifier = Modifier.padding(start = 4.dp).semantics { heading() },
            )
        }
        if (meta == null || patches.isEmpty()) return@Column Waiting()
        val changes = remember(patches) { patches.byHero() }
        val heroes = remember(changes, meta) { meta.standings.filter { it.hero.name in changes } }
        val mine = heroes.filter { it.hero.id in starred }
        val note = tr(
            "The number is the win rate at ${meta.rank.label} this week, and its change against the last month.",
            "সংখ্যাটা ${meta.rank.label}-এ এই সপ্তাহের win rate, নিচে গত এক মাসের তুলনায় বদল।",
        )
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp, end = 20.dp,
                bottom = 32.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            item("patches") {
                Text(
                    patches.reversed().joinToString(tr(" and ", " আর ")) { "Patch ${it.version} (${day(it.date)})" } + ". " + note,
                    style = Type.Small, color = Palette.Haze,
                )
            }
            if (mine.isNotEmpty()) {
                item("mine") { PatchHeading(tr("Your heroes", "তোমার hero")) }
                changed(mine, changes, showShift = true, onHeroClick)
            }
            val game = patches.flatMap { it.game }
            if (game.isNotEmpty()) {
                item("game") { PatchHeading(tr("How the game changed", "Game-এ যা বদলেছে")) }
                items(game) {
                    Text(
                        lessonText(it.say(LocalLanguage.current)), style = Type.Text, color = Palette.Moonlight,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
            }
            for (shift in Shift.entries) {
                val group = heroes.filter { it !in mine && changes.getValue(it.hero.name).first().shift == shift }
                if (group.isEmpty()) continue
                item(shift.name) { PatchHeading(shift.label) }
                changed(group, changes, showShift = false, onHeroClick)
            }
        }
    }
}

private fun LazyListScope.changed(
    heroes: List<HeroStanding>,
    changes: Map<String, List<PatchChange>>,
    showShift: Boolean,
    onHeroClick: (Int) -> Unit,
) = items(heroes, key = { it.hero.id }, contentType = { "hero" }) {
    ChangedHero(it, changes.getValue(it.hero.name), showShift) { onHeroClick(it.hero.id) }
}

@Composable
private fun PatchHeading(text: String) = Text(
    text, style = sectionStyle, color = Palette.Moonlight,
    modifier = Modifier.padding(top = 26.dp, bottom = 6.dp).semantics { heading() },
)

@Composable
private fun ChangedHero(standing: HeroStanding, changes: List<PatchChange>, showShift: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(PortraitShape).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Portrait(standing.hero, 52.dp)
        Column(Modifier.weight(1f)) {
            Text(standing.hero.name, style = Type.Name, color = Palette.Moonlight, maxLines = 1, overflow = TextOverflow.Ellipsis)
            PatchChanges(changes, showShift || changes.size > 1)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(percent(standing.rates.win), style = Type.Figure, color = Palette.Moonlight)
            standing.momentum?.let { Change(it) }
        }
    }
}

/** A hero's changes, newest first. [label] adds what kind of change it was and in which patch. */
@Composable
fun PatchChanges(changes: List<PatchChange>, label: Boolean) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    changes.forEach {
        Column {
            if (label) Text("${it.shift.label}, ${it.version}", style = Type.Small, color = it.shift.color)
            Text(skillText(it.text.say(LocalLanguage.current)), style = Type.Text, color = Palette.Moonlight)
        }
    }
}
