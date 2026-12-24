package io.github.gaziashiq.buddy.data

/** Bangla keeps the game's own words in English, because that is how players see them in a match. */
enum class Language(val label: String) {
    ENGLISH("English"),
    BANGLA("বাংলা");

    fun say(english: String, bangla: String): String = if (this == BANGLA) bangla else english
}
