package com.drafteye.mlbb.feature.draft.engine

import com.drafteye.mlbb.core.model.RankLevel

/**
 * Draft-specific view of a rank: the user-facing label plus the ban-round
 * counts that drive the BAN1/BAN2 phase machine. Distinct from [RankLevel]
 * because that one is a meta-stats filter; this one shapes the draft itself.
 */
enum class RankTier(val label: String, val ban1: Int, val ban2: Int) {
    EPIC("Epic", 1, 2),
    LEGEND("Legend", 2, 2),
    MYTHIC("Mythic", 3, 2),
    MYTHICAL_HONOR("Mythical Honor", 3, 2),
    /** ALL uses Mythic+ rules (10 bans, 10 picks). */
    ALL("All", 3, 2),
    ;

    val totalBansPerSide: Int get() = ban1 + ban2

    companion object {
        fun fromRankLevel(level: RankLevel): RankTier = when (level) {
            RankLevel.EPIC -> EPIC
            RankLevel.LEGEND -> LEGEND
            RankLevel.MYTHIC -> MYTHIC
            RankLevel.MYTHICAL_HONOR -> MYTHICAL_HONOR
            RankLevel.ALL -> ALL
        }
    }
}
