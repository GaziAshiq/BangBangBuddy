package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Advice
import io.github.gaziashiq.buddy.data.Armory
import io.github.gaziashiq.buddy.data.BadDataException
import io.github.gaziashiq.buddy.data.BanglaText
import io.github.gaziashiq.buddy.data.Dataset
import io.github.gaziashiq.buddy.data.GearParser
import io.github.gaziashiq.buddy.data.Guide
import io.github.gaziashiq.buddy.data.HeroLearning
import io.github.gaziashiq.buddy.data.HeroPairs
import io.github.gaziashiq.buddy.data.ItemType
import io.github.gaziashiq.buddy.data.Lane
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.OfficialParser
import io.github.gaziashiq.buddy.data.Rank
import io.github.gaziashiq.buddy.ui.skillText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.InputStream

fun ownText(name: String): InputStream = File("src/main/assets/text/$name.json").inputStream()

class GearTest {
    private fun seed(dataset: Dataset) = official(dataset)

    private fun shippedBuilds(rank: Rank) =
        GearParser.builds(official(Dataset.buildsFile(rank)))

    private val wordbook = GearParser.wordbook(
        ownText("bangla-items").reader().readText(), ownText("item-advice").reader().readText(),
    )
    private val items = GearParser.items(seed(Dataset.items))
    private val spells = GearParser.spells(seed(Dataset.spells))
    private val talents = GearParser.talents(seed(Dataset.talents))
    private val names = GearParser.itemNames(seed(Dataset.itemNames)).filter { name -> items.none { it.id == name.id } }
    private val armory = Armory(items + names, spells, talents, wordbook)

    private val lines = (items.flatMap { it.effects } + (spells + talents).flatMap { it.effects }).distinct()

    private val heroText = BanglaText.parse(ownText("bangla-heroes").reader().readText())
    private val heroLines = OfficialParser.guides(seed(Dataset.guides)).values.flatMap { guide ->
        guide.forms.flatten().map { it.description } +
            listOf(guide.story, guide.strong.text, guide.weak.text, guide.partners.text)
    }.plus(OfficialParser.combos(seed(Dataset.combos)).values.flatten().map { it.description })
        .flatMap { it.lines() }.map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    @Test
    fun everyOfficialLineHasBangla() {
        assertEquals(emptyList<String>(), lines.filter { wordbook.bangla[it] == null })
        assertEquals(emptyList<String>(), heroLines.filter { heroText[it] == null })
    }

    @Test
    fun aChangedLineIsTheOnlyOneLeftInEnglish() {
        val known = heroLines.first()
        val none = HeroPairs(emptyList(), emptyList())
        val nothing = Advice("", emptyList())
        val learning = HeroLearning(Guide("", emptyList(), nothing, nothing, nothing), emptyList(), none, emptyList(), heroText)
        assertEquals("${heroText[known]}\n\nNew text", learning.say("$known\n\nNew text", Language.BANGLA))
        assertEquals(known, learning.say(known, Language.ENGLISH))
    }

    /** A wrong number is the worst mistake a translation can make. */
    @Test
    fun banglaKeepsEveryNumberAndColour() {
        val number = Regex("""\d+(?:\.\d+)?""")
        val markup = Regex("<[^>]+>")
        for (english in lines + heroLines) {
            val bangla = wordbook.bangla[english] ?: heroText[english]!!
            fun numbers(text: String) = number.findAll(text.replace(markup, "")).map { it.value }.sorted().toList()
            fun tags(text: String) = markup.findAll(text).map { it.value }.sorted().toList()
            assertEquals(english, numbers(english), numbers(bangla))
            assertEquals(english, tags(english), tags(bangla))
        }
    }

    @Test
    fun noGameMarkupIsShown() = (lines + heroLines + heroText.lines).forEach { assertFalse(it, Regex("""[<>]|\*\*""").containsMatchIn(skillText(it).text)) }

    @Test
    fun changedOfficialTextStaysEnglish() {
        val line = lines.first()
        assertEquals(wordbook.bangla[line], armory.effect(line, Language.BANGLA))
        assertEquals(line, armory.effect(line, Language.ENGLISH))
        assertEquals("$line new", armory.effect("$line new", Language.BANGLA))
    }

    @Test
    fun everyFullItemHasAdvice() {
        // Four free switches that only allow or block one ally's skill.
        val switches = setOf(1111, 1112, 1113, 1114)
        val missing = armory.items.filter { !it.isPart && it.id !in switches && armory.advice(it.id, Language.BANGLA) == null }
        assertEquals(emptyList<String>(), missing.map { it.name })
        for (type in ItemType.entries) assertTrue(type.name, armory.items.any { it.type == type })
    }

    @Test
    fun readsStatsAndRecipes() {
        val halberd = armory.item(3013)!!
        assertEquals(listOf("+80 Extra Physical Attack", "+20% Extra Attack Speed"), halberd.stats)
        assertEquals(setOf("Legion Sword", "Regular Spear"), armory.madeFrom(halberd).map { it.name }.toSet())
        assertEquals("+15 Physical Penetration", armory.item(3009)!!.stats.first())
    }

    @Test
    fun everyHeroHasUsableBuildsAtEveryRank() {
        val heroes = OfficialParser.catalog(seed(Dataset.catalog))
        for (rank in Rank.entries) {
            val builds = shippedBuilds(rank.buildRank)
            for (hero in heroes) {
                val byLane = builds.getValue(hero.id)
                assertTrue("${hero.name} $rank", hero.lanes.all { !byLane[it].isNullOrEmpty() })
                for ((_, list) in byLane) assertEquals(hero.name, list.size, list.map { it.itemIds.toSet() }.distinct().size)
                byLane.values.flatten().forEach { build ->
                    assertTrue(hero.name, build.itemIds.size in 3..6 && build.itemIds.all { armory.item(it) != null })
                    build.setups.forEach { setup ->
                        assertNotNull(hero.name, armory.spell(setup.spellId))
                        assertTrue(hero.name, setup.talentIds.all { armory.talent(it) != null })
                        assertTrue(setup.win in 0.0..100.0 && setup.pick in 0.0..100.0)
                    }
                }
            }
        }
    }

    /** The lane numbers are not documented. Retribution is the Jungle spell, so it shows if they ever change. */
    @Test
    fun junglersUseRetributionInTheJungle() {
        val junglers = OfficialParser.catalog(seed(Dataset.catalog)).filter { it.lanes == listOf(Lane.JUNGLE) }
        val builds = shippedBuilds(Rank.ALL)
        val right = junglers.count { hero ->
            builds.getValue(hero.id).getValue(Lane.JUNGLE).any { build -> build.setups.any { it.spellId == 20020 } }
        }
        assertTrue("$right of ${junglers.size}", right >= junglers.size * 0.9)
    }

    @Test
    fun rejectsBrokenReplies() {
        for (bad in listOf("", """{"code":0,"data":{"records":[]}}""")) {
            assertThrows(BadDataException::class.java) { GearParser.items(bad) }
            assertThrows(BadDataException::class.java) { GearParser.builds(bad) }
            assertThrows(BadDataException::class.java) { GearParser.spells(bad) }
        }
    }
}
