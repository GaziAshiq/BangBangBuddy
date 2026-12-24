package io.github.gaziashiq.buddy.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runInterruptible
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.time.Duration.Companion.days

/** A version of this app that can be downloaded from [url]. */
data class Release(val version: String, val url: String) {

    fun isNewerThan(installed: String): Boolean {
        val mine = numbers(version) ?: return false
        val theirs = numbers(installed) ?: return false
        for (i in 0 until maxOf(mine.size, theirs.size)) {
            val difference = mine.getOrElse(i) { 0 } - theirs.getOrElse(i) { 0 }
            if (difference != 0) return difference > 0
        }
        return false
    }

    companion object {
        private const val PROJECT = "GaziAshiq/BangBangBuddy"
        const val LATEST = "https://api.github.com/repos/$PROJECT/releases/latest"
        private const val DOWNLOADS = "https://github.com/$PROJECT/releases/download/"

        private val json = Json { ignoreUnknownKeys = true }

        /** Null when the reply is unusable or its APK is not uploaded yet. */
        fun parse(reply: String): Release? {
            val dto = try {
                json.decodeFromString<ReleaseDto>(reply)
            } catch (_: SerializationException) {
                return null
            }
            val version = dto.tag.removePrefix("v").takeIf { numbers(it) != null } ?: return null
            val apk = dto.assets.map { it.url }.firstOrNull { it.startsWith(DOWNLOADS) && it.endsWith(".apk") }
            return apk?.let { Release(version, it) }
        }

        private fun numbers(version: String): List<Int>? =
            version.split('.').map { it.toIntOrNull() ?: return null }
    }
}

@Serializable
private class ReleaseDto(@SerialName("tag_name") val tag: String, val assets: List<AssetDto> = emptyList())

@Serializable
private class AssetDto(@SerialName("browser_download_url") val url: String)

/** Knows whether GitHub has a newer version than the [installed] one. */
class Updates(private val client: OkHttpClient, private val preferences: Preferences, val installed: String) {

    private val _available = MutableStateFlow(newer(preferences.latestRelease))
    val available: StateFlow<Release?> = _available.asStateFlow()

    /** Asks GitHub at most once a day. A failed check is silent and is tried again at the next start. */
    suspend fun check(now: Long = System.currentTimeMillis()) {
        if (now - preferences.updateCheckedAt in 0 until 1.days.inWholeMilliseconds) return
        val reply = try {
            runInterruptible(Dispatchers.IO) {
                client.newCall(Request.Builder().url(Release.LATEST).build()).execute().use {
                    if (it.isSuccessful) it.body.string() else null
                }
            }
        } catch (_: IOException) {
            null
        }
        val release = reply?.let(Release::parse) ?: return
        preferences.latestRelease = release
        preferences.updateCheckedAt = now
        _available.value = newer(release)
    }

    private fun newer(release: Release?) = release?.takeIf { it.isNewerThan(installed) }
}
