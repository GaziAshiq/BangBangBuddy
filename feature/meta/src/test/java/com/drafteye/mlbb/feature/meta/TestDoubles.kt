package com.drafteye.mlbb.feature.meta

import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.Tier

/** Minimal hero constructor for tests — keeps test call sites short. */
fun sampleHero(
    id: Int,
    name: String,
    winRate: Double,
    roles: List<String> = emptyList(),
): Hero = Hero(
    heroId = id,
    name = name,
    imageUrl = "",
    winRate = winRate,
    pickRate = 5.0,
    banRate = 10.0,
    tier = Tier.fromWinRatePercent(winRate),
    roles = roles,
)
