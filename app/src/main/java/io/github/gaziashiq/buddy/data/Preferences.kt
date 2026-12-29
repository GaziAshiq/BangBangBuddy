package io.github.gaziashiq.buddy.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** Remembers the language, the role they play, the starred heroes and their lane order, the lessons practised, and the rank and tab the player last looked at. */
class Preferences(context: Context) : UsageMemory {
    private val prefs = context.getSharedPreferences("buddy", Context.MODE_PRIVATE)

    var rank: Rank
        get() = prefs.getString("rank", null).let { saved -> Rank.entries.firstOrNull { it.name == saved } } ?: Rank.ALL
        set(value) = prefs.edit { putString("rank", value.name) }

    var lane: Lane?
        get() = prefs.getString("lane", null).let { saved -> Lane.entries.firstOrNull { it.name == saved } }
        set(value) = prefs.edit { putString("lane", value?.name) }

    /** Whether the My heroes tab was open rather than a lane. */
    var showMine: Boolean
        get() = prefs.getBoolean("showMine", false)
        set(value) = prefs.edit { putBoolean("showMine", value) }

    private val _laneOrder = MutableStateFlow(
        prefs.getString("laneOrder", null).orEmpty().split(',')
            .mapNotNull { saved -> Lane.entries.firstOrNull { it.name == saved } }
            .let { saved -> (saved + DEFAULT_ORDER).distinct() },
    )
    val laneOrder: StateFlow<List<Lane>> = _laneOrder.asStateFlow()

    /** Puts [lane] directly before [other]. */
    fun moveLane(lane: Lane, other: Lane) {
        val next = (_laneOrder.value - lane).toMutableList().apply { add(indexOf(other), lane) }
        _laneOrder.value = next
        prefs.edit { putString("laneOrder", next.joinToString(",") { it.name }) }
    }

    /** The lane whose bans are shown; null until the player chooses one. */
    private val _banLane = MutableStateFlow(
        prefs.getString("banLane", null).let { saved -> Lane.entries.firstOrNull { it.name == saved } },
    )
    val banLane: StateFlow<Lane?> = _banLane.asStateFlow()

    fun setBanLane(lane: Lane) {
        _banLane.value = lane
        prefs.edit { putString("banLane", lane.name) }
    }

    private val _role = MutableStateFlow(
        prefs.getString("role", null).let { saved -> PlayRole.entries.firstOrNull { it.name == saved } } ?: PlayRole.TANK,
    )
    val role: StateFlow<PlayRole> = _role.asStateFlow()

    fun setRole(role: PlayRole) {
        _role.value = role
        prefs.edit { putString("role", role.name) }
    }

    private val _language = MutableStateFlow(
        prefs.getString("language", null).let { saved -> Language.entries.firstOrNull { it.name == saved } }
            ?: if (Locale.getDefault().language == "bn") Language.BANGLA else Language.ENGLISH,
    )
    val language: StateFlow<Language> = _language.asStateFlow()

    fun setLanguage(language: Language) {
        _language.value = language
        prefs.edit { putString("language", language.name) }
    }

    private val _starred = MutableStateFlow(
        prefs.getStringSet("starred", null).orEmpty().mapNotNull(String::toIntOrNull).toSet(),
    )
    val starred: StateFlow<Set<Int>> = _starred.asStateFlow()

    fun toggleStar(heroId: Int) {
        val next = _starred.value.let { if (heroId in it) it - heroId else it + heroId }
        _starred.value = next
        prefs.edit { putStringSet("starred", next.map(Int::toString).toSet()) }
    }

    private val _practised = MutableStateFlow(prefs.getStringSet("practised", null).orEmpty().toSet())
    val practised: StateFlow<Set<String>> = _practised.asStateFlow()

    fun togglePractised(lessonId: String) {
        val next = _practised.value.let { if (lessonId in it) it - lessonId else it + lessonId }
        _practised.value = next
        prefs.edit { putStringSet("practised", next) }
    }

    private val _storiesRead = MutableStateFlow(prefs.getStringSet("storiesRead", null).orEmpty().toSet())
    /** The heroes whose stories were read to the end. */
    val storiesRead: StateFlow<Set<String>> = _storiesRead.asStateFlow()

    fun readStory(hero: String) {
        val next = _storiesRead.value + hero
        _storiesRead.value = next
        prefs.edit { putStringSet("storiesRead", next) }
    }

    /** The newest release seen on GitHub, and when that was checked. */
    var latestRelease: Release?
        get() = prefs.getString("latestVersion", null)?.let { Release(it, prefs.getString("latestUrl", null) ?: return null) }
        set(value) = prefs.edit { putString("latestVersion", value?.version); putString("latestUrl", value?.url) }

    var updateCheckedAt: Long
        get() = prefs.getLong("updateCheckedAt", 0)
        set(value) = prefs.edit { putLong("updateCheckedAt", value) }

    /** When GitHub was last asked for newer lessons, Bangla and patch summaries. */
    var textCheckedAt: Long
        get() = prefs.getLong("textCheckedAt", 0)
        set(value) = prefs.edit { putLong("textCheckedAt", value) }

    /** The newest game patch whose summary the player has opened. */
    private val _seenPatch = MutableStateFlow(prefs.getString("seenPatch", null))
    val seenPatch: StateFlow<String?> = _seenPatch.asStateFlow()

    fun seePatch(version: String) {
        _seenPatch.value = version
        prefs.edit { putString("seenPatch", version) }
    }

    /** The version whose notice the player closed. */
    private val _closedUpdate = MutableStateFlow(prefs.getString("closedUpdate", null))
    val closedUpdate: StateFlow<String?> = _closedUpdate.asStateFlow()

    fun closeUpdate(version: String) {
        _closedUpdate.value = version
        prefs.edit { putString("closedUpdate", version) }
    }

    private val _mayCount = MutableStateFlow(if (prefs.contains("mayCount")) prefs.getBoolean("mayCount", false) else null)
    override val mayCount: StateFlow<Boolean?> = _mayCount.asStateFlow()

    fun setMayCount(yes: Boolean) {
        _mayCount.value = yes
        prefs.edit { putBoolean("mayCount", yes) }
    }

    override var counted: Set<String>
        get() = prefs.getStringSet("counted", null).orEmpty().toSet()
        set(value) = prefs.edit { putStringSet("counted", value) }

    private companion object {
        val DEFAULT_ORDER = listOf(Lane.ROAM, Lane.GOLD, Lane.EXP, Lane.JUNGLE, Lane.MID)
    }
}
