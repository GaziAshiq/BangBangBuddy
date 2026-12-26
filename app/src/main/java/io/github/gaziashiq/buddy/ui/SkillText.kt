package io.github.gaziashiq.buddy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.gaziashiq.buddy.data.Language

/** The game's colour tags, and this app's own `**` round the words to focus on. */
private val markup = Regex("""<font\s+color="([0-9a-fA-F]{6})">|</font>|\*\*""")

/** How a number grows, such as "(+0.6 Total Magic Power)". */
private val growth = Regex("""^\s*\(\s*\+""")

private val bangla = Regex("[\\u0980-\\u09FF]")
private val english = Regex("""[A-Za-z][A-Za-z']*(?:[ -][A-Za-z][A-Za-z']*)*""")

/** Official game colours, lifted where needed so they stay readable on the night background. */
private fun readable(hex: String): Color = when (hex.lowercase()) {
    "fb1f1f" -> Keyword.Physical
    "7f62fe" -> Keyword.Magic
    "a6aafb", "a4aac7" -> Palette.Moonlight
    else -> Color(0xFF000000 or hex.toLong(16))
}

/** The words worth finding at a glance, in both languages. Numbers get weight only, so colour keeps its meaning. */
private val keywords = Regex(
    """(\b(?:[1-4](?:st|nd|rd|th) Skill|Skill [1-4]|Ultimate|Basic Attacks?)\b)""" +
        """|((?i:\b(?:stun(?:s|ned|ning)?|slow(?:s|ed|ing)?|airborne|immobiliz(?:e|es|ed|ing)|suppress(?:es|ed|ing)?""" +
        """|silenc(?:e|es|ed|ing)|taunt(?:s|ed|ing)?|fr(?:eeze|eezes|eezing|ozen)|knock(?:s|ed|ing)? ?back|crowd control|CC|Control Immunity)\b))""" +
        """|((?i:\b(?:shield(?:s|ed|ing)?|heal(?:s|ed|ing)?|HP Regen|recover(?:s|ed|ing)?)\b)|HP ফিরে)""" +
        """|(Physical Damage)|(Magic Damage)""" +
        """|(\d+(?:\.\d+)?(?:%|s\b| (?:second|minute)s?\b| (?:সেকেন্ড|মিনিট)[\u0980-\u09FF]*))""",
)

/** Which button to press, what holds an enemy, what keeps someone alive, and the two kinds of damage. */
object Keyword {
    val Press = Color(0xFF9CC9FF)
    val Control = Palette.Sunrise
    val Save = Palette.Up
    val Physical = Color(0xFFFF8F8A)
    val Magic = Color(0xFFB7A6FF)
    private val groups = listOf(Press, Control, Save, Physical, Magic)

    internal fun color(match: MatchResult) =
        groups.withIndex().firstOrNull { (index, _) -> match.groups[index + 1] != null }?.value ?: Color.Unspecified
}

/** Marks the words that [MarkedText] draws a highlighter stroke under. */
const val FOCUS = "focus"

/** Bold alone would not do: some phones have no bold for Bangla letters. */
private val Focused = SpanStyle(color = Palette.Moonlight)

/** In Bangla text the English game words are a little brighter and heavier than the words around them. */
private val GameWord = SpanStyle(color = Color.White, fontWeight = FontWeight.Medium)

private fun AnnotatedString.Builder.appendPlain(text: String, mixed: Boolean) {
    if (!mixed) return append(text).let {}
    var position = 0
    for (match in english.findAll(text)) {
        append(text.substring(position, match.range.first))
        withStyle(GameWord) { append(match.value) }
        position = match.range.last + 1
    }
    append(text.substring(position))
}

private fun AnnotatedString.Builder.appendHighlighted(text: String, mixed: Boolean) {
    var position = 0
    for (match in keywords.findAll(text)) {
        appendPlain(text.substring(position, match.range.first), mixed)
        position = match.range.last + 1
        val color = Keyword.color(match)
        withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) {
            // Keeps "2nd Skill" on one line.
            append(if (color == Keyword.Press) match.value.replace(' ', '\u00A0') else match.value)
        }
    }
    appendPlain(text.substring(position), mixed)
}

