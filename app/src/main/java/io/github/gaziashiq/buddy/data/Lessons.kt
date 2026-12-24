package io.github.gaziashiq.buddy.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class Topic(val title: Words) {
    START(Words("Start here", "এখান থেকে শুরু")),
    LANE(Words("Your lane", "তোমার lane")),
    OBJECTIVE(Words("Turtle and Lord", "Turtle আর Lord")),
    FIGHT(Words("Team fights", "Team fight")),
    DRAFT(Words("Draft", "Draft")),
}

/** Where a lesson sends the player to use what it taught. LANE opens the lesson's own lane. */
enum class LessonLink { LANE, MINE, COUNTER, ITEMS }

/**
 * A short lesson written for this app; nothing in it is official except the item rules it quotes.
 * `**words**` in the points are the ones to remember.
 */
@Serializable
class Lesson(
    val id: String,
    val topic: Topic,
    val title: Words,
    val summary: Words,
    val parts: List<Part>,
    val practice: Words,
    val lane: Lane? = null,
    val moments: List<Moment> = emptyList(),
    val link: LessonLink? = null,
) {
    @Serializable
    class Part(val title: Words, val points: List<Words>)

    /** [time] is the match clock, or a wait such as "+2:00". */
    @Serializable
    class Moment(val time: String, val text: Words)

    companion object {
        fun parse(text: String): List<Lesson> = Json.decodeFromString(text)

        /** Reading order, with the lanes in the player's own order. */
        fun ordered(lessons: List<Lesson>, lanes: List<Lane>): List<Lesson> =
            lessons.sortedWith(compareBy({ it.topic }, { lanes.indexOf(it.lane) }))
    }
}
