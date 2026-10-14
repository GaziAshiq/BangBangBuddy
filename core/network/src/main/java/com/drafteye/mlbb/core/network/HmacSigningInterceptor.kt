package com.drafteye.mlbb.core.network

import com.drafteye.mlbb.core.network.dto.CodeOnlyDto
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okio.Buffer
import java.io.IOException

/**
 * Injects the five static headers on every request, HMAC-signs the exact body
 * bytes with the current enigma, and — on any non-zero response `code` — clears
 * the enigma cache and retries the request exactly once.
 *
 * The basev4 bootstrap endpoint is special-cased: it's not signed (the server
 * issues the enigma *from* that call) and is not retried.
 */
class HmacSigningInterceptor(
    private val enigmaStore: EnigmaStore,
    private val json: Json,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath
        val isBootstrap = path == MoontonConstants.PATH_BASEV4

        val firstAttempt = buildSigned(original, signed = !isBootstrap)
        val response = chain.proceed(firstAttempt)

        if (isBootstrap) return response

        val code = peekCode(response) ?: return response
        if (code == 0) return response

        android.util.Log.w("HmacInterceptor", "Non-zero code=$code path=$path body-prefix=${runCatching { response.peekBody(PEEK_LIMIT).string().take(80) }.getOrDefault("?")}")

        response.close()
        enigmaStore.invalidate()
        val retry = buildSigned(original, signed = true)
        return chain.proceed(retry)
    }

    private fun buildSigned(original: Request, signed: Boolean): Request {
        val bodyBytes = readBody(original)
        val builder = original.newBuilder()
            .header(MoontonConstants.HEADER_APP_ID, MoontonConstants.APP_ID)
            .header(MoontonConstants.HEADER_ACT_ID, MoontonConstants.ACT_ID)
            .header(MoontonConstants.HEADER_LANG, MoontonConstants.LANG)
            .header(MoontonConstants.HEADER_ORIGIN, MoontonConstants.ORIGIN)
            .header(MoontonConstants.HEADER_CONTENT_TYPE, MoontonConstants.CONTENT_TYPE_JSON)

        if (signed) {
            // OkHttp only gracefully handles IOException from interceptors —
            // any other Throwable (e.g. Retrofit's HttpException if basev4
            // itself fails) crashes the Dispatcher thread. Normalise here.
            val enigma = try {
                runBlocking { enigmaStore.getOrFetch() }
            } catch (e: IOException) {
                throw e
            } catch (e: Throwable) {
                throw IOException("Failed to obtain enigma key: ${e.message}", e)
            }
            val signature = HmacSigner.sign(enigma, original.url.encodedPath, bodyBytes.toString(Charsets.UTF_8))
            builder.header(MoontonConstants.HEADER_AUTHORIZATION, signature)
        }
        return builder.build()
    }

    private fun readBody(request: Request): ByteArray {
        val body = request.body ?: return ByteArray(0)
        val buffer = Buffer()
        body.writeTo(buffer)
        return buffer.readByteArray()
    }

    private fun peekCode(response: Response): Int? {
        val peek = response.peekBody(PEEK_LIMIT)
        return runCatching {
            json.decodeFromString(CodeOnlyDto.serializer(), peek.string()).code
        }.getOrNull()
    }

    private companion object {
        const val PEEK_LIMIT: Long = 1_048_576L
    }
}
