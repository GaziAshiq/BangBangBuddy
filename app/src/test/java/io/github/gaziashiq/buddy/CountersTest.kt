package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Counters
import io.github.gaziashiq.buddy.data.Dataset
import io.github.gaziashiq.buddy.data.GearParser
import io.github.gaziashiq.buddy.data.ItemType
import io.github.gaziashiq.buddy.data.OfficialParser
import io.github.gaziashiq.buddy.data.PlayRole
import androidx.compose.ui.text.font.FontWeight
import io.github.gaziashiq.buddy.ui.Focus
import io.github.gaziashiq.buddy.ui.Keyword
import io.github.gaziashiq.buddy.ui.skillText
import io.github.gaziashiq.buddy.ui.steps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CountersTest {
    private fun seed(dataset: Dataset) = official(dataset)
    private val counters = Counters.parse(ownText("counters").reader().readText())
    private val heroes = OfficialParser.catalog(seed(Dataset.catalog))
    private val items = GearParser.items(seed(Dataset.items)).associateBy { it.id }
    private fun team(vararg names: String) = names.map { name -> heroes.first { it.name == name } }
    private fun names(role: PlayRole, vararg enemies: String) =
        counters.against(team(*enemies), role).map { items.getValue(it.itemId).name }

    @Test
    fun everyHeroIsJudgedAndAnswered() {
        assertEquals(heroes.map { it.name }.toSet(), counters.traits.keys)
        assertEquals(emptyList<String>(), heroes.filter { counters.against(it).isEmpty() }.map { it.name })
    }

    /** The damage types must agree with the official skill text when it names only one. */
    @Test
    fun damageTypesMatchTheSkills() {
        val guides = OfficialParser.guides(seed(Dataset.guides))
        for (hero in heroes) {
            val text = guides.getValue(hero.id).forms.flatten().joinToString { it.description }.replace(Regex("<[^>]+>"), "")
            val traits = counters.traits.getValue(hero.name)
            val physical = "Physical Damage" in text
            val magic = "Magic Damage" in text
            assertTrue(hero.name, traits.any { it in "PM" })
            if (physical && !magic) assertTrue(hero.name, 'P' in traits && 'M' !in traits)
            if (magic && !physical) assertTrue(hero.name, 'M' in traits && 'P' !in traits)
        }
    }

    @Test
    fun rulesUseRealItemsAndTraits() {
        for (rule in counters.rules) {
            assertEquals(rule.boots, items.getValue(rule.item).type == ItemType.BOOTS)
            assertTrue(rule.against, rule.against in counters.threats && rule.against.all { it in "PMBSUDHVTC" })
        }
        assertTrue(counters.traits.values.all { own -> own.all { it in "PMBSUDHVTC" } })
    }

    /** The items named as answers to healing must still be the ones that weaken it. */
    @Test
    fun healingAnswersReallyWeakenHealing() {
        val answers = counters.rules.filter { it.against == "H" }.map { it.item }.toSet()
        assertEquals(items.values.filter { item -> item.effects.any { "Lifebane" in it } }.map { it.id }.toSet(), answers)
    }

    @Test
    fun healersCallForAntiHealInEveryRole() {
        for (role in PlayRole.entries) {
            assertTrue("$role", names(role, "Floryn", "Estes").first() in listOf("Sea Halberd", "Glowing Wand", "Dominance Ice"))
        }
    }

    @Test
    fun marksmenCallForBladeArmorOnATank() = assertEquals("Blade Armor", names(PlayRole.TANK, "Miya", "Layla", "Bruno").first())

    @Test
    fun suggestsOnePairOfBootsAndOnlyForAWholeTeam() {
        val physical = names(PlayRole.TANK, "Miya", "Saber", "Tigreal", "Akai", "Eudora")
        assertEquals(1, physical.count { "Boots" in it })
        assertEquals(0, names(PlayRole.TANK, "Tigreal").count { "Boots" in it })
    }

    @Test
    fun highlightsKeywordsInBothLanguages() {
        fun marked(text: String) = skillText(text).run { spanStyles.filter { it.item.fontWeight == FontWeight.Bold }.map { this.text.substring(it.start, it.end) to it.item.color } }
        val bangla = marked("2nd Skill দিয়ে 3 সেকেন্ডের জন্য stun করো, তারপর shield নাও")
        assertEquals(listOf("2nd\u00A0Skill", "3 সেকেন্ডের", "stun", "shield"), bangla.map { it.first })
        assertEquals(listOf(Keyword.Press, Keyword.Control, Keyword.Save), bangla.map { it.second }.filterIndexed { i, _ -> i != 1 })
        assertEquals(listOf("slowing", "30%", "2s"), marked("slowing them by 30% for 2s").map { it.first })
        assertEquals(1, skillText("""<font color="26e407">HP Regen</font>""").spanStyles.size)
    }

    @Test
    fun focusCoversBanglaAndEnglishAlike() {
        val text = skillText("Enemy **ঝাঁপ দিলেই stun** মারো")
        assertEquals("Enemy ঝাঁপ দিলেই stun মারো", text.text)
        val focus = text.spanStyles.filter { it.item.background == Focus.background }
        assertEquals("ঝাঁপ দিলেই stun", text.text.substring(focus.minOf { it.start }, focus.maxOf { it.end }))
    }

    @Test
    fun combosSplitIntoSteps() {
        assertEquals(listOf("আগে **2nd Skill** দাও।", "তারপর Ultimate।"), steps("আগে **2nd Skill** দাও। তারপর Ultimate।"))
        assertEquals(listOf("Use Skill 2 first.", "Then deal 1.5 times the damage."), steps("Use Skill 2 first. Then deal 1.5 times the damage."))
    }
}
