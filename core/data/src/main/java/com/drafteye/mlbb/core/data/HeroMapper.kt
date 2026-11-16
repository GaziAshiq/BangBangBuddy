package com.drafteye.mlbb.core.data

import com.drafteye.mlbb.core.data.db.CounterEntity
import com.drafteye.mlbb.core.data.db.HeroEntity
import com.drafteye.mlbb.core.model.CounterRef
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.Tier
import com.drafteye.mlbb.core.network.dto.HeroRecordDto

/**
 * Mappers between Moonton DTOs, Room entities, and domain models.
 *
 * All rate fields leave this object as **percent** (0..100), never the raw
 * 0..1 fraction Moonton sends. Tier is derived from the hero's win rate using
 * [Tier.fromWinRatePercent] — centralised so changing thresholds flips both
 * the entity write and any display derivations.
 */
object HeroMapper {

    fun dtoToEntity(
        dto: HeroRecordDto,
        roles: List<String> = emptyList(),
        nowMillis: Long,
        rankLevel: String = "ALL",
    ): HeroEntity? {
        val p = dto.payload ?: return null
        if (p.mainHeroId == 0) return null
        val winPct = p.winRate * 100.0
        return HeroEntity(
            heroId = p.mainHeroId,
            rankLevel = rankLevel,
            name = p.mainHero?.data?.name.orEmpty(),
            imageUrl = p.mainHero?.data?.head.orEmpty(),
            winRate = winPct,
            pickRate = p.pickRate * 100.0,
            banRate = p.banRate * 100.0,
            roles = roles.joinToString(","),
            tier = Tier.fromWinRatePercent(winPct).name,
            lastSyncedAt = nowMillis,
        )
    }

    /**
     * The ranking endpoint returns sub_hero with only [heroid], [hero.data.head] —
     * no name and no win_rate. We resolve the name via [idToName] (built from the
     * same ranking response). Score defaults to 0 until the counter endpoint is
     * hit and overwrites these rows with real match-up numbers.
     */
    fun dtoToBestCounters(
        dto: HeroRecordDto,
        idToName: Map<Int, String>,
    ): List<CounterEntity> {
        val p = dto.payload ?: return emptyList()
        val main = p.mainHeroId
        if (main == 0) return emptyList()
        return p.subHero
            .take(5)
            .mapNotNull { sub ->
                val name = sub.hero?.data?.name?.takeIf { it.isNotBlank() }
                    ?: idToName[sub.heroId]
                    ?: return@mapNotNull null
                val raw = sub.winRate ?: sub.heroWinRate ?: 0.0
                CounterEntity(
                    heroId = main,
                    counterHeroName = name,
                    score = raw * 100.0,
                    kind = CounterEntity.KIND_BEST_COUNTER,
                )
            }
    }

    fun entityToDomain(entity: HeroEntity, counters: List<CounterEntity> = emptyList()): Hero = Hero(
        heroId = entity.heroId,
        name = entity.name,
        imageUrl = entity.imageUrl,
        winRate = entity.winRate,
        pickRate = entity.pickRate,
        banRate = entity.banRate,
        tier = runCatching { Tier.valueOf(entity.tier) }.getOrElse { Tier.fromWinRatePercent(entity.winRate) },
        roles = entity.roles.split(',').map { it.trim() }.filter { it.isNotEmpty() },
        counters = counters.map { CounterRef(heroId = 0, name = it.counterHeroName, winRate = it.score) },
    )
}
