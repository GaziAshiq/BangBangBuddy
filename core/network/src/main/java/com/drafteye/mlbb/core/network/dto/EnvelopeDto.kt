package com.drafteye.mlbb.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Top-level Moonton envelope. `code == 0` means success. */
@Serializable
data class EnvelopeDto<T>(
    @SerialName("code") val code: Int,
    @SerialName("message") val message: String? = null,
    @SerialName("data") val data: T? = null,
)

@Serializable
data class BasevResponseData(
    @SerialName("server") val server: BasevServer? = null,
)

@Serializable
data class BasevServer(
    @SerialName("enigma") val enigma: String,
)

@Serializable
data class RankingData(
    @SerialName("records") val records: List<HeroRecordDto> = emptyList(),
)

/**
 * Moonton wraps every record in an outer `data` object — confirmed against the
 * live `/api/gms/source/.../2756569` response on 2026-04-17. Flattening with
 * [payload] keeps the rest of the code ignorant of that wrapper.
 */
@Serializable
data class HeroRecordDto(
    @SerialName("data") val payload: HeroRecordPayload? = null,
)

@Serializable
data class HeroRecordPayload(
    @SerialName("main_heroid") val mainHeroId: Int = 0,
    @SerialName("main_hero") val mainHero: HeroInfoDto? = null,
    @SerialName("main_hero_win_rate") val winRate: Double = 0.0,
    @SerialName("main_hero_appearance_rate") val pickRate: Double = 0.0,
    @SerialName("main_hero_ban_rate") val banRate: Double = 0.0,
    @SerialName("sub_hero") val subHero: List<SubHeroDto> = emptyList(),
)

@Serializable
data class SubHeroDto(
    @SerialName("heroid") val heroId: Int = 0,
    @SerialName("hero") val hero: HeroInfoDto? = null,
    /** Present on the *counter* endpoint; absent on the ranking endpoint. */
    @SerialName("hero_win_rate") val heroWinRate: Double? = null,
    @SerialName("hero_appearance_rate") val heroPickRate: Double? = null,
    @SerialName("win_rate") val winRate: Double? = null,
    @SerialName("increase_win_rate") val increaseWinRate: Double? = null,
)

@Serializable
data class HeroInfoDto(
    @SerialName("data") val data: HeroInfoPayload? = null,
)

@Serializable
data class HeroInfoPayload(
    @SerialName("name") val name: String = "",
    @SerialName("head") val head: String = "",
)

/** Used by the signing interceptor to peek the envelope code without binding to a specific `data` type. */
@Serializable
data class CodeOnlyDto(
    @SerialName("code") val code: Int,
    @SerialName("message") val message: String? = null,
    @SerialName("data") val data: JsonElement? = null,
)
