package io.github.gaziashiq.buddy.data

import androidx.compose.runtime.Immutable

/**
 * How well the best [heroes] of a lane are doing: [win] is their average win rate, in percent.
 * [trend] is how far this week's best are above the month's best, in points; null when every hero is too new.
 */
@Immutable
data class LaneStrength(val lane: Lane, val heroes: List<HeroStanding>, val win: Double, val trend: Double? = null)

/**
 * Orders the lanes by their best heroes. The win rate of a whole lane says nothing: both teams have every lane,
 * so each one wins about half its games.
 */
object Lanes {
    private const val BEST_OF_LANE = 5
    private const val BEST_OF_MINE = 3

    /** A hero banned in half the games is rarely there to pick. */
    private const val MAX_BAN = 50.0

    /** Share of all picks, in percent, below which a win rate rests on few games and few, practised players. */
    private const val MIN_PICK = 0.4

    /** Lanes closer than this many points are equally good. */
    private const val CLOSE = 0.5

    fun strongest(meta: RankMeta): List<LaneStrength> = ranked(meta.standings, BEST_OF_LANE)

    /** The same for the starred heroes. A lane with a single one comes last: that pick is easily lost to the other team. */
    fun mine(meta: RankMeta, starred: Set<Int>): List<LaneStrength> =
        ranked(meta.standings.filter { it.hero.id in starred }, BEST_OF_MINE).sortedByDescending { it.heroes.size > 1 }

    /** The first lane, with any that are about as good. */
    fun leaders(ranked: List<LaneStrength>): List<Lane> {
        val first = ranked.firstOrNull() ?: return emptyList()
        return ranked.filter { it.win > first.win - CLOSE && (it.heroes.size > 1) == (first.heroes.size > 1) }.map { it.lane }
    }

    private fun ranked(standings: List<HeroStanding>, best: Int): List<LaneStrength> {
        val open = standings.filter { it.rates.ban < MAX_BAN && it.rates.pick >= MIN_PICK }.sortedByDescending { it.rates.win }
        return Lane.entries.mapNotNull { lane ->
            val inLane = open.filter { lane in it.hero.lanes }
            val heroes = inLane.take(best)
            if (heroes.isEmpty()) null
            else LaneStrength(lane, heroes, heroes.map { it.rates.win }.average(), trend(inLane, best))
        }.sortedByDescending { it.win }
    }

    /**
     * The best of the week against the best of the month, each picked by its own numbers. Averaging the momentum of
     * this week's best would nearly always say "rising": a good week is what put them there.
     */
    private fun trend(inLane: List<HeroStanding>, best: Int): Double? {
        val weekAndMonth = inLane.mapNotNull { hero -> hero.momentum?.let { hero.rates.win to hero.rates.win - it } }
        if (weekAndMonth.isEmpty()) return null
        fun best(wins: List<Double>) = wins.sortedDescending().take(best).average()
        return best(weekAndMonth.map { it.first }) - best(weekAndMonth.map { it.second })
    }
}
