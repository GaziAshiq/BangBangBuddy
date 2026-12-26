package io.github.gaziashiq.buddy.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.Tier

/** Night over the Land of Dawn. Tiers run from sunrise (S) back down into dusk (D). */
object Palette {
    val Night = Color(0xFF161A30)
    val Raised = Color(0xFF212642)
    val Line = Color(0xFF343B60)
    val Moonlight = Color(0xFFF0F1FA)
    /** Bangla to read, a step below [Moonlight] so the game words in it stand out. */
    val Dusk = Color(0xFFD3D8EC)
    val Haze = Color(0xFFABB3D3)
    val Sunrise = Color(0xFFFFC98B)
    val Up = Color(0xFF7FDDB0)
    val Down = Color(0xFFFF9490)

    fun tier(tier: Tier): Color = when (tier) {
        Tier.S -> Sunrise
        Tier.A -> Color(0xFFF2A3A0)
        Tier.B -> Color(0xFFC3A5E0)
        Tier.C -> Color(0xFF93A6E2)
        Tier.D -> Color(0xFF8C96BC)
    }
}

@OptIn(ExperimentalTextApi::class)
private fun family(resource: Int, vararg weights: FontWeight) = FontFamily(
    weights.map { Font(resource, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight))) },
)

private val Body = family(R.font.sofia_sans, FontWeight.Normal, FontWeight.Medium, FontWeight.Bold)
private val Display = family(R.font.sofia_sans_extra_condensed, FontWeight.Bold, FontWeight.ExtraBold)

/** Hero names and figures use the condensed cut; reading text uses the regular one. */
object Type {
    val Hero = display(60, 54, FontWeight.ExtraBold)
    val Title = display(34, 36, FontWeight.ExtraBold)
    val Section = display(26, 30, FontWeight.Bold)
    /** Bangla borrows its spaces from this font, and the condensed ones are too narrow to part the words. */
    val SectionBangla = body(21, 30, FontWeight.Bold)
    val Name = display(21, 23, FontWeight.Bold)
    val Figure = display(23, 25, FontWeight.Bold)
    val FigureLarge = display(38, 40, FontWeight.ExtraBold)
    val Text @Composable @ReadOnlyComposable get() = if (bangla) TextBangla else TextEnglish
    val Label = body(15, 20, FontWeight.Medium)
    val Small @Composable @ReadOnlyComposable get() = if (bangla) SmallBangla else SmallEnglish

    /** Bangla vowel signs and joined letters reach above and below the line, so its lines sit further apart. */
    private val TextEnglish = body(16, 24, FontWeight.Normal)
    private val TextBangla = body(16, 27, FontWeight.Normal)
    private val SmallEnglish = body(14, 19, FontWeight.Normal)
    private val SmallBangla = body(14, 22, FontWeight.Normal)
    private val bangla @Composable @ReadOnlyComposable get() = LocalLanguage.current == Language.BANGLA

    private fun display(size: Int, line: Int, weight: FontWeight) = TextStyle(
        fontFamily = Display, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, fontFeatureSettings = "tnum",
    )

    private fun body(size: Int, line: Int, weight: FontWeight) =
        TextStyle(fontFamily = Body, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)
}

private val Colors = darkColorScheme(
    primary = Palette.Sunrise,
    onPrimary = Palette.Night,
    background = Palette.Night,
    onBackground = Palette.Moonlight,
    surface = Palette.Night,
    onSurface = Palette.Moonlight,
    surfaceContainer = Palette.Raised,
    surfaceContainerHigh = Palette.Raised,
    onSurfaceVariant = Palette.Haze,
    outline = Palette.Line,
    inverseSurface = Palette.Line,
    inverseOnSurface = Palette.Moonlight,
    inversePrimary = Palette.Sunrise,
)

@Composable
fun BuddyTheme(content: @Composable () -> Unit) =
    MaterialTheme(
        colorScheme = Colors,
        typography = Typography(bodyLarge = Type.Text, bodyMedium = Type.Small, labelLarge = Type.Label),
        content = content,
    )
