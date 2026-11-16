package com.drafteye.mlbb.core.data.guidelines

import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.HeroGuideline

/**
 * Deep module presenting a small, cohesive interface for retrieving official,
 * patch-accurate MLBB hero guidelines, equipment builds, and tactical gameplay tips.
 */
interface HeroGuidelineDirectory {
    suspend fun getGuideline(hero: Hero): HeroGuideline
}
