package io.github.gaziashiq.buddy.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.gaziashiq.buddy.data.Language

val LocalLanguage = staticCompositionLocalOf { Language.ENGLISH }

/** Picks the text for the chosen language. */
@Composable
@ReadOnlyComposable
fun tr(english: String, bangla: String): String = LocalLanguage.current.say(english, bangla)

/** The style for headings that change with the language. */
val sectionStyle
    @Composable @ReadOnlyComposable
    get() = if (LocalLanguage.current == Language.BANGLA) Type.SectionBangla else Type.Section

/** Names the language it switches to, in that language. */
@Composable
fun LanguageButton(onLanguage: (Language) -> Unit) {
    val other = if (LocalLanguage.current == Language.ENGLISH) Language.BANGLA else Language.ENGLISH
    Box(
        Modifier.clip(PortraitShape)
            .clickable(onClickLabel = "Change language", role = Role.Button) { onLanguage(other) }
            .heightIn(min = 48.dp).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(other.label, style = Type.Label, color = Palette.Sunrise, maxLines = 1) }
}
