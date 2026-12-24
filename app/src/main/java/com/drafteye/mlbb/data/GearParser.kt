package com.drafteye.mlbb.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Reads the official item, spell, talent and build lists. */
object GearParser {
    private const val MIN_ITEMS = 100

    /** `real_road` in the service. */
    private val roads = mapOf(1 to Lane.EXP, 2 to Lane.MID, 3 to Lane.ROAM, 4 to Lane.JUNGLE, 5 to Lane.GOLD)

    fun items(text: String): List<Item> {
        val items = OfficialParser.records<ItemDto>(text).mapNotNull { dto ->
            val type = ItemType.entries.firstOrNull { it.officialName == dto.type }
            val into = dto.buildsInto.split(';').mapNotNull { it.trim().toIntOrNull() }
            // Jungle and Roam boots repeat every pair of boots; the first of each kind explains them all.
            if (type == null || ((type == ItemType.JUNGLE || type == ItemType.ROAM) && into.isEmpty())) null
            else Item(dto.id, dto.name.trim(), dto.icon, type, dto.stats.split("<br>").map(::stat).filter { it.isNotEmpty() }, effects(dto.effects), into)
        }
        if (items.size < MIN_ITEMS) throw BadDataException("Only ${items.size} items in the reply")
        val known = items.map { it.id }.toSet()
        return items.map { item -> item.copy(buildsInto = item.buildsInto.filter { it in known || item.type in listOf(ItemType.JUNGLE, ItemType.ROAM) }) }
    }

    /** Also covers heroes' own items, which [items] lacks. */
    fun itemNames(text: String): List<Item> = OfficialParser.records<ItemDto>(text)
        .map { Item(it.id, it.name.trim(), it.icon, type = null) }
        .also { if (it.size < MIN_ITEMS) throw BadDataException("Only ${it.size} item names in the reply") }

    fun spells(text: String): List<Perk> = OfficialParser.records<SpellDto>(text)
        .map { it.info.toPerk(it.info.id) }.notEmpty("spells")

    fun talents(text: String): List<Perk> = OfficialParser.records<TalentDto>(text)
        .map { it.info.toPerk(it.id) }.notEmpty("talents")

    /** By hero and lane. Builds that share the same items are one build with several setups. */
    fun builds(text: String): Map<Int, Map<Lane, List<Build>>> {
        val byHero = OfficialParser.records<BuildRowDto>(text).groupBy { it.heroId }
        if (byHero.isEmpty()) throw BadDataException("No builds in the reply")
        return byHero.mapValues { (_, lanes) ->
            lanes.mapNotNull { row -> roads[row.road]?.let { it to group(row.builds) } }.toMap()
        }
    }

    private fun group(builds: List<BuildDto>): List<Build> = builds
        .filter { it.items.isNotEmpty() }
        .sortedByDescending { it.pick }
        .groupBy { it.items.toSet() }
        .map { (_, same) ->
            Build(
                itemIds = same.first().items,
                setups = same.map { Setup(it.spellId, it.emblem.data.name.trim(), it.talents, it.win * 100, it.pick * 100) },
            )
        }

    private fun PerkDto.toPerk(id: Int) = Perk(id, name.trim(), icon, effects(text))

    private fun List<Perk>.notEmpty(what: String) = ifEmpty { throw BadDataException("No $what in the reply") }

    private val missingSpace = Regex("""^(\+[\d.]+%?)(?=[A-Z])""")

    private fun stat(raw: String) = raw.trim().replace(missingSpace, "$1 ")

    private val liveCounter = Regex("""\s*\([^()]*<#bv[^>]*>[^()]*\)""")
    private val unfilled = Regex(""",[^,.\n]*<%?Num\d+>[^.\n]*""")
    private val markup = Regex("<[^>]+>")

    /** One line per effect, without the numbers the game fills in live and headings left with no text. */
    private fun effects(raw: String): List<String> = raw.replace(liveCounter, "").replace(unfilled, "").lines()
        .map { it.trim() }
        .filter { line -> line.replace(markup, "").trim().let { it.isNotEmpty() && !it.endsWith(":") } }

    /** Official English lines and their Bangla. */
    fun lines(text: String): Map<String, String> = Json.decodeFromString(text)

    fun wordbook(lines: String, advice: String) = Wordbook(
        bangla = lines(lines),
        advice = Json.decodeFromString<Map<Int, TipDto>>(advice).mapValues { Tip(it.value.en, it.value.bn) },
    )
}

@Serializable
private class ItemDto(
    @SerialName("equipid") val id: Int,
    @SerialName("equipname") val name: String = "",
    @SerialName("equipicon") val icon: String = "",
    @SerialName("equiptypename") val type: String = "",
    @SerialName("equiptips") val stats: String = "",
    @SerialName("equipskilldesc") val effects: String = "",
    @SerialName("targetequipid") val buildsInto: String = "",
)

@Serializable private class SpellDto(@SerialName("__data") val info: PerkDto)

@Serializable private class TalentDto(@SerialName("giftid") val id: Int, @SerialName("emblemskill") val info: PerkDto)

@Serializable
private class PerkDto(
    @SerialName("skillid") val id: Int,
    @SerialName("skillname") val name: String = "",
    @SerialName("skillicon") val icon: String = "",
    @SerialName("skilldesc") val text: String = "",
)

@Serializable
private class BuildRowDto(
    @SerialName("heroid") val heroId: Int,
    @SerialName("real_road") val road: Int,
    @SerialName("build") val builds: List<BuildDto> = emptyList(),
)

@Serializable
private class BuildDto(
    @SerialName("equipid") val items: List<Int> = emptyList(),
    @SerialName("build_win_rate") val win: Double,
    @SerialName("build_pick_rate") val pick: Double,
    @SerialName("new_rune_skill") val talents: List<Int> = emptyList(),
    @SerialName("skillid") val spellId: Int = 0,
    val emblem: Holder<EmblemDto> = Holder(EmblemDto()),
)

@Serializable private class EmblemDto(@SerialName("emblemname") val name: String = "")

@Serializable private class TipDto(val en: String, val bn: String)
