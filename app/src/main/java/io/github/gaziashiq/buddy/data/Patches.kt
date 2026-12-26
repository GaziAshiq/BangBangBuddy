package io.github.gaziashiq.buddy.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

/** What a patch did to a hero, as Moonton labels it. */
enum class Shift { NEW, BUFF, NERF, ADJUST }

/** A summary of one game update, written for this app from the public patch notes. */
@Serializable
class Patch(
    val version: String,
    @SerialName("date") private val released: String,
    val heroes: List<Change>,
    /** What changed for everyone. `**words**` are the ones to remember. */
    val game: List<Words>,
) {
    val date: LocalDate get() = LocalDate.parse(released)

    @Serializable
    class Change(val hero: String, val shift: Shift, val text: Words)

    companion object {
        /** Newest first. */
        fun parse(text: String): List<Patch> = Json.decodeFromString<List<Patch>>(text)
            .also { patches -> require(patches.isNotEmpty()) { "No patches" } }
            .sortedByDescending { it.date }
    }
}

/** One hero's change and the patch it came in. */
class PatchChange(val version: String, val shift: Shift, val text: Words)

/** Every changed hero with their changes, newest first. */
fun List<Patch>.byHero(): Map<String, List<PatchChange>> =
    flatMap { patch -> patch.heroes.map { it.hero to PatchChange(patch.version, it.shift, it.text) } }
        .groupBy({ it.first }, { it.second })
