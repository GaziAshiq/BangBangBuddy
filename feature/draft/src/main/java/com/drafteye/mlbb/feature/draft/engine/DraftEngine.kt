package com.drafteye.mlbb.feature.draft.engine

import com.drafteye.mlbb.core.model.CounterRelation
import com.drafteye.mlbb.core.model.Hero

/**
 * Stateless scoring engine. All inputs are passed in; no side effects.
 * The same instance is safe to share across the lifetime of a VM.
 *
 * Scoring formulas are ported verbatim from the validated Flutter draft
 * engine — do NOT tweak coefficients without re-validating against gameplay
 * traces.
 */
class DraftEngine {

    /** Top 8 ban candidates, scored by ban-threat * 0.65 + lane-fit * 0.35. */
    fun suggestBans(
        state: DraftState,
        pool: List<Hero>,
        counterRelations: Map<Int, List<CounterRelation>>,
    ): List<Suggestion> {
        @Suppress("UNUSED_PARAMETER") val unused = counterRelations
        if (!state.phase.isBan) return emptyList()
        val candidates = pool
            .asSequence()
            .filter { it.name !in state.unavailable }
            .map { hero -> scoreBan(hero, state.userLane) }
            .toList()
        return rankTopEight(candidates)
    }

    /** Top 8 pick candidates, scored by composite formula. */
    fun suggestPicks(
        state: DraftState,
        pool: List<Hero>,
        counterRelations: Map<Int, List<CounterRelation>>,
    ): List<Suggestion> {
        if (!state.phase.isPick) return emptyList()
        val pickingSide = state.currentSide
        val teammates = if (pickingSide == Side.BLUE) state.bluePicks else state.redPicks
        val enemies = if (pickingSide == Side.BLUE) state.redPicks else state.bluePicks
        val teamRoles = teammates
            .flatMap { name -> pool.firstOrNull { it.name == name }?.roles.orEmpty() }
            .toSet()
        // Lane-fit weighting only applies when picking for the user's own side.
        val effectiveLane = if (pickingSide == state.userSide) state.userLane else Lane.ANY

        val candidates = pool
            .asSequence()
            .filter { it.name !in state.unavailable }
            .map { hero ->
                scorePick(
                    hero = hero,
                    enemies = enemies,
                    teamRoles = teamRoles,
                    lane = effectiveLane,
                    bestCountersOfHero = counterRelations[hero.heroId].orEmpty(),
                )
            }
            .toList()
        return rankTopEight(candidates)
    }

    private fun scoreBan(hero: Hero, userLane: Lane): Suggestion {
        val winFactor = clamp((hero.winRate - 48.0) / 12.0 * 60.0, 0.0, 60.0)
        val banFactor = clamp(hero.banRate / 40.0 * 25.0, 0.0, 25.0)
        val pickFactor = clamp(hero.pickRate / 15.0 * 15.0, 0.0, 15.0)
        val threat = clamp(winFactor + banFactor + pickFactor, 0.0, 100.0)
        val laneFit = if (userLane != Lane.ANY && userLane.matchesHero(hero.roles)) 85.0
        else if (userLane == Lane.ANY) 50.0
        else 30.0
        val overall = threat * 0.65 + laneFit * 0.35
        return Suggestion(
            hero = hero,
            overallScore = overall,
            laneFitScore = laneFit,
            banThreatScore = threat,
        )
    }

    private fun scorePick(
        hero: Hero,
        enemies: List<String>,
        teamRoles: Set<String>,
        lane: Lane,
        bestCountersOfHero: List<CounterRelation>,
    ): Suggestion {
        val matchedEnemies = enemies.mapNotNull { enemyName ->
            bestCountersOfHero.firstOrNull { it.heroName == enemyName }
        }
        val counterScore = clamp(
            40.0 + matchedEnemies.sumOf { it.score * 2.0 },
            0.0,
            100.0,
        )

        val newRoles = hero.roles.toSet() - teamRoles
        val synergyScore = clamp(40.0 + 20.0 * newRoles.size, 0.0, 100.0)

        val metaScore = clamp(
            ((hero.winRate - 45.0) / 15.0 * 100.0) * 0.6 +
                (hero.banRate / 50.0 * 30.0) +
                (hero.pickRate / 20.0 * 20.0),
            0.0,
            100.0,
        )

        val laneFitScore = when {
            lane == Lane.ANY -> 50.0
            lane.matchesHero(hero.roles) -> 100.0
            else -> 20.0
        }

        val essentials = setOf("Tank", "Marksman", "Mage")
        val missing = essentials - teamRoles
        val heroRoles = hero.roles.toSet()
        val compBalanceScore = when {
            (heroRoles intersect missing).isNotEmpty() -> 90.0
            (heroRoles - teamRoles).isNotEmpty() -> 60.0
            else -> 30.0
        }

        val overall = if (lane != Lane.ANY) {
            0.22 * counterScore + 0.20 * metaScore + 0.15 * synergyScore +
                0.13 * compBalanceScore + 0.30 * laneFitScore
        } else {
            0.30 * counterScore + 0.25 * metaScore + 0.20 * synergyScore +
                0.15 * compBalanceScore + 0.10 * laneFitScore
        }

        return Suggestion(
            hero = hero,
            overallScore = overall,
            counterScore = counterScore,
            synergyScore = synergyScore,
            metaScore = metaScore,
            laneFitScore = laneFitScore,
            compBalanceScore = compBalanceScore,
        )
    }

    private fun rankTopEight(candidates: List<Suggestion>): List<Suggestion> =
        candidates
            .sortedWith(
                compareByDescending<Suggestion> { it.overallScore }
                    .thenByDescending { it.hero.winRate }
                    .thenBy { it.hero.heroId },
            )
            .take(8)

    private fun clamp(v: Double, lo: Double, hi: Double): Double =
        if (v < lo) lo else if (v > hi) hi else v
}
