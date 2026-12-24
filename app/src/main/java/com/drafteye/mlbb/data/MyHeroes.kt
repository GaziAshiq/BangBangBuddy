package com.drafteye.mlbb.data

import androidx.compose.runtime.Immutable

/** A starred hero that gains [change] points when facing [threatId]. */
@Immutable
data class Answer(val threatId: Int, val pick: HeroStanding, val change: Double)

@Immutable
data class MyHero(
    val standing: HeroStanding,
    /** The enemies that lower this hero's win rate most, worst first. */
    val threats: List<PairEffect>,
    /** The strongest other starred hero that shares a lane. */
    val backup: HeroStanding?,
    /** Starred heroes in the same lane that do well into one of the [threats]. */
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

object MyHeroes {
    private const val THREATS_SHOWN = 3

    /** Heroes banned more often than this are a poor choice to learn: you rarely get to play them. */
    private const val MAX_SUGGESTED_BAN = 30.0

    /** One pool for every lane. Starred heroes the official list no longer has are left out. */
    fun pools(meta: RankMeta, starred: Set<Int>): List<LanePool> {
        val mine = meta.standings.filter { it.hero.id in starred }
        return Lane.entries.map { lane ->
            val playable = mine.filter { lane in it.hero.lanes }
            LanePool(
                lane = lane,
                heroes = playable.filter { it.hero.lanes.first() == lane }.map { myHero(it, mine, meta, starred) },
                suggestion = if (playable.isEmpty()) suggest(meta, starred, listOf(lane), emptySet()) else null,
            )
        }
    }

    private fun myHero(own: HeroStanding, mine: List<HeroStanding>, meta: RankMeta, starred: Set<Int>): MyHero {
        val threats = own.pairs.worst.filter { it.change < 0 }.sortedBy { it.change }.take(THREATS_SHOWN)
        val sameLane = mine.filter { it !== own && it.hero.lanes.any(own.hero.lanes::contains) }
        val backup = sameLane.maxByOrNull { it.score }
        return MyHero(
            standing = own,
            threats = threats,
            backup = backup,
            answers = threats.mapNotNull { threat -> answer(threat.heroId, sameLane) },
            suggestion = if (backup != null) null
            else suggest(meta, starred, own.hero.lanes.take(1), threats.map { it.heroId }.toSet()),
        )
    }

    private fun answer(threatId: Int, candidates: List<HeroStanding>): Answer? = candidates
        .mapNotNull { pick ->
            pick.pairs.best.firstOrNull { it.heroId == threatId && it.change > 0 }?.let { Answer(threatId, pick, it.change) }
        }
        .maxByOrNull { it.change }

    /** The strongest hero in [lanes] who is usually open and does not struggle against [threats] too. */
    private fun suggest(meta: RankMeta, starred: Set<Int>, lanes: List<Lane>, threats: Set<Int>): HeroStanding? =
        meta.standings.firstOrNull { other ->
            other.hero.id !in starred && other.hero.id !in threats &&
                other.hero.lanes.first() in lanes &&
                other.rates.ban <= MAX_SUGGESTED_BAN &&
                other.pairs.worst.none { it.heroId in threats && it.change < 0 }
        }
}
