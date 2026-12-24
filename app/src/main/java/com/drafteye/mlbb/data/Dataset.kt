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
class Dataset private constructor(
    val key: String,
    val sourceId: String,
    val body: String,
    val app: App = App.RANKINGS,
    /** The file in `assets/seed` to use until this has been downloaded. */
    val shippedAs: String = key,
) {

    /** The official pages the data belongs to. */
    enum class App(val id: String, val activity: String) {
        RANKINGS("2669606", "2669607"),
        ACADEMY("2713644", "2713644"),
    }

    companion object {
        private const val HEROES = "2756564"
        private const val COMBOS = "2674711"
        private const val STATS_7_DAYS = "2756569"
        private const val WINDOWS_30_DAYS = "2690860"

        private const val ITEMS = "2713995"
        private const val ITEM_NAMES = "2775075"
        private const val SPELLS = "2718122"
        private const val TALENTS = "2718121"
        private const val BUILDS = "2776688"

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

        val items = Dataset(
            "items", ITEMS,
            body("equipid", "equipname", "equipicon", "equiptypename", "equiptips", "equipskilldesc", "targetequipid"),
            App.ACADEMY,
        )

        val itemNames = Dataset("itemnames", ITEM_NAMES, body("equipid", "equipname", "equipicon"), App.ACADEMY)

        val spells = Dataset(
            "spells", SPELLS,
            body("__data.skillid", "__data.skillname", "__data.skillicon", "__data.skilldesc"),
            App.ACADEMY,
        )

        val talents = Dataset(
            "talents", TALENTS,
            body(
                "giftid", "emblemskill.skillid", "emblemskill.skillname", "emblemskill.skillicon",
                "emblemskill.skilldesc",
            ),
            App.ACADEMY,
        )

        val gear: List<Dataset> get() = listOf(items, itemNames, spells, talents)

        /** Asked for one hero at a time: the service is quick at that, but often fails on a whole rank. */
        fun builds(rank: Rank, heroId: Int) = builds(rank, listOf(heroId), "builds-${rank.wire}-$heroId")

        /** Every hero has one row per lane, and a reply holds at most 500 rows. */
        fun builds(rank: Rank, heroIds: List<Int>, key: String): Dataset {
            val request = buildJsonObject {
                put("pageSize", 500)
                put("pageIndex", 1)
                putJsonArray("filters") {
                    addJsonObject { put("field", "big_rank"); put("operator", "eq"); put("value", rank.wire) }
                    addJsonObject {
                        put("field", "heroid")
                        put("operator", "in")
                        putJsonArray("value") { heroIds.forEach { add(it) } }
                    }
                }
                putJsonArray("sorts") {}
                putJsonArray("fields") {
                    listOf(
                        "heroid", "real_road", "build.equipid", "build.build_pick_rate", "build.build_win_rate",
                        "build.new_rune_skill", "build.skillid", "build.emblem.data.emblemname",
                    ).forEach { add(it) }
                }
            }
            return Dataset(key, BUILDS, request.toString(), App.ACADEMY, shippedAs = buildsFile(rank))
        }

        /** The shipped copy holds every hero. */
        fun buildsFile(rank: Rank) = "builds-${rank.wire}"

        /** Everything but the builds. */
        val all: List<Dataset>
            get() = listOf(catalog, guides, combos) + gear +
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
