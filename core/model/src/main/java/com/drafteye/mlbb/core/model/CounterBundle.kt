package com.drafteye.mlbb.core.model

data class CounterRelation(val heroName: String, val score: Double)

data class CounterBundle(
    val bestCounters: List<CounterRelation>,
    val strongAgainst: List<CounterRelation>,
)
