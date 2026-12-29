package io.github.gaziashiq.buddy.ui.home

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Ban
import io.github.gaziashiq.buddy.data.HeroStanding
import io.github.gaziashiq.buddy.data.Lane
import io.github.gaziashiq.buddy.data.MyHero
import io.github.gaziashiq.buddy.data.PairEffect
import io.github.gaziashiq.buddy.data.RankMeta
import io.github.gaziashiq.buddy.ui.AppIcon
import io.github.gaziashiq.buddy.ui.Change
import io.github.gaziashiq.buddy.ui.InsteadRow
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Portrait
import io.github.gaziashiq.buddy.ui.PortraitShape
import io.github.gaziashiq.buddy.ui.SuggestionRow
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.isMoving
import io.github.gaziashiq.buddy.ui.oftenBanned
import io.github.gaziashiq.buddy.ui.percent
import io.github.gaziashiq.buddy.ui.sectionStyle
import io.github.gaziashiq.buddy.ui.tr
import io.github.gaziashiq.buddy.ui.trend

internal val CardShape = RoundedCornerShape(topStart = 28.dp, topEnd = 6.dp, bottomEnd = 28.dp, bottomStart = 6.dp)
private val ArtScrim = Brush.verticalGradient(0.25f to Color.Transparent, 1f to Palette.Raised)

@Composable
fun MineIntro() {
    Text(
        tr(
            "Star the heroes you play to see who to ban, who to avoid and what to pick instead. " +
                "Start with these strong heroes who are usually open, or open any hero and tap the star.",
            "যে hero-গুলো খেলো, সেগুলোতে star দাও। তাহলে কাকে ban করবে, কাকে এড়াবে আর কার বদলে কাকে নেবে, সব এখানে দেখবে। " +
                "এই strong hero-গুলো দিয়ে শুরু করতে পারো, অথবা যেকোনো hero খুলে star-এ tap করো।",
        ),
        style = Type.Text,
        color = Palette.Moonlight,
        modifier = Modifier.padding(bottom = 14.dp),
    )
}

/** [onMoveUp] is null for the first lane and for headings that are not lanes. */
@Composable
fun MineHeading(text: String, modifier: Modifier = Modifier, onMoveUp: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(top = 16.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = sectionStyle, color = Palette.Moonlight, modifier = Modifier.weight(1f).semantics { heading() })
        if (onMoveUp != null) IconButton(onMoveUp) { AppIcon(R.drawable.ic_move_up, tr("Move $text up", "$text উপরে নাও"), Palette.Haze) }
    }
}

