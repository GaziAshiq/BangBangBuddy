package io.github.gaziashiq.buddy.ui.story

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Hero
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.Region
import io.github.gaziashiq.buddy.data.Stories
import io.github.gaziashiq.buddy.data.Story
import io.github.gaziashiq.buddy.data.Tale
import io.github.gaziashiq.buddy.ui.AppIcon
import io.github.gaziashiq.buddy.ui.LanguageButton
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Portrait
import io.github.gaziashiq.buddy.ui.PortraitShape
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.home.LaneTab
import io.github.gaziashiq.buddy.ui.sectionStyle
import io.github.gaziashiq.buddy.ui.tr

private val PictureScrim = Brush.verticalGradient(0.2f to Color.Transparent, 1f to Palette.Night)
private val CoverScrim = Brush.verticalGradient(0.3f to Color.Transparent, 0.75f to Palette.Night.copy(alpha = 0.88f), 1f to Palette.Night)

enum class StoryTab { LANDS, TALES, BONDS }

/** The world of the game: its lands and their heroes, its great tales, and who is tied to whom. */
@Composable
fun StoriesScreen(
    stories: Stories,
    hero: (String) -> Hero?,
    read: Set<String>,
    /** Names of the heroes the user starred. */
    starred: List<String>,
    /** Opens the bonds of this hero first. */
    bondsOf: String?,
    onLanguage: (Language) -> Unit,
    onBack: () -> Unit,
    onStory: (String) -> Unit,
    onTale: (Tale) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(if (bondsOf == null) StoryTab.LANDS else StoryTab.BONDS) }
    var region by rememberSaveable { mutableStateOf(Region.MONIYAN) }
    var chosen by rememberSaveable { mutableStateOf(bondsOf) }
    val names = remember(stories, starred) {
        val mine = starred.filter { stories.of(it) != null }
        mine + stories.stories.map { it.hero }.filter { it !in mine }
    }
    val centre = chosen ?: names.firstOrNull { stories.web(it).size > 2 } ?: names.firstOrNull()
    val padding = PaddingValues(bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())

    Column(Modifier.fillMaxSize().background(Palette.Night).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { AppIcon(R.drawable.ic_back, tr("Back", "ফিরে যাও")) }
            Text(
                "Land of Dawn", style = Type.Title, color = Palette.Moonlight,
                modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
            )
            LanguageButton(onLanguage)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp).selectableGroup()) {
            LaneTab(tr("Lands and heroes", "রাজ্য আর হিরো"), tab == StoryTab.LANDS) { tab = StoryTab.LANDS }
            LaneTab(tr("Great tales", "বড় কাহিনি"), tab == StoryTab.TALES) { tab = StoryTab.TALES }
            LaneTab(tr("Bonds", "কে কার কী"), tab == StoryTab.BONDS) { tab = StoryTab.BONDS }
        }
        when (tab) {
            StoryTab.LANDS -> Lands(stories, hero, read, region, padding, { region = it }, onStory)
            StoryTab.TALES -> Tales(stories, hero, read, padding, onTale)
            StoryTab.BONDS -> centre?.let { BondsWeb(stories, names, it, hero, padding, { name -> chosen = name }, onStory) }
        }
    }
}

@Composable
private fun Lands(
    stories: Stories,
    hero: (String) -> Hero?,
    read: Set<String>,
    region: Region,
    padding: PaddingValues,
    onRegion: (Region) -> Unit,
    onStory: (String) -> Unit,
) {
    val language = LocalLanguage.current
    val inRegion = remember(stories, region) { stories.inRegion(region) }
    val land = stories.land(region)
    LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxSize()) {
        item("map") { StoryMap(region, onRegion, Modifier.padding(horizontal = 12.dp)) }
        item("region") {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Crossfade(land?.picture, label = "region") {
                    AsyncImage(it, null, Modifier.fillMaxWidth().height(230.dp), contentScale = ContentScale.Crop)
                }
                Box(Modifier.fillMaxWidth().height(230.dp).background(PictureScrim))
                Column(Modifier.padding(horizontal = 20.dp).padding(top = 162.dp)) {
                    Text(region.label, style = Type.Title, color = Palette.Moonlight, modifier = Modifier.semantics { heading() })
                    land?.let { StoryText(it.about.say(language), Type.Text, Modifier.padding(top = 4.dp)) }
                    Progress(inRegion.count { it.hero in read }, inRegion.size)
                    val next = inRegion.firstOrNull { it.hero !in read } ?: inRegion.firstOrNull()
                    next?.let {
                        Button({ onStory(it.hero) }, Modifier.padding(top = 8.dp).heightIn(min = 48.dp), shape = PortraitShape) {
                            Text(
                                if (inRegion.none { story -> story.hero in read }) tr("Start with ${it.hero}", "${it.hero}-কে দিয়ে শুরু করো")
                                else tr("Read ${it.hero}", "${it.hero}-এর গল্প পড়ো"),
                                style = Type.Label,
                            )
                        }
                    }
                }
            }
        }
        land?.chapters?.forEach { chapter ->
            item(chapter.heroes.first()) {
                Shelf(chapter.title.say(language)) {
                    items(chapter.heroes.mapNotNull(stories::of), key = { it.hero }) { story ->
                        Cover(story, hero(story.hero), story.hero in read) { onStory(story.hero) }
                    }
                }
            }
        }
        if (!land?.places.isNullOrEmpty()) item("places") {
            Shelf(tr("Places to know", "যেসব জায়গা চিনে রাখা ভালো")) {
                items(land.places, key = { it.name }) { place ->
                    PlaceCard(place, place.picture ?: place.who?.let { stories.picture(it, hero) })
                }
            }
        }
    }
}

