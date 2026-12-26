package io.github.gaziashiq.buddy.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.gaziashiq.buddy.data.Hero
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

val PortraitShape = RoundedCornerShape(topStart = 14.dp, topEnd = 4.dp, bottomEnd = 14.dp, bottomStart = 4.dp)

@Composable
fun Portrait(hero: Hero, size: Dp, modifier: Modifier = Modifier) {
    AsyncImage(
        model = hero.portraitUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.size(size).clip(PortraitShape).background(Palette.Raised),
    )
}

@Composable
fun AppIcon(@DrawableRes id: Int, description: String?, tint: Color = Palette.Moonlight, size: Dp = 24.dp) {
    Icon(painterResource(id), description, Modifier.size(size), tint)
}

/** A signed change, coloured by direction and never by colour alone. */
@Composable
fun Change(points: Double, style: TextStyle = Type.Label, modifier: Modifier = Modifier) {
    val none = roundsToZero(points)
    val spoken = if (none) "no change"
    else "${if (points < 0) "down" else "up"} ${"%.1f".format(Locale.ENGLISH, abs(points))} points"
    Text(
        text = signed(points),
        style = style,
        color = if (none) Palette.Haze else if (points < 0) Palette.Down else Palette.Up,
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
    )
}

@Composable
fun Centered(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    Box(modifier, contentAlignment = Alignment.Center) { content() }

/** Appears after a moment, so that saved data does not flash a spinner first. */
@Composable
fun Waiting(modifier: Modifier = Modifier.fillMaxSize()) {
    val slow by produceState(false) {
        delay(300)
        value = true
    }
    Centered(modifier.padding(32.dp)) {
        if (slow) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CircularProgressIndicator()
            Text(tr("Getting the latest hero data", "নতুন hero data আসছে"), style = Type.Text, color = Palette.Haze)
        }
    }
}

/** For data that has never reached this phone. */
@Composable
fun NotDownloaded(modifier: Modifier = Modifier.fillMaxSize(), onRetry: () -> Unit) {
    Centered(modifier.padding(32.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                tr(
                    "This data is not on your phone yet. Check your internet, then try again.",
                    "এই data এখনো phone-এ নামেনি। Internet আছে কি না দেখে আবার চেষ্টা করো।",
                ),
                style = Type.Text, color = Palette.Moonlight, textAlign = TextAlign.Center,
            )
            Button(onRetry, Modifier.heightIn(min = 50.dp), shape = PortraitShape) {
                Text(tr("Try again", "আবার চেষ্টা করো"), style = Type.Label)
            }
        }
    }
}

/** Shows [content] once [load] has it; the first time that can need the internet. */
@Composable
fun <T : Any> Downloaded(load: suspend () -> T, content: @Composable (T) -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    val result by produceState<Result<T>?>(null, attempt) {
        value = null
        value = try {
            Result.success(load())
        } catch (e: IOException) {
            Result.failure(e)
        }
    }
    when (val done = result) {
        null -> Waiting()
        else -> done.getOrNull()?.let { content(it) } ?: NotDownloaded { attempt++ }
    }
}

private fun roundsToZero(points: Double) = abs(points) < 0.05

fun signed(points: Double): String =
    if (roundsToZero(points)) "0.0"
    else (if (points < 0) "\u2212" else "+") + "%.1f".format(Locale.ENGLISH, abs(points))

fun percent(value: Double): String = "%.1f%%".format(Locale.ENGLISH, value)

fun day(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH))
