package io.github.gaziashiq.buddy.data

import kotlin.math.ln
import kotlin.math.sqrt

enum class Tier(val minScore: Double, val meaning: String, val banglaMeaning: String) {
    S(4.0, "Pick or ban first", "আগে pick বা ban করো"),
    A(2.25, "Strong choice", "শক্তিশালী"),
    B(0.0, "Solid", "মোটামুটি ভালো"),
    C(-2.5, "Needs the right game", "সঠিক ম্যাচে কাজে লাগে"),
    D(Double.NEGATIVE_INFINITY, "Struggling now", "এখন দুর্বল"),
}

/**
 * The app's own strength rating, built from the official rates. Change the numbers here to
 * change what counts as meta. The score is roughly in win-rate points above an average hero.
 */
object MetaScore {
    /** Pick share, in percent, at which half of a hero's win rate edge is trusted. */
    private const val HALF_TRUST_PICK = 0.25

    /** Points a hero banned in every game would gain. */
    private const val BAN_WEIGHT = 3.0

    /** Points for each doubling of pick rate over an average hero. */
    private const val PICK_WEIGHT = 0.8
    private const val MAX_PICK_DOUBLINGS = 1.5

    fun score(rates: Rates, heroCount: Int): Double {
        val trust = rates.pick / (rates.pick + HALF_TRUST_PICK)
        val averagePick = 100.0 / heroCount
        val doublings = if (rates.pick > 0) ln(rates.pick / averagePick) / ln(2.0) else -MAX_PICK_DOUBLINGS
        return (rates.win - 50) * trust +
            BAN_WEIGHT * sqrt(rates.ban / 100) +
            PICK_WEIGHT * doublings.coerceIn(-MAX_PICK_DOUBLINGS, MAX_PICK_DOUBLINGS)
    }

    fun tier(score: Double): Tier = Tier.entries.first { score >= it.minScore }
}
