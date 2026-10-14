package com.drafteye.mlbb.feature.draft.engine

import com.drafteye.mlbb.core.model.CounterRelation
import com.drafteye.mlbb.feature.draft.sampleHero
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DraftEngineTest {

    private val engine = DraftEngine()

    private fun pickState(
        bluePicks: List<String> = emptyList(),
        redPicks: List<String> = emptyList(),
        userLane: Lane = Lane.JUNGLE,
        phase: DraftPhase = DraftPhase.PICK1,
    ) = DraftState(
        rank = RankTier.MYTHIC,
        userSide = Side.BLUE,
        userLane = userLane,
        phase = phase,
        bluePicks = bluePicks,
        redPicks = redPicks,
    )

    private fun banState(userLane: Lane = Lane.JUNGLE) = DraftState(
        rank = RankTier.MYTHIC,
        userSide = Side.BLUE,
        userLane = userLane,
        phase = DraftPhase.BAN1,
    )

    // ── Ban-threat scoring ────────────────────────────────────────────────

    @Test
    fun `ban threat factor zero at winRate 48`() {
        val hero = sampleHero(1, "Edge", winRate = 48.0, banRate = 0.0, pickRate = 0.0)
        val sug = engine.suggestBans(banState(), listOf(hero), emptyMap()).single()
        assertEquals(0.0, sug.banThreatScore, 0.001)
    }

    @Test
    fun `ban threat factor max at winRate 60 banRate 40 pickRate 15`() {
        val hero = sampleHero(1, "Max", winRate = 60.0, banRate = 40.0, pickRate = 15.0)
        val sug = engine.suggestBans(banState(), listOf(hero), emptyMap()).single()
        assertEquals(100.0, sug.banThreatScore, 0.001)
    }

    @Test
    fun `ban threat clamps at 100 even when factors overshoot`() {
        val hero = sampleHero(1, "Over", winRate = 80.0, banRate = 80.0, pickRate = 30.0)
        val sug = engine.suggestBans(banState(), listOf(hero), emptyMap()).single()
        assertEquals(100.0, sug.banThreatScore, 0.001)
    }

    @Test
    fun `ban lane fit is 85 when hero plays user lane`() {
        // Lane.JUNGLE matches "Assassin" or "Fighter".
        val matches = sampleHero(1, "M", winRate = 50.0, roles = listOf("Assassin"))
        val misses = sampleHero(2, "X", winRate = 50.0, roles = listOf("Mage"))
        val ranked = engine.suggestBans(banState(Lane.JUNGLE), listOf(matches, misses), emptyMap())
        val matchSug = ranked.first { it.hero.heroId == 1 }
        val missSug = ranked.first { it.hero.heroId == 2 }
        assertEquals(85.0, matchSug.laneFitScore, 0.001)
        assertEquals(30.0, missSug.laneFitScore, 0.001)
    }

    // ── Pick scoring ──────────────────────────────────────────────────────

    @Test
    fun `pick counter score floor is 40 with no enemies`() {
        val cand = sampleHero(1, "C", winRate = 50.0)
        val sug = engine.suggestPicks(pickState(), listOf(cand), emptyMap()).single()
        assertEquals(40.0, sug.counterScore, 0.001)
    }

    @Test
    fun `pick counter score grows with matched enemies`() {
        val cand = sampleHero(1, "C", winRate = 50.0)
        // Candidate has Enemy1 and Enemy2 in its bestCounters.
        val counters = mapOf(
            1 to listOf(
                CounterRelation("Enemy1", 5.0),
                CounterRelation("Enemy2", 7.0),
            ),
        )
        val state = pickState(redPicks = listOf("Enemy1", "Enemy2"))
        val sug = engine.suggestPicks(state, listOf(cand), counters).single()
        // 40 + (5*2 + 7*2) = 40 + 24 = 64
        assertEquals(64.0, sug.counterScore, 0.001)
    }

    @Test
    fun `pick synergy rewards adding new roles`() {
        val cand = sampleHero(1, "C", winRate = 50.0, roles = listOf("Tank", "Support"))
        val ally = sampleHero(2, "A", winRate = 50.0, roles = listOf("Marksman"))
        val state = pickState(bluePicks = listOf("A"))
        // Pool must include ally for role lookup.
        val sug = engine.suggestPicks(state, listOf(cand, ally), emptyMap())
            .first { it.hero.heroId == 1 }
        // 40 + 20 * 2 (Tank+Support both new) = 80
        assertEquals(80.0, sug.synergyScore, 0.001)
    }

    @Test
    fun `pick comp balance returns 90 when hero fills missing essential`() {
        val cand = sampleHero(1, "C", winRate = 50.0, roles = listOf("Tank"))
        // Team has Mage + Marksman (essentials), missing Tank.
        val mage = sampleHero(2, "M", winRate = 50.0, roles = listOf("Mage"))
        val mm = sampleHero(3, "MM", winRate = 50.0, roles = listOf("Marksman"))
        val state = pickState(bluePicks = listOf("M", "MM"))
        val sug = engine.suggestPicks(state, listOf(cand, mage, mm), emptyMap())
            .first { it.hero.heroId == 1 }
        assertEquals(90.0, sug.compBalanceScore, 0.001)
    }

    @Test
    fun `pick comp balance returns 30 when team has all essentials and hero duplicates`() {
        val tank = sampleHero(2, "T", winRate = 50.0, roles = listOf("Tank"))
        val mage = sampleHero(3, "M", winRate = 50.0, roles = listOf("Mage"))
        val mm = sampleHero(4, "MM", winRate = 50.0, roles = listOf("Marksman"))
        val cand = sampleHero(1, "C2", winRate = 50.0, roles = listOf("Mage"))
        val state = pickState(bluePicks = listOf("T", "M", "MM"))
        val sug = engine.suggestPicks(state, listOf(cand, tank, mage, mm), emptyMap())
            .first { it.hero.heroId == 1 }
        assertEquals(30.0, sug.compBalanceScore, 0.001)
    }

    @Test
    fun `pick lane fit is 100 in lane, 20 off lane, 50 when ANY`() {
        val jungle = sampleHero(1, "J", winRate = 50.0, roles = listOf("Assassin"))
        val mage = sampleHero(2, "M", winRate = 50.0, roles = listOf("Mage"))
        val ranked = engine.suggestPicks(pickState(userLane = Lane.JUNGLE), listOf(jungle, mage), emptyMap())
        assertEquals(100.0, ranked.first { it.hero.heroId == 1 }.laneFitScore, 0.001)
        assertEquals(20.0, ranked.first { it.hero.heroId == 2 }.laneFitScore, 0.001)

        val rankedAny = engine.suggestPicks(pickState(userLane = Lane.ANY), listOf(jungle), emptyMap())
        assertEquals(50.0, rankedAny.single().laneFitScore, 0.001)
    }

    @Test
    fun `lane weight flip - same candidate scores higher with matching lane than ANY`() {
        // Mage candidate, lane MID → should beat ANY weighting for the same hero.
        val cand = sampleHero(1, "Mage1", winRate = 55.0, roles = listOf("Mage"))
        val withLane = engine.suggestPicks(pickState(userLane = Lane.MID), listOf(cand), emptyMap()).single()
        val withAny = engine.suggestPicks(pickState(userLane = Lane.ANY), listOf(cand), emptyMap()).single()
        assertTrue(
            "Lane-fit weight should boost on-lane: lane=${withLane.overallScore} any=${withAny.overallScore}",
            withLane.overallScore > withAny.overallScore,
        )
    }

    // ── Tie-break + ranking ───────────────────────────────────────────────

    @Test
    fun `tie break - higher winRate first when overall equal`() {
        // Both heroes have identical inputs except winRate. Same lane match.
        val a = sampleHero(1, "A", winRate = 52.0, banRate = 10.0, pickRate = 5.0, roles = listOf("Mage"))
        val b = sampleHero(2, "B", winRate = 50.0, banRate = 10.0, pickRate = 5.0, roles = listOf("Mage"))
        val ranked = engine.suggestPicks(pickState(userLane = Lane.MID), listOf(a, b), emptyMap())
        assertEquals(1, ranked[0].hero.heroId)
        assertEquals(2, ranked[1].hero.heroId)
    }

    @Test
    fun `tie break - heroId ascending when overall and winRate equal`() {
        val a = sampleHero(7, "A", winRate = 50.0, roles = listOf("Mage"))
        val b = sampleHero(3, "B", winRate = 50.0, roles = listOf("Mage"))
        val ranked = engine.suggestPicks(pickState(userLane = Lane.MID), listOf(a, b), emptyMap())
        assertEquals(3, ranked[0].hero.heroId)
        assertEquals(7, ranked[1].hero.heroId)
    }

    @Test
    fun `pool excludes unavailable heroes`() {
        val avail = sampleHero(1, "Avail", winRate = 50.0)
        val banned = sampleHero(2, "Banned", winRate = 50.0)
        val state = pickState().copy(blueBans = listOf("Banned"))
        val ranked = engine.suggestPicks(state, listOf(avail, banned), emptyMap())
        assertEquals(1, ranked.size)
        assertEquals("Avail", ranked.single().hero.name)
    }

    @Test
    fun `top eight cap`() {
        val pool = (1..20).map { sampleHero(it, "H$it", winRate = 50.0 + it * 0.1) }
        val ranked = engine.suggestPicks(pickState(), pool, emptyMap())
        assertEquals(8, ranked.size)
    }

    @Test
    fun `suggestBans empty during pick phase`() {
        val ranked = engine.suggestBans(pickState(), listOf(sampleHero(1, "X")), emptyMap())
        assertTrue(ranked.isEmpty())
    }

    @Test
    fun `suggestPicks empty during ban phase`() {
        val ranked = engine.suggestPicks(banState(), listOf(sampleHero(1, "X")), emptyMap())
        assertTrue(ranked.isEmpty())
    }
}
