package com.drafteye.mlbb.feature.draft.engine

/**
 * The lane the user is drafting for. Heroes don't carry a Lane field — we
 * infer eligibility from [com.drafteye.mlbb.core.model.Hero.roles] via
 * [matchesHero]. ANY disables lane-fit weighting; the engine still scores
 * lane-fit but with a much smaller weight.
 */
enum class Lane(val label: String, private val roleAliases: Set<String>) {
    ANY("Any", emptySet()),
    ROAM("Roam", setOf("Tank", "Support")),
    JUNGLE("Jungle", setOf("Assassin", "Fighter")),
    MID("Mid", setOf("Mage", "Assassin")),
    GOLD("Gold", setOf("Marksman")),
    EXP("EXP", setOf("Fighter", "Tank")),
    ;

    fun matchesHero(roles: List<String>): Boolean {
        if (this == ANY) return true
        if (roles.isEmpty()) return false
        return roles.any { it in roleAliases }
    }
}
