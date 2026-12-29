package io.github.gaziashiq.buddy.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Lane
import io.github.gaziashiq.buddy.data.LaneStrength
import io.github.gaziashiq.buddy.data.Lanes
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Portrait
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.isMoving
import io.github.gaziashiq.buddy.ui.percent
import io.github.gaziashiq.buddy.ui.sectionStyle
import io.github.gaziashiq.buddy.ui.tr

private const val FACES = 3

/** Every lane, the one where a good pick helps most first. */
@Composable
fun BestLanes(lanes: List<LaneStrength>, onLane: (Lane) -> Unit) = LaneCard(
    title = tr("Best lanes now", "এখন কোন lane সবচেয়ে ভালো"),
    about = tr(
        "Win rate of each lane's five best heroes who are usually open. A good pick helps most in the top lane.",
        "যাদের সাধারণত pick করা যায়, প্রতি lane-এর এমন সেরা পাঁচ hero-র গড় win rate। উপরের lane-এ ভালো hero নিলে লাভ সবচেয়ে বেশি।",
    ),
    note = tr(
        "A whole lane always wins about 50%, because both teams have it.",
        "পুরো lane-এর win rate সবসময় 50%-এর কাছাকাছি, কারণ দুই team-এই সেটা থাকে।",
    ),
    lanes, onLane,
)

/** The player's own lanes, compared by their starred heroes. */
@Composable
fun MyBestLane(lanes: List<LaneStrength>) {
    val best = Lanes.leaders(lanes).map { it.label }
    LaneCard(
        title = tr("Your best lane now: ${best.joinToString(" or ")}", "এখন তোমার সেরা lane: ${best.joinToString(" বা ")}"),
        about = tr(
            "Win rate of your three best starred heroes in each lane, from all players at this rank.",
            "প্রতি lane-এ তোমার star দেওয়া সেরা তিন hero-র গড় win rate। এটা এই rank-এর সব player-এর হিসাব।",
        ),
        note = if (lanes.any { it.heroes.size == 1 } && lanes.any { it.heroes.size > 1 }) tr(
            "Lanes with one hero come last, because that hero can be banned or taken.",
            "যে lane-এ মাত্র একজন hero, সেটা শেষে। কারণ সে ban হতে পারে বা অন্য কেউ নিয়ে নিতে পারে।",
        ) else null,
        lanes, onLane = null,
    )
}

@Composable
private fun LaneCard(title: String, about: String, note: String?, lanes: List<LaneStrength>, onLane: ((Lane) -> Unit)?) {
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(CardShape).background(Palette.Raised).padding(vertical = 14.dp)) {
        Text(title, style = sectionStyle, color = Palette.Sunrise, modifier = Modifier.padding(horizontal = 16.dp).semantics { heading() })
        Text(about, style = Type.Small, color = Palette.Haze, modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 6.dp))
        lanes.forEach { LaneStrengthRow(it, onLane) }
        val shared = lanes.flatMap { it.heroes.take(FACES) }.firstOrNull { it.hero.lanes.size > 1 }?.hero?.name
        val both = shared?.let {
            tr("Some heroes, like $it, have one win rate for two lanes.", "$it-এর মতো কারো কারো দুই lane মিলিয়ে একটাই win rate।")
        }
        val arrows = if (lanes.any { it.trend != null }) tr(
            "Arrow: this week's best heroes against the whole month's. A dash means about the same.",
            "তীর মানে এই সপ্তাহের সেরা hero-রা পুরো মাসের সেরাদের চেয়ে ভালো না খারাপ করছে। দাগ মানে প্রায় একই।",
        ) else null
        listOfNotNull(arrows, note, both).joinToString(" ").takeIf { it.isNotEmpty() }?.let {
            Text(it, style = Type.Small, color = Palette.Haze, modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp))
        }
    }
}

@Composable
private fun LaneStrengthRow(strength: LaneStrength, onLane: ((Lane) -> Unit)?) {
    val lane = strength.lane
    val faces = strength.heroes.take(FACES)
    val open = tr("See ${lane.label} heroes", "${lane.label} hero-দের দেখাও")
    Row(
        Modifier.fillMaxWidth()
            .then(if (onLane != null) Modifier.clickable(onClickLabel = open) { onLane(lane) } else Modifier.semantics(mergeDescendants = true) {})
            .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(lane.label, style = Type.Name, color = Palette.Moonlight, modifier = Modifier.weight(1f))
        Row(
            Modifier.semantics { contentDescription = faces.joinToString { it.hero.name } },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) { faces.forEach { Portrait(it.hero, 38.dp) } }
        Text(
            percent(strength.win), style = Type.Figure, color = Palette.Moonlight, textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 60.dp),
        )
        TrendMark(strength.trend)
    }
}

@Composable
private fun TrendMark(trend: Double?) {
    val modifier = Modifier.size(18.dp)
    when {
        trend == null -> Spacer(modifier)
        !isMoving(trend) -> Icon(painterResource(R.drawable.ic_steady), tr("steady", "আগের মতোই"), modifier, Palette.Haze)
        trend > 0 -> Icon(painterResource(R.drawable.ic_rising), tr("rising", "উপরে উঠছে"), modifier, Palette.Up)
        else -> Icon(painterResource(R.drawable.ic_rising), tr("falling", "নিচে নামছে"), modifier.rotate(180f), Palette.Down)
    }
}
