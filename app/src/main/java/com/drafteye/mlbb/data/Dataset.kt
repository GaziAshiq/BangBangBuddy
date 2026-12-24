package com.drafteye.mlbb.data

import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * One request to the official statistics service. The raw reply is cached, and shipped in
 * `assets/seed`, under [key], so there is a single format to read.
 */
class Dataset private constructor(val key: String, val sourceId: String, val body: String) {

    companion object {
        private const val HEROES = "2756564"
        private const val COMBOS = "2674711"
        private const val STATS_7_DAYS = "2756569"
        private const val WINDOWS_30_DAYS = "2690860"

        private const val AGAINST = 0
        private const val TOGETHER = 1

        val catalog = Dataset(
            "catalog", HEROES,
            body(
                "hero_id", "head_big", "hero.data.name", "hero.data.head", "hero.data.abilityshow",
                "hero.data.speciality", "hero.data.roadsort.data.road_sort_title",
                "hero.data.sortid.data.sort_title",
            ),
        )

        val guides = Dataset(
            "guides", HEROES,
            body(
                "hero_id", "hero.data.story", "hero.data.heroskilllist",
                "relation.strong.desc", "relation.weak.desc", "relation.assist.desc",
            ),
        )

        val combos = Dataset(
            "combos", COMBOS,
            body("hero_id", "title", "desc", "skill_id.data.skillicon"),
        )

        fun stats(rank: Rank) = pairs("stats", rank, AGAINST)

        fun synergy(rank: Rank) = pairs("synergy", rank, TOGETHER)

        fun windows(rank: Rank) = Dataset(
            "windows-${rank.wire}", WINDOWS_30_DAYS,
            body("main_heroid", "win_rate.date", "win_rate.win_rate", rank = rank, matchType = AGAINST),
        )

        val all: List<Dataset>
            get() = listOf(catalog, guides, combos) +
                Rank.entries.flatMap { listOf(stats(it), synergy(it), windows(it)) }

        private fun pairs(name: String, rank: Rank, matchType: Int) = Dataset(
            "$name-${rank.wire}", STATS_7_DAYS,
            body(
                "main_heroid", "main_hero_win_rate", "main_hero_appearance_rate", "main_hero_ban_rate",
                "data.sub_hero.heroid", "data.sub_hero.increase_win_rate",
                "data.sub_hero_last.heroid", "data.sub_hero_last.increase_win_rate",
                rank = rank, matchType = matchType,
            ),
        )

        private fun body(vararg fields: String, rank: Rank? = null, matchType: Int = AGAINST) =
            buildJsonObject {
                put("pageSize", 500)
                put("pageIndex", 1)
                putJsonArray("filters") {
                    if (rank != null) {
                        addJsonObject { put("field", "bigrank"); put("operator", "eq"); put("value", rank.wire) }
                        addJsonObject { put("field", "match_type"); put("operator", "eq"); put("value", matchType) }
                    }
                }
                putJsonArray("sorts") {}
                putJsonArray("fields") { fields.forEach { add(it) } }
            }.toString()
    }
}
