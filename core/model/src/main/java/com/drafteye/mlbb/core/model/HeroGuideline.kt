package com.drafteye.mlbb.core.model

import kotlinx.serialization.Serializable

@Serializable
data class HeroGuideline(
    val heroId: Int,
    val name: String,
    val specialty: String,
    val recommendedLane: String,
    val battleSpell: BattleSpellRecommendation,
    val emblem: EmblemRecommendation,
    val equipmentBuild: List<EquipmentItem>,
    val skillPriority: String,
    val skillCombo: String,
    val skills: List<HeroSkill> = emptyList(),
    val bestTeammates: List<String> = emptyList(),
    val counterItems: List<String> = emptyList(),
    val earlyGameTip: String,
    val midGameTip: String,
    val lateGameTip: String,
)

@Serializable
data class BattleSpellRecommendation(
    val name: String,
    val reason: String,
)

@Serializable
data class EmblemRecommendation(
    val name: String,
    val talents: List<String>,
)

@Serializable
data class EquipmentItem(
    val name: String,
    val category: String, // Attack, Magic, Defense, Movement
    val role: String,     // Boots, Core, Situational, Luxury
    val description: String,
)

@Serializable
data class HeroSkill(
    val name: String,
    val slot: String,     // Passive, Skill 1, Skill 2, Ultimate
    val description: String,
)
