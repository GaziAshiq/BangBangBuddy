package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Dataset
import io.github.gaziashiq.buddy.data.HeroRepository
import io.github.gaziashiq.buddy.data.OfficialParser
import io.github.gaziashiq.buddy.data.Rank
import io.github.gaziashiq.buddy.ui.adviceUnless
import io.github.gaziashiq.buddy.ui.climbing
import io.github.gaziashiq.buddy.ui.signed
import io.github.gaziashiq.buddy.ui.skillText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class WordingTest {
    @Test
    fun coloursMarkedText() {
        val text = skillText("Deals 300<font color=\"fba51f\"> (+0.5)</font> damage</font>.")
        assertEquals("Deals 300 (+0.5) damage.", text.text)
        assertEquals(1, text.spanStyles.size)
    }

    @Test
    fun noOfficialDescriptionLeaksMarkup() {
        val guides = OfficialParser.guides(official(Dataset.guides))
        guides.values.flatMap { it.forms.flatten() }.forEach { assertFalse(it.name, '<' in skillText(it.description).text) }
    }

    @Test
    fun signsChanges() {
        assertEquals("+1.3", signed(1.26))
        assertEquals("0.0", signed(-0.04))
        assertEquals("0.0", signed(0.0))
        assertEquals("\u22120.4", signed(-0.42))
    }

    @Test
    fun warnsAboutHigherRanksOnly() {
        val byRank = listOf(Rank.EPIC to 55.2, Rank.LEGEND to 53.5, Rank.MYTHIC to 50.4, Rank.GLORY to 44.5)
        assertEquals("Drops to 44.5% in Mythical Glory.", climbing(53.5, Rank.LEGEND, byRank))
        assertNull(climbing(44.5, Rank.GLORY, byRank))
        assertNull(climbing(51.0, Rank.LEGEND, listOf(Rank.EPIC to 40.0, Rank.MYTHIC to 50.0)))
        assertEquals("Rises to 54.0% in Mythic.", climbing(49.0, Rank.EPIC, listOf(Rank.MYTHIC to 54.0)))
    }

    @Test
    fun hidesAdviceThatTheNumbersContradict() {
        fun <T> read(dataset: Dataset, parse: (String) -> T) = parse(official(dataset))
        val legend = HeroRepository.combine(
            Rank.LEGEND,
            read(Dataset.catalog, OfficialParser::catalog),
            read(Dataset.stats(Rank.LEGEND), OfficialParser::stats),
            read(Dataset.windows(Rank.LEGEND), OfficialParser::winHistory),
        )
        val guides = read(Dataset.guides, OfficialParser::guides)
        fun strong(name: String): String? {
            val own = legend.standings.first { it.hero.name == name }
            return adviceUnless(own.pairs.worst.filter { it.change < 0 }, guides.getValue(own.hero.id).strong, legend)
        }
        assertNull("the guide says she counters Lolita", strong("Floryn"))
        assertNotNull(strong("Natan"))
    }
}
