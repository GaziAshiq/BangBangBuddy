package com.drafteye.mlbb.core.data.db

import androidx.room.Entity

@Entity(
    tableName = "counters",
    primaryKeys = ["heroId", "counterHeroName", "kind"],
)
data class CounterEntity(
    val heroId: Int,
    val counterHeroName: String,
    val score: Double,     // win rate percent of the counter
    val kind: String,      // "BEST_COUNTER" | "STRONG_AGAINST"
) {
    companion object {
        const val KIND_BEST_COUNTER = "BEST_COUNTER"
        const val KIND_STRONG_AGAINST = "STRONG_AGAINST"
    }
}
