package io.github.gaziashiq.buddy.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What the player is, which decides the items that suit them. */
enum class PlayRole(val label: String) {
    TANK("Tank"), FIGHTER("Fighter"), ASSASSIN("Assassin"), MAGE("Mage"), MARKSMAN("Marksman"), SUPPORT("Support")
}

@Serializable
class Words(@SerialName("en") val english: String, @SerialName("bn") val bangla: String) {
    fun say(language: Language) = language.say(english, bangla)
}

/** Why an item helps, and against whom. */
class CounterReason(val threat: Words, val enemies: List<Hero>)

class CounterItem(val itemId: Int, val does: Words, val reasons: List<CounterReason>)

/**
 * This app's own judgement of which items answer which heroes; the official data has none.
 * A hero's traits are letters: P physical, M magic, B relies on Basic Attacks, S physical skills, U magic burst,
 * D repeated magic damage, H heals or shields, V dives, T hard to kill, C strong crowd control.
 */
@Serializable
class Counters(
    val threats: Map<String, Words>,
    @SerialName("heroes") val traits: Map<String, String>,
    val rules: List<Rule>,
) {
    /** Counts for heroes with every letter in [against]. [need] is how many such enemies make the item worth buying. */
    @Serializable
    class Rule(
        val item: Int,
        val against: String,
        val weight: Int,
        val roles: List<PlayRole>,
        val does: Words,
        val need: Int = 1,
        val boots: Boolean = false,
    )

    /** False for a hero newer than this list. */
    fun knows(hero: Hero) = hero.name in traits

    private fun Hero.has(against: String) = traits[name].orEmpty().let { own -> against.all { it in own } }

    /** The best items for [role] against this team, most useful first. */
    fun against(enemies: List<Hero>, role: PlayRole): List<CounterItem> {
        val matches = rules.filter { role in it.roles }.mapNotNull { rule ->
            val hit = enemies.filter { it.has(rule.against) }
            // Boots answer a whole team, so a few known enemies are not enough to choose them.
            val need = if (rule.boots) rule.need else minOf(rule.need, enemies.size)
            if (hit.isEmpty() || hit.size < need) null else rule to hit
        }
        val bestBoots = matches.filter { it.first.boots }.maxByOrNull { it.score }?.first?.item
        return matches.filter { !it.first.boots || it.first.item == bestBoots }
            .groupBy { it.first.item }.values
            .sortedByDescending { same -> same.maxOf { it.score } }
            .take(MAX_ITEMS)
            .map { same ->
                val main = same.maxBy { it.score }.first
                CounterItem(main.item, main.does, same.map { (rule, hit) -> CounterReason(threats.getValue(rule.against), hit) })
            }
    }

    /** Every item that answers one hero, grouped by what it answers. */
    fun against(hero: Hero): List<Pair<Words, List<Int>>> = rules.filter { !it.boots && hero.has(it.against) }
        .groupBy({ it.against }, { it.item })
        .map { (against, items) -> threats.getValue(against) to items.distinct() }

    private val Pair<Rule, List<Hero>>.score get() = first.weight * second.size

    companion object {
        const val MAX_ITEMS = 6
        const val MAX_ENEMIES = 5
        fun parse(text: String): Counters = Json.decodeFromString(text)
    }
}
