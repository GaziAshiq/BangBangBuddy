package com.drafteye.mlbb.core.model

enum class Tier { S, A, B, C, D;
    companion object {
        /** Thresholds are **percent** (e.g. 54.0 not 0.54). */
        fun fromWinRatePercent(winRatePercent: Double): Tier = when {
            winRatePercent >= 54.0 -> S
            winRatePercent >= 52.0 -> A
            winRatePercent >= 50.0 -> B
            winRatePercent >= 48.0 -> C
            else -> D
        }
    }
}
