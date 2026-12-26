package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Dataset
import io.github.gaziashiq.buddy.data.OfficialParser
import io.github.gaziashiq.buddy.data.Region
import io.github.gaziashiq.buddy.data.Stories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoriesTest {
    private val stories = Stories.parse(ownText("stories").reader().readText())

    @Test fun everyRegionIsDescribedOnce() = assertEquals(Region.entries, stories.regions.map { it.id })

    @Test fun storiesNameRealHeroesOnce() {
        val names = OfficialParser.catalog(official(Dataset.catalog)).map { it.name }.toSet()
        val told = stories.stories.map { it.hero }
        assertEquals(told.size, told.toSet().size)
        assertEquals(emptySet<String>(), (told + stories.stories.flatMap { story -> story.ties.map { it.hero } }).toSet() - names)
        assertTrue(stories.stories.all { story -> story.ties.none { it.hero == story.hero } })
    }

    @Test fun readingOnEndsWithTheRegion() {
        val first = stories.inRegion(Region.AGELTA).first()
        val order = generateSequence(first) { stories.after(it) }.toList()
        assertEquals(stories.inRegion(Region.AGELTA), order)
        assertNull(stories.after(order.last()))
    }

    /** A page has to fit beside the picture, with the same paragraphs in both languages. */
    @Test fun pagesAreShortAndLanguagesAgree() {
        for (story in stories.stories) {
            assertTrue(story.hero, story.pages.size in 4..6)
            for (page in story.pages) {
                assertEquals(page.english, page.english.split("\n\n").size, page.bangla.split("\n\n").size)
                assertTrue(page.english, page.english.split(Regex("\\s+")).size <= 60)
                assertTrue(page.bangla, page.bangla.split(Regex("\\s+")).size <= 60)
            }
            for (line in story.pages + story.title + story.hook + story.ties.map { it.how })
                assertTrue(line.bangla, line.bangla.any { it in '\u0980'..'\u09FF' })
        }
    }
}
