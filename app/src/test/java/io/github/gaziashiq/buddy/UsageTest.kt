package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.CountedPage
import io.github.gaziashiq.buddy.data.Usage
import io.github.gaziashiq.buddy.data.UsageFacts
import io.github.gaziashiq.buddy.data.UsageMemory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class UsageTest {
    private class Memory(answer: Boolean?) : UsageMemory {
        override val mayCount = MutableStateFlow(answer)
        override var counted = emptySet<String>()
    }

    private val requests = mutableListOf<Request>()
    private var reply = 200
    private val morning = Instant.parse("2026-12-30T04:00:00Z")

    /** Answers every request here, so nothing leaves the computer. */
    private val client = OkHttpClient.Builder().addInterceptor {
        requests += it.request()
        Response.Builder().request(it.request()).protocol(Protocol.HTTP_1_1).code(reply).message("").body("{}".toResponseBody()).build()
    }.build()

    private fun usage(memory: Memory, key: String = "A-EU-1234567890") =
        Usage(client, memory, UsageFacts("1.5.0", "16", debug = false), key)

    private fun sent(request: Request) = Json.parseToJsonElement(Buffer().also { request.body!!.writeTo(it) }.readUtf8()).jsonArray
        .map { it.jsonObject }
    private fun names() = requests.flatMap(::sent).map { event ->
        event.getValue("props").jsonObject["name"]?.jsonPrimitive?.content ?: event.getValue("eventName").jsonPrimitive.content
    }

    @Test fun sendsNothingWithoutAYesOrAKey() = runTest {
        usage(Memory(null)).seen(CountedPage.HEROES, Language.ENGLISH, morning)
        usage(Memory(false)).seen(CountedPage.HEROES, Language.ENGLISH, morning)
        usage(Memory(true), key = "").seen(CountedPage.HEROES, Language.ENGLISH, morning)
        assertTrue(requests.isEmpty())
        assertFalse(usage(Memory(true), key = "").available)
    }

    @Test fun countsEachPageOnceADay() = runTest {
        val memory = Memory(true)
        val usage = usage(memory)
        for (page in listOf(CountedPage.HEROES, CountedPage.HERO, CountedPage.HEROES, CountedPage.HERO)) usage.seen(page, Language.ENGLISH, morning)
        assertEquals(listOf("opened", "heroes", "hero"), names())
        // Also after a restart, but not on the next day.
        usage(memory).seen(CountedPage.HERO, Language.ENGLISH, morning.plusSeconds(3_600))
        assertEquals(3, names().size)
        usage(memory).seen(CountedPage.HERO, Language.ENGLISH, morning.plusSeconds(86_400))
        assertEquals(listOf("opened", "hero"), names().drop(3))
        assertEquals(2, memory.counted.size)
    }

    @Test fun stopsAsSoonAsThePlayerSaysNo() = runTest {
        val memory = Memory(true)
        val usage = usage(memory)
        usage.seen(CountedPage.HEROES, Language.ENGLISH, morning)
        memory.mayCount.value = false
        usage.seen(CountedPage.ITEMS, Language.ENGLISH, morning)
        assertEquals(1, requests.size)
    }

    @Test fun waitsAfterAFailureThenTriesAgain() = runTest {
        val usage = usage(Memory(true))
        reply = 500
        usage.seen(CountedPage.HEROES, Language.ENGLISH, morning)
        usage.seen(CountedPage.ITEMS, Language.ENGLISH, morning.plusSeconds(60))
        assertEquals(1, requests.size)
        reply = 200
        usage.seen(CountedPage.HEROES, Language.ENGLISH, morning.plusSeconds(700))
        assertEquals(listOf("opened", "heroes"), sent(requests.last()).let { names().takeLast(it.size) })
    }

    /** What the app promises to send, and nothing more. */
    @Test fun sendsOnlyWhatThePlayerWasTold() = runTest {
        usage(Memory(true)).seen(CountedPage.LEARN, Language.BANGLA, morning)
        val request = requests.single()
        assertEquals("https://eu.aptabase.com/api/v0/events", request.url.toString())
        assertEquals("A-EU-1234567890", request.header("App-Key"))
        val event = sent(request).last()
        assertEquals(setOf("timestamp", "sessionId", "eventName", "systemProps", "props"), event.keys)
        assertEquals("2026-12-30T04:00:00Z", event.getValue("timestamp").jsonPrimitive.content)
        val system = event.getValue("systemProps").jsonObject
        assertEquals(setOf("isDebug", "osName", "osVersion", "locale", "appVersion", "sdkVersion"), system.keys)
        assertEquals("bn", system.getValue("locale").jsonPrimitive.content)
        assertEquals("""{"name":"learn"}""", event.getValue("props").toString())
    }
}
