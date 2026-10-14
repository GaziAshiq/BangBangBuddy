package com.drafteye.mlbb.feature.draft.engine

import com.drafteye.mlbb.core.model.Hero

/**
 * A scored draft candidate. During ban phases [banThreatScore] is the
 * dominant signal and the pick-specific components are 0.0; during pick
 * phases all five components are populated and [banThreatScore] is 0.0.
 */
data class Suggestion(
    val hero: Hero,
    val overallScore: Double,
    val counterScore: Double = 0.0,
    val synergyScore: Double = 0.0,
    val metaScore: Double = 0.0,
    val laneFitScore: Double = 0.0,
    val compBalanceScore: Double = 0.0,
    val banThreatScore: Double = 0.0,
)
