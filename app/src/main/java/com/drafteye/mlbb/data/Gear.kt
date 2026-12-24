package com.drafteye.mlbb.data

import androidx.compose.runtime.Immutable

enum class ItemType(val label: String, val officialName: String) {
    ATTACK("Attack", "Attack"),
    MAGIC("Magic", "Magic"),
    DEFENSE("Defense", "Defense"),
    BOOTS("Boots", "Movement"),
    JUNGLE("Jungle", "Jungle"),
    ROAM("Roam", "Roam"),
}

/** [type] is null for a hero's own item, which the official list names but does not describe. */
@Immutable
data class Item(
    val id: Int,
    val name: String,
    val iconUrl: String,
    val type: ItemType?,
    val stats: List<String> = emptyList(),
    val effects: List<String> = emptyList(),
    val buildsInto: List<Int> = emptyList(),
) {
    /** A cheap piece on the way to a full item. */
    val isPart: Boolean get() = buildsInto.isNotEmpty() && type in listOf(ItemType.ATTACK, ItemType.MAGIC, ItemType.DEFENSE)
}

/** A battle spell or an emblem talent. */
@Immutable
data class Perk(val id: Int, val name: String, val iconUrl: String, val effects: List<String>)

/** One spell, emblem and talent choice. Rates are percentages (0-100). */
@Immutable
data class Setup(val spellId: Int, val emblem: String, val talentIds: List<Int>, val win: Double, val pick: Double)

/** The core items, and the setups players use with them, most used first. */
@Immutable
data class Build(val itemIds: List<Int>, val setups: List<Setup>)

/** Below this share an exact setup has few games behind its win rate. */
const val RARE_SETUP = 1.0

/** Everything about items, spells and talents that does not depend on rank. */
@Immutable
class Armory(items: List<Item>, spells: List<Perk>, talents: List<Perk>, private val wordbook: Wordbook) {
    val items: List<Item> = items.filter { it.type != null }
    private val itemsById = items.associateBy { it.id }
    private val spellsById = spells.associateBy { it.id }
    private val talentsById = talents.associateBy { it.id }

    fun item(id: Int): Item? = itemsById[id]
    fun spell(id: Int): Perk? = spellsById[id]
    fun talent(id: Int): Perk? = talentsById[id]

    fun madeFrom(item: Item): List<Item> = items.filter { item.id in it.buildsInto }
    fun buildsInto(item: Item): List<Item> = item.buildsInto.mapNotNull(itemsById::get)

    /** Falls back to the English line when a patch has changed it since it was translated. */
    fun effect(line: String, language: Language): String =
        if (language == Language.BANGLA) wordbook.bangla[line] ?: line else line

    /** This app's own tip, not official text. */
    fun advice(itemId: Int, language: Language): String? =
        wordbook.advice[itemId]?.let { language.say(it.english, it.bangla) }
}

/** [bangla] is keyed by the exact official English line. */
class Wordbook(val bangla: Map<String, String>, val advice: Map<Int, Tip>)

class Tip(val english: String, val bangla: String)
