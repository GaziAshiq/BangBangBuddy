package io.github.gaziashiq.buddy.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.gaziashiq.buddy.data.HeroStanding
import io.github.gaziashiq.buddy.data.Lane
import io.github.gaziashiq.buddy.ui.Change
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Portrait
import io.github.gaziashiq.buddy.ui.PortraitShape
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.lanes
import io.github.gaziashiq.buddy.ui.percent
import io.github.gaziashiq.buddy.ui.playedAs
import io.github.gaziashiq.buddy.ui.reason
import io.github.gaziashiq.buddy.ui.tr

private val TopScrim = Brush.verticalGradient(0.4f to Color.Transparent, 1f to Palette.Night.copy(alpha = 0.96f))
private val TileScrim = Brush.verticalGradient(0.5f to Color.Transparent, 1f to Palette.Night.copy(alpha = 0.94f))
private val TopShape = RoundedCornerShape(topStart = 36.dp, topEnd = 8.dp, bottomEnd = 36.dp, bottomStart = 8.dp)

/** Official art is square with the face in the upper half. */
private val FaceFirst = Alignment.TopCenter

@Composable
fun TopPick(standing: HeroStanding, lane: Lane?, onClick: (Int) -> Unit) {
    val hero = standing.hero
    Box(
        Modifier.fillMaxWidth().aspectRatio(1.08f).clip(TopShape).background(Palette.Raised)
            .clickable { onClick(hero.id) },
    ) {
        AsyncImage(hero.artUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = FaceFirst)
        Box(Modifier.fillMaxSize().background(TopScrim))
        Row(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (lane == null) tr("Best pick right now", "এখন সেরা pick")
                    else tr("Best ${lane.label} pick right now", "${lane.label}-এর জন্য এখন সেরা pick"),
                    style = Type.Label,
                    color = Palette.Sunrise,
                )
                Text(hero.name, style = Type.Hero, color = Palette.Moonlight, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(reason(standing, LocalLanguage.current) ?: playedAs(hero, LocalLanguage.current), style = Type.Text, color = Palette.Moonlight)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(percent(standing.rates.win), style = Type.FigureLarge, color = Palette.Moonlight)
                Text("win rate", style = Type.Small, color = Palette.Haze)
            }
        }
    }
}

@Composable
fun HeroTile(standing: HeroStanding, large: Boolean, onClick: (Int) -> Unit) {
    val hero = standing.hero
    Box(
        Modifier.padding(bottom = 8.dp).fillMaxWidth().height(if (large) 172.dp else 124.dp).clip(PortraitShape).background(Palette.Raised)
            .clickable { onClick(hero.id) },
    ) {
        AsyncImage(hero.artUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(TileScrim))
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = if (large) 10.dp else 7.dp, vertical = 7.dp)) {
            Text(
                hero.name,
                style = Type.Name,
                color = Palette.Moonlight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(percent(standing.rates.win), style = Type.Small, color = Palette.tier(standing.tier))
        }
    }
}

@Composable
fun HeroRow(standing: HeroStanding, sort: Sort, place: Int?, onClick: (Int) -> Unit) {
    val hero = standing.hero
    Row(
        Modifier.fillMaxWidth().clip(PortraitShape).clickable { onClick(hero.id) }
            .heightIn(min = 68.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (place != null) {
            Text(
                place.toString(),
                style = Type.Figure,
                color = Palette.Haze,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(min = 28.dp),
            )
        }
        Portrait(hero, 56.dp)
        Column(Modifier.weight(1f)) {
            Text(hero.name, style = Type.Name, color = Palette.Moonlight, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (sort == Sort.RISING) "${percent(standing.rates.win)} win rate" else reason(standing, LocalLanguage.current) ?: lanes(hero, LocalLanguage.current),
                style = Type.Small,
                color = Palette.Haze,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when (sort) {
            Sort.TIER, Sort.WIN -> Figure(percent(standing.rates.win))
            Sort.PICK -> Figure("%.2f%%".format(java.util.Locale.ENGLISH, standing.rates.pick))
            Sort.BAN -> Figure(percent(standing.rates.ban))
            Sort.RISING -> standing.momentum?.let { Change(it, Type.Figure) }
        }
    }
}

@Composable
private fun Figure(text: String) = Text(text, style = Type.Figure, color = Palette.Moonlight)