/** How much of a region was read. */
@Composable
private fun Progress(done: Int, all: Int) {
    Text(
        tr("$done of $all stories read", "${all}টা গল্পের মধ্যে ${done}টা পড়েছ"), style = Type.Small, color = Palette.Haze,
        modifier = Modifier.padding(top = 12.dp),
    )
    Box(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).height(4.dp).drawBehind {
            val round = CornerRadius(size.height / 2)
            drawRoundRect(Palette.Line, cornerRadius = round)
            if (done > 0) drawRoundRect(Palette.Sunrise, size = Size(size.width * done / all, size.height), cornerRadius = round)
        },
    )
}

@Composable
private fun Shelf(title: String, content: LazyListScope.() -> Unit) = Column(Modifier.padding(top = 24.dp)) {
    Text(title, style = sectionStyle, color = Palette.Moonlight, modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() })
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), content = content,
    )
}

/** A story as a book on a shelf. */
@Composable
private fun Cover(story: Story, hero: Hero?, read: Boolean, onOpen: () -> Unit) = Box(
    Modifier.size(150.dp, 216.dp).clip(PortraitShape).background(Palette.Raised).clickable(role = Role.Button, onClick = onOpen),
) {
    AsyncImage(hero?.artUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
    Box(Modifier.fillMaxSize().background(CoverScrim))
    Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
        Text(story.hero, style = Type.Name, color = Palette.Sunrise)
        Text(
            story.title.say(LocalLanguage.current), style = Type.Small.copy(fontWeight = FontWeight.Medium), color = Palette.Moonlight,
            maxLines = 3, overflow = TextOverflow.Ellipsis,
        )
    }
    if (read) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).background(Palette.Night.copy(alpha = 0.75f), CircleShape).padding(4.dp)) {
        AppIcon(R.drawable.ic_check, tr("Read", "পড়েছ"), Palette.Up, 18.dp)
    }
}

@Composable
private fun PlaceCard(place: Stories.Place, picture: String?) = Column(Modifier.width(264.dp)) {
    AsyncImage(
        picture, null, contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().height(148.dp).clip(PortraitShape).background(Palette.Raised),
    )
    Text(place.name, style = Type.Name, color = Palette.Moonlight, modifier = Modifier.padding(top = 8.dp))
    StoryText(place.about.say(LocalLanguage.current), Type.Small, Modifier.padding(top = 2.dp))
}

/** The great events in the order they happened, along one line. */
@Composable
private fun Tales(stories: Stories, hero: (String) -> Hero?, read: Set<String>, padding: PaddingValues, onTale: (Tale) -> Unit) {
    val language = LocalLanguage.current
    LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxSize()) {
        item("intro") {
            Text(
                tr("The history of the world, from the first war to today.", "প্রথম যুদ্ধ থেকে আজ পর্যন্ত, এই দুনিয়ার ইতিহাস।"),
                style = Type.Text, color = Palette.Haze, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
        itemsIndexed(stories.tales, key = { _, tale -> tale.id }) { index, tale ->
            val done = tale.key in read
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { onTale(tale) }.drawBehind {
                    val x = 28.dp.toPx()
                    val dot = 34.dp.toPx()
                    drawLine(
                        Palette.Line, Offset(x, if (index == 0) dot else 0f),
                        Offset(x, if (index == stories.tales.lastIndex) dot else size.height), 2.dp.toPx(),
                    )
                    drawCircle(Palette.Night, 8.dp.toPx(), Offset(x, dot))
                    drawCircle(if (done) Palette.Up else Palette.Sunrise, 5.dp.toPx(), Offset(x, dot))
                }.padding(start = 52.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
            ) {
                Column {
                    Box(Modifier.fillMaxWidth().height(176.dp).clip(PortraitShape).background(Palette.Raised)) {
                        AsyncImage(
                            stories.picture(tale.pages.first().who ?: tale.heroes.first(), hero), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                        )
                        Box(Modifier.fillMaxSize().background(PictureScrim))
                        Row(Modifier.align(Alignment.BottomStart).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tale.heroes.take(6).mapNotNull(hero).forEach { Portrait(it, 34.dp) }
                        }
                    }
                    Text(
                        tale.title.say(language), style = sectionStyle, color = Palette.Moonlight,
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                    )
                    StoryText(tale.hook.say(language), Type.Text)
                    if (done) Text(tr("Read", "পড়েছ"), style = Type.Label, color = Palette.Up)
                }
            }
        }
    }
}

/** Marks a tale among the stories that were read. */
val Tale.key: String get() = "tale:$id"

/** Opens the stories from the Learn tab. */
@Composable
fun StoriesBanner(stories: Stories, onOpen: () -> Unit) {
    val picture = remember(stories) { stories.land(Region.CADIA)?.picture }
    Box(
        Modifier.fillMaxWidth().padding(top = 12.dp).height(168.dp).clip(PortraitShape).background(Palette.Raised)
            .clickable(role = Role.Button, onClick = onOpen),
    ) {
        AsyncImage(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(PictureScrim))
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(tr("Stories of the heroes", "হিরোদের গল্প"), style = sectionStyle, color = Palette.Moonlight)
            Text(
                tr("${stories.stories.size} stories, a map, and who is tied to whom", "${stories.stories.size}টা গল্প, পুরো দুনিয়ার map, আর কে কার কী হয়"),
                style = Type.Small, color = Palette.Dusk,
            )
        }
    }
}
