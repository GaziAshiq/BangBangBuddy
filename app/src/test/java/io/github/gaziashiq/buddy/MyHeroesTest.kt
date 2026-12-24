package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Dataset
import io.github.gaziashiq.buddy.data.HeroRepository
import io.github.gaziashiq.buddy.data.Lane
import io.github.gaziashiq.buddy.data.MyHeroes
import io.github.gaziashiq.buddy.data.OfficialParser
import io.github.gaziashiq.buddy.data.Rank
import io.github.gaziashiq.buddy.data.RankMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Runs on the shipped snapshot, so rules are checked for every real hero. */
class MyHeroesTest {
    private fun <T> read(dataset: Dataset, parse: (String) -> T) = parse(official(dataset))

    private fun meta(rank: Rank): RankMeta = HeroRepository.combine(
        rank,
        read(Dataset.catalog, OfficialParser::catalog),
        read(Dataset.stats(rank), OfficialParser::stats),
        read(Dataset.windows(rank), OfficialParser::winHistory),
    )

    private val all = meta(Rank.ALL)

    @Test
    fun withNothingStarredEveryLaneSuggestsAHeroAtEveryRank() {
        for (rank in Rank.entries) {
            val pools = MyHeroes.pools(meta(rank), emptySet())
            assertEquals(Lane.entries, pools.map { it.lane })
            for (pool in pools) {
                assertTrue(pool.heroes.isEmpty())
                assertEquals(pool.lane, assertPresent(pool.suggestion).hero.lanes.first())
            }
        }
    }

    @Test
    fun everyStarredHeroIsListedOnceInItsMainLane() {
        val ids = all.standings.map { it.hero.id }
        val listed = MyHeroes.pools(all, ids.toSet()).flatMap { pool ->
            pool.heroes.onEach { assertEquals(pool.lane, it.standing.hero.lanes.first()) }.map { it.standing.hero.id }
        }
        assertEquals(ids.sorted(), listed.sorted())
    }

    @Test
    fun aLoneHeroGetsASuggestionThatAvoidsItsThreats() {
        for (own in all.standings) {
            val mine = MyHeroes.pools(all, setOf(own.hero.id)).flatMap { it.heroes }.single()
            assertNull(mine.backup)
            val threats = mine.threats.map { it.heroId }.toSet()
            assertTrue(threats.size <= 3)
            val other = assertPresent(mine.suggestion)
            assertTrue(own.hero.name, other.hero.id != own.hero.id && other.hero.id !in threats)
            assertTrue(own.hero.name, other.pairs.worst.none { it.heroId in threats && it.change < 0 })
        }
    }

    @Test
    fun backupsShareALaneAndAnswersBeatTheThreat() {
        val everyone = MyHeroes.pools(all, all.standings.map { it.hero.id }.toSet()).flatMap { it.heroes }
        for (mine in everyone) {
            val lanes = mine.standing.hero.lanes
            assertNull(mine.suggestion)
            assertTrue(lanes.first() in assertPresent(mine.backup).hero.lanes)
            for (answer in mine.answers) {
                assertTrue(lanes.first() in answer.pick.hero.lanes)
                val staying = mine.standing.rates.win + mine.threats.first { it.heroId == answer.threatId }.change
                assertTrue(answer.change > 0 && answer.pick.rates.win + answer.change >= staying + 1)
            }
        }
        assertTrue(everyone.any { it.answers.isNotEmpty() })
    }

    @Test
    fun aHeroWithTwoLanesCoversBoth() {
        val flex = all.standings.first { it.hero.lanes.size > 1 }.hero
        val open = MyHeroes.pools(all, setOf(flex.id)).filter { it.suggestion != null }.map { it.lane }
        assertEquals(Lane.entries - flex.lanes.toSet(), open)
    }

    @Test
    fun aJunglerIsNotReplacedByARoamer() {
        val legend = meta(Rank.LEGEND)
        val saber = legend.id("Saber")
        val mine = MyHeroes.pools(legend, setOf(saber, legend.id("Floryn"), legend.id("Angela"), legend.id("Belerick")))
            .flatMap { it.heroes }.first { it.standing.hero.id == saber }
        assertNull(mine.backup)
        assertTrue(mine.answers.isEmpty())
        assertEquals(Lane.JUNGLE, assertPresent(mine.suggestion).hero.lanes.first())
    }

    @Test
    fun aSwapMustBeatStaying() {
        val legend = meta(Rank.LEGEND)
        val edith = legend.id("Edith")
        val mine = MyHeroes.pools(legend, setOf(edith, legend.id("Zilong"))).flatMap { it.heroes }
        assertTrue(mine.first { it.standing.hero.id == edith }.answers.isEmpty())
    }

    @Test
    fun bansFollowTheLaneBeingPlayed() {
        val legend = meta(Rank.LEGEND)
        val gold = listOf("Natan", "Hanabi", "Clint", "Lesley").map { legend.id(it) }
        val roam = listOf("Rafaela", "Floryn", "Estes", "Minotaur").map { legend.id(it) }
        val starred = (gold + roam).toSet()
        val goldBans = MyHeroes.bans(legend, starred, Lane.GOLD)
        val roamBans = MyHeroes.bans(legend, starred, Lane.ROAM)
        assertEquals(3, goldBans.size)
        assertTrue(goldBans != roamBans)
        // Lolita hurts Natan most, but almost nobody picks her.
        assertTrue(goldBans.none { it.enemy.hero.name == "Lolita" })
        assertTrue(goldBans.none { it.enemy.hero.id in gold } && roamBans.none { it.enemy.hero.id in roam })
        assertEquals(goldBans, MyHeroes.bans(legend, gold.toSet(), Lane.GOLD))
        assertTrue(MyHeroes.bans(legend, starred, Lane.MID).isEmpty())
    }

    @Test
    fun aHeroStarredForAnotherLaneCanBeBanned() {
        val legend = meta(Rank.LEGEND)
        val starred = legend.standings.map { it.hero.id }.toSet()
        assertTrue(Lane.entries.any { lane -> MyHeroes.bans(legend, starred, lane).any { it.enemy.hero.id in starred } })
    }

    @Test
    fun everyHeroPageHasBansAndAReplacement() {
        for (rank in Rank.entries) {
            val meta = meta(rank)
            for (own in meta.standings) {
                assertTrue(own.hero.name, MyHeroes.bans(meta, listOf(own)).none { it.enemy.hero.id == own.hero.id })
                val plan = MyHeroes.plan(meta, emptySet(), own)
                assertTrue(own.hero.name, assertPresent(plan.suggestion).hero.id != own.hero.id)
            }
        }
    }

    @Test
    fun lanesFollowTheChosenOrder() {
        assertEquals(Lane.entries.reversed(), MyHeroes.pools(all, emptySet(), Lane.entries.reversed()).map { it.lane })
    }

    private fun RankMeta.id(name: String) = standings.first { it.hero.name == name }.hero.id

    @Test
    fun ignoresHeroesThatNoLongerExist() {
        assertTrue(MyHeroes.pools(all, setOf(-1)).all { it.heroes.isEmpty() && it.suggestion != null })
    }

    private fun <T : Any> assertPresent(value: T?): T {
        assertNotNull(value)
        return value!!
    }
}
