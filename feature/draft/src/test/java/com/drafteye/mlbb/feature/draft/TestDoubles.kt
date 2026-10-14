package com.drafteye.mlbb.feature.draft

import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.Tier

fun sampleHero(
    id: Int,
    name: String,
    winRate: Double = 50.0,
    pickRate: Double = 5.0,
    banRate: Double = 10.0,
    roles: List<String> = emptyList(),
): Hero = Hero(
    heroId = id,
    name = name,
    imageUrl = "",
    winRate = winRate,
    pickRate = pickRate,
    banRate = banRate,
    tier = Tier.fromWinRatePercent(winRate),
    roles = roles,
)
