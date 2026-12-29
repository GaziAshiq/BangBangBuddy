package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Dataset
import io.github.gaziashiq.buddy.data.HeroRepository
import io.github.gaziashiq.buddy.data.Lane
import io.github.gaziashiq.buddy.data.Lanes
import io.github.gaziashiq.buddy.data.OfficialParser
import io.github.gaziashiq.buddy.data.Rank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Runs on the official snapshot. */
class LanesTest {
    private fun meta(rank: Rank) = HeroRepository.combine(
        rank,
        OfficialParser.catalog(official(Dataset.catalog)),
        OfficialParser.stats(official(Dataset.stats(rank))),
        OfficialParser.winHistory(official(Dataset.windows(rank))),
    )

    @Test fun ranksEveryLaneByItsBestOpenHeroes() {
        for (rank in Rank.entries) {
            val lanes = Lanes.strongest(meta(rank))
            assertEquals(Lane.entries.toSet(), lanes.map { it.lane }.toSet())
            assertEquals(lanes.sortedByDescending { it.win }, lanes)
            for (strength in lanes) {
                assertEquals("$rank ${strength.lane}", 5, strength.heroes.size)
                assertTrue(strength.heroes.all { strength.lane in it.hero.lanes && it.rates.ban < 50 && it.rates.pick >= 0.4 })
            }
        }
    }

    @Test fun comparesOnlyStarredHeroes() {
        val meta = meta(Rank.LEGEND)
        assertTrue(Lanes.mine(meta, emptySet()).isEmpty())
        val starred = meta.standings.filterIndexed { index, _ -> index % 3 == 0 }.map { it.hero.id }.toSet()
        val mine = Lanes.mine(meta, starred)
        assertTrue(mine.isNotEmpty())
        assertTrue(mine.all { lane -> lane.heroes.size <= 3 && lane.heroes.all { it.hero.id in starred } })
    }

    @Test fun oneStrongHeroDoesNotBeatALaneWithAChoice() {
        val meta = meta(Rank.LEGEND)
        val lanes = Lanes.strongest(meta).associateBy { it.lane }
        fun only(lane: Lane) = lanes.getValue(lane).heroes.filter { it.hero.lanes == listOf(lane) }
        val gold = only(Lane.GOLD).first()
        val mid = only(Lane.MID).takeLast(2)
        val mine = Lanes.mine(meta, (mid + gold).map { it.hero.id }.toSet())
        assertTrue(gold.rates.win > mid.maxOf { it.rates.win })
        assertEquals(listOf(Lane.MID, Lane.GOLD), mine.map { it.lane })
        assertEquals(listOf(Lane.MID), Lanes.leaders(mine))
    }

    @Test fun closeLanesShareTheLead() {
        val lanes = Lanes.strongest(meta(Rank.LEGEND))
        val first = lanes.first()
        val close = lanes[1].copy(win = first.win - 0.3)
        val far = lanes[2].copy(win = first.win - 0.6)
        assertEquals(listOf(first.lane, close.lane), Lanes.leaders(listOf(first, close, far)))
        assertTrue(Lanes.leaders(emptyList()).isEmpty())
    }
}
