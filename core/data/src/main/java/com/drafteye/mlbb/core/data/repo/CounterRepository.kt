package com.drafteye.mlbb.core.data.repo

import com.drafteye.mlbb.core.data.db.CounterDao
import com.drafteye.mlbb.core.data.db.CounterEntity
import com.drafteye.mlbb.core.data.db.HeroDao
import com.drafteye.mlbb.core.data.prefs.AppPrefs
import com.drafteye.mlbb.core.model.CounterBundle
import com.drafteye.mlbb.core.model.CounterRelation
import com.drafteye.mlbb.core.model.Result
import com.drafteye.mlbb.core.network.MoontonApi
import com.drafteye.mlbb.core.network.MoontonConstants
import com.drafteye.mlbb.core.network.RequestBodies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CounterRepository @Inject constructor(
    private val api: MoontonApi,
    private val counterDao: CounterDao,
    private val heroDao: HeroDao,
    private val prefs: AppPrefs,
) {

    suspend fun fetchCounters(heroId: Int): Result<CounterBundle> {
        val rank = prefs.rankLevel.first()
        return runCatching {
            val envelope = api.source(
                appId = MoontonConstants.APP_ID,
                sourceId = MoontonConstants.DEFAULT_SOURCE_ID,
                body = RequestBodies.counter(rank.bigrank, heroId),
            )
            if (envelope.code != 0) {
                return@runCatching Result.Failure(
                    IllegalStateException("Counter call returned code=${envelope.code}"),
                    code = envelope.code,
                )
            }
            val record = envelope.data?.records?.firstOrNull()
            val subs = record?.payload?.subHero.orEmpty()
            val selfName = heroDao.findById(heroId)?.name

            // (subId, name, score%) triples — resolved once, reused for forward + reverse rows.
            val resolved = subs.mapNotNull { sub ->
                val name = sub.hero?.data?.name?.takeIf { it.isNotBlank() }
                    ?: heroDao.findById(sub.heroId)?.name
                    ?: return@mapNotNull null
                val raw = sub.heroWinRate ?: sub.winRate ?: return@mapNotNull null
                Triple(sub.heroId, name, raw * 100.0)
            }

            val bestRows = resolved.map { (_, name, score) ->
                CounterEntity(heroId, name, score, CounterEntity.KIND_BEST_COUNTER)
            }
            // Replace stale rows for this hero so old match-ups don't linger.
            counterDao.deleteByHeroAndKind(heroId, CounterEntity.KIND_BEST_COUNTER)
            counterDao.upsertAll(bestRows)

            // Mirror reverse STRONG_AGAINST rows keyed by the counter hero's id,
            // so visiting *that* hero's detail shows "X wins against me".
            if (selfName != null) {
                val reverseRows = resolved.map { (subId, _, score) ->
                    CounterEntity(subId, selfName, score, CounterEntity.KIND_STRONG_AGAINST)
                }
                counterDao.upsertAll(reverseRows)
            }

            val best = bestRows.map { CounterRelation(it.counterHeroName, it.score) }
            val strong = counterDao.snapshotByHeroAndKind(heroId, CounterEntity.KIND_STRONG_AGAINST)
                .map { CounterRelation(it.counterHeroName, it.score) }
            Result.Success(CounterBundle(bestCounters = best, strongAgainst = strong))
        }.getOrElse { Result.Failure(it) }
    }

    /**
     * Stream every cached BEST_COUNTER row grouped by heroId.
     * Used by the draft engine to score candidate picks against the enemy team
     * without firing N flows. Heroes with no cached counters return an empty list.
     */
    fun observeAllCounterMaps(): Flow<Map<Int, List<CounterRelation>>> =
        counterDao.observeAll()
            .map { rows ->
                rows.asSequence()
                    .filter { it.kind == CounterEntity.KIND_BEST_COUNTER }
                    .groupBy { it.heroId }
                    .mapValues { (_, list) ->
                        list.map { CounterRelation(it.counterHeroName, it.score) }
                    }
            }
            .flowOn(Dispatchers.IO)

    fun observeCounters(heroId: Int): Flow<CounterBundle> = combine(
        counterDao.observeByHeroAndKind(heroId, CounterEntity.KIND_BEST_COUNTER),
        counterDao.observeByHeroAndKind(heroId, CounterEntity.KIND_STRONG_AGAINST),
    ) { best, strong ->
        CounterBundle(
            bestCounters = best.map { CounterRelation(it.counterHeroName, it.score) },
            strongAgainst = strong.map { CounterRelation(it.counterHeroName, it.score) },
        )
    }
}
