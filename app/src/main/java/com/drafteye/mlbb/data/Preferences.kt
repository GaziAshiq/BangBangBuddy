package com.drafteye.mlbb.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Remembers the starred heroes, and the rank and tab the player last looked at. */
class Preferences(context: Context) {
    private val prefs = context.getSharedPreferences("drafteye", Context.MODE_PRIVATE)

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

    private val _starred = MutableStateFlow(
        prefs.getStringSet("starred", null).orEmpty().mapNotNull(String::toIntOrNull).toSet(),
    )
    val starred: StateFlow<Set<Int>> = _starred.asStateFlow()

    fun toggleStar(heroId: Int) {
        val next = _starred.value.let { if (heroId in it) it - heroId else it + heroId }
        _starred.value = next
        prefs.edit { putStringSet("starred", next.map(Int::toString).toSet()) }
    }
}
