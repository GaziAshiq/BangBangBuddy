package io.github.gaziashiq.buddy.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonTransformingSerializer
import java.io.IOException
import java.time.LocalDate

/** The service answered, but not with data we can use. */
class BadDataException(message: String, cause: Throwable? = null) : IOException(message, cause)

/** Turns raw official replies into app models, and rejects incomplete ones. */
object OfficialParser {
    /** The game has over 130 heroes, so a much shorter list means a broken reply. */
    private const val MIN_HEROES = 100
    private val WINDOWS = listOf(30, 15, 7, 3)

    internal val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    fun catalog(text: String): List<Hero> = complete(
        records<HeroDto>(text).map { dto ->
            val info = dto.hero.data
            if (dto.id == 0 || info.name.isBlank()) throw BadDataException("Hero without an id or a name")
            val shown = info.abilities.map { it.toIntOrNull() ?: 0 }
            Hero(
                id = dto.id,
                name = info.name.trim(),
                portraitUrl = info.head,
                artUrl = dto.art.ifBlank { info.head },
                lanes = info.lanes.mapNotNull { lane ->
                    Lane.entries.firstOrNull { it.officialTitle.equals(lane.data.title.trim(), ignoreCase = true) }
                }.distinct(),
                roles = info.roles.map { it.data.title.trim().replaceFirstChar(Char::uppercase) }
                    .filter { it.isNotEmpty() }.distinct(),
                specialities = info.specialities.filter { it.isNotBlank() }.distinct(),
                abilities = Abilities(
                    durability = shown.getOrElse(0) { 0 },
                    offense = shown.getOrElse(1) { 0 },
                    control = shown.getOrElse(2) { 0 },
                    difficulty = shown.getOrElse(3) { 0 },
                ),
            )
        }.associateBy { it.id },
    ).values.toList()

    fun stats(text: String): Map<Int, HeroStats> = complete(
        records<StatsDto>(text).associate { dto ->
            dto.id to HeroStats(
                rates = rates(dto.win, dto.pick, dto.ban),
                pairs = HeroPairs(best = dto.best.toEffects(dto.id), worst = dto.worst.toEffects(dto.id)),
            )
        },
    )

    /**
     * Each entry is dated with the first day of a window that ends on the newest day, so the
     * n-th newest entry is the average of the last n days. It is not that single day's rate.
     * Single days or weeks cannot be worked out from them: that needs the number of games played,
     * which the service does not give and which changes a lot when a season starts.
     */
    fun winHistory(text: String): WinHistory {
        val dtos = records<WindowsDto>(text)
        val lastDay = dtos.flatMap { it.windows }.maxOfOrNull { it.date }
            ?: throw BadDataException("No dated rates")
        // Also drops the 15-day files that older versions of the app saved.
        if (dtos.maxOf { it.windows.size } < WINDOWS.first()) throw BadDataException("Less than a month of rates")
        return WinHistory(
            lastDay = parseDate(lastDay),
            byHero = complete(dtos.associate { dto -> dto.id to history(dto.windows.sortedByDescending { it.date }) }),
        )
    }

    private fun history(newestFirst: List<WindowDto>): List<WindowWin> {
        val week = newestFirst.getOrNull(6)?.win
        return WINDOWS.mapNotNull { days -> newestFirst.getOrNull(days - 1)?.let { WindowWin(days, it.win * 100) to it.win } }
            // The service repeats the same average for the time before a new hero was out.
            .filterNot { (window, raw) -> window.days > 7 && raw == week }
            .map { it.first }
    }

    fun guides(text: String): Map<Int, Guide> = complete(
        records<GuideDto>(text).associate { dto ->
            dto.id to Guide(
                story = dto.hero.data.story.trim(),
                forms = dto.hero.data.forms.map { form ->
                    form.skills.map { Skill(it.name.trim(), it.icon, it.cost.trim().replace(spaces, "  "), it.description.trim()) }
                }.filter { it.isNotEmpty() },
                strong = dto.relation.strong.toAdvice(),
                weak = dto.relation.weak.toAdvice(),
                partners = dto.relation.partners.toAdvice(),
            )
        },
    )

    fun combos(text: String): Map<Int, List<Combo>> = complete(
        records<ComboDto>(text).groupBy({ it.id }) { dto ->
            Combo(
                title = dto.title.trim().lowercase().replaceFirstChar(Char::uppercase),
                description = dto.description.trim(),
                iconUrls = dto.skills.map { it.data.icon }.filter { it.isNotBlank() },
            )
        },
    )

    private val spaces = Regex("\\s{2,}")

    private fun rates(win: Double, pick: Double, ban: Double) = Rates(win * 100, pick * 100, ban * 100)

    private fun parseDate(text: String) = try {
        LocalDate.parse(text)
    } catch (e: java.time.format.DateTimeParseException) {
        throw BadDataException("Unreadable date", e)
    }

    private fun <T> complete(byHero: Map<Int, T>): Map<Int, T> {
        if (byHero.size < MIN_HEROES) throw BadDataException("Only ${byHero.size} heroes in the reply")
        return byHero
    }

