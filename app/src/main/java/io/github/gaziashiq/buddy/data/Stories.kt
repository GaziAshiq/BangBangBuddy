package io.github.gaziashiq.buddy.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The parts of the game's world. The app draws its own map of them. */
enum class Region(val label: String) {
    MONIYAN("Moniyan Empire"),
    NORTHERN_VALE("Northern Vale"),
    ERUDITIO("Eruditio"),
    AGELTA("Agelta Drylands"),
    BARREN("Barren Lands"),
    ABYSS("Abyss"),
    AZRYA("Azrya Woodlands"),
    CADIA("Cadia Riverlands"),
    VONETIS("Vonetis Sea"),
    /** Heroes from the sky and from other worlds. */
    BEYOND("Beyond Dawn"),
}

/** What one hero is to another. */
enum class Bond { FAMILY, LOVE, FRIEND, ENEMY, OTHER }

/**
 * Hero stories, told again in this app's own words. The world and its events are Moonton's.
 * Pictures and voices are only addresses on Moonton's servers; the app never carries them itself.
 * [stories] are in reading order within a region, [tales] in the order they happened.
 */
@Serializable
class Stories(
    val regions: List<Land> = emptyList(),
    val stories: List<Story> = emptyList(),
    val tales: List<Tale> = emptyList(),
) {
    @Serializable
    class Land(
        val id: Region,
        val about: Words,
        val picture: String? = null,
        val places: List<Place> = emptyList(),
        val chapters: List<Chapter> = emptyList(),
    )

    /** Shown with [picture], or else with the picture of the hero [who]. */
    @Serializable
    class Place(val name: String, val about: Words, val picture: String? = null, val who: String? = null)

    @Serializable
    class Chapter(val title: Words, val heroes: List<String>)

    private val byHero by lazy { stories.associateBy { it.hero } }

    /** The ties of each hero, those told in their own story first. */
    private val webs: Map<String, List<Strand>> by lazy {
        val own = stories.flatMap { story -> story.ties.map { story.hero to Strand(it.hero, it.kind, it.how, inEyesOf = story.hero) } }
        val others = stories.flatMap { story -> story.ties.map { it.hero to Strand(story.hero, it.kind, it.how, inEyesOf = story.hero) } }
        (own + others).groupBy({ it.first }, { it.second }).mapValues { (_, strands) -> strands.distinctBy { it.hero } }
    }

    fun of(hero: String): Story? = byHero[hero]
    fun inRegion(region: Region): List<Story> = stories.filter { it.region == region }
    fun land(region: Region): Land? = regions.firstOrNull { it.id == region }
    fun tale(id: String): Tale? = tales.firstOrNull { it.id == id }

    /** The story to read after this one, in the same region. */
    fun after(story: Story): Story? = inRegion(story.region).let { it.getOrNull(it.indexOf(story) + 1) }
    fun after(tale: Tale): Tale? = tales.getOrNull(tales.indexOf(tale) + 1)

    /** Everyone [hero] is tied to, in their own story or in the other's. */
    fun web(hero: String): List<Strand> = webs[hero].orEmpty()

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun parse(text: String): Stories = json.decodeFromString(text)
    }
}

/** [how] is what one of the two is to [inEyesOf]. */
class Strand(val hero: String, val kind: Bond, val how: Words, val inEyesOf: String)

/** [spare] is shown when [picture] does not load; it is there when the picture is not on one of Moonton's own servers. */
@Serializable
class StoryPage(
    @SerialName("en") val english: String,
    @SerialName("bn") val bangla: String,
    val picture: String,
    val spare: String? = null,
) {
    val pictures get() = listOfNotNull(picture, spare)
    fun say(language: Language) = language.say(english, bangla)
}

/** [hero] is the hero's official name. [voice] is one of their lines in the game. */
@Serializable
class Story(
    val hero: String,
    val region: Region,
    val title: Words,
    val hook: Words,
    val pages: List<StoryPage>,
    val ties: List<Tie>,
    val pictures: List<String> = emptyList(),
    val voice: String? = null,
) {
    /** What [hero] is to the hero of the story. */
    @Serializable
    class Tie(val hero: String, val how: Words, val kind: Bond = Bond.OTHER)
}

/** One of the great events of the world, in which several heroes meet. */
@Serializable
class Tale(val id: String, val title: Words, val hook: Words, val pages: List<StoryPage>, val heroes: List<String>)
