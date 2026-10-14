package com.drafteye.mlbb.core.network

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Builds the exact JSON payloads the Moonton endpoints expect.
 *
 * Returned as [JsonElement] so the Retrofit call and the HMAC interceptor
 * observe identical bytes — any accidental re-serialization between signing
 * and transport would invalidate the signature.
 */
object RequestBodies {
    fun ranking(bigrank: String): JsonElement = buildJsonObject {
        put("pageSize", 200)
        put("pageIndex", 1)
        put("filters", buildJsonArray {
            addJsonObject {
                put("field", "bigrank"); put("operator", "eq"); put("value", bigrank)
            }
            addJsonObject {
                put("field", "match_type"); put("operator", "eq"); put("value", 0)
            }
        })
        put("sorts", buildJsonArray {
            addJsonObject {
                put("data", buildJsonObject {
                    put("field", "main_hero_win_rate"); put("order", "desc")
                })
                put("type", "sequence")
            }
        })
        put("fields", buildJsonArray {
            add("main_hero"); add("main_hero_appearance_rate"); add("main_hero_ban_rate")
            add("main_hero_win_rate"); add("main_heroid")
            add("data.sub_hero.hero"); add("data.sub_hero.heroid"); add("data.sub_hero.win_rate")
        })
    }

    fun counter(bigrank: String, mainHeroId: Int, synergy: Boolean = false): JsonElement = buildJsonObject {
        val campType = if (synergy) 1 else 0
        val matchType = if (synergy) 1 else 0
        put("pageSize", 1)
        put("pageIndex", 1)
        put("filters", buildJsonArray {
            addJsonObject { put("field", "bigrank"); put("operator", "eq"); put("value", bigrank) }
            addJsonObject { put("field", "camp_type"); put("operator", "eq"); put("value", campType) }
            addJsonObject { put("field", "match_type"); put("operator", "eq"); put("value", matchType) }
            addJsonObject { put("field", "main_heroid"); put("operator", "eq"); put("value", mainHeroId) }
        })
        put("sorts", buildJsonArray {})
        put("fields", buildJsonArray {
            add("main_heroid"); add("main_hero")
            add("data.sub_hero.heroid"); add("data.sub_hero.hero")
            add("data.sub_hero.hero_win_rate"); add("data.sub_hero.hero_appearance_rate")
            add("data.sub_hero.increase_win_rate")
        })
    }

    /** Empty body for the enigma bootstrap call. */
    fun basev4(): JsonElement = buildJsonObject { }
}
