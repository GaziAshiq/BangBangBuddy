package io.github.gaziashiq.buddy.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.HeroStanding
import io.github.gaziashiq.buddy.data.Lane

/** A replacement and when to use it. Shows [change], or the win rate when there is none. */
@Composable
fun InsteadRow(pick: HeroStanding, whenText: String, change: Double?, onHeroClick: (Int) -> Unit) {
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
            val effort = difficulty(hero.abilities.difficulty, LocalLanguage.current)
            Text(if (lane == null) effort else "${lane.label}: $effort", style = Type.Small, color = Palette.Haze)
        }
        Text(percent(standing.rates.win), style = Type.Figure, color = Palette.Moonlight)
        IconButton({ onStar(hero.id) }) {
            AppIcon(R.drawable.ic_star_outline, tr("Add ${hero.name} to My heroes", "${hero.name}-কে My heroes-এ যোগ করো"), Palette.Sunrise)
        }
    }
}
