package io.github.gaziashiq.buddy.ui

import io.github.gaziashiq.buddy.data.Advice
import io.github.gaziashiq.buddy.data.Hero
import io.github.gaziashiq.buddy.data.HeroStanding
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.PairEffect
import io.github.gaziashiq.buddy.data.Rank
import io.github.gaziashiq.buddy.data.RankMeta
import io.github.gaziashiq.buddy.data.Tier
import kotlin.math.abs
import kotlin.math.roundToInt

private const val AVERAGE_PICK = 0.75

/** What stands out beyond the win rate, or null when nothing does. */
fun reason(standing: HeroStanding, language: Language = Language.ENGLISH): String? {
    val rates = standing.rates
    val picks = rates.pick / AVERAGE_PICK
    return when {
        rates.ban >= 25 -> language.say("Banned in ${rates.ban.roundToInt()}% of games", "${rates.ban.roundToInt()}% ম্যাচে ban হয়")
        rates.win >= 53 && picks < 0.5 -> language.say("Wins often, rarely picked", "বেশি জেতে, কম pick হয়")
        picks >= 2.5 -> language.say("Among the most picked", "সবচেয়ে বেশি pick হওয়াদের একজন")
        picks < 0.25 -> language.say("Rarely picked", "খুব কম pick হয়")
        else -> null
    }
}

/** Someone else may spend their ban on this hero, so it is worth waiting to see. */
fun oftenBanned(standing: HeroStanding, language: Language = Language.ENGLISH): String? =
    standing.rates.ban.takeIf { it >= 25 }?.let { language.say("${it.roundToInt()}% banned", "${it.roundToInt()}% ban হয়") }

/** Under half a point is treated as noise. */
fun isMoving(momentum: Double): Boolean = abs(momentum) >= 0.5

/** How a hero's win rate is moving. */
fun trend(momentum: Double?, language: Language = Language.ENGLISH): String = when {
    momentum == null -> ""
    !isMoving(momentum) -> language.say("Holding steady", "আগের মতোই আছে")
    momentum > 0 -> language.say("Getting stronger", "শক্তিশালী হচ্ছে")
    else -> language.say("Getting weaker", "দুর্বল হচ্ছে")
}

fun lanes(hero: Hero, language: Language = Language.ENGLISH): String =
    hero.lanes.joinToString(language.say(" or ", " বা ")) { it.officialTitle }

fun playedAs(hero: Hero, language: Language = Language.ENGLISH): String = language.say(
    "${hero.roles.joinToString(" and ")} for ${lanes(hero)}",
    "${hero.roles.joinToString(" আর ")}, ${lanes(hero, language)}-এর জন্য",
)

/** "in Legend", for use inside a sentence. */
fun rankPhrase(rank: Rank, language: Language): String =
    if (rank == Rank.ALL) language.say("with all ranks combined", "সব rank মিলিয়ে")
    else language.say("in ${rank.label}", "${rank.label}-এ")

/** Two short sentences for the hero page. */
fun verdict(standing: HeroStanding, rank: Rank, language: Language = Language.ENGLISH): String {
    val rates = standing.rates
    val where = rankPhrase(rank, language)
    val strength = language.say("${standing.tier.name} tier $where.", "$where ${standing.tier.name} tier।")
    val picks = rates.pick / AVERAGE_PICK
    val detail = when {
        rates.ban >= 25 -> language.say("Often banned, so have a second choice ready.", "প্রায়ই ban হয়, তাই আরেকটা hero তৈরি রাখো।")
        rates.win >= 53 && picks < 0.5 -> language.say(
            "Strong in the hands of the few who play this hero.", "অল্প কয়েকজন খেলে, কিন্তু তাদের হাতে শক্তিশালী।",
        )
        rates.win >= 53 -> language.say("Wins more than most heroes.", "বেশিরভাগ hero-র চেয়ে বেশি জেতে।")
        rates.win <= 47 -> language.say(
            "Winning is hard right now, so pick only if you know this hero well.",
            "এখন জেতা কঠিন, তাই ভালো পারলে তবেই pick করো।",
        )
        standing.tier <= Tier.A -> language.say("Picked a lot and holding up well.", "অনেক pick হয়, আর ভালোই করছে।")
        else -> language.say(
            "The matchup and your skill matter more than the meta here.",
            "এখানে meta-র চেয়ে matchup আর তোমার skill বেশি গুরুত্বপূর্ণ।",
        )
    }
    return "$strength $detail"
}

/** Fewer points than this between ranks is not worth a warning. */
private const val RANK_GAP = 3.0

/** Warns when a hero does clearly worse, or better, at a rank above [rank]. Null when it holds up. */
fun climbing(
    win: Double,
    rank: Rank,
    winByRank: List<Pair<Rank, Double>>,
    language: Language = Language.ENGLISH,
): String? {
    val above = winByRank.filter { it.first > rank }
    val lowest = above.minByOrNull { it.second } ?: return null
    val highest = above.maxBy { it.second }
    return when {
        lowest.second <= win - RANK_GAP -> language.say(
            "Drops to ${percent(lowest.second)} in ${lowest.first.label}.",
            "${lowest.first.label}-এ win rate কমে ${percent(lowest.second)} হয়।",
        )
        highest.second >= win + RANK_GAP -> language.say(
            "Rises to ${percent(highest.second)} in ${highest.first.label}.",
            "${highest.first.label}-এ win rate বেড়ে ${percent(highest.second)} হয়।",
        )
        else -> null
    }
}

/** The official advice, or null when it names a hero for whom this week's numbers, [opposite], say the reverse. */
fun adviceUnless(opposite: List<PairEffect>, advice: Advice, meta: RankMeta): String? = advice.text.takeIf { text ->
    text.isNotBlank() && opposite.none { pair ->
        val name = meta[pair.heroId]?.hero?.name
        pair.heroId in advice.heroIds || (name != null && Regex("\\b${Regex.escape(name)}\\b").containsMatchIn(text))
    }
}

fun popularity(pick: Double, language: Language = Language.ENGLISH): String {
    val times = pick / AVERAGE_PICK
    return when {
        times >= 1.5 -> "%.1f".format(java.util.Locale.ENGLISH, times).let {
            language.say("$it times an average hero", "গড় hero-র $it গুণ")
        }
        times >= 0.67 -> language.say("About average", "প্রায় গড়ের সমান")
        else -> language.say("Below average", "গড়ের চেয়ে কম")
    }
}

fun difficulty(value: Int, language: Language = Language.ENGLISH): String = when {
    value < 35 -> language.say("Easy to learn", "শেখা সহজ")
    value < 65 -> language.say("Takes some practice", "একটু practice লাগে")
    else -> language.say("Hard to master", "ভালোভাবে শেখা কঠিন")
}
