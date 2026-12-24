package com.drafteye.mlbb.ui.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.drafteye.mlbb.data.Hero
import com.drafteye.mlbb.data.Rank
import com.drafteye.mlbb.data.WindowRates
import com.drafteye.mlbb.ui.Palette
import com.drafteye.mlbb.ui.Type
import com.drafteye.mlbb.ui.difficulty
import com.drafteye.mlbb.ui.percent
import com.drafteye.mlbb.ui.popularity
import java.util.Locale
import kotlin.math.abs

internal fun LazyListScope.statsPage(state: DetailState) {
    val standing = state.standing
    item("rates") {
        Section("Week to ${state.dataDay}") {
            RateLine("Win rate", percent(standing.rates.win), "50% is even")
            RateLine("Pick rate", "%.2f%%".format(Locale.ENGLISH, standing.rates.pick), popularity(standing.rates.pick))
            RateLine("Ban rate", percent(standing.rates.ban), "Share of games")
        }
    }
    val windows = listOf(15, 7, 3, 1).mapNotNull { days -> standing.windows.firstOrNull { it.days == days } }
    if (windows.size > 1) {
        item("form") {
            Section("Is the win rate moving?", "Average over shorter and shorter periods, all ending ${state.dataDay}.") {
                WindowChart(windows)
            }
        }
    }
    state.learning?.winByRank?.takeIf { it.isNotEmpty() }?.let { byRank ->
        item("ranks") {
            Section("Win rate by rank", "Bars start at 50%.") { RankBars(byRank, state.meta.rank) }
        }
    }
    item("play") {
        Section("How this hero plays") {
            Text(
                "${difficulty(standing.hero.abilities.difficulty)}. Known for ${specialities(standing.hero)}.",
                style = Type.Text, color = Palette.Moonlight,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            val abilities = standing.hero.abilities
            Meter("Durability", abilities.durability)
            Meter("Damage", abilities.offense)
            Meter("Skill effects", abilities.control)
            Meter("Difficulty", abilities.difficulty)
        }
    }
    state.learning?.guide?.story?.takeIf { it.isNotBlank() }?.let { story ->
        item("story") {
            Section("Story") { Text(story, style = Type.Text, color = Palette.Haze) }
        }
    }
}

private fun specialities(hero: Hero): String =
    (hero.specialities.ifEmpty { hero.roles }).joinToString(" and ") { it.lowercase() }

@Composable
internal fun Section(title: String, note: String? = null, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 28.dp)) {
        Text(title, style = Type.Section, color = Palette.Moonlight, modifier = Modifier.semantics { heading() })
        if (note != null) Text(note, style = Type.Small, color = Palette.Haze)
        Box(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun RateLine(label: String, value: String, note: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = Type.Label, color = Palette.Moonlight)
            Text(note, style = Type.Small, color = Palette.Haze)
        }
        Text(value, style = Type.FigureLarge, color = Palette.Moonlight)
    }
}

@Composable
private fun WindowChart(windows: List<WindowRates>) {
    val wins = windows.map { it.rates.win }
    val low = wins.min()
    // At least two points of range, so a tiny wobble does not look like a swing.
    val range = (wins.max() - low).coerceAtLeast(2.0)
    val middle = (wins.max() + low) / 2
    Column {
        Row {
            wins.forEach {
                Text(percent(it), Modifier.weight(1f), Palette.Moonlight, style = Type.Figure, textAlign = TextAlign.Center)
            }
        }
        Canvas(Modifier.fillMaxWidth().height(84.dp)) {
            val inset = 12.dp.toPx()
            val points = wins.mapIndexed { i, win ->
                Offset(
                    x = size.width * (i + 0.5f) / wins.size,
                    y = size.height / 2 - ((win - middle) / range).toFloat() * (size.height - inset * 2),
                )
            }
            points.zipWithNext { a, b -> drawLine(Palette.Sunrise, a, b, 3.dp.toPx(), StrokeCap.Round) }
            points.forEachIndexed { i, p ->
                drawCircle(Palette.Night, 8.dp.toPx(), p)
                drawCircle(Palette.Sunrise, (if (i == points.lastIndex) 6.dp else 4.dp).toPx(), p)
            }
        }
        Row {
            windows.forEach {
                Text(
                    if (it.days == 1) "Last day" else "${it.days} days",
                    Modifier.weight(1f), Palette.Haze, style = Type.Small, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun RankBars(byRank: List<Pair<Rank, Double>>, selected: Rank) {
    val reach = byRank.maxOf { abs(it.second - 50) }.coerceAtLeast(5.0)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        byRank.forEach { (rank, win) ->
            Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val color = if (rank == selected) Palette.Moonlight else Palette.Haze
                Text(rank.label, Modifier.width(118.dp), color, style = Type.Label)
                Canvas(Modifier.weight(1f).height(14.dp)) {
                    val center = size.width / 2
                    val length = (abs(win - 50) / reach).toFloat() * center
                    val radius = CornerRadius(3.dp.toPx())
                    drawRoundRect(
                        if (win < 50) Palette.Down else Palette.Up,
                        Offset(if (win < 50) center - length else center, 0f), Size(length, size.height), radius,
                    )
                    drawLine(Palette.Haze, Offset(center, -3.dp.toPx()), Offset(center, size.height + 3.dp.toPx()), 1.dp.toPx())
                }
                Text(percent(win), Modifier.width(62.dp), color, style = Type.Figure, textAlign = TextAlign.End)
            }
        }
    }
}

@Composable
private fun Meter(label: String, value: Int) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.width(118.dp), Palette.Haze, style = Type.Label)
        Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Palette.Raised)) {
            Box(
                Modifier.fillMaxWidth(value.coerceIn(0, 100) / 100f).fillMaxHeight()
                    .background(Palette.Moonlight, RoundedCornerShape(4.dp)),
            )
        }
        Text(value.toString(), Modifier.width(44.dp), Palette.Moonlight, style = Type.Figure, textAlign = TextAlign.End)
    }
}
