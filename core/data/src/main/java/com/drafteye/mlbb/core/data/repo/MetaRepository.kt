package com.drafteye.mlbb.core.data.repo

import android.content.Context
import com.drafteye.mlbb.core.data.HeroMapper
import com.drafteye.mlbb.core.data.db.CounterDao
import com.drafteye.mlbb.core.data.db.CounterEntity
import com.drafteye.mlbb.core.data.db.HeroDao
import com.drafteye.mlbb.core.data.db.HeroEntity
import com.drafteye.mlbb.core.data.prefs.AppPrefs
import com.drafteye.mlbb.core.data.roles.HeroRoleDirectory
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.Result
import com.drafteye.mlbb.core.network.MoontonApi
import com.drafteye.mlbb.core.network.MoontonConstants
import com.drafteye.mlbb.core.network.RequestBodies
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MetaRepository @Inject constructor(
    private val api: MoontonApi,
    private val heroDao: HeroDao,
    private val counterDao: CounterDao,
    private val prefs: AppPrefs,
    private val roleDirectory: HeroRoleDirectory,
    @ApplicationContext private val context: Context,
    private val json: Json,
) {

    /** Secondary constructor for tests that don't need asset seeding. */
    internal constructor(
        api: MoontonApi,
        heroDao: HeroDao,
        counterDao: CounterDao,
        prefs: AppPrefs,
        roleDirectory: HeroRoleDirectory,
    ) : this(
        api = api,
        heroDao = heroDao,
        counterDao = counterDao,
        prefs = prefs,
        roleDirectory = roleDirectory,
        context = roleDirectory.context,
        json = Json { ignoreUnknownKeys = true },
    ) {
        shouldSeed = false
    }

    internal var shouldSeed: Boolean = true

    /** Pluggable time source so tests can freeze `now`. Production uses System. */
    fun interface Clock { fun nowMillis(): Long }

    // Not a constructor arg because Hilt struggles with default values on
    // @Inject constructors. Tests mutate this directly.
    internal var clock: Clock = Clock { java.lang.System.currentTimeMillis() }

    suspend fun ensureSeeded() {
        if (!shouldSeed) return
        if (heroDao.count() > 0) return
        withContext(Dispatchers.IO) {
            runCatching {
                val text = context.assets.open(SEED_ASSET_NAME).bufferedReader().use { it.readText() }
                val heroes = json.decodeFromString<List<HeroEntity>>(text)
                heroDao.upsertAll(heroes)
            }
        }
    }

    suspend fun syncHeroes(force: Boolean = false): Result<Unit> {
        ensureSeeded()
        val now = clock.nowMillis()
        val rank = prefs.rankLevel.first()
        if (!force) {
            val latest = heroDao.latestSyncMillisForRank(rank.name)
            if (latest != null && now - latest < TTL_MILLIS) return Result.Success(Unit)
        }

        val period = prefs.dataPeriodDays.first()
        val sourceId = sourceIdFor(period)

        return runCatching {
            val envelope = api.source(
                appId = MoontonConstants.APP_ID,
                sourceId = sourceId,
                body = RequestBodies.ranking(rank.bigrank),
            )
            if (envelope.code != 0) {
                return@runCatching Result.Failure(
                    IllegalStateException("Ranking returned code=${envelope.code} msg=${envelope.message}"),
                    code = envelope.code,
                )
            }
            val records = envelope.data?.records.orEmpty()
            val roleMap = roleDirectory.load()
            val heroes = records.mapNotNull { record ->
                val hid = record.payload?.mainHeroId ?: return@mapNotNull null
                HeroMapper.dtoToEntity(
                    dto = record,
                    roles = roleMap[hid].orEmpty(),
                    nowMillis = now,
                    rankLevel = rank.name,
                )
            }
            val idToName = heroes.associate { it.heroId to it.name }
            val bestCounters = records.flatMap { HeroMapper.dtoToBestCounters(it, idToName) }

            heroDao.upsertAll(heroes)
            counterDao.clear()
            counterDao.upsertAll(bestCounters)
            counterDao.upsertAll(buildReverseStrongAgainst(bestCounters, heroes))

            Result.Success(Unit)
        }.getOrElse { Result.Failure(it) }
    }

    fun observeHeroes(roleFilter: String? = null): Flow<List<Hero>> {
        val flow = if (roleFilter.isNullOrBlank()) heroDao.observeAll() else heroDao.observeByRole(roleFilter)
        return flow.map { rows -> rows.map { HeroMapper.entityToDomain(it) } }
    }

    fun observeHeroesByRank(rankLevel: String, roleFilter: String? = null): Flow<List<Hero>> {
        val effectiveRank = rankLevel.ifBlank { "ALL" }
        val flow = if (roleFilter.isNullOrBlank()) {
            heroDao.observeByRank(effectiveRank)
        } else {
            heroDao.observeByRankAndRole(effectiveRank, roleFilter)
        }
        return flow.map { rows -> rows.map { HeroMapper.entityToDomain(it) } }
    }

    /** Emits a hero with its best counters hydrated from the `counters` table. */
    fun observeHero(heroId: Int): Flow<Hero?> = combine(
        heroDao.observeAll(),
        counterDao.observeByHeroAndKind(heroId, CounterEntity.KIND_BEST_COUNTER),
    ) { heroes, counters ->
        heroes.firstOrNull { it.heroId == heroId }?.let { HeroMapper.entityToDomain(it, counters) }
    }

    suspend fun resyncOnSettingChange() {
        // Do NOT wipe heroDao. This prevents full-screen destruction and CPU spikes.
        syncHeroes(force = false)
    }

    suspend fun fetchHeroByNameIfMissing(name: String): Result<Unit> {
        val existing = heroDao.observeAll().first().firstOrNull { it.name == name }
        if (existing != null) return Result.Success(Unit)

        return runCatching {
            val envelope = api.source(
                appId = MoontonConstants.APP_ID,
                sourceId = MoontonConstants.DEFAULT_SOURCE_ID,
                body = RequestBodies.ranking("101"),
            )
            if (envelope.code != 0) {
                return@runCatching Result.Failure(
                    IllegalStateException("Ranking returned code=${envelope.code}"),
                    code = envelope.code,
                )
            }
            val records = envelope.data?.records.orEmpty()
            val target = records.firstOrNull { it.payload?.mainHero?.data?.name == name }
                ?: return@runCatching Result.Failure(NoSuchElementException("Hero '$name' not found in ranking data"))
            val roleMap = roleDirectory.load()
            val now = clock.nowMillis()
            val entity = HeroMapper.dtoToEntity(
                dto = target,
                roles = roleMap[target.payload!!.mainHeroId].orEmpty(),
                nowMillis = now,
                rankLevel = "ALL",
            ) ?: return@runCatching Result.Failure(IllegalStateException("Failed to map hero DTO"))
            heroDao.upsertAll(listOf(entity))
            Result.Success(Unit)
        }.getOrElse { Result.Failure(it) }
    }

    suspend fun heroesWithEmptyRoles(): List<Hero> =
        heroDao.observeAll().first()
            .filter { it.roles.isBlank() }
            .map { HeroMapper.entityToDomain(it) }

    /**
     * For every (A→B, score) best-counter, emit (B→A, score) as STRONG_AGAINST —
     * this is the "who am I strong against" list, keyed by hero *name* since
     * Moonton's sub_hero entries only reliably carry names.
     */
    private fun buildReverseStrongAgainst(
        bestCounters: List<CounterEntity>,
        heroes: List<com.drafteye.mlbb.core.data.db.HeroEntity>,
    ): List<CounterEntity> {
        val nameToId = heroes.associate { it.name to it.heroId }
        val sourceIdToName = heroes.associate { it.heroId to it.name }
        return bestCounters.mapNotNull { row ->
            val reverseHeroId = nameToId[row.counterHeroName] ?: return@mapNotNull null
            val reverseName = sourceIdToName[row.heroId] ?: return@mapNotNull null
            CounterEntity(
                heroId = reverseHeroId,
                counterHeroName = reverseName,
                score = row.score,
                kind = CounterEntity.KIND_STRONG_AGAINST,
            )
        }
    }

    private fun sourceIdFor(periodDays: Int): String = when (periodDays) {
        1 -> "2756567"
        3 -> "2756568"
        7 -> "2756569"
        15 -> "2756565"
        30 -> "2756570"
        else -> "2756569"
    }

    private companion object {
        const val TTL_MILLIS: Long = 6L * 60L * 60L * 1000L // 6 hours
        const val SEED_ASSET_NAME: String = "initial_meta_heroes.json"
    }
}