/**
 * Turns the game's `<font color>` markup into styled text, highlights [Keyword]s and marks `**words**` as [FOCUS].
 * Unbalanced tags are dropped.
 */
fun skillText(source: String): AnnotatedString = buildAnnotatedString {
    val mixed = bangla.containsMatchIn(source)
    var position = 0
    var focused = false
    val open = ArrayDeque<Color>()
    fun style(text: String) {
        val color = open.lastOrNull()
        when {
            color == null -> appendHighlighted(text, mixed)
            // The colour of the damage says enough; the sum behind it stays quiet.
            growth.containsMatchIn(text) -> withStyle(SpanStyle(color = Palette.Haze)) { append(text) }
            else -> withStyle(SpanStyle(color = color, fontWeight = FontWeight.Medium)) { append(text) }
        }
    }
    fun emit(text: String) {
        if (text.isEmpty()) return
        if (!focused) return style(text)
        pushStringAnnotation(FOCUS, "")
        withStyle(Focused) { style(text) }
        pop()
    }
    for (match in markup.findAll(source)) {
        emit(source.substring(position, match.range.first))
        position = match.range.last + 1
        val hex = match.groupValues[1]
        when {
            match.value == "**" -> focused = !focused
            hex.isNotEmpty() -> open.addLast(readable(hex))
            else -> open.removeLastOrNull()
        }
    }
    emit(source.substring(position))
}

private val sentenceEnd = Regex("""(?<=[।!?])\s+|(?<=[a-z0-9)%]\.)\s+(?=[A-Z0-9])""")

/** The sentences of a combo, which are its steps. */
fun steps(source: String): List<String> = source.lines().flatMap { it.split(sentenceEnd) }.map { it.trim() }.filter { it.isNotEmpty() }

/** Text with a highlighter stroke under its [FOCUS] words. */
@Composable
fun MarkedText(text: AnnotatedString, color: Color, modifier: Modifier = Modifier, style: TextStyle = Type.Text) {
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    val marks = remember(text) { text.getStringAnnotations(FOCUS, 0, text.length) }
    val stroke = Modifier.drawBehind {
        val drawn = layout ?: return@drawBehind
        for (mark in marks) for (line in drawn.getLineForOffset(mark.start)..drawn.getLineForOffset(mark.end - 1)) {
            val from = drawn.getHorizontalPosition(maxOf(mark.start, drawn.getLineStart(line)), true)
            val last = minOf(mark.end, drawn.getLineEnd(line, visibleEnd = true))
            val to = if (last == drawn.getLineEnd(line, visibleEnd = true)) drawn.getLineRight(line) else drawn.getHorizontalPosition(last, true)
            val baseline = drawn.getLineBaseline(line)
            drawRoundRect(
                Palette.Sunrise.copy(alpha = 0.34f),
                Offset(from - 2.dp.toPx(), baseline - 5.dp.toPx()),
                Size(to - from + 4.dp.toPx(), 10.dp.toPx()),
                CornerRadius(3.dp.toPx()),
            )
        }
    }
    Text(text, style = style, color = color, onTextLayout = { layout = it }, modifier = if (marks.isEmpty()) modifier else modifier.then(stroke))
}

/** Text to read, one paragraph for each line. With [steps], one for each sentence, with a dot before it. */
@Composable
fun Reading(source: String, modifier: Modifier = Modifier, steps: Boolean = false) {
    val paragraphs = remember(source, steps) {
        (if (steps) steps(source) else source.lines().filter { it.isNotBlank() }).map { skillText(it.trim()) }
    }
    val color = if (LocalLanguage.current == Language.BANGLA) Palette.Dusk else Palette.Moonlight
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        paragraphs.forEach { paragraph ->
            if (steps && paragraphs.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.padding(top = 10.dp).size(6.dp).background(Palette.Sunrise, CircleShape))
                MarkedText(paragraph, color)
            } else MarkedText(paragraph, color)
        }
    }
}
