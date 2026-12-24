package com.drafteye.mlbb.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

private val tag = Regex("""<font\s+color="([0-9a-fA-F]{6})">|</font>""")

/** Official game colours, lifted where needed so they stay readable on the night background. */
private fun readable(hex: String): Color = when (hex.lowercase()) {
    "fb1f1f" -> Color(0xFFFF8F8A)
    "7f62fe" -> Color(0xFFB7A6FF)
    "a6aafb", "a4aac7" -> Palette.Moonlight
    else -> Color(0xFF000000 or hex.toLong(16))
}

/** Turns the game's `<font color>` markup into styled text. Unbalanced tags are dropped. */
fun skillText(source: String): AnnotatedString = buildAnnotatedString {
    var position = 0
    val open = ArrayDeque<Color>()
    fun emit(text: String) {
        val color = open.lastOrNull()
        if (color == null) append(text) else withStyle(SpanStyle(color = color)) { append(text) }
    }
    for (match in tag.findAll(source)) {
        emit(source.substring(position, match.range.first))
        position = match.range.last + 1
        val hex = match.groupValues[1]
        if (hex.isNotEmpty()) open.addLast(readable(hex)) else open.removeLastOrNull()
    }
    emit(source.substring(position))
}
