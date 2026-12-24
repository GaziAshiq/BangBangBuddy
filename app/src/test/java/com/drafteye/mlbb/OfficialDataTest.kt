package com.drafteye.mlbb

import com.drafteye.mlbb.data.BadDataException
import com.drafteye.mlbb.data.Dataset
import com.drafteye.mlbb.data.DatasetStore
import com.drafteye.mlbb.data.HeroRepository
import com.drafteye.mlbb.data.Lane
import com.drafteye.mlbb.data.MetaScore
import com.drafteye.mlbb.data.OfficialParser
import com.drafteye.mlbb.data.Rank
import com.drafteye.mlbb.data.Rates
import com.drafteye.mlbb.data.StatsSource
import com.drafteye.mlbb.data.Tier
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class OfficialDataTest {
    @get:Rule val temp = TemporaryFolder()

    private fun seed(dataset: Dataset) = File(SEED_DIR, "${dataset.shippedAs}.json").readText()
    private fun store() = DatasetStore(temp.root) { File(SEED_DIR, "$it.json").inputStream() }

    @Test
    fun everyShippedFileIsUsable() {
        Dataset.all.forEach { HeroRepository.check(it, seed(it)) }
    }

    @Test
    fun everyHeroHasWhatItsPageShows() {
        val heroes = OfficialParser.catalog(seed(Dataset.catalog))
        val guides = OfficialParser.guides(seed(Dataset.guides))
        val combos = OfficialParser.combos(seed(Dataset.combos))
        val ids = heroes.map { it.id }.toSet()
        for (hero in heroes) {
            assertTrue(hero.name, hero.lanes.isNotEmpty() && hero.roles.isNotEmpty() && hero.artUrl.startsWith("https://"))
            val guide = guides.getValue(hero.id)
            assertTrue(hero.name, guide.forms.isNotEmpty() && guide.forms.all { it.size >= 3 })
            assertTrue(hero.name, guide.strong.text.isNotBlank() && guide.weak.text.isNotBlank() && guide.partners.text.isNotBlank())
            assertTrue(hero.name, combos.getValue(hero.id).all { it.description.isNotBlank() && it.iconUrls.isNotEmpty() })
        }
        for (rank in Rank.entries) {
            val stats = OfficialParser.stats(seed(Dataset.stats(rank)))
            assertEquals(ids, stats.keys)
            assertTrue(stats.values.all { s -> (s.pairs.best + s.pairs.worst).all { it.heroId in ids } })
        }
    }

    /** Guards the reading of the dated series as windows: day 7 must equal the official 7-day rate. */
    @Test
    fun sevenDayWindowMatchesOfficialSevenDayRate() {
        for (rank in Rank.entries) {
            val stats = OfficialParser.stats(seed(Dataset.stats(rank)))
            val history = OfficialParser.winHistory(seed(Dataset.windows(rank)))
            for ((id, own) in stats) {
                assertEquals(own.rates.win, history.byHero.getValue(id).first { it.days == 7 }.win, 1e-6)
            }
        }
    }

    @Test
    fun aNewHeroHasNoMadeUpHistory() {
        val history = OfficialParser.winHistory(seed(Dataset.windows(Rank.LEGEND))).byHero
        assertEquals("Dori", listOf(7, 3), history.getValue(134).map { it.days })
        assertTrue((history - 134).values.all { windows -> windows.map { it.days } == listOf(30, 15, 7, 3) })
    }

    @Test
    fun rejectsTheOldFifteenDayFile() {
        val entries = (1..15).joinToString(",") { """{"date":"2026-12-${10 + it}","win_rate":0.5}""" }
        val records = (1..120).joinToString(",") { """{"data":{"main_heroid":$it,"win_rate":[$entries]}}""" }
        assertThrows(BadDataException::class.java) { OfficialParser.winHistory("""{"code":0,"data":{"records":[$records]}}""") }
    }

    @Test
    fun rejectsErrorsAndShortReplies() {
        val short = """{"code":0,"data":{"records":[{"data":{"main_heroid":1,"main_hero_win_rate":0.5,"main_hero_appearance_rate":0.1,"main_hero_ban_rate":0}}]}}"""
        for (bad in listOf("", "<html>", """{"code":5,"data":null}""", """{"code":0,"data":{"records":null}}""", short)) {
            assertThrows(bad, BadDataException::class.java) { OfficialParser.stats(bad) }
        }
    }

    @Test
    fun failedRefreshKeepsSavedData() = runBlocking {
        for (source in listOf(StatsSource { throw IOException("offline") }, StatsSource { "{}" })) {
            val repository = HeroRepository(store(), source, ::ownText)
            repository.load(Rank.ALL)
            val before = repository.meta.value
            assertThrows(IOException::class.java) { runBlocking { repository.refresh(Rank.ALL, force = true) } }
            assertEquals(before, repository.meta.value)
            assertTrue(temp.root.list().orEmpty().isEmpty())
        }
    }

    @Test
    fun refreshOnlyDownloadsOldData() = runBlocking {
        val requested = mutableListOf<String>()
        var now = System.currentTimeMillis()
        val repository = HeroRepository(
            store(),
            { dataset -> synchronized(requested) { requested += dataset.key }; seed(dataset) },
            ::ownText,
            clock = { now },
        )
        repository.refresh(Rank.EPIC, force = false)
        assertEquals(setOf("catalog", "stats-5", "windows-5", "synergy-5"), requested.toSet())
        repository.refresh(Rank.EPIC, force = false)
        assertEquals(4, requested.size)
        now += HeroRepository.REFRESH_AFTER_MS + 60_000
        repository.refresh(Rank.EPIC, force = false)
        assertEquals(8, requested.size)
    }

    @Test
    fun buildsAreDownloadedForOneHeroAndSurviveAFailure() = runBlocking {
        val requested = mutableListOf<String>()
        var online = false
        val repository = HeroRepository(
            store(), { requested += it.key; if (online) seed(it) else throw IOException("offline") }, ::ownText,
        )
        val shipped = repository.builds(heroId = 44, rank = Rank.LEGEND)
        assertThrows(IOException::class.java) { runBlocking { repository.refreshBuilds(44, Rank.LEGEND) } }
        assertEquals(shipped, repository.builds(44, Rank.LEGEND))
        online = true
        assertTrue(repository.refreshBuilds(44, Rank.LEGEND))
        assertEquals(false, repository.refreshBuilds(44, Rank.LEGEND))
        assertEquals(listOf("builds-6-44", "builds-6-44"), requested)
        assertTrue(shipped.isNotEmpty())
    }

    @Test
    fun brokenSavedFileFallsBackToShippedCopy() = runBlocking {
        File(temp.root, "catalog.json").writeText("{broken")
        val repository = HeroRepository(store(), { throw IOException() }, ::ownText)
        repository.load(Rank.MYTHIC)
        assertNotNull(repository.meta.value)
        assertNotNull(repository.learning(heroId = 84, rank = Rank.MYTHIC))
    }

    @Test
    fun metaScoreRewardsProvenStrength() {
        val average = 100.0 / 134
        fun score(win: Double, pick: Double, ban: Double) = MetaScore.score(Rates(win, pick, ban), 134)
        assertEquals(Tier.B, MetaScore.tier(score(50.0, average, 0.0)))
        assertTrue("rare picks are trusted less", score(56.0, 1.0, 0.0) > score(56.0, 0.05, 0.0))
        assertTrue("bans signal strength", score(52.0, 1.0, 50.0) > score(52.0, 1.0, 0.0))
        assertEquals(Tier.D, MetaScore.tier(score(44.0, average, 0.0)))
    }

    @Test
    fun everyLaneHasAStrongPickAtEveryRank() = runBlocking {
        val repository = HeroRepository(store(), { throw IOException() }, ::ownText)
        for (rank in Rank.entries) {
            repository.load(rank)
            for (lane in Lane.entries) {
                val top = repository.meta.value!!.standings.first { lane in it.hero.lanes }
                assertTrue("$rank $lane ${top.hero.name}", top.tier <= Tier.A)
            }
        }
    }
}
