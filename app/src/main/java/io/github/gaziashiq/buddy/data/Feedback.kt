package io.github.gaziashiq.buddy.data

import java.net.URLEncoder

/** What a player wants to tell the developer. Nothing is sent from here: the player's own email app or browser does that. */
data class Feedback(
    val kind: Kind,
    val message: String,
    /** The hero, item or story page it is about. */
    val about: String?,
    /** App and phone versions, or null when the player leaves them out. */
    val phone: String?,
) {
    enum class Kind(val label: String) { PROBLEM("Problem"), IDEA("Idea"), MISTAKE("Mistake") }

    val subject = listOfNotNull(kind.label, about).joinToString(": ")

    val text = listOfNotNull(message.trim(), listOfNotNull(about?.let { "About: $it" }, phone).joinToString("\n").ifEmpty { null })
        .joinToString("\n\n")

    fun email(to: String) = "mailto:$to?subject=${encoded("BangBangBuddy, $subject")}&body=${encoded(text.replace("\n", "\r\n"))}"

    /** A new GitHub issue with the text in place, or null when the text is too long for a link. */
    fun issue(): String? = "$ISSUES?title=${encoded(subject)}&body=${encoded(text)}".takeIf { it.length <= LONGEST_LINK }

    /** A new GitHub issue for the player to paste the text into. */
    fun emptyIssue() = "$ISSUES?title=${encoded(subject)}"

    private fun encoded(value: String) = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private companion object {
        const val ISSUES = "https://github.com/GaziAshiq/BangBangBuddy/issues/new"
        /** GitHub refuses links over about 8,000 characters, and its sign-in page makes them almost twice as long. */
        const val LONGEST_LINK = 4_000
    }
}
