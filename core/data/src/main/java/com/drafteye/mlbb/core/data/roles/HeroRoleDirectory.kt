package com.drafteye.mlbb.core.data.roles

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Static hero-to-roles lookup, backed by `assets/hero_roles.json`.
 *
 * Moonton's ranking response doesn't include role info, so we maintain this
 * list manually. It's cheap (35 entries today, will grow linearly with the
 * hero roster) and accurate enough given that Moonton reclassifies heroes at
 * most once every few patches. Updated by editing the JSON and shipping.
 */
@Serializable
private data class HeroRoleEntry(val heroId: Int, val name: String = "", val roles: List<String>)

@Singleton
open class HeroRoleDirectory @Inject constructor(
    @ApplicationContext internal val context: Context,
    private val json: Json,
) {
    private val mutex = Mutex()

    @Volatile private var cache: Map<Int, List<String>>? = null

    suspend fun load(): Map<Int, List<String>> {
        cache?.let { return it }
        return mutex.withLock {
            cache ?: readAssets().also { cache = it }
        }
    }

    fun rolesFor(heroId: Int): List<String> = cache?.get(heroId).orEmpty()

    private suspend fun readAssets(): Map<Int, List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
            json.decodeFromString<List<HeroRoleEntry>>(text)
                .associate { it.heroId to it.roles }
        }.getOrDefault(emptyMap())
    }

    /** Test-only: skip the asset read. */
    internal fun seedForTest(map: Map<Int, List<String>>) { cache = map }

    private companion object { const val ASSET_NAME = "hero_roles.json" }
}
