package com.drafteye.mlbb.core.network

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import java.util.Base64

class HmacSigningInterceptorTest {

    private lateinit var server: MockWebServer

    @Before fun setUp() {
        server = MockWebServer().also { it.start() }
    }

    @After fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `Authorization header equals hand-computed HMAC-SHA1 base64`() {
        val enigma = "test-enigma"
        val path = "/api/gms/source/2669606/2756569"
        val body = "{\"a\":1}"

        // Hand-compute expected signature using a separate code path.
        val mac = Mac.getInstance("HmacSHA1").apply {
            init(SecretKeySpec(enigma.toByteArray(Charsets.UTF_8), "HmacSHA1"))
        }
        val expected = Base64.getEncoder().encodeToString(
            mac.doFinal("POST\n$path\n\n$body".toByteArray(Charsets.UTF_8))
        )

        server.enqueue(MockResponse().setBody("""{"code":0}"""))

        val store = EnigmaStore { enigma }
        val client = OkHttpClient.Builder()
            .addInterceptor(HmacSigningInterceptor(store, Json { ignoreUnknownKeys = true }))
            .build()

        val request = Request.Builder()
            .url(server.url(path))
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { /* consume */ }

        val recorded = server.takeRequest()
        assertEquals(expected, recorded.getHeader(MoontonConstants.HEADER_AUTHORIZATION))
        assertEquals(MoontonConstants.APP_ID, recorded.getHeader(MoontonConstants.HEADER_APP_ID))
        assertEquals(MoontonConstants.ACT_ID, recorded.getHeader(MoontonConstants.HEADER_ACT_ID))
        assertEquals(MoontonConstants.LANG, recorded.getHeader(MoontonConstants.HEADER_LANG))
        assertEquals(MoontonConstants.ORIGIN, recorded.getHeader(MoontonConstants.HEADER_ORIGIN))
    }

    @Test
    fun `non-zero code invalidates enigma and retries once`() {
        var fetchCount = 0
        val store = EnigmaStore {
            fetchCount++
            if (fetchCount == 1) "stale" else "fresh"
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(HmacSigningInterceptor(store, Json { ignoreUnknownKeys = true }))
            .build()

        server.enqueue(MockResponse().setBody("""{"code":101,"message":"bad sig"}"""))
        server.enqueue(MockResponse().setBody("""{"code":0}"""))

        val request = Request.Builder()
            .url(server.url("/api/gms/source/2669606/2756569"))
            .post("{}".toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { /* consume */ }

        assertEquals(2, server.requestCount)
        assertEquals(2, fetchCount) // original fetch + one after invalidate
    }

    @Test
    fun `basev4 is unsigned and not retried`() {
        val store = EnigmaStore { error("should not fetch on basev4") }
        val client = OkHttpClient.Builder()
            .addInterceptor(HmacSigningInterceptor(store, Json { ignoreUnknownKeys = true }))
            .build()

        server.enqueue(MockResponse().setBody("""{"code":0,"data":{"server":{"enigma":"E"}}}"""))

        val request = Request.Builder()
            .url(server.url(MoontonConstants.PATH_BASEV4))
            .post("{}".toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { /* consume */ }

        val recorded = server.takeRequest()
        assertEquals(null, recorded.getHeader(MoontonConstants.HEADER_AUTHORIZATION))
        assertEquals(1, server.requestCount)
    }
}
