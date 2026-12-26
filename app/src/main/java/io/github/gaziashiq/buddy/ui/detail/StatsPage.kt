package io.github.gaziashiq.buddy.ui.detail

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
import io.github.gaziashiq.buddy.data.Hero
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.PatchChange
import io.github.gaziashiq.buddy.data.Rank
import io.github.gaziashiq.buddy.data.WindowWin
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.PatchChanges
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.difficulty
import io.github.gaziashiq.buddy.ui.percent
import io.github.gaziashiq.buddy.ui.popularity
import io.github.gaziashiq.buddy.ui.sectionStyle
import io.github.gaziashiq.buddy.ui.tr
import io.github.gaziashiq.buddy.ui.trend
import java.util.Locale
import kotlin.math.abs

internal fun LazyListScope.statsPage(state: DetailState, changes: List<PatchChange>) {
    val standing = state.standing
    item("rates") {
        Section(tr("Week to ${state.dataDay}", "${state.dataDay} পর্যন্ত 7 দিন")) {
            RateLine("Win rate", percent(standing.rates.win), tr("50% is even", "50% মানে সমানে সমান"))
            RateLine("Pick rate", "%.2f%%".format(Locale.ENGLISH, standing.rates.pick), popularity(standing.rates.pick, LocalLanguage.current))
            RateLine("Ban rate", percent(standing.rates.ban), tr("Share of games", "যত ম্যাচে ban হয়"))
        }
    }
    if (changes.isNotEmpty()) {
        item("patch") { Section(tr("Recent patches", "সাম্প্রতিক patch")) { PatchChanges(changes, label = true) } }
    }
    if (standing.history.size > 1) {
        item("form") {
            val title = trend(standing.momentum, LocalLanguage.current).ifEmpty { tr("Win rate lately", "ইদানীং win rate") }
            Section(
                title,
                tr(
                    "Average win rate over the last month and shorter periods, all ending ${state.dataDay}.",
                    "গত এক মাস আর তার চেয়ে ছোট সময়ের গড় win rate, সবগুলো ${state.dataDay} পর্যন্ত।",
                ),
            ) {
                HistoryChart(standing.history)
            }
        }
    }
    state.learning?.winByRank?.takeIf { it.isNotEmpty() }?.let { byRank ->
        item("ranks") {
            Section(tr("Win rate by rank", "কোন rank-এ কত win rate"), tr("Bars start at 50%.", "Bar-গুলো 50% থেকে শুরু।")) { RankBars(byRank, state.meta.rank) }
        }
    }
    item("play") {
        Section(tr("How this hero plays", "এই hero খেলতে কেমন")) {
            Text(
                tr(
                    "${difficulty(standing.hero.abilities.difficulty)}. Known for ${specialities(standing.hero)}.",
                    "${difficulty(standing.hero.abilities.difficulty, Language.BANGLA)}। বিশেষত্ব: ${specialities(standing.hero).replace(" and ", " আর ")}।",
                ),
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
    state.learning?.takeIf { it.guide.story.isNotBlank() }?.let { learning ->
        item("story") {
            Section(tr("Story", "Hero-র গল্প")) { Text(learning.say(learning.guide.story, LocalLanguage.current), style = Type.Text, color = Palette.Haze) }
        }
    }
}

private fun specialities(hero: Hero): String =
    (hero.specialities.ifEmpty { hero.roles }).joinToString(" and ") { it.lowercase() }

@Composable
internal fun Section(title: String, note: String? = null, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 28.dp)) {
        Text(title, style = sectionStyle, color = Palette.Moonlight, modifier = Modifier.semantics { heading() })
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
private fun HistoryChart(history: List<WindowWin>) {
    val wins = history.map { it.win }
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
            history.forEach {
                Text(tr("${it.days} days", "${it.days} দিন"), Modifier.weight(1f), Palette.Haze, style = Type.Small, textAlign = TextAlign.Center)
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
