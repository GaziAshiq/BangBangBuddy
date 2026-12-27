package io.github.gaziashiq.buddy.ui.story

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalContext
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
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Hero
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.Stories
import io.github.gaziashiq.buddy.data.Story
import io.github.gaziashiq.buddy.data.StoryPage
import io.github.gaziashiq.buddy.data.Strand
import io.github.gaziashiq.buddy.data.Tale
import io.github.gaziashiq.buddy.data.Words
import io.github.gaziashiq.buddy.ui.AppIcon
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Portrait
import io.github.gaziashiq.buddy.ui.PortraitShape
import io.github.gaziashiq.buddy.ui.ReportMistake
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
    stories: Stories,
    hero: (String) -> Hero?,
    onRead: () -> Unit,
    onBack: () -> Unit,
    onHero: (Int) -> Unit,
    onStory: (String) -> Unit,
    onNext: (Story) -> Unit,
    onBonds: () -> Unit,
) {
    val next = remember(stories, story) { stories.after(story) }
    val pictures = remember(stories, story, hero(story.hero)) {
        story.pages.map { it.pictures } + listOf(listOfNotNull(stories.picture(story.hero, hero)))
    }
    Book(
        name = story.hero, title = story.title, pages = story.pages, pictures = pictures,
        next = next?.let { tr("Next: ${it.hero}", "এরপর: ${it.hero}") },
        onRead = onRead, onBack = onBack, onNext = { next?.let(onNext) },
        action = { story.voice?.let { VoiceButton(it, story.hero) } },
    ) {
        Ending(tr("The people in ${story.hero}'s life", "${story.hero}-এর জীবনে যারা আছে"))
        val strands = stories.web(story.hero)
        if (strands.isEmpty()) Text(
            tr("Nobody we know of. ${story.hero} walks alone.", "আমাদের জানা মতে কেউ নেই। ${story.hero} একাই চলে।"),
            style = Type.Text, color = Palette.Haze, modifier = Modifier.padding(bottom = 8.dp),
        )
        strands.take(6).forEach { strand ->
            StrandRow(strand, story.hero, hero(strand.hero)) {
                if (stories.of(strand.hero) != null) onStory(strand.hero) else hero(strand.hero)?.let { onHero(it.id) }
            }
        }
        if (strands.isNotEmpty()) TextLink(tr("See ${story.hero}'s bonds as a web", "${story.hero}-এর সম্পর্কের জাল দেখো"), onBonds)
        hero(story.hero)?.let { own ->
            TextLink(tr("See how to play ${own.name}", "${own.name} কীভাবে খেলতে হয় দেখো")) { onHero(own.id) }
        }
    }
}

/** A great event, told like a hero's story. The last page leads on to the heroes in it. */
@Composable
fun TaleScreen(
    tale: Tale,
    stories: Stories,
    hero: (String) -> Hero?,
    onRead: () -> Unit,
    onBack: () -> Unit,
    onStory: (String) -> Unit,
    onNext: (Tale) -> Unit,
) {
    val language = LocalLanguage.current
    val next = remember(stories, tale) { stories.after(tale) }
    val pictures = remember(tale) { tale.pages.map { it.pictures } }
    Book(
        name = tr("Great tales", "বড় কাহিনি"), title = tale.title, pages = tale.pages, pictures = pictures,
        next = next?.let { tr("Next tale", "পরের কাহিনি") }, onRead = onRead, onBack = onBack, onNext = { next?.let(onNext) },
    ) {
        Ending(tr("The heroes in this tale", "এই কাহিনির হিরোরা"))
        tale.heroes.mapNotNull(stories::of).forEach { story ->
            PersonRow(hero(story.hero), story.hero, story.hook.say(language), Palette.Haze) { onStory(story.hero) }
        }
    }
}

/**
 * Pages under a picture. [pictures] has the addresses to try for each page, and may have one more entry for the ending; the picture fades over
 * when it changes, and moves closer as the pages turn. [ending] is the page after the last one.
 */
