package io.github.gaziashiq.buddy.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

private val tag = Regex("""<font\s+color="([0-9a-fA-F]{6})">|</font>""")

/** Official game colours, lifted where needed so they stay readable on the night background. */
private fun readable(hex: String): Color = when (hex.lowercase()) {
    "fb1f1f" -> Color(0xFFFF8F8A)
    "7f62fe" -> Color(0xFFB7A6FF)
    "a6aafb", "a4aac7" -> Palette.Moonlight
    else -> Color(0xFF000000 or hex.toLong(16))
}

/** The words worth finding at a glance, in both languages. Numbers get weight only, so colour keeps its meaning. */
private val keywords = Regex(
    """(\b(?:[1-4](?:st|nd|rd|th) Skill|Skill [1-4]|Ultimate|Basic Attacks?)\b)""" +
        """|((?i:\b(?:stun(?:s|ned|ning)?|slow(?:s|ed|ing)?|airborne|immobiliz(?:e|es|ed|ing)|suppress(?:es|ed|ing)?""" +
        """|silenc(?:e|es|ed|ing)|taunt(?:s|ed|ing)?|fr(?:eeze|eezes|eezing|ozen)|knock(?:s|ed|ing)? ?back|crowd control|CC|Control Immunity)\b))""" +
        """|((?i:\b(?:shield(?:s|ed|ing)?|heal(?:s|ed|ing)?|HP Regen|recover(?:s|ed|ing)?)\b)|HP ফিরে)""" +
        """|(\d+(?:\.\d+)?(?:%|s\b| (?:second|minute)s?\b| (?:সেকেন্ড|মিনিট)[\u0980-\u09FF]*))""",
)

/** Which button to press, what holds an enemy, and what keeps someone alive. */
object Keyword {
    val Press = Color(0xFF9CC9FF)
    val Control = Palette.Sunrise
    val Save = Palette.Up
}

private fun AnnotatedString.Builder.appendHighlighted(text: String) {
    var position = 0
    for (match in keywords.findAll(text)) {
        append(text.substring(position, match.range.first))
        position = match.range.last + 1
        val color = when {
            match.groups[1] != null -> Keyword.Press
            match.groups[2] != null -> Keyword.Control
            match.groups[3] != null -> Keyword.Save
            else -> Color.Unspecified
        }
        withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) {
            // Keeps "2nd Skill" on one line.
            append(if (color == Keyword.Press) match.value.replace(' ', '\u00A0') else match.value)
        }
    }
    append(text.substring(position))
}

/** Turns the game's `<font color>` markup into styled text and highlights [Keyword]s. Unbalanced tags are dropped. */
fun skillText(source: String): AnnotatedString = buildAnnotatedString {
    var position = 0
    val open = ArrayDeque<Color>()
    fun emit(text: String) {
        val color = open.lastOrNull()
        if (color == null) appendHighlighted(text) else withStyle(SpanStyle(color = color)) { append(text) }
    }
    for (match in tag.findAll(source)) {
        emit(source.substring(position, match.range.first))
        position = match.range.last + 1
        val hex = match.groupValues[1]
        if (hex.isNotEmpty()) open.addLast(readable(hex)) else open.removeLastOrNull()
    }
    emit(source.substring(position))
}

/** Lesson text: `**words**` are bold, and [Keyword]s keep the colours they have in skills. */
fun lessonText(source: String): AnnotatedString = buildAnnotatedString {
    source.split("**").forEachIndexed { index, part ->
        if (index % 2 == 0) append(skillText(part)) else withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(skillText(part)) }
    }
}
