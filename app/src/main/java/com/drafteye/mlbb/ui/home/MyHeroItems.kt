package com.drafteye.mlbb.ui.home

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import com.drafteye.mlbb.R
import com.drafteye.mlbb.data.Ban
import com.drafteye.mlbb.data.HeroStanding
import com.drafteye.mlbb.data.Lane
import com.drafteye.mlbb.data.MyHero
import com.drafteye.mlbb.data.PairEffect
import com.drafteye.mlbb.data.RankMeta
import com.drafteye.mlbb.ui.AppIcon
import com.drafteye.mlbb.ui.Change
import com.drafteye.mlbb.ui.Palette
import com.drafteye.mlbb.ui.Portrait
import com.drafteye.mlbb.ui.PortraitShape
import com.drafteye.mlbb.ui.Type
import com.drafteye.mlbb.ui.difficulty
import com.drafteye.mlbb.ui.isMoving
import com.drafteye.mlbb.ui.percent
import com.drafteye.mlbb.ui.trend

private val CardShape = RoundedCornerShape(topStart = 28.dp, topEnd = 6.dp, bottomEnd = 28.dp, bottomStart = 6.dp)
private val ArtScrim = Brush.verticalGradient(0.25f to Color.Transparent, 1f to Palette.Raised)

@Composable
fun MineIntro() {
    Text(
        "Star the heroes you play to see who to ban, who to avoid and what to pick instead. " +
            "Start with these strong heroes who are usually open, or open any hero and tap the star.",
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
        Text(text, style = Type.Section, color = Palette.Moonlight, modifier = Modifier.weight(1f).semantics { heading() })
        if (onMoveUp != null) IconButton(onMoveUp) { AppIcon(R.drawable.ic_move_up, "Move $text up", Palette.Haze) }
    }
}

@Composable
fun BestBans(bans: List<Ban>, starred: Int, onHeroClick: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(CardShape).background(Palette.Raised).padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text("Best bans for you", style = Type.Section, color = Palette.Sunrise, modifier = Modifier.semantics { heading() })
        Text("How many of your $starred heroes they hurt", style = Type.Small, color = Palette.Haze)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            bans.forEach { ban ->
                Column(
                    Modifier.weight(1f).clip(PortraitShape).clickable { onHeroClick(ban.hero.id) }.padding(vertical = 4.dp)
                        .semantics(mergeDescendants = true) {},
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Portrait(ban.hero, 56.dp)
                        Text(ban.hurts.toString(), style = Type.FigureLarge, color = Palette.Moonlight)
                    }
                    Text(
                        ban.hero.name,
                        style = Type.Label,
                        color = Palette.Moonlight,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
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
            .clickable(onClickLabel = "Show bans and backups", onClick = onToggle)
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
                    Text(trend(it), style = Type.Small, color = if (it < 0) Palette.Down else Palette.Up, maxLines = 1)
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
                Text("Struggles against", style = Type.Label, color = Palette.Haze)
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    mine.threats.forEach { Threat(it, meta, onHeroClick, Modifier.weight(1f)) }
                }
            }
            Text(
                if (mine.backup != null) "Pick instead" else "No backup yet. One to learn:",
                style = Type.Label,
                color = Palette.Haze,
                modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
            )
            mine.backup?.let { InsteadRow(it, "If ${standing.hero.name} is banned", null, onHeroClick) }
            mine.answers.forEach { answer ->
                val threat = meta[answer.threatId]?.hero ?: return@forEach
                InsteadRow(answer.pick, "Against ${threat.name}", answer.change, onHeroClick)
            }
            mine.suggestion?.let { SuggestionRow(it, null, onStar, onHeroClick) }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                CardAction("Open hero page") { onHeroClick(standing.hero.id) }
                CardAction("Remove star", onRemove)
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
    Box(Modifier.fillMaxWidth().heightIn(min = 156.dp).clickable(onClickLabel = "Close", onClick = onClose)) {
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
                val alsoIn = hero.lanes.drop(1).joinToString("") { ", also ${it.officialTitle}" }
                Text("${standing.tier.name} tier$alsoIn", style = Type.Label, color = Palette.tier(standing.tier))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(percent(standing.rates.win), style = Type.Title, color = Palette.Moonlight)
                standing.momentum?.let {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(trend(it), style = Type.Label, color = Palette.Moonlight)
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

@Composable
private fun InsteadRow(pick: HeroStanding, whenText: String, change: Double?, onHeroClick: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(PortraitShape).clickable { onHeroClick(pick.hero.id) }.heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Portrait(pick.hero, 40.dp)
        Column(Modifier.weight(1f)) {
            Text(pick.hero.name, style = Type.Name, color = Palette.Moonlight, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(whenText, style = Type.Small, color = Palette.Haze)
        }
        if (change != null) Change(change, Type.Figure)
        else Text(percent(pick.rates.win), style = Type.Figure, color = Palette.Moonlight)
    }
}

/** [lane] is named when the row stands for an open lane. */
@Composable
fun SuggestionRow(standing: HeroStanding, lane: Lane?, onStar: (Int) -> Unit, onHeroClick: (Int) -> Unit) {
    val hero = standing.hero
    Row(
        Modifier.fillMaxWidth().clip(PortraitShape).clickable { onHeroClick(hero.id) }.heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Portrait(hero, 52.dp)
        Column(Modifier.weight(1f)) {
            Text(hero.name, style = Type.Name, color = Palette.Moonlight, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val effort = difficulty(hero.abilities.difficulty)
            Text(if (lane == null) effort else "${lane.label}. $effort", style = Type.Small, color = Palette.Haze)
        }
        Text(percent(standing.rates.win), style = Type.Figure, color = Palette.Moonlight)
        IconButton({ onStar(hero.id) }) {
            AppIcon(R.drawable.ic_star_outline, "Add ${hero.name} to My heroes", Palette.Sunrise)
        }
    }
}
