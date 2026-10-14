package com.drafteye.mlbb.core.model

/**
 * Maps the user-facing rank label to Moonton's `bigrank` wire value.
 * Persisted as the enum name (`RankLevel.name`) in DataStore.
 */
enum class RankLevel(val label: String, val bigrank: String) {
    ALL("All", "101"),
    EPIC("Epic", "5"),
    LEGEND("Legend", "6"),
    MYTHIC("Mythic", "7"),
    MYTHICAL_HONOR("Mythical Honor", "8"),
    ;

    companion object {
        fun fromStorage(raw: String?): RankLevel =
            entries.firstOrNull { it.name == raw } ?: ALL
    }
}
