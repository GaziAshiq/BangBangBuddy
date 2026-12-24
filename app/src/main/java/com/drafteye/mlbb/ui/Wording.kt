package com.drafteye.mlbb.ui

import com.drafteye.mlbb.data.Advice
import com.drafteye.mlbb.data.Hero
import com.drafteye.mlbb.data.HeroStanding
import com.drafteye.mlbb.data.PairEffect
import com.drafteye.mlbb.data.Rank
import com.drafteye.mlbb.data.RankMeta
import com.drafteye.mlbb.data.Tier
import kotlin.math.abs
import kotlin.math.roundToInt

private const val AVERAGE_PICK = 0.75

/** What stands out beyond the win rate, or null when nothing does. */
fun reason(standing: HeroStanding): String? {
    val rates = standing.rates
    val picks = rates.pick / AVERAGE_PICK
    return when {
        rates.ban >= 25 -> "Banned in ${rates.ban.roundToInt()}% of games"
        rates.win >= 53 && picks < 0.5 -> "Wins often, rarely picked"
        picks >= 2.5 -> "Among the most picked"
        picks < 0.25 -> "Rarely picked"
        else -> null
    }
}

/** Someone else may spend their ban on this hero, so it is worth waiting to see. */
fun oftenBanned(standing: HeroStanding): String? =
    standing.rates.ban.takeIf { it >= 25 }?.let { "${it.roundToInt()}% banned" }

/** Under half a point is treated as noise. */
fun isMoving(momentum: Double): Boolean = abs(momentum) >= 0.5

/** How a hero's win rate is moving. */
fun trend(momentum: Double?): String = when {
    momentum == null -> ""
    !isMoving(momentum) -> "Holding steady"
    momentum > 0 -> "Getting stronger"
    else -> "Getting weaker"
}

fun lanes(hero: Hero): String = hero.lanes.joinToString(" or ") { it.officialTitle }

fun playedAs(hero: Hero): String = "${hero.roles.joinToString(" and ")} for ${lanes(hero)}"

/** Two short sentences for the hero page. */
fun verdict(standing: HeroStanding, rank: Rank): String {
    val rates = standing.rates
    val where = if (rank == Rank.ALL) "with all ranks combined" else "in ${rank.label}"
    val strength = "${standing.tier.name} tier $where."
    val picks = rates.pick / AVERAGE_PICK
    val detail = when {
        rates.ban >= 25 -> "Often banned, so have a second choice ready."
        rates.win >= 53 && picks < 0.5 -> "Strong in the hands of the few who play this hero."
        rates.win >= 53 -> "Wins more than most heroes."
        rates.win <= 47 -> "Winning is hard right now, so pick only if you know this hero well."
        standing.tier <= Tier.A -> "Picked a lot and holding up well."
        else -> "The matchup and your skill matter more than the meta here."
    }
    return "$strength $detail"
}

/** Fewer points than this between ranks is not worth a warning. */
private const val RANK_GAP = 3.0

/** Warns when a hero does clearly worse, or better, at a rank above [rank]. Null when it holds up. */
fun climbing(win: Double, rank: Rank, winByRank: List<Pair<Rank, Double>>): String? {
    val above = winByRank.filter { it.first > rank }
    val lowest = above.minByOrNull { it.second } ?: return null
    val highest = above.maxBy { it.second }
    return when {
        lowest.second <= win - RANK_GAP -> "Drops to ${percent(lowest.second)} in ${lowest.first.label}."
        highest.second >= win + RANK_GAP -> "Rises to ${percent(highest.second)} in ${highest.first.label}."
        else -> null
    }
}

/** The official advice, or null when it names a hero for whom this week's numbers, [opposite], say the reverse. */
fun adviceUnless(opposite: List<PairEffect>, advice: Advice, meta: RankMeta): String? = advice.text.takeIf { text ->
    text.isNotBlank() && opposite.none { pair ->
        val name = meta[pair.heroId]?.hero?.name
        pair.heroId in advice.heroIds || (name != null && Regex("\\b${Regex.escape(name)}\\b").containsMatchIn(text))
    }
}

fun popularity(pick: Double): String {
    val times = pick / AVERAGE_PICK
    return when {
        times >= 1.5 -> "${"%.1f".format(java.util.Locale.ENGLISH, times)} times an average hero"
        times >= 0.67 -> "About average"
        else -> "Below average"
    }
}

fun difficulty(value: Int): String = when {
    value < 35 -> "Easy to learn"
    value < 65 -> "Takes some practice"
    else -> "Hard to master"
}