/** [starred] is how many starred heroes mainly play [lane]; [lanes] are the ones to choose from. */
@Composable
fun BestBans(
    bans: List<Ban>,
    lane: Lane,
    lanes: List<Lane>,
    starred: Int,
    onLane: (Lane) -> Unit,
    onHeroClick: (Int) -> Unit,
) {
    Column(Modifier.fillMaxWidth().clip(CardShape).background(Palette.Raised).padding(vertical = 14.dp)) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(
                tr("Best bans when you play ${lane.label}", "${lane.label} খেললে যাদের ban করবে"),
                style = sectionStyle, color = Palette.Sunrise, modifier = Modifier.semantics { heading() },
            )
            Text(
                if (starred == 1) tr(
                    "Ordered by how much they hurt your ${lane.label} hero and how often they are picked.",
                    "যারা তোমার ${lane.label} hero-কে বেশি ভোগায় আর বেশি pick হয়, তারা আগে।",
                )
                else tr(
                    "Ordered by how much they hurt your heroes and how often they are picked. " +
                        "The number is how many of your $starred ${lane.label} heroes they hurt.",
                    "যারা তোমার hero-দের বেশি ভোগায় আর বেশি pick হয়, তারা আগে। " +
                        "পাশের সংখ্যা মানে তোমার $starred জন ${lane.label} hero-র কতজনকে ভোগায়।",
                ),
                style = Type.Small, color = Palette.Haze,
            )
        }
        if (lanes.size > 1) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp)
                    .padding(top = 6.dp).selectableGroup(),
            ) { lanes.forEach { LaneTab(it.label, it == lane) { onLane(it) } } }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            bans.forEach { ban -> BanTile(ban, showHurts = starred > 1, onHeroClick, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun BanTile(ban: Ban, showHurts: Boolean, onHeroClick: (Int) -> Unit, modifier: Modifier) {
    val hero = ban.enemy.hero
    Column(
        modifier.clip(PortraitShape).clickable { onHeroClick(hero.id) }.padding(vertical = 4.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Portrait(hero, 56.dp)
            if (showHurts) Text(ban.hurts.toString(), style = Type.FigureLarge, color = Palette.Moonlight)
        }
        Text(
            hero.name,
            style = Type.Label,
            color = Palette.Moonlight,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        oftenBanned(ban.enemy, LocalLanguage.current)?.let { Text(it, style = Type.Small, color = Palette.Haze) }
    }
}

/** One short row that opens into the full card. */
@Composable
fun MyHeroItem(
    mine: MyHero,
    meta: RankMeta,
    open: Boolean,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
    onStar: (Int) -> Unit,
    onHeroClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.animateContentSize()) {
        if (open) MyHeroCard(mine, meta, onToggle, onRemove, onStar, onHeroClick) else MyHeroRow(mine.standing, onToggle)
    }
}

@Composable
private fun MyHeroRow(standing: HeroStanding, onToggle: () -> Unit) {
    val hero = standing.hero
    Row(
        Modifier.fillMaxWidth().clip(PortraitShape)
            .clickable(onClickLabel = tr("Show bans and backups", "ban আর backup দেখাও"), onClick = onToggle)
            .heightIn(min = 64.dp).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Portrait(hero, 52.dp)
        Column(Modifier.weight(1f)) {
            Text(hero.name, style = Type.Name, color = Palette.Moonlight, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${standing.tier.name} tier", style = Type.Small, color = Palette.tier(standing.tier))
                // Steady is the usual case, so only a real move is worth the space.
                standing.momentum?.takeIf(::isMoving)?.let {
                    Text(trend(it, LocalLanguage.current), style = Type.Small, color = if (it < 0) Palette.Down else Palette.Up, maxLines = 1)
                }
            }
        }
        Text(percent(standing.rates.win), style = Type.Figure, color = Palette.Moonlight)
        AppIcon(R.drawable.ic_down, null, Palette.Haze)
    }
}

@Composable
private fun MyHeroCard(
    mine: MyHero,
    meta: RankMeta,
    onClose: () -> Unit,
    onRemove: () -> Unit,
    onStar: (Int) -> Unit,
    onHeroClick: (Int) -> Unit,
) {
    val standing = mine.standing
    Column(Modifier.padding(vertical = 6.dp).fillMaxWidth().clip(CardShape).background(Palette.Raised)) {
        CardHeader(standing, onClose)
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 14.dp)) {
            if (mine.threats.isNotEmpty()) {
                Text(tr("Struggles against", "যাদের সামনে ভোগে"), style = Type.Label, color = Palette.Haze)
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    mine.threats.forEach { Threat(it, meta, onHeroClick, Modifier.weight(1f)) }
                }
            }
            Text(
                if (mine.backup != null) tr("Pick instead", "তার বদলে নাও")
                else tr("No backup yet. One to learn:", "এখনো backup নেই। একে শিখে রাখো:"),
                style = Type.Label,
                color = Palette.Haze,
                modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
            )
            mine.backup?.let { InsteadRow(it, tr("If ${standing.hero.name} is banned", "${standing.hero.name} ban হলে"), null, onHeroClick) }
            mine.answers.forEach { answer ->
                val threat = meta[answer.threatId]?.hero ?: return@forEach
                InsteadRow(answer.pick, tr("Against ${threat.name}", "${threat.name}-এর বিরুদ্ধে"), answer.change, onHeroClick)
            }
            mine.suggestion?.let { SuggestionRow(it, null, onStar, onHeroClick) }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                CardAction(tr("Open hero page", "Hero page খোলো")) { onHeroClick(standing.hero.id) }
                CardAction(tr("Remove star", "Star সরাও"), onRemove)
            }
        }
    }
}

@Composable
private fun CardAction(text: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(PortraitShape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = Type.Label, color = Palette.Sunrise) }
}

@Composable
private fun CardHeader(standing: HeroStanding, onClose: () -> Unit) {
    val hero = standing.hero
    Box(Modifier.fillMaxWidth().heightIn(min = 156.dp).clickable(onClickLabel = tr("Close", "বন্ধ করো"), onClick = onClose)) {
        AsyncImage(
            hero.artUrl, null, Modifier.matchParentSize(),
            contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
        )
        Box(Modifier.matchParentSize().background(ArtScrim))
        Box(Modifier.align(Alignment.TopEnd).padding(10.dp).background(Palette.Night.copy(alpha = 0.6f), CircleShape).padding(6.dp)) {
            AppIcon(R.drawable.ic_up, null)
        }
        Row(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 16.dp).padding(top = 72.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                Text(hero.name, style = Type.Title, color = Palette.Moonlight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val alsoIn = hero.lanes.drop(1).map { tr(", also ${it.officialTitle}", ", ${it.officialTitle}-ও") }.joinToString("")
                Text("${standing.tier.name} tier$alsoIn", style = Type.Label, color = Palette.tier(standing.tier))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(percent(standing.rates.win), style = Type.Title, color = Palette.Moonlight)
                standing.momentum?.let {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(trend(it, LocalLanguage.current), style = Type.Label, color = Palette.Moonlight)
                        Change(it)
                    }
                }
            }
        }
    }
}

@Composable
private fun Threat(pair: PairEffect, meta: RankMeta, onHeroClick: (Int) -> Unit, modifier: Modifier) {
    val hero = meta[pair.heroId]?.hero ?: return
    Column(modifier.clip(PortraitShape).clickable { onHeroClick(hero.id) }.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Portrait(hero, 44.dp)
            Change(pair.change, Type.Figure)
        }
        Text(
            hero.name,
            style = Type.Small,
            color = Palette.Moonlight,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
