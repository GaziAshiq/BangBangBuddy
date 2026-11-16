package com.drafteye.mlbb.core.data.guidelines

import androidx.test.core.app.ApplicationProvider
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.Tier
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HeroGuidelineDirectoryTest {

    private lateinit var directory: HeroGuidelineDirectoryImpl
    private val json = Json { ignoreUnknownKeys = true }

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        directory = HeroGuidelineDirectoryImpl(context, json)
    }

    @Test
    fun `marksman hero returns gold lane guideline with attack build and flicker`() = runTest {
        val hero = Hero(
            heroId = 1,
            name = "Miya",
            imageUrl = "https://example.com/miya.png",
            winRate = 51.5,
            pickRate = 2.0,
            banRate = 0.5,
            tier = Tier.A,
            roles = listOf("Marksman"),
        )

        val guideline = directory.getGuideline(hero)

        assertEquals("Miya", guideline.name)
        assertEquals("Gold Lane", guideline.recommendedLane)
        assertTrue(guideline.equipmentBuild.any { it.category == "Attack" })
        assertTrue(guideline.equipmentBuild.any { it.role == "Boots" })
        assertNotNull(guideline.battleSpell.name)
        assertNotNull(guideline.emblem.name)
        assertFalse(guideline.skillPriority.isBlank())
        assertFalse(guideline.earlyGameTip.isBlank())
    }

    @Test
    fun `tank hero returns roam guideline with defense build and crowd control synergy`() = runTest {
        val hero = Hero(
            heroId = 6,
            name = "Tigreal",
            imageUrl = "https://example.com/tigreal.png",
            winRate = 53.0,
            pickRate = 3.0,
            banRate = 15.0,
            tier = Tier.S,
            roles = listOf("Tank"),
        )

        val guideline = directory.getGuideline(hero)

        assertEquals("Tigreal", guideline.name)
        assertEquals("Roam", guideline.recommendedLane)
        assertTrue(guideline.equipmentBuild.any { it.category == "Defense" })
        assertTrue(guideline.counterItems.isNotEmpty())
        assertTrue(guideline.bestTeammates.isNotEmpty())
    }

    @Test
    fun `custom curated hero returns specific skills and combo`() = runTest {
        val hero = Hero(
            heroId = 88,
            name = "Masha",
            imageUrl = "https://example.com/masha.png",
            winRate = 59.8,
            pickRate = 0.5,
            banRate = 43.0,
            tier = Tier.S,
            roles = listOf("Fighter", "Tank"),
        )

        val guideline = directory.getGuideline(hero)

        assertEquals("Masha", guideline.name)
        assertEquals("EXP Lane", guideline.recommendedLane)
        assertTrue(guideline.skills.isNotEmpty())
        assertTrue(guideline.skillCombo.contains("Ultimate") || guideline.skillCombo.contains("Wild Power"))
    }
}
