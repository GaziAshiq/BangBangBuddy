package com.drafteye.mlbb.core.network

import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * HMAC-SHA1 signature for Moonton GMS requests.
 *
 * Signing string: `"POST\n" + path + "\n\n" + jsonBody`
 * - `path` starts with `/`, no query, no host.
 * - `jsonBody` is the exact request body bytes sent on the wire (UTF-8).
 * - Key is the enigma string as UTF-8 bytes.
 * Result is the base64 of the 20-byte HMAC digest.
 *
 * Kept as a pure function so tests can re-derive the expected header without
 * touching OkHttp internals.
 */
object HmacSigner {
    fun sign(enigma: String, path: String, jsonBody: String): String {
        val signingString = "POST\n$path\n\n$jsonBody"
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(enigma.toByteArray(Charsets.UTF_8), "HmacSHA1"))
        val digest = mac.doFinal(signingString.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(digest)
    }
}
