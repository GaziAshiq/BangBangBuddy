package io.github.gaziashiq.buddy.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The lands of the game's world. The app draws its own map of them. */
enum class Region(val label: String) {
    NORTHERN_VALE("Northern Vale"),
    MONIYAN("Moniyan Empire"),
    AGELTA("Agelta Drylands"),
    BARREN("Barren Lands"),
    ABYSS("Abyss"),
    AZRYA("Azrya Woodlands"),
    CADIA("Cadia Riverlands"),
    VONETIS("Vonetis Sea"),
}

/**
 * Hero stories, told again in this app's own words. The world and its events are Moonton's.
 * [stories] are in reading order within a region.
 */
@Serializable
class Stories(val regions: List<Land> = emptyList(), val stories: List<Story> = emptyList()) {
    /** [picture] is the address of an official picture; the app never carries the picture itself. */
    @Serializable
    class Land(val id: Region, val about: Words, val picture: String? = null)

    fun of(hero: String): Story? = stories.firstOrNull { it.hero == hero }
    fun inRegion(region: Region): List<Story> = stories.filter { it.region == region }
    fun land(region: Region): Land? = regions.firstOrNull { it.id == region }

    /** The story to read after this one, in the same region. */
    fun after(story: Story): Story? = inRegion(story.region).let { it.getOrNull(it.indexOf(story) + 1) }

    companion object {
        fun parse(text: String): Stories = Json.decodeFromString(text)
    }
}

/** [hero] is the hero's official name. */
@Serializable
class Story(
    val hero: String,
    val region: Region,
    val title: Words,
    val hook: Words,
    val pages: List<Words>,
    val ties: List<Tie>,
) {
    /** What [hero] is to the hero of the story. */
    @Serializable
    class Tie(val hero: String, val how: Words)
}
