package io.github.gaziashiq.buddy.data

import kotlinx.serialization.json.Json
import java.security.MessageDigest

/**
 * Bangla for the game's own text. Each line is stored under a hash of the official English line it
 * translates, so this project does not have to carry the English text itself.
 */
class BanglaText(private val byKey: Map<String, String>) {
    val lines: Collection<String> get() = byKey.values

    /** Null when the line is new or a patch has changed it. */
    operator fun get(english: String): String? = byKey[key(english)]

    companion object {
        fun parse(text: String) = BanglaText(Json.decodeFromString<Map<String, String>>(text))

        /** The first 16 hex digits of the line's SHA-256. */
        fun key(english: String): String = MessageDigest.getInstance("SHA-256").digest(english.toByteArray())
            .take(8).joinToString("") { "%02x".format(it) }
    }
}
