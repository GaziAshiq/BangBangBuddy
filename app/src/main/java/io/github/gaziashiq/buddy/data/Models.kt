package io.github.gaziashiq.buddy.data

import androidx.compose.runtime.Immutable
import java.time.LocalDate

/** [wire] is the value the official service uses for `bigrank`. */
enum class Rank(val wire: String, val label: String) {
    ALL("101", "All ranks"),
    EPIC("5", "Epic"),
    LEGEND("6", "Legend"),
    MYTHIC("7", "Mythic"),
    HONOR("8", "Mythical Honor"),
    GLORY("9", "Mythical Glory");

    /** The rank whose builds are shown at this one. The app has no builds for the two highest ranks. */
    val buildRank: Rank get() = if (this == HONOR || this == GLORY) MYTHIC else this
}

enum class Lane(val label: String, val officialTitle: String) {
    EXP("Exp", "Exp Lane"),
    JUNGLE("Jungle", "Jungle"),
    MID("Mid", "Mid Lane"),
    GOLD("Gold", "Gold Lane"),
    ROAM("Roam", "Roam"),
}

/** The four official 0-100 ratings shown on a hero's page. */
@Immutable
data class Abilities(val durability: Int, val offense: Int, val control: Int, val difficulty: Int)

@Immutable
data class Hero(
    val id: Int,
    val name: String,
    val portraitUrl: String,
    val artUrl: String,
    val lanes: List<Lane>,
    val roles: List<String>,
    val specialities: List<String>,
    val abilities: Abilities,
)

/**
 * All values are percentages (0-100).
 * [pick] is the hero's share of all picks, so an average hero sits near 0.75.
 * [ban] is the share of games in which the hero is banned.
 */
@Immutable
data class Rates(val win: Double, val pick: Double, val ban: Double)

/** Change in the main hero's win rate, in percentage points, with or against [heroId]. */
@Immutable
data class PairEffect(val heroId: Int, val change: Double)

@Immutable
data class HeroPairs(val best: List<PairEffect>, val worst: List<PairEffect>)

@Immutable
data class HeroStats(val rates: Rates, val pairs: HeroPairs)

/** Average win rate over the last [days] days. */
@Immutable
data class WindowWin(val days: Int, val win: Double)

/** Averages by hero id, longest first, all ending on [lastDay]. */
class WinHistory(val lastDay: LocalDate, val byHero: Map<Int, List<WindowWin>>)

@Immutable
data class Skill(val name: String, val iconUrl: String, val cost: String, val description: String)

@Immutable
data class Advice(val text: String, val heroIds: List<Int>)

/** [forms] has one skill list per form; most heroes have a single form. */
@Immutable
data class Guide(
    val story: String,
    val forms: List<List<Skill>>,
    val strong: Advice,
    val weak: Advice,
    val partners: Advice,
)

@Immutable
data class Combo(val title: String, val description: String, val iconUrls: List<String>)
