package com.drafteye.mlbb.core.data

import com.drafteye.mlbb.core.network.MoontonApi
import com.drafteye.mlbb.core.network.dto.BasevResponseData
import com.drafteye.mlbb.core.network.dto.EnvelopeDto
import com.drafteye.mlbb.core.network.dto.HeroInfoDto
import com.drafteye.mlbb.core.network.dto.HeroInfoPayload
import com.drafteye.mlbb.core.network.dto.HeroRecordDto
import com.drafteye.mlbb.core.network.dto.HeroRecordPayload
import com.drafteye.mlbb.core.network.dto.RankingData
import com.drafteye.mlbb.core.network.dto.SubHeroDto
import kotlinx.serialization.json.JsonElement

class FakeMoontonApi(
    private val records: List<HeroRecordDto>,
) : MoontonApi {

    var sourceCallCount: Int = 0
        private set

    override suspend fun basev4(): EnvelopeDto<BasevResponseData> =
        EnvelopeDto(code = 0, data = null)

    override suspend fun source(
        appId: String,
        sourceId: String,
        body: JsonElement,
    ): EnvelopeDto<RankingData> {
        sourceCallCount++
        return EnvelopeDto(code = 0, data = RankingData(records = records))
    }
}

internal fun heroRecord(
    id: Int,
    name: String,
    winRate: Double,
    pickRate: Double = 0.05,
    banRate: Double = 0.10,
    subCounters: List<Pair<String, Double>> = emptyList(),
): HeroRecordDto = HeroRecordDto(
    payload = HeroRecordPayload(
        mainHeroId = id,
        mainHero = HeroInfoDto(data = HeroInfoPayload(name = name, head = "https://img/$id.png")),
        winRate = winRate,
        pickRate = pickRate,
        banRate = banRate,
        subHero = subCounters.mapIndexed { idx, (subName, score) ->
            SubHeroDto(
                heroId = 1000 + idx,
                hero = HeroInfoDto(data = HeroInfoPayload(name = subName, head = "")),
                winRate = score,
            )
        },
    ),
)
