package com.drafteye.mlbb.core.network

import com.drafteye.mlbb.core.network.dto.BasevResponseData
import com.drafteye.mlbb.core.network.dto.EnvelopeDto
import com.drafteye.mlbb.core.network.dto.RankingData
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface MoontonApi {
    @GET("api/act/basev4")
    suspend fun basev4(): EnvelopeDto<BasevResponseData>

    @POST("api/gms/source/{appId}/{sourceId}")
    suspend fun source(
        @Path("appId") appId: String,
        @Path("sourceId") sourceId: String,
        @Body body: JsonElement,
    ): EnvelopeDto<RankingData>
}
