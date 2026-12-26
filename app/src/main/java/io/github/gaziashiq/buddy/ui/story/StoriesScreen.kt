package io.github.gaziashiq.buddy.ui.story

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Hero
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.Region
import io.github.gaziashiq.buddy.data.Stories
import io.github.gaziashiq.buddy.data.Story
import io.github.gaziashiq.buddy.ui.AppIcon
import io.github.gaziashiq.buddy.ui.LanguageButton
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Portrait
import io.github.gaziashiq.buddy.ui.PortraitShape
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.sectionStyle
import io.github.gaziashiq.buddy.ui.tr

private val PictureScrim = Brush.verticalGradient(0.2f to Color.Transparent, 1f to Palette.Night)

/** The map of the world, and the stories of the region chosen on it. */
@Composable
fun StoriesScreen(
    stories: Stories,
    hero: (String) -> Hero?,
    read: Set<String>,
    onLanguage: (Language) -> Unit,
    onBack: () -> Unit,
    onStory: (Story) -> Unit,
) {
    val language = LocalLanguage.current
    val open = remember(stories) { stories.stories.map { it.region }.toSet() }
    var region by rememberSaveable { mutableStateOf(Region.AGELTA) }
    val inRegion = remember(stories, region) { stories.inRegion(region) }
    val land = stories.land(region)

    Column(Modifier.fillMaxSize().background(Palette.Night).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { AppIcon(R.drawable.ic_back, tr("Back", "ফিরে যাও")) }
            Text(
                "Land of Dawn", style = Type.Title, color = Palette.Moonlight,
                modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
            )
            LanguageButton(onLanguage)
        }
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
            modifier = Modifier.fillMaxSize(),
        ) {
            item("map") { StoryMap(region, open, { region = it }, Modifier.padding(horizontal = 12.dp)) }
            item("region") {
                Box(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    if (land?.picture != null) {
                        AsyncImage(land.picture, null, Modifier.fillMaxWidth().height(200.dp), contentScale = ContentScale.Crop)
                        Box(Modifier.fillMaxWidth().height(200.dp).background(PictureScrim))
                    }
                    Column(Modifier.padding(horizontal = 20.dp).padding(top = if (land?.picture != null) 136.dp else 4.dp)) {
                        Text(region.label, style = Type.Title, color = Palette.Moonlight, modifier = Modifier.semantics { heading() })
                        land?.let { StoryText(it.about.say(language), Type.Text, Modifier.padding(top = 4.dp)) }
                        if (inRegion.isEmpty()) Text(
                            tr("Its stories are not written yet.", "এখানকার গল্পগুলো এখনো লেখা হয়নি।"),
                            style = Type.Text, color = Palette.Haze, modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }
            items(inRegion, key = { it.hero }) { story ->
                StoryRow(story, hero(story.hero), story.hero in read) { onStory(story) }
            }
        }
    }
}

@Composable
private fun StoryRow(story: Story, hero: Hero?, read: Boolean, onOpen: () -> Unit) {
    val language = LocalLanguage.current
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        hero?.let { Portrait(it, 64.dp) }
        Column(Modifier.weight(1f)) {
            Text(story.hero, style = Type.Label, color = Palette.Sunrise)
            Text(story.title.say(language), style = Type.Text.copy(fontWeight = FontWeight.Bold), color = Palette.Moonlight)
            Text(story.hook.say(language), style = Type.Small, color = Palette.Haze)
        }
        if (read) AppIcon(R.drawable.ic_check, tr("Read", "পড়েছ"), Palette.Up)
    }
}

/** Opens the stories from the Learn tab. */
@Composable
fun StoriesBanner(stories: Stories, onOpen: () -> Unit) {
    val picture = remember(stories) { stories.regions.firstNotNullOfOrNull { it.picture } }
    Box(
        Modifier.fillMaxWidth().padding(top = 12.dp).height(168.dp).clip(PortraitShape).background(Palette.Raised)
            .clickable(role = Role.Button, onClick = onOpen),
    ) {
        AsyncImage(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(PictureScrim))
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(tr("Stories of the heroes", "হিরোদের গল্প"), style = sectionStyle, color = Palette.Moonlight)
            Text(
                tr("Who they are, and who they love or hate", "কে কোথা থেকে এলো, কার সাথে কার বন্ধুত্ব আর শত্রুতা"),
                style = Type.Small, color = Palette.Dusk,
            )
        }
    }
}