    internal inline fun <reified T> records(text: String): List<T> {
        val envelope = try {
            json.decodeFromString<Envelope<T>>(text)
        } catch (e: SerializationException) {
            throw BadDataException("Unreadable reply", e)
        }
        if (envelope.code != 0) throw BadDataException("Service returned code ${envelope.code}")
        return envelope.data.records.map { it.data }
    }

    private fun List<PairDto>.toEffects(self: Int) =
        filter { it.id > 0 && it.id != self }.map { PairEffect(it.id, it.change * 100) }

    private fun AdviceDto.toAdvice() = Advice(text.trim(), heroIds.filter { it > 0 })
}

@Serializable internal class Envelope<T>(val code: Int = -1, val data: Page<T>)
@Serializable internal class Page<T>(val records: List<Holder<T>> = emptyList())
@Serializable internal class Holder<T>(val data: T)

@Serializable
private class HeroDto(
    @SerialName("hero_id") val id: Int = 0,
    @SerialName("head_big") val art: String = "",
    val hero: Holder<HeroInfoDto>,
)

@Serializable
private class HeroInfoDto(
    val name: String = "",
    val head: String = "",
    @SerialName("abilityshow") val abilities: List<String> = emptyList(),
    @SerialName("speciality") val specialities: List<String> = emptyList(),
    @SerialName("roadsort") @Serializable(LaneList::class) val lanes: List<Holder<LaneDto>> = emptyList(),
    @SerialName("sortid") @Serializable(RoleList::class) val roles: List<Holder<RoleDto>> = emptyList(),
)

@Serializable private class LaneDto(@SerialName("road_sort_title") val title: String = "")
@Serializable private class RoleDto(@SerialName("sort_title") val title: String = "")

@Serializable
private class StatsDto(
    @SerialName("main_heroid") val id: Int,
    @SerialName("main_hero_win_rate") val win: Double,
    @SerialName("main_hero_appearance_rate") val pick: Double,
    @SerialName("main_hero_ban_rate") val ban: Double,
    @SerialName("sub_hero") @Serializable(PairList::class) val best: List<PairDto> = emptyList(),
    @SerialName("sub_hero_last") @Serializable(PairList::class) val worst: List<PairDto> = emptyList(),
)

@Serializable
private class PairDto(
    @SerialName("heroid") val id: Int = 0,
    @SerialName("increase_win_rate") val change: Double = 0.0,
)

@Serializable
private class WindowsDto(
    @SerialName("main_heroid") val id: Int,
    @SerialName("win_rate") val windows: List<WindowDto> = emptyList(),
)

@Serializable
private class WindowDto(
    val date: String,
    @SerialName("win_rate") val win: Double,
)

@Serializable
private class GuideDto(
    @SerialName("hero_id") val id: Int,
    val hero: Holder<GuideInfoDto>,
    val relation: RelationDto = RelationDto(),
)

@Serializable
private class GuideInfoDto(
    val story: String = "",
    @SerialName("heroskilllist") val forms: List<FormDto> = emptyList(),
)

@Serializable private class FormDto(@SerialName("skilllist") val skills: List<SkillDto> = emptyList())

@Serializable
private class SkillDto(
    @SerialName("skillname") val name: String = "",
    @SerialName("skillicon") val icon: String = "",
    @SerialName("skillcd&cost") val cost: String = "",
    @SerialName("skilldesc") val description: String = "",
)

@Serializable
private class RelationDto(
    val strong: AdviceDto = AdviceDto(),
    val weak: AdviceDto = AdviceDto(),
    @SerialName("assist") val partners: AdviceDto = AdviceDto(),
)

@Serializable
private class AdviceDto(
    @SerialName("desc") val text: String = "",
    @SerialName("target_hero_id") val heroIds: List<Int> = emptyList(),
)

@Serializable
private class ComboDto(
    @SerialName("hero_id") val id: Int,
    val title: String = "",
    @SerialName("desc") val description: String = "",
    @SerialName("skill_id") @Serializable(ComboSkillList::class) val skills: List<Holder<ComboSkillDto>> = emptyList(),
)

@Serializable private class ComboSkillDto(@SerialName("skillicon") val icon: String = "")

/** The service fills unused list slots with "" or 0 where an object is expected. */
private open class ObjectsOnly<T : Any>(item: KSerializer<T>) :
    JsonTransformingSerializer<List<T>>(ListSerializer(item)) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
        JsonArray((element as? JsonArray).orEmpty().filterIsInstance<JsonObject>())
}

private object LaneList : ObjectsOnly<Holder<LaneDto>>(Holder.serializer(LaneDto.serializer()))
private object RoleList : ObjectsOnly<Holder<RoleDto>>(Holder.serializer(RoleDto.serializer()))
private object PairList : ObjectsOnly<PairDto>(PairDto.serializer())
private object ComboSkillList : ObjectsOnly<Holder<ComboSkillDto>>(Holder.serializer(ComboSkillDto.serializer()))
