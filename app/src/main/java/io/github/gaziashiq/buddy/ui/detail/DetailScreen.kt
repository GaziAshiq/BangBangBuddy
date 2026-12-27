package io.github.gaziashiq.buddy.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Hero
import io.github.gaziashiq.buddy.data.PatchChange
import io.github.gaziashiq.buddy.ui.AppIcon
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.ReportMistake
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.climbing
import io.github.gaziashiq.buddy.ui.playedAs
import io.github.gaziashiq.buddy.ui.tr
import io.github.gaziashiq.buddy.ui.verdict
import kotlinx.coroutines.launch

private enum class Page(val label: String) { STATS("Stats"), MATCHUPS("Matchups"), BUILD("Build"), SKILLS("Skills") }

private val ArtScrim = Brush.verticalGradient(
    0f to Palette.Night.copy(alpha = 0.55f), 0.25f to Color.Transparent,
    0.5f to Color.Transparent, 1f to Palette.Night,
)
private val BarHeight = 56.dp
private const val TABS_INDEX = 2

@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    starred: Boolean,
    /** What the recent patches did to this hero. */
    changes: List<PatchChange>,
    onStar: (Int) -> Unit,
    onBack: () -> Unit,
    onHeroClick: (Int) -> Unit,
    /** Null when this hero has no story yet. */
    onStory: (() -> Unit)?,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(Page.STATS) }
    val list = rememberLazyListState()
    val language = LocalLanguage.current
    val scope = rememberCoroutineScope()
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val barPx = with(LocalDensity.current) { (statusBar + BarHeight).roundToPx() }
    // The tabs stop under the bar once they would scroll beneath it.
    val pinned by remember(barPx) {
        derivedStateOf {
            val tabs = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == TABS_INDEX }
            if (tabs != null) tabs.offset <= barPx else list.firstVisibleItemIndex >= TABS_INDEX
        }
    }

    LaunchedEffect(page) { if (page == Page.BUILD) viewModel.onBuildShown() }

    Box(Modifier.fillMaxSize().background(Palette.Night)) {
        val shown = state
        if (shown != null) {
            val onPage: (Page) -> Unit = { next ->
                val keepPinned = pinned
                page = next
                if (keepPinned) scope.launch { list.scrollToItem(TABS_INDEX, -barPx) }
            }
            LazyColumn(
                state = list,
                contentPadding = PaddingValues(
                    bottom = 32.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
                modifier = Modifier.fillMaxSize(),
            ) {
                item("art") { Art(shown.standing.hero) }
                item("verdict") { Column {
                    Text(
                        listOfNotNull(
                            verdict(shown.standing, shown.meta.rank, language),
                            shown.learning?.let { climbing(shown.standing.rates.win, shown.meta.rank, it.winByRank, language) },
                        ).joinToString(" "),
                        style = Type.Text,
                        color = Palette.Moonlight,
                        modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp),
                    )
                    onStory?.let {
                        Text(
                            tr("Read ${shown.standing.hero.name}'s story", "${shown.standing.hero.name}-এর গল্প পড়ো"),
                            style = Type.Label, color = Palette.Sunrise,
                            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = it)
                                .heightIn(min = 48.dp).padding(horizontal = 20.dp, vertical = 14.dp),
                        )
                    }
                } }
                item("tabs") { Tabs(page, onPage) }
                when (page) {
                    Page.STATS -> statsPage(shown, changes)
                    Page.MATCHUPS -> matchupsPage(shown, language, onStar, onHeroClick)
                    Page.BUILD -> buildPage(shown, viewModel::onRetryTexts, viewModel::onBuildShown)
                    Page.SKILLS -> skillsPage(shown, viewModel::onRetryTexts)
                }
                item("mistake") { ReportMistake("${shown.standing.hero.name}, ${page.label}", Modifier.padding(horizontal = 20.dp)) }
            }
            AnimatedVisibility(pinned, enter = fadeIn(), exit = fadeOut()) {
                Column(Modifier.background(Palette.Night).statusBarsPadding()) {
                    Box(Modifier.fillMaxWidth().heightIn(min = BarHeight), contentAlignment = Alignment.CenterStart) {
                        Text(
                            shown.standing.hero.name,
                            style = Type.Section,
                            color = Palette.Moonlight,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 64.dp),
                        )
                    }
                    Tabs(page, onPage)
                }
            }
        }
        IconButton(
            onBack,
            Modifier.statusBarsPadding().padding(4.dp).background(Palette.Night.copy(alpha = 0.6f), CircleShape),
        ) { AppIcon(R.drawable.ic_back, tr("Back", "ফিরে যাও")) }
        if (shown != null) {
            val name = shown.standing.hero.name
            IconButton(
                { onStar(shown.standing.hero.id) },
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(4.dp)
                    .background(Palette.Night.copy(alpha = 0.6f), CircleShape),
            ) {
                if (starred) AppIcon(R.drawable.ic_star, tr("Remove $name from My heroes", "$name-কে My heroes থেকে সরাও"), Palette.Sunrise)
                else AppIcon(R.drawable.ic_star_outline, tr("Add $name to My heroes", "$name-কে My heroes-এ যোগ করো"))
            }
        }
    }
}

@Composable
private fun Art(hero: Hero) {
    Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
        AsyncImage(hero.artUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(ArtScrim))
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(hero.name, style = Type.Hero, color = Palette.Moonlight, modifier = Modifier.semantics { heading() })
            Text(
                playedAs(hero, LocalLanguage.current),
                style = Type.Text,
                color = Palette.Sunrise,
            )
        }
    }
}

@Composable
private fun Tabs(selected: Page, onPage: (Page) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Palette.Night).selectableGroup()
            .drawBehind { drawRect(Palette.Line, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) },
        horizontalArrangement = Arrangement.Start,
    ) {
        Page.entries.forEach { page ->
            val current = page == selected
            Box(
                Modifier.weight(1f).selectable(current, role = Role.Tab) { onPage(page) }.heightIn(min = 52.dp)
                    .drawBehind {
                        if (current) drawRect(
                            Palette.Sunrise,
                            Offset(0f, size.height - 3.dp.toPx()),
                            Size(size.width, 3.dp.toPx()),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(page.label, style = Type.Label, color = if (current) Palette.Moonlight else Palette.Haze)
            }
        }
    }
}
