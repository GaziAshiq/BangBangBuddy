package io.github.gaziashiq.buddy.data

import androidx.compose.runtime.Immutable

/** A starred hero that gains [change] points when facing [threatId]. */
@Immutable
data class Answer(val threatId: Int, val pick: HeroStanding, val change: Double)

@Immutable
data class MyHero(
    val standing: HeroStanding,
    /** The enemies that lower this hero's win rate most, worst first. */
    val threats: List<PairEffect>,
    /** The strongest other starred hero who can play this hero's main lane. */
    val backup: HeroStanding?,
    /** Starred heroes for the same lane who clearly do better than this one against a threat. */
    val answers: List<Answer>,
    /** A hero worth learning as a backup; only set when there is no [backup]. */
    val suggestion: HeroStanding?,
)

/** [heroes] are the starred ones whose main lane this is, strongest first. */
@Immutable
data class LanePool(
    val lane: Lane,
    val heroes: List<MyHero>,
    /** A hero to start with; only set when nobody starred can play this lane. */
    val suggestion: HeroStanding?,
)

/** An enemy who lowers the win rate of [hurts] of the player's heroes. */
@Immutable
data class Ban(val enemy: HeroStanding, val hurts: Int)

object MyHeroes {
    private const val THREATS_SHOWN = 3
    private const val BANS_SHOWN = 3

    /** Points a swap must gain over staying with the first hero. Less is within the noise. */
    private const val MIN_GAIN = 1.0

    /** Heroes banned more often than this are a poor choice to learn: you rarely get to play them. */
    private const val MAX_SUGGESTED_BAN = 30.0

    /** One pool for every lane, in the given [order]. Starred heroes the official list no longer has are left out. */
    fun pools(meta: RankMeta, starred: Set<Int>, order: List<Lane> = Lane.entries): List<LanePool> {
        val mine = meta.standings.filter { it.hero.id in starred }
        return order.map { lane ->
            val playable = mine.filter { lane in it.hero.lanes }
            LanePool(
                lane = lane,
                heroes = playable.filter { it.hero.lanes.first() == lane }.map { myHero(it, mine, meta, starred) },
                suggestion = if (playable.isEmpty()) suggest(meta, starred, listOf(lane), emptySet()) else null,
            )
        }
    }

    /** The enemies to ban when playing [lane] with the starred heroes who mainly play it. Those heroes are never banned. */
    fun bans(meta: RankMeta, starred: Set<Int>, lane: Lane): List<Ban> =
        bans(meta, meta.standings.filter { it.hero.id in starred && it.hero.lanes.first() == lane })

    /**
     * The enemies who cost [own] most: their total effect times how often they are picked,
     * so a ban is not spent on a strong counter nobody plays.
     */
    fun bans(meta: RankMeta, own: List<HeroStanding>): List<Ban> {
        val ownIds = own.map { it.hero.id }.toSet()
        return own.flatMap { it.pairs.worst }
            .filter { it.change < 0 && it.heroId !in ownIds }
            .groupBy { it.heroId }
            .mapNotNull { (id, losses) -> meta[id]?.let { it to losses } }
            .sortedBy { (enemy, losses) -> losses.sumOf { it.change } * enemy.rates.pick }
            .map { (enemy, losses) -> Ban(enemy, losses.size) }
            .take(BANS_SHOWN)
    }

    /** Threats and replacements for any hero, starred or not. */
    fun plan(meta: RankMeta, starred: Set<Int>, own: HeroStanding): MyHero =
        myHero(own, meta.standings.filter { it.hero.id in starred }, meta, starred + own.hero.id)

    private fun myHero(own: HeroStanding, mine: List<HeroStanding>, meta: RankMeta, starred: Set<Int>): MyHero {
        val threats = own.pairs.worst.filter { it.change < 0 }.sortedBy { it.change }.take(THREATS_SHOWN)
        val sameLane = mine.filter { it !== own && own.hero.lanes.first() in it.hero.lanes }
        val backup = sameLane.maxByOrNull { it.score }
        return MyHero(
            standing = own,
            threats = threats,
            backup = backup,
            answers = threats.mapNotNull { threat -> answer(own, threat, sameLane) },
            suggestion = if (backup != null) null
            else suggest(meta, starred, own.hero.lanes.take(1), threats.map { it.heroId }.toSet()),
        )
    }

    /** Compares expected win rates, so a weak hero with a good matchup does not replace a strong one. */
    private fun answer(own: HeroStanding, threat: PairEffect, candidates: List<HeroStanding>): Answer? {
        val staying = own.rates.win + threat.change
        return candidates
            .mapNotNull { pick ->
                pick.pairs.best.firstOrNull { it.heroId == threat.heroId && it.change > 0 }
                    ?.let { Answer(threat.heroId, pick, it.change) }
            }
            .filter { it.pick.rates.win + it.change >= staying + MIN_GAIN }
            .maxByOrNull { it.pick.rates.win + it.change }
    }

    /** The strongest hero in [lanes] who is usually open and does not struggle against [threats] too. */
    private fun suggest(meta: RankMeta, starred: Set<Int>, lanes: List<Lane>, threats: Set<Int>): HeroStanding? =
        meta.standings.firstOrNull { other ->
            other.hero.id !in starred && other.hero.id !in threats &&
                other.hero.lanes.first() in lanes &&
                other.rates.ban <= MAX_SUGGESTED_BAN &&
                other.pairs.worst.none { it.heroId in threats && it.change < 0 }
        }
}
