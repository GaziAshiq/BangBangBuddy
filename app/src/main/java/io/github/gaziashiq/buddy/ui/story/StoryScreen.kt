package io.github.gaziashiq.buddy.ui.story

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Hero
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.Story
import io.github.gaziashiq.buddy.ui.AppIcon
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Portrait
import io.github.gaziashiq.buddy.ui.PortraitShape
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.sectionStyle
import io.github.gaziashiq.buddy.ui.tr
import kotlinx.coroutines.launch

/** The part of the screen the picture takes; the words start just above its lower edge. */
private const val ART = 0.54f
private const val WORDS_FROM = 0.47f
private val ArtScrim = Brush.verticalGradient(
    0f to Palette.Night.copy(alpha = 0.6f), 0.28f to Color.Transparent, 0.6f to Color.Transparent, 1f to Palette.Night,
)
private val EnglishName = Regex("[A-Za-z][A-Za-z' ]*[A-Za-z]")

/** One hero's story, a page at a time. The last page shows who they are tied to. */
@Composable
fun StoryScreen(
    story: Story,
    next: Story?,
    hero: (String) -> Hero?,
    hasStory: (String) -> Boolean,
    onRead: () -> Unit,
    onBack: () -> Unit,
    onHero: (Int) -> Unit,
    onStory: (String) -> Unit,
    onNext: (Story) -> Unit,
) {
    val language = LocalLanguage.current
    val count = story.pages.size + 1
    val pager = rememberPagerState { count }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == count - 1
    LaunchedEffect(last) { if (last) onRead() }

    Box(Modifier.fillMaxSize().background(Palette.Night)) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(ART).clipToBounds()) {
            // The picture moves closer and drifts as the pages turn.
            AsyncImage(
                hero(story.hero)?.artUrl, null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val turned = (pager.currentPage + pager.currentPageOffsetFraction) / (count - 1)
                    scaleX = 1.04f + 0.22f * turned
                    scaleY = scaleX
                    translationX = size.width * (scaleX - 1f) / 2f * (0.8f - 1.6f * turned)
                },
            )
            Box(Modifier.fillMaxSize().background(ArtScrim))
        }
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            HorizontalPager(pager, Modifier.weight(1f)) { index ->
                Column(Modifier.fillMaxSize()) {
                    Spacer(Modifier.fillMaxHeight(WORDS_FROM))
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 12.dp)) {
                        if (index == 0) Text(
                            story.title.say(language), color = Palette.Moonlight,
                            style = if (language == Language.BANGLA) Type.SectionBangla.copy(fontSize = 27.sp, lineHeight = 38.sp) else Type.Title,
                            modifier = Modifier.padding(bottom = 10.dp).semantics { heading() },
                        ) else Spacer(Modifier.height(28.dp))
                        if (index < story.pages.size) StoryText(story.pages[index].say(language), pageStyle(language))
                        else Ties(story, hero, hasStory, onHero, onStory)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = {
                        if (!last) scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                        else if (next != null) onNext(next) else onBack()
                    },
                    modifier = Modifier.heightIn(min = 48.dp), shape = PortraitShape,
                ) {
                    Text(
                        when {
                            !last -> tr("Next", "তারপর?")
                            next != null -> tr("Next story: ${next.hero}", "পরের গল্প: ${next.hero}")
                            else -> tr("Back to the map", "Map-এ ফিরে যাও")
                        },
                        style = Type.Label,
                    )
                }
            }
        }
        Column(Modifier.statusBarsPadding()) {
            val place = tr("Page ${pager.currentPage + 1} of $count", "${count}টার মধ্যে ${pager.currentPage + 1} নম্বর পাতা")
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(3.dp)
                    .semantics { contentDescription = place }
                    .drawBehind {
                        val gap = 4.dp.toPx()
                        val width = (size.width - gap * (count - 1)) / count
                        val done = pager.currentPage + pager.currentPageOffsetFraction + 1
                        repeat(count) { part ->
                            val at = Offset(part * (width + gap), 0f)
                            val round = CornerRadius(size.height / 2)
                            drawRoundRect(Palette.Moonlight.copy(alpha = 0.3f), at, Size(width, size.height), round)
                            val filled = (done - part).coerceIn(0f, 1f)
                            if (filled > 0f) drawRoundRect(Palette.Sunrise, at, Size(width * filled, size.height), round)
                        }
                    },
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                IconButton(onBack, Modifier.background(Palette.Night.copy(alpha = 0.6f), CircleShape)) {
                    AppIcon(R.drawable.ic_back, tr("Back", "ফিরে যাও"))
                }
                Text(story.hero, style = Type.Section, color = Palette.Moonlight, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}

@Composable
private fun Ties(
    story: Story,
    hero: (String) -> Hero?,
    hasStory: (String) -> Boolean,
    onHero: (Int) -> Unit,
    onStory: (String) -> Unit,
) {
    val language = LocalLanguage.current
    Text(
        tr("The people in ${story.hero}'s life", "${story.hero}-এর জীবনে যারা আছে"), style = sectionStyle, color = Palette.Moonlight,
        modifier = Modifier.padding(bottom = 6.dp).semantics { heading() },
    )
    story.ties.forEach { tie ->
        val other = hero(tie.hero)
        val told = hasStory(tie.hero)
        Row(
            Modifier.fillMaxWidth().clip(PortraitShape)
                .clickable(enabled = told || other != null, role = Role.Button) {
                    if (told) onStory(tie.hero) else other?.let { onHero(it.id) }
                }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            other?.let { Portrait(it, 56.dp) }
            Column(Modifier.weight(1f)) {
                Text(tie.hero, style = Type.Name, color = Palette.Moonlight)
                Text(tie.how.say(language), style = Type.Small, color = Palette.Haze)
                if (told) Text(tr("Read the story", "গল্পটা পড়ো"), style = Type.Label, color = Palette.Sunrise)
            }
        }
    }
    hero(story.hero)?.let { own ->
        Text(
            tr("See how to play ${own.name}", "${own.name} কীভাবে খেলতে হয় দেখো"), style = Type.Label, color = Palette.Sunrise,
            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onHero(own.id) }.heightIn(min = 48.dp).padding(vertical = 14.dp),
        )
    }
    Text(
        tr(
            "The story, the world and the pictures are Moonton's. We tell it here briefly, in our own words.",
            "গল্প, দুনিয়া আর ছবি Moonton-এর। আমরা এখানে ছোট করে নিজেদের ভাষায় বলেছি।",
        ),
        style = Type.Small, color = Palette.Haze,
    )
}

private fun pageStyle(language: Language): TextStyle =
    if (language == Language.BANGLA) Type.SectionBangla.copy(fontWeight = FontWeight.Normal, fontSize = 18.sp, lineHeight = 31.sp)
    else Type.SectionBangla.copy(fontWeight = FontWeight.Normal, fontSize = 19.sp, lineHeight = 28.sp)

/** Story text. In Bangla the names stand out a little from the words around them. */
@Composable
internal fun StoryText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    val bangla = LocalLanguage.current == Language.BANGLA
    val shown = remember(text, bangla) {
        buildAnnotatedString {
            append(text)
            if (bangla) EnglishName.findAll(text).forEach {
                addStyle(SpanStyle(Palette.Moonlight, fontWeight = FontWeight.Medium), it.range.first, it.range.last + 1)
            }
        }
    }
    Text(shown, modifier, style = style, color = if (bangla) Palette.Dusk else Palette.Moonlight)
}
