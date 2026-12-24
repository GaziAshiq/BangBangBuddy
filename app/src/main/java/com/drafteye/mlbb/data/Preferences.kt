package com.drafteye.mlbb.data

import android.content.Context
import androidx.core.content.edit

/** Remembers the rank and lane the player last looked at. */
class Preferences(context: Context) {
    private val prefs = context.getSharedPreferences("drafteye", Context.MODE_PRIVATE)

    var rank: Rank
        get() = prefs.getString("rank", null).let { saved -> Rank.entries.firstOrNull { it.name == saved } } ?: Rank.ALL
        set(value) = prefs.edit { putString("rank", value.name) }

    var lane: Lane?
        get() = prefs.getString("lane", null).let { saved -> Lane.entries.firstOrNull { it.name == saved } }
        set(value) = prefs.edit { putString("lane", value?.name) }
}
