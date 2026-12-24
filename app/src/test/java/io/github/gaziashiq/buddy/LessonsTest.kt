package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Dataset
import io.github.gaziashiq.buddy.data.Lane
import io.github.gaziashiq.buddy.data.Lesson
import io.github.gaziashiq.buddy.data.LessonLink
import io.github.gaziashiq.buddy.data.Topic
import io.github.gaziashiq.buddy.data.Words
import io.github.gaziashiq.buddy.ui.lessonText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LessonsTest {
    private val lessons = Lesson.parse(ownText("lessons").reader().readText())
    private fun Lesson.lines(): List<Words> =
        listOf(title, summary, practice) + moments.map { it.text } + parts.flatMap { it.points + it.title }

    @Test
    fun coversEveryTopicAndLaneOnce() {
        assertEquals(Topic.entries.toSet(), lessons.map { it.topic }.toSet())
        assertEquals(Lane.entries.toSet(), lessons.mapNotNull { it.lane }.toSet())
        assertEquals(Lane.entries.size, lessons.count { it.topic == Topic.LANE })
        assertEquals(lessons.size, lessons.map { it.id }.toSet().size)
        assertTrue(lessons.all { (it.link == LessonLink.LANE) == (it.lane != null) })
    }

    @Test
    fun lanesFollowThePlayersOrder() {
        val order = listOf(Lane.ROAM, Lane.GOLD, Lane.EXP, Lane.JUNGLE, Lane.MID)
        val ordered = Lesson.ordered(lessons, order)
        assertEquals(order, ordered.mapNotNull { it.lane })
        assertEquals(ordered.map { it.topic }.sorted(), ordered.map { it.topic })
        assertEquals(listOf("gold", "map"), ordered.take(2).map { it.id })
    }

    /** Both languages must give the same numbers and mark the same number of phrases. */
    @Test
    fun languagesAgree() {
        val number = Regex("""\d+(?::\d+)?%?""")
        for (line in lessons.flatMap { it.lines() }) {
            fun numbers(text: String) = number.findAll(text).map { it.value }.sorted().toList()
            assertEquals(line.english, numbers(line.english), numbers(line.bangla))
            assertEquals(line.english, line.english.split("**").size, line.bangla.split("**").size)
            assertEquals(line.english, 1, line.english.split("**").size % 2)
            assertFalse(line.bangla, '*' in lessonText(line.bangla).text)
            assertTrue(line.bangla, line.bangla.any { it in '\u0980'..'\u09FF' } || line.bangla.length < 16)
        }
    }

    /** What the Roam and Jungle lessons quote must still be what the game says. */
    @Test
    fun quotedRulesAreOfficial() {
        fun plain(dataset: Dataset) =
            official(dataset).replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ")
        val items = plain(Dataset.items)
        listOf(
            "gains 35% Gold", "Accumulate 1000 Gold", "After 2 minutes, Roaming Blessing can no longer be enchanted",
            "During the first 5 minutes, Minion rewards are reduced to 50%", "lowest Gold among all heroes with active Roaming Blessing",
        ).forEach { assertTrue(it, it in items) }
        val spells = plain(Dataset.spells)
        listOf("Increases Creep rewards by 60%", "Cannot share Minion rewards with allied heroes in the first 5 min")
            .forEach { assertTrue(it, it in spells) }
    }
}