@Composable
private fun Book(
    name: String,
    title: Words,
    pages: List<StoryPage>,
    pictures: List<List<String>>,
    next: String?,
    onRead: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    action: @Composable () -> Unit = {},
    ending: @Composable () -> Unit,
) {
    val language = LocalLanguage.current
    val count = pages.size + 1
    val pager = rememberPagerState { count }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == count - 1
    LaunchedEffect(last) { if (last) onRead() }
    val context = LocalContext.current
    LaunchedEffect(pictures, pager.currentPage) {
        pictures.drop(pager.currentPage + 1).take(2).mapNotNull { it.firstOrNull() }
            .forEach { SingletonImageLoader.get(context).enqueue(ImageRequest.Builder(context).data(it).build()) }
    }

    Box(Modifier.fillMaxSize().background(Palette.Night)) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(ART).clipToBounds()) {
            Crossfade(
                pictures[pager.currentPage.coerceAtMost(pictures.lastIndex)], animationSpec = tween(600), label = "picture",
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val turned = (pager.currentPage + pager.currentPageOffsetFraction) / (count - 1)
                    scaleX = 1.04f + 0.22f * turned
                    scaleY = scaleX
                    translationX = size.width * (scaleX - 1f) / 2f * (0.8f - 1.6f * turned)
                },
            ) { StoryPicture(it) }
            Box(Modifier.fillMaxSize().background(ArtScrim))
        }
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            HorizontalPager(pager, Modifier.weight(1f)) { index ->
                Column(Modifier.fillMaxSize()) {
                    Spacer(Modifier.fillMaxHeight(WORDS_FROM))
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 12.dp)) {
                        if (index == 0) Text(
                            title.say(language), color = Palette.Moonlight,
                            style = if (language == Language.BANGLA) Type.SectionBangla.copy(fontSize = 27.sp, lineHeight = 38.sp) else Type.Title,
                            modifier = Modifier.padding(bottom = 10.dp).semantics { heading() },
                        ) else Spacer(Modifier.height(28.dp))
                        if (index < pages.size) StoryText(pages[index].say(language), pageStyle(language))
                        else {
                            ending()
                            Text(
                                tr(
                                    "The story, the world and the pictures are Moonton's. We tell it here briefly, in our own words.",
                                    "গল্প, দুনিয়া আর ছবি Moonton-এর। আমরা এখানে ছোট করে নিজেদের ভাষায় বলেছি।",
                                ),
                                style = Type.Small, color = Palette.Haze, modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ReportMistake("${title.english} ($name), story page ${pager.currentPage + 1}", Modifier.weight(1f, fill = false))
                Button(
                    onClick = {
                        if (!last) scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                        else if (next != null) onNext() else onBack()
                    },
                    modifier = Modifier.heightIn(min = 48.dp), shape = PortraitShape,
                ) {
                    Text(if (!last) tr("Next", "তারপর?") else next ?: tr("Close the book", "বই বন্ধ করো"), style = Type.Label)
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
                Text(name, style = Type.Section, color = Palette.Moonlight, modifier = Modifier.weight(1f).padding(start = 12.dp))
                action()
            }
        }
    }
}

/** Shows the first of [addresses] that loads. */
@Composable
internal fun StoryPicture(addresses: List<String>) {
    var tried by remember(addresses) { mutableIntStateOf(0) }
    AsyncImage(
        addresses.getOrNull(tried), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
        onError = { if (tried < addresses.lastIndex) tried++ },
    )
}

/** The picture that stands for a hero in a story: the widest official one, or else the portrait. */
internal fun Stories.picture(name: String, hero: (String) -> Hero?): String? = of(name)?.pictures?.firstOrNull() ?: hero(name)?.artUrl

@Composable
private fun Ending(text: String) = Text(
    text, style = sectionStyle, color = Palette.Moonlight, modifier = Modifier.padding(bottom = 6.dp).semantics { heading() },
)

@Composable
internal fun TextLink(text: String, onClick: () -> Unit) = Text(
    text, style = Type.Label, color = Palette.Sunrise,
    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(vertical = 14.dp),
)

/** What a tie means to [of], who may not be the one who told of it. */
@Composable
internal fun StrandRow(strand: Strand, of: String, hero: Hero?, onOpen: () -> Unit) {
    val how = strand.how.say(LocalLanguage.current)
    PersonRow(
        hero, strand.hero,
        if (strand.inEyesOf == of) how else tr("$of, in ${strand.hero}'s eyes: $how", "${strand.hero}-এর চোখে $of: $how"),
        strand.kind.color, strand.kind.label, onOpen,
    )
}

@Composable
private fun PersonRow(hero: Hero?, name: String, about: String, ring: Color, kind: String? = null, onOpen: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(PortraitShape).clickable(role = Role.Button, onClick = onOpen).padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
) {
    hero?.let { Portrait(it, 56.dp, Modifier.border(2.dp, ring, PortraitShape)) }
    Column(Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(name, style = Type.Name, color = Palette.Moonlight)
            kind?.let { Text(it, style = Type.Small, color = ring) }
        }
        Text(about, style = Type.Small, color = Palette.Haze)
    }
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
