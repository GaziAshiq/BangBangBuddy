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

    private val names = OfficialParser.catalog(official(Dataset.catalog)).map { it.name }.toSet()

    @Test fun everyHeroHasOneStory() {
        assertEquals(names.sorted(), stories.stories.map { it.hero }.sorted())
        assertTrue(stories.stories.all { story -> story.ties.none { it.hero == story.hero } })
    }

    @Test fun onlyRealHeroesAreNamed() {
        val named = stories.stories.flatMap { story -> story.ties.map { it.hero } + story.pages.mapNotNull { it.who } } +
            stories.tales.flatMap { tale -> tale.heroes + tale.pages.mapNotNull { it.who } } +
            stories.regions.flatMap { land -> land.places.mapNotNull { it.who } }
        assertEquals(emptySet<String>(), named.toSet() - names)
    }

    /** The shelves and the "next story" button have to agree on the order. */
    @Test fun chaptersHoldTheStoriesOfTheirRegion() {
        for (land in stories.regions)
            assertEquals(land.id.label, stories.inRegion(land.id).map { it.hero }, land.chapters.flatMap { it.heroes })
    }

    @Test fun everyPlaceHasAPicture() =
        assertTrue(stories.regions.flatMap { it.places }.all { it.picture != null || it.who != null })

    @Test fun everyPageOfATaleShowsOneOfItsHeroes() {
        assertEquals(stories.tales.size, stories.tales.map { it.id }.toSet().size)
        for (tale in stories.tales) assertTrue(tale.id, tale.pages.all { it.who in tale.heroes })
    }

    @Test fun bondsAreSeenFromBothSides() {
        for (story in stories.stories) for (tie in story.ties)
            assertTrue("${tie.hero} and ${story.hero}", stories.web(tie.hero).any { it.hero == story.hero })
    }

    @Test fun readingOnEndsWithTheRegion() {
        val first = stories.inRegion(Region.AGELTA).first()
        val order = generateSequence(first) { stories.after(it) }.toList()
        assertEquals(stories.inRegion(Region.AGELTA), order)
        assertNull(stories.after(order.last()))
    }

    /** A page has to fit beside the picture, with the same paragraphs in both languages. */
    @Test fun pagesAreShortAndLanguagesAgree() {
        val books = stories.stories.map { it.hero to it.pages } + stories.tales.map { it.id to it.pages }
        for ((name, pages) in books) {
            assertTrue(name, pages.size in 4..6)
            for (page in pages) {
                assertEquals(page.english, page.english.split("\n\n").size, page.bangla.split("\n\n").size)
                assertTrue(page.english, page.english.split(Regex("\\s+")).size <= 60)
                assertTrue(page.bangla, page.bangla.split(Regex("\\s+")).size <= 60)
                assertTrue(page.bangla, page.bangla.any { it in '\u0980'..'\u09FF' })
            }
        }
        val lines = stories.stories.flatMap { story -> story.ties.map { it.how } + story.title + story.hook } +
            stories.tales.flatMap { listOf(it.title, it.hook) } +
            stories.regions.flatMap { land -> land.places.map { it.about } + land.chapters.map { it.title } + land.about }
        for (line in lines) assertTrue(line.bangla, line.bangla.any { it in '\u0980'..'\u09FF' })
    }
}
