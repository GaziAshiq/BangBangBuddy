package io.github.gaziashiq.buddy.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

/** The pages that are counted. Never which hero, item or story was open. */
enum class CountedPage { HEROES, COUNTER, ITEMS, LEARN, HERO, PATCH, STORIES, STORY, TALE, FEEDBACK }

/** What the count keeps on the phone. */
interface UsageMemory {
    /** Null until the player has answered. */
    val mayCount: StateFlow<Boolean?>

    /** What was already sent, as "day name". */
    var counted: Set<String>
}

/** The only facts about the phone that are sent. */
data class UsageFacts(val appVersion: String, val androidVersion: String, val debug: Boolean)

/**
 * Counts how many people use the app and which pages they open, with Aptabase, and only after the player agreed.
 * Each phone sends "opened" and each page at most once a day, so the totals are people, not taps.
 * Without an app [key], as in a build from the public source, nothing is ever asked or sent.
 */
class Usage(
    private val client: OkHttpClient,
    private val memory: UsageMemory,
    private val facts: UsageFacts,
    private val key: String,
) {
    private val url = when {
        key.startsWith("A-EU-") -> "https://eu.aptabase.com/api/v0/events"
        key.startsWith("A-US-") -> "https://us.aptabase.com/api/v0/events"
        else -> null
    }
    val available: Boolean = url != null

    /** New at every start, so one day cannot be tied to another. */
    private val session = UUID.randomUUID().toString()
    private val lock = Mutex()
    private var quietUntil = Instant.MIN

    /** A failure is silent, and is tried again at a later page. */
    suspend fun seen(page: CountedPage, language: Language, now: Instant = Instant.now()) = lock.withLock {
        if (url == null || memory.mayCount.value != true || now < quietUntil) return@withLock
        val day = "${now.atOffset(ZoneOffset.UTC).toLocalDate()} "
        val today = memory.counted.filter { it.startsWith(day) }.toSet()
        val fresh = listOf(OPENED, page.name.lowercase()).filter { day + it !in today }
        if (fresh.isEmpty()) return@withLock
        val request = Request.Builder().url(url)
            .header("App-Key", key)
            .header("User-Agent", "BangBangBuddy/${facts.appVersion} (Android ${facts.androidVersion})")
            .post(body(fresh, language, now).toString().toRequestBody("application/json".toMediaType()))
            .build()
        val sent = try {
            runInterruptible(Dispatchers.IO) { client.newCall(request).execute().use { it.isSuccessful } }
        } catch (_: IOException) {
            false
        }
        if (sent) memory.counted = today + fresh.map { day + it }
        else quietUntil = now.plusSeconds(RETRY_AFTER.inWholeSeconds)
    }

    private fun body(names: List<String>, language: Language, now: Instant): JsonArray = buildJsonArray {
        names.forEach { name ->
            addJsonObject {
                put("timestamp", now.truncatedTo(ChronoUnit.SECONDS).toString())
                put("sessionId", session)
                put("eventName", if (name == OPENED) name else "page")
                putJsonObject("systemProps") {
                    put("isDebug", facts.debug)
                    put("osName", "Android")
                    put("osVersion", facts.androidVersion)
                    put("locale", if (language == Language.BANGLA) "bn" else "en")
                    put("appVersion", facts.appVersion)
                    put("sdkVersion", "bangbangbuddy@1")
                }
                putJsonObject("props") { if (name != OPENED) put("name", name) }
            }
        }
    }

    private companion object {
        const val OPENED = "opened"
        val RETRY_AFTER = 10.minutes
    }
}
