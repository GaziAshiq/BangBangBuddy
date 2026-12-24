package com.drafteye.mlbb.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.drafteye.mlbb.R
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

@Composable
fun MineHeading(text: String) {
    Text(
        text,
        style = Type.Section,
        color = Palette.Moonlight,
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 10.dp).semantics { heading() },
    )
}

@Composable
fun MyHeroCard(mine: MyHero, meta: RankMeta, onStar: (Int) -> Unit, onHeroClick: (Int) -> Unit) {
    val standing = mine.standing
    Column(Modifier.padding(bottom = 12.dp).fillMaxWidth().clip(CardShape).background(Palette.Raised)) {
        CardHeader(standing, onHeroClick)
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 14.dp)) {
            if (mine.threats.isNotEmpty()) {
                Text("Ban or avoid", style = Type.Label, color = Palette.Haze)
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
        }
    }
}

@Composable
private fun CardHeader(standing: HeroStanding, onHeroClick: (Int) -> Unit) {
    val hero = standing.hero
    Box(Modifier.fillMaxWidth().heightIn(min = 156.dp).clickable { onHeroClick(hero.id) }) {
        AsyncImage(
            hero.artUrl, null, Modifier.matchParentSize(),
            contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
        )
        Box(Modifier.matchParentSize().background(ArtScrim))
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
