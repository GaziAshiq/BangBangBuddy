package com.drafteye.mlbb.core.data.guidelines

import android.content.Context
import com.drafteye.mlbb.core.model.BattleSpellRecommendation
import com.drafteye.mlbb.core.model.EmblemRecommendation
import com.drafteye.mlbb.core.model.EquipmentItem
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.HeroGuideline
import com.drafteye.mlbb.core.model.HeroSkill
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HeroGuidelineDirectoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
) : HeroGuidelineDirectory {

    private val mutex = Mutex()
    @Volatile private var cachedProfiles: Map<String, HeroGuideline>? = null

    override suspend fun getGuideline(hero: Hero): HeroGuideline {
        val curated = loadCuratedProfiles()[hero.name]
        if (curated != null) {
            return curated.copy(
                heroId = hero.heroId,
                name = hero.name,
            )
        }
        return synthesizeArchetypeGuideline(hero)
    }

    private suspend fun loadCuratedProfiles(): Map<String, HeroGuideline> {
        cachedProfiles?.let { return it }
        return mutex.withLock {
            cachedProfiles ?: withContext(Dispatchers.IO) {
                runCatching {
                    val text = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
                    json.decodeFromString<Map<String, HeroGuideline>>(text)
                }.getOrDefault(emptyMap()).also { cachedProfiles = it }
            }
        }
    }

    private fun synthesizeArchetypeGuideline(hero: Hero): HeroGuideline {
        val primaryRole = hero.roles.firstOrNull() ?: "Fighter"
        return when (primaryRole.uppercase()) {
            "MARKSMAN" -> synthesizeMarksman(hero)
            "MAGE" -> synthesizeMage(hero)
            "ASSASSIN" -> synthesizeAssassin(hero)
            "TANK" -> synthesizeTank(hero)
            "SUPPORT" -> synthesizeSupport(hero)
            else -> synthesizeFighter(hero)
        }
    }

    private fun synthesizeMarksman(hero: Hero) = HeroGuideline(
        heroId = hero.heroId,
        name = hero.name,
        specialty = "Reap / Continuous Physical Damage",
        recommendedLane = "Gold Lane",
        battleSpell = BattleSpellRecommendation(
            name = "Flicker",
            reason = "Provides vital repositioning and instant escape from assassin dives during late-game team fights.",
        ),
        emblem = EmblemRecommendation(
            name = "Custom Marksman Emblem",
            talents = listOf(
                "Swift (+10% Attack Speed)",
                "Weapons Master (+5% Physical Attack from gear)",
                "Quantum Charge (Speed burst & HP recovery on basic attacks)",
            ),
        ),
        equipmentBuild = listOf(
            EquipmentItem("Swift Boots", "Movement", "Boots", "+15% Attack Speed to speed up animation frames."),
            EquipmentItem("Corrosion Scythe", "Attack", "Core", "Slows enemy movement while ramping up attack speed on consecutive hits."),
            EquipmentItem("Demon Hunter Sword", "Attack", "Core", "Shreds tanks by dealing 8% of target current HP as bonus physical damage."),
            EquipmentItem("Golden Staff", "Attack", "Core", "Converts critical chance into attack speed; triggers basic attack effects twice."),
            EquipmentItem("Wind of Nature", "Attack", "Situational", "Active grants 2 seconds of complete physical damage immunity against assassins."),
            EquipmentItem("Blade of Despair", "Attack", "Luxury", "Max out damage scaling with +160 Physical Attack and low HP execution bonus."),
        ),
        skillPriority = "Max Primary Damage Skill > Mobility Skill > Prioritize Ultimate whenever available",
        skillCombo = "Check bush with Skill 1 → Reposition with Skill 2 → Channel Ultimate for area denial → Kite with continuous basic attacks",
        skills = listOf(
            HeroSkill("Passive Trait", "Passive", "Enhances basic attacks and critical/attack speed scaling during continuous fire."),
            HeroSkill("Skill 1", "Skill 1", "Primary poke and wave-clearing ability, applying passive marks on struck enemies."),
            HeroSkill("Skill 2", "Skill 2", "Mobility dash or crowd-control tool to reposition away from diving melee threats."),
            HeroSkill("Ultimate", "Ultimate", "High-impact teamfight ability providing burst damage, extended attack range, or crowd control."),
        ),
        bestTeammates = listOf("Tigreal", "Atlas", "Angela", "Minotaur", "Lolita"),
        counterItems = listOf("Wind of Nature", "Blade Armor", "Dominance Ice", "Antique Cuirass"),
        earlyGameTip = "Prioritize gold siege minions. Avoid pushing past river without visual confirmation of enemy roamer and jungler.",
        midGameTip = "Secure the outer Gold Lane turret first. Rotate to mid lane once ahead in items to pressure objectives.",
        lateGameTip = "Always stay behind your tank. Do not face-check bushes alone. Melt frontline targets before chasing low-health enemies.",
    )

    private fun synthesizeMage(hero: Hero) = HeroGuideline(
        heroId = hero.heroId,
        name = hero.name,
        specialty = "Burst / Poke / Area Crowd Control",
        recommendedLane = "Mid Lane",
        battleSpell = BattleSpellRecommendation(
            name = "Flameshot",
            reason = "Knocks back close-range divers and snipes low-HP enemies escaping beyond visual range.",
        ),
        emblem = EmblemRecommendation(
            name = "Custom Mage Emblem",
            talents = listOf(
                "Inspire (+5% Cooldown Reduction)",
                "Bargain Hunter (Equipment items cost 5% less)",
                "Lethal Ignition (Bonus multi-hit burn damage)",
            ),
        ),
        equipmentBuild = listOf(
            EquipmentItem("Arcane Boots", "Movement", "Boots", "+10 Magic Penetration for early game burst."),
            EquipmentItem("Clock of Destiny", "Magic", "Core", "Stacks high HP and Mana for sustained lane dominance."),
            EquipmentItem("Lightning Truncheon", "Magic", "Core", "Deals echoing magic damage scaling with total mana pool."),
            EquipmentItem("Genius Wand", "Magic", "Core", "Reduces enemy magic defense by up to 21 points on hit."),
            EquipmentItem("Holy Crystal", "Magic", "Core", "+100 Magic Power and scales total magic power up to +35%."),
            EquipmentItem("Winter Crown", "Magic", "Situational", "Active grants 2 seconds of complete invulnerability and skill freeze."),
        ),
        skillPriority = "Max Wave-Clear Skill > Crowd Control Skill > Prioritize Ultimate whenever available",
        skillCombo = "Poke with Skill 1 → Stun with Skill 2 → Unleash full Ultimate AoE burst → Finish escaping target with Flameshot",
        skills = listOf(
            HeroSkill("Passive Trait", "Passive", "Amplifies magical power or refunds mana upon successfully landing skill rotations."),
            HeroSkill("Skill 1", "Skill 1", "Long-range projectile designed to rapidly clear mid minion waves and harass laners."),
            HeroSkill("Skill 2", "Skill 2", "Displacement or crowd-control skill that roots or stuns opponents for the team."),
            HeroSkill("Ultimate", "Ultimate", "High-burst area of effect magical damage capable of turning the tide of team fights."),
        ),
        bestTeammates = listOf("Tigreal", "Atlas", "Khufra", "Franco", "Akai"),
        counterItems = listOf("Athena's Shield", "Radiant Armor", "Oracle", "Rose Gold Meteor"),
        earlyGameTip = "Clear mid minion wave in the first 5 seconds, then immediately rotate to either Gold lane or the Lithowanderer.",
        midGameTip = "Camp the river bushes with your roamer. Ambush isolated opponents rotating between lanes.",
        lateGameTip = "Position strictly behind your frontline tanks. Cast your full skill rotation from maximum safe distance.",
    )

    private fun synthesizeAssassin(hero: Hero) = HeroGuideline(
        heroId = hero.heroId,
        name = hero.name,
        specialty = "Chase / Burst / High Mobility Finisher",
        recommendedLane = "Jungle",
        battleSpell = BattleSpellRecommendation(
            name = "Retribution",
            reason = "Mandatory for jungle creep farming, objective securing at Lord/Turtle, and slowing targets with Ice Retribution.",
        ),
        emblem = EmblemRecommendation(
            name = "Custom Assassin Emblem",
            talents = listOf(
                "Thrill (+16 Adaptive Attack)",
                "Seasoned Hunter (+15% Damage to Lord and Turtle)",
                "Killing Spree (Restores 8% Max HP and grants 15% Movement Speed on kill)",
            ),
        ),
        equipmentBuild = listOf(
            EquipmentItem("Ice Hunter Tough Boots", "Movement", "Boots", "Reduces CC duration and slows enemies with Ice Retribution."),
            EquipmentItem("Hunter Strike", "Attack", "Core", "Grants physical penetration and massive 50% movement speed burst on multi-hits."),
            EquipmentItem("Blade of the Heptaseas", "Attack", "Core", "Empowers the first basic attack from bush/stealth with devastating burst."),
            EquipmentItem("Malefic Roar", "Attack", "Core", "Penetrates high armor targets and scales against enemy physical defense."),
            EquipmentItem("Blade of Despair", "Attack", "Luxury", "Maximizes raw physical execution against targets below 50% HP."),
            EquipmentItem("Immortality", "Defense", "Situational", "Provides a second chance to disengage after diving deep into the backline."),
        ),
        skillPriority = "Max Burst Damage Skill > Mobility Dash > Prioritize Ultimate whenever available",
        skillCombo = "Initiate from fog of war with Skill 1 → Cast Ultimate to burst carry → Cast Skill 2 for execution → Disengage with mobility",
        skills = listOf(
            HeroSkill("Passive Trait", "Passive", "Provides bonus critical rate or penetration when striking isolated enemy champions."),
            HeroSkill("Skill 1", "Skill 1", "Rapid gap-closer or dash allowing effortless wall jumps and surprise ganks."),
            HeroSkill("Skill 2", "Skill 2", "High-scaling damage or immunity frame skill that allows dodging enemy retaliation."),
            HeroSkill("Ultimate", "Ultimate", "Lethal execution ability tailored to eliminate squishy marksmen and mages in under 1 second."),
        ),
        bestTeammates = listOf("Angela", "Mathilda", "Floryn", "Tigreal", "Carmilla"),
        counterItems = listOf("Antique Cuirass", "Wind of Nature", "Twilight Armor", "Winter Crown"),
        earlyGameTip = "Prioritize reaching Level 4 before the first Turtle spawns at 2:00. Clear your jungle efficiently without wasting retri.",
        midGameTip = "Track the enemy marksman and mage on the mini-map. Gank overextended side lanes to create numbers advantages.",
        lateGameTip = "Never initiate the 5v5 teamfight. Wait until enemy hard crowd controls are baited out, then dive the squishy backline.",
    )

    private fun synthesizeFighter(hero: Hero) = HeroGuideline(
        heroId = hero.heroId,
        name = hero.name,
        specialty = "Charge / Sustained Physical Damage / Bruiser",
        recommendedLane = "EXP Lane",
        battleSpell = BattleSpellRecommendation(
            name = "Vengeance",
            reason = "Reduces incoming damage by 35% and reflects physical damage back to attackers during frontline team fights.",
        ),
        emblem = EmblemRecommendation(
            name = "Custom Fighter Emblem",
            talents = listOf(
                "Bravery (+Physical Attack)",
                "Festival of Blood (+Spell Vamp stacking on kills)",
                "Brave Smite (Recovers 4% Max HP upon dealing skill damage)",
            ),
        ),
        equipmentBuild = listOf(
            EquipmentItem("Warrior Boots", "Movement", "Boots", "Stacks physical defense with each basic attack received."),
            EquipmentItem("War Axe", "Attack", "Core", "Stacks physical attack and converts damage into true damage during combat."),
            EquipmentItem("Endless Battle", "Attack", "Core", "Triggers true damage basic attacks after casting skills with CDR and lifesteal."),
            EquipmentItem("Brute Force Breastplate", "Defense", "Core", "Increases movement speed and physical/magic defense when casting skills."),
            EquipmentItem("Queen's Wings", "Defense", "Situational", "Grants damage reduction and massive spell vamp when health drops low."),
            EquipmentItem("Immortality", "Defense", "Situational", "Resurrects after death with a shield, allowing continued frontline disruption."),
        ),
        skillPriority = "Max Primary Trade/Sustain Skill > Mobility Dash > Prioritize Ultimate whenever available",
        skillCombo = "Gap close with Skill 2 → Land Skill 1 for CC and trade → Activate Ultimate for combat steroid → Weave empowered basic attacks",
        skills = listOf(
            HeroSkill("Passive Trait", "Passive", "Gains enhanced resilience, spell vamp, or attack damage scaling during sustained combat."),
            HeroSkill("Skill 1", "Skill 1", "Core trading ability with low cooldown to dominate the lane minion wave."),
            HeroSkill("Skill 2", "Skill 2", "Gap closer or shield generation ability to win trades against opposing laners."),
            HeroSkill("Ultimate", "Ultimate", "Game-changing combat steroid, crowd control, or dive ability for team fight disruption."),
        ),
        bestTeammates = listOf("Angela", "Estes", "Luo Yi", "Xavier", "Novaria"),
        counterItems = listOf("Dominance Ice", "Sea Halberd", "Glowing Wand", "Antique Cuirass"),
        earlyGameTip = "Win lane trades to contest the first Turtle. Cut minion waves behind enemy tower if matchup is favorable.",
        midGameTip = "Apply split-push pressure on outer lanes. Force 2 enemies to respond, opening opportunities for your team to take Lord.",
        lateGameTip = "Flank enemy backlines from side bushes. Zone out or eliminate enemy marksmen before they can freely deal damage.",
    )

    private fun synthesizeTank(hero: Hero) = HeroGuideline(
        heroId = hero.heroId,
        name = hero.name,
        specialty = "Crowd Control / Initiator / Teamfight Vanguard",
        recommendedLane = "Roam",
        battleSpell = BattleSpellRecommendation(
            name = "Flicker",
            reason = "Enables surprise Flicker-Initiation combinations to catch multiple enemies off guard.",
        ),
        emblem = EmblemRecommendation(
            name = "Custom Tank Emblem",
            talents = listOf(
                "Vitality (+225 Max HP)",
                "Tenacity (+15 Physical & Magic Defense when below 50% HP)",
                "Concussive Blast (Deals area magic damage based on max HP)",
            ),
        ),
        equipmentBuild = listOf(
            EquipmentItem("Conceal Tough Boots", "Movement", "Boots", "Provides team movement speed burst and active camouflage for ganks."),
            EquipmentItem("Dominance Ice", "Defense", "Core", "Cuts enemy healing in half and reduces surrounding enemy attack speed."),
            EquipmentItem("Athena's Shield", "Defense", "Core", "Absorbs initial burst magic damage from enemy mages with a thick shield."),
            EquipmentItem("Antique Cuirass", "Defense", "Core", "Reduces physical attack of enemies when they strike with skills."),
            EquipmentItem("Blade Armor", "Defense", "Situational", "Reflects basic attack damage back at physical marksmen."),
            EquipmentItem("Immortality", "Defense", "Situational", "Provides resurrection to absorb a second round of enemy skills."),
        ),
        skillPriority = "Max Crowd Control Skill > Shield/Sustain Skill > Prioritize Ultimate whenever available",
        skillCombo = "Conceal active → Flicker into enemy cluster → Unleash Ultimate CC → Follow up with Skill 2 lockdown",
        skills = listOf(
            HeroSkill("Passive Trait", "Passive", "Provides passive defense, shields, or crowd control resilience when absorbing damage."),
            HeroSkill("Skill 1", "Skill 1", "Area of effect slow or poke to assist laners and disrupt enemy rotations."),
            HeroSkill("Skill 2", "Skill 2", "Hard crowd control, displacement, or stun that locks down dangerous targets."),
            HeroSkill("Ultimate", "Ultimate", "Cataclysmic multi-target crowd-control initiation ability that sets up team wipes."),
        ),
        bestTeammates = listOf("Odette", "Claude", "Ixia", "Guinevere", "Pharsa"),
        counterItems = listOf("Demon Hunter Sword", "Malefic Roar", "Glowing Wand", "Purify"),
        earlyGameTip = "Help mid laner clear the first wave rapidly, then provide vision on enemy jungler's first buff camp.",
        midGameTip = "Lead objective takes at Turtle and Lord. Zone enemy junglers away from retribution smite range.",
        lateGameTip = "Protect your carry from assassin flanks. Never initiate unless your damage dealers are within follow-up range.",
    )

    private fun synthesizeSupport(hero: Hero) = HeroGuideline(
        heroId = hero.heroId,
        name = hero.name,
        specialty = "Guard / Healing / Team Enabler",
        recommendedLane = "Roam",
        battleSpell = BattleSpellRecommendation(
            name = "Revitalize",
            reason = "Boosts team sustain and healing received by 25% during critical defensive holdouts.",
        ),
        emblem = EmblemRecommendation(
            name = "Custom Support Emblem",
            talents = listOf(
                "Agility (+4% Movement Speed)",
                "Pull Yourself Together (-15% Battle Spell and Item cooldown)",
                "Focusing Mark (Increases damage dealt by allies by 6%)",
            ),
        ),
        equipmentBuild = listOf(
            EquipmentItem("Favor Rapid Boots", "Movement", "Boots", "Grants high roaming speed and triggers burst healing on low HP allies."),
            EquipmentItem("Flask of the Oasis", "Magic", "Core", "Grants emergency shields to allies when their HP falls below 35%."),
            EquipmentItem("Dominance Ice", "Defense", "Core", "Applies anti-heal aura and reduces enemy attack speed."),
            EquipmentItem("Oracle", "Defense", "Core", "Boosts all healing and shield effects received by 30%."),
            EquipmentItem("Athena's Shield", "Defense", "Situational", "Prevents enemy mages from bursting you down before you can cast heals."),
            EquipmentItem("Immortality", "Defense", "Situational", "Ensures you can survive enemy focus and continue supporting your team."),
        ),
        skillPriority = "Max Primary Heal/Shield Skill > Poke Skill > Prioritize Ultimate whenever available",
        skillCombo = "Buff ally with Skill 1 → Apply slow to approaching enemies with Skill 2 → Cast Ultimate when team takes burst",
        skills = listOf(
            HeroSkill("Passive Trait", "Passive", "Amplifies ally attributes, healing received, or movement speed when near."),
            HeroSkill("Skill 1", "Skill 1", "Direct ally healing, shield generation, or targeted buff."),
            HeroSkill("Skill 2", "Skill 2", "Long-range vision check or slow to keep threats away from your carry."),
            HeroSkill("Ultimate", "Ultimate", "Teamwide protective shield, resurrection, or massive healing aura."),
        ),
        bestTeammates = listOf("Brody", "Claude", "Karrie", "Barats", "Fredrinn"),
        counterItems = listOf("Dominance Ice", "Sea Halberd", "Glowing Wand", "Baxia"),
        earlyGameTip = "Accompany your Gold Lane marksman to secure safe early farm and prevent aggressive enemy trades.",
        midGameTip = "Stick close to your team core. Keep all allies topped off before initiating team fights or Lord takes.",
        lateGameTip = "Do not face-check bushes. Stay between your marksman and tank so you can cast heals and shields without being picked.",
    )

    private companion object {
        const val ASSET_NAME = "hero_guidelines.json"
    }
}
