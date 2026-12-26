package io.github.gaziashiq.buddy.ui.story

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.gaziashiq.buddy.data.Bond
import io.github.gaziashiq.buddy.data.Hero
import io.github.gaziashiq.buddy.data.Stories
import io.github.gaziashiq.buddy.data.Strand
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.sectionStyle
import io.github.gaziashiq.buddy.ui.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val Bond.color: Color
    get() = when (this) {
        Bond.FAMILY -> Palette.Sunrise
        Bond.LOVE -> Color(0xFFFF9EC4)
        Bond.FRIEND -> Palette.Up
        Bond.ENEMY -> Color(0xFFFF7A70)
        Bond.OTHER -> Color(0xFF93A6E2)
    }

internal val Bond.label: String
    @Composable get() = when (this) {
        Bond.FAMILY -> tr("Family", "পরিবার")
        Bond.LOVE -> tr("Love", "ভালোবাসা")
        Bond.FRIEND -> tr("Friend", "বন্ধু")
        Bond.ENEMY -> tr("Enemy", "শত্রু")
        Bond.OTHER -> tr("Met", "পরিচয়")
    }

/** More faces than this would touch each other. */
private const val MOST_ON_WEB = 10

/** One hero in the middle, everyone they are tied to around them. Tapping a face moves it to the middle. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BondsWeb(
    stories: Stories,
    /** The heroes to choose from, the user's own first. */
    names: List<String>,
    centre: String,
    hero: (String) -> Hero?,
    contentPadding: PaddingValues,
    onCentre: (String) -> Unit,
    onStory: (String) -> Unit,
) {
    val list = rememberLazyListState()
    val faces = rememberLazyListState()
    LaunchedEffect(centre, names) {
        list.animateScrollToItem(0)
        names.indexOf(centre).takeIf { it >= 0 }?.let { faces.animateScrollToItem((it - 1).coerceAtLeast(0)) }
    }
    val strands = remember(stories, centre) { stories.web(centre) }
    LazyColumn(Modifier.fillMaxSize(), list, contentPadding) {
        item("faces") {
            LazyRow(
                Modifier.fillMaxWidth().selectableGroup(), faces,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(names, key = { it }) { name ->
                    Column(
                        Modifier.width(64.dp).selectable(name == centre, role = Role.Tab) { onCentre(name) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Face(hero(name), 52.dp, if (name == centre) Palette.Sunrise else Color.Transparent)
                        Text(
                            name, style = Type.Small, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                            color = if (name == centre) Palette.Moonlight else Palette.Haze,
                        )
                    }
                }
            }
        }
        item("web") {
            AnimatedContent(
                centre, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.86f)) togetherWith fadeOut() }, label = "web",
            ) { shown -> Web(shown, remember(stories, shown) { stories.web(shown) }.take(MOST_ON_WEB), hero, onCentre) }
        }
        item("key") {
            val kinds = Bond.entries.filter { kind -> strands.any { it.kind == kind } }
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            ) {
                kinds.forEach { kind ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(width = 18.dp, height = 3.dp).background(kind.color, CircleShape))
                        Text(kind.label, style = Type.Small, color = Palette.Dusk)
                    }
                }
            }
        }
        item("centre") {
            Column(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp)) {
                Text(centre, style = Type.Title, color = Palette.Moonlight, modifier = Modifier.semantics { heading() })
                stories.of(centre)?.let { story ->
                    StoryText(story.hook.say(LocalLanguage.current), Type.Text)
                    TextLink(tr("Read $centre's story", "$centre-এর গল্প পড়ো")) { onStory(centre) }
                }
            }
        }
        items(strands, key = { it.hero }) { strand ->
            Box(Modifier.padding(horizontal = 20.dp)) { StrandRow(strand, centre, hero(strand.hero)) { onCentre(strand.hero) } }
        }
    }
}

@Composable
private fun Web(centre: String, strands: List<Strand>, hero: (String) -> Hero?, onCentre: (String) -> Unit) {
    val middle = 92.dp
    val around = if (strands.size > 7) 52.dp else 60.dp
    // Starts at the top; with two faces they stand left and right instead of above and below.
    val angles = strands.indices.map { (it * 2.0 * PI / strands.size) - PI / 2 + if (strands.size == 2) PI / 2 else 0.0 }
    BoxWithConstraints(
        Modifier.fillMaxWidth().aspectRatio(1.06f).padding(horizontal = 14.dp, vertical = 10.dp).drawBehind {
            val centreAt = Offset(size.width / 2, size.height / 2)
            val nameRoom = 24.dp.toPx()
            val reach = Offset((size.width - around.toPx()) / 2 - 10.dp.toPx(), (size.height - around.toPx() - nameRoom) / 2)
            strands.forEachIndexed { index, strand ->
                val end = centreAt + Offset(cos(angles[index]).toFloat() * reach.x, sin(angles[index]).toFloat() * reach.y)
                drawLine(
                    strand.kind.color, centreAt, end, 3.dp.toPx(), StrokeCap.Round, alpha = 0.85f,
                    // Enemies are tied by a broken line, so that the colour is not the only sign.
                    pathEffect = if (strand.kind == Bond.ENEMY) PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 8.dp.toPx())) else null,
                )
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        val nameRoom = 24.dp
        val reachX = (maxWidth - around) / 2 - 10.dp
        val reachY = (maxHeight - around - nameRoom) / 2
        strands.forEachIndexed { index, strand ->
            Column(
                Modifier.offset(reachX * cos(angles[index]).toFloat(), reachY * sin(angles[index]).toFloat() + nameRoom / 2)
                    .width(84.dp).clickable(role = Role.Button) { onCentre(strand.hero) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Face(hero(strand.hero), around, strand.kind.color)
                Text(
                    strand.hero, style = Type.Small, color = Palette.Moonlight, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.background(Palette.Night.copy(alpha = 0.75f), CircleShape).padding(horizontal = 6.dp),
                )
            }
        }
        Face(hero(centre), middle, Palette.Moonlight)
        if (strands.isEmpty()) Text(
            tr("Walks alone", "একাই চলে"), style = sectionStyle, color = Palette.Haze, modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun Face(hero: Hero?, size: Dp, ring: Color) = AsyncImage(
    hero?.portraitUrl, null, contentScale = ContentScale.Crop,
    modifier = Modifier.size(size).border(3.dp, ring, CircleShape).padding(3.dp).clip(CircleShape).background(Palette.Raised),
)
