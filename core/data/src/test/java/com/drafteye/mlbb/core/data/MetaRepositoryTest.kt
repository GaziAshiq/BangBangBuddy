package com.drafteye.mlbb.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.drafteye.mlbb.core.data.db.CounterEntity
import com.drafteye.mlbb.core.data.db.DraftEyeDatabase
import com.drafteye.mlbb.core.data.prefs.AppPrefs
import com.drafteye.mlbb.core.data.repo.MetaRepository
import com.drafteye.mlbb.core.data.roles.HeroRoleDirectory
import kotlinx.serialization.json.Json
import com.drafteye.mlbb.core.model.Result
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MetaRepositoryTest {

    private lateinit var db: DraftEyeDatabase
    private lateinit var prefs: AppPrefs
    private lateinit var roleDirectory: HeroRoleDirectory

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, DraftEyeDatabase::class.java).allowMainThreadQueries().build()
        prefs = AppPrefs(ctx)
        roleDirectory = HeroRoleDirectory(ctx, Json { ignoreUnknownKeys = true }).also {
            it.seedForTest(emptyMap())
        }
    }

    @After fun tearDown() { db.close() }

    @Test
    fun `TTL prevents second sync inside 6h window`() = runTest {
        val api = FakeMoontonApi(
            listOf(
                heroRecord(1, "Franco", 0.55),
                heroRecord(2, "Tigreal", 0.52),
            ),
        )
        var fakeNow = 10_000L
        val repo = MetaRepository(api, db.heroDao(), db.counterDao(), prefs, roleDirectory).apply { clock = MetaRepository.Clock { fakeNow } }

        assertTrue(repo.syncHeroes(force = false) is Result.Success)
        assertEquals(1, api.sourceCallCount)
        fakeNow += 60_000L // 1 min later
        assertTrue(repo.syncHeroes(force = false) is Result.Success)
        assertEquals("TTL should suppress the second fetch", 1, api.sourceCallCount)

        // Outside the 6-hour window, a new fetch should fire.
        fakeNow += 7L * 60L * 60L * 1000L
        assertTrue(repo.syncHeroes(force = false) is Result.Success)
        assertEquals(2, api.sourceCallCount)
    }

    @Test
    fun `BEST_COUNTER rows produce reverse STRONG_AGAINST rows`() = runTest {
        // Franco counters Tigreal (per the ranking response). Expectation: we
        // write BEST_COUNTER(Franco -> Tigreal) AND STRONG_AGAINST(Tigreal -> Franco).
        val api = FakeMoontonApi(
            listOf(
                heroRecord(
                    id = 1, name = "Franco", winRate = 0.60,
                    subCounters = listOf("Tigreal" to 0.62),
                ),
                heroRecord(id = 2, name = "Tigreal", winRate = 0.50),
            ),
        )
        val repo = MetaRepository(api, db.heroDao(), db.counterDao(), prefs, roleDirectory).apply { clock = MetaRepository.Clock { 100L } }

        assertTrue(repo.syncHeroes(force = true) is Result.Success)

        val best = db.counterDao().allByKind(CounterEntity.KIND_BEST_COUNTER)
        val strong = db.counterDao().allByKind(CounterEntity.KIND_STRONG_AGAINST)

        assertEquals(1, best.size)
        assertEquals(CounterEntity(1, "Tigreal", 62.0, CounterEntity.KIND_BEST_COUNTER), best.single())
        assertEquals(1, strong.size)
        assertEquals(CounterEntity(2, "Franco", 62.0, CounterEntity.KIND_STRONG_AGAINST), strong.single())
    }

    @Test
    fun `resyncOnSettingChange syncs fresh for new setting`() = runTest {
        val api = FakeMoontonApi(listOf(heroRecord(1, "Franco", 0.55)))
        val repo = MetaRepository(api, db.heroDao(), db.counterDao(), prefs, roleDirectory)
            .apply { clock = MetaRepository.Clock { 100L } }

        repo.syncHeroes(force = true)
        assertEquals(1, db.heroDao().count())
        assertEquals(1, api.sourceCallCount)

        prefs.setRankLevel(com.drafteye.mlbb.core.model.RankLevel.MYTHIC)
        repo.resyncOnSettingChange()
        assertEquals(2, api.sourceCallCount)
        assertEquals(2, db.heroDao().count())
    }

    @Test
    fun `fetchHeroByNameIfMissing inserts hero when missing from DB`() = runTest {
        val api = FakeMoontonApi(
            listOf(
                heroRecord(1, "Franco", 0.55),
                heroRecord(2, "Tigreal", 0.50),
            ),
        )
        val repo = MetaRepository(api, db.heroDao(), db.counterDao(), prefs, roleDirectory)
            .apply { clock = MetaRepository.Clock { 100L } }

        assertEquals(0, db.heroDao().count())
        val result = repo.fetchHeroByNameIfMissing("Franco")
        assertTrue(result is Result.Success)
        val found = db.heroDao().findById(1)
        assertNotNull(found)
        assertEquals("Franco", found!!.name)
    }

    @Test
    fun `fetchHeroByNameIfMissing no-ops when hero exists`() = runTest {
        val api = FakeMoontonApi(listOf(heroRecord(1, "Franco", 0.55)))
        val repo = MetaRepository(api, db.heroDao(), db.counterDao(), prefs, roleDirectory)
            .apply { clock = MetaRepository.Clock { 100L } }

        repo.syncHeroes(force = true)
        assertEquals(1, api.sourceCallCount)

        val result = repo.fetchHeroByNameIfMissing("Franco")
        assertTrue(result is Result.Success)
        assertEquals("Should not call API when hero exists", 1, api.sourceCallCount)
    }

    @Test
    fun `heroesWithEmptyRoles returns only heroes without roles`() = runTest {
        val api = FakeMoontonApi(
            listOf(
                heroRecord(1, "Franco", 0.55),
                heroRecord(2, "Tigreal", 0.50),
            ),
        )
        roleDirectory.seedForTest(mapOf(1 to listOf("Tank", "Support")))
        val repo = MetaRepository(api, db.heroDao(), db.counterDao(), prefs, roleDirectory)
            .apply { clock = MetaRepository.Clock { 100L } }

        repo.syncHeroes(force = true)
        val missing = repo.heroesWithEmptyRoles()
        assertEquals(1, missing.size)
        assertEquals("Tigreal", missing[0].name)
    }

    @Test
    fun `tier fields reflect win rate thresholds after sync`() = runTest {
        val api = FakeMoontonApi(
            listOf(
                heroRecord(1, "S-Hero", 0.55),
                heroRecord(2, "A-Hero", 0.53),
                heroRecord(3, "B-Hero", 0.51),
                heroRecord(4, "C-Hero", 0.49),
                heroRecord(5, "D-Hero", 0.40),
            ),
        )
        val repo = MetaRepository(api, db.heroDao(), db.counterDao(), prefs, roleDirectory).apply { clock = MetaRepository.Clock { 1L } }
        repo.syncHeroes(force = true)

        val byId = { id: Int -> runBlockingRow(db, id) }
        assertEquals("S", byId(1))
        assertEquals("A", byId(2))
        assertEquals("B", byId(3))
        assertEquals("C", byId(4))
        assertEquals("D", byId(5))
    }
}

private fun runBlockingRow(db: DraftEyeDatabase, id: Int): String = kotlinx.coroutines.runBlocking {
    db.heroDao().findById(id)!!.tier
}
