package io.github.gaziashiq.buddy

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.gaziashiq.buddy.data.LessonLink
import io.github.gaziashiq.buddy.data.CountedPage
import io.github.gaziashiq.buddy.data.Stories
import io.github.gaziashiq.buddy.data.byHero
import io.github.gaziashiq.buddy.ui.BuddyTheme
import io.github.gaziashiq.buddy.ui.FeedbackScreen
import io.github.gaziashiq.buddy.ui.LocalFeedback
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.MainTab
import io.github.gaziashiq.buddy.ui.MainTabs
import io.github.gaziashiq.buddy.ui.PatchRow
import io.github.gaziashiq.buddy.ui.PatchScreen
import io.github.gaziashiq.buddy.ui.UpdateNotice
import io.github.gaziashiq.buddy.ui.UsageQuestion
import io.github.gaziashiq.buddy.ui.counter.CounterScreen
import io.github.gaziashiq.buddy.ui.detail.DetailScreen
import io.github.gaziashiq.buddy.ui.detail.DetailViewModel
import io.github.gaziashiq.buddy.ui.home.HomeScreen
import io.github.gaziashiq.buddy.ui.home.HomeViewModel
import io.github.gaziashiq.buddy.ui.items.ItemsScreen
import io.github.gaziashiq.buddy.ui.learn.LearnScreen
import io.github.gaziashiq.buddy.ui.story.StoriesBanner
import io.github.gaziashiq.buddy.ui.story.StoriesScreen
import io.github.gaziashiq.buddy.ui.story.StoryScreen
import io.github.gaziashiq.buddy.ui.story.TaleScreen
import io.github.gaziashiq.buddy.ui.story.key
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val app = application as BuddyApp
        setContent {
            val language by app.preferences.language.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalLanguage provides language) { BuddyTheme { Screens(app) } }
        }
    }
}

@Serializable private data object HomeRoute
@Serializable private data object PatchRoute
@Serializable private data class DetailRoute(val heroId: Int)
@Serializable private data class StoriesRoute(val bondsOf: String? = null)
@Serializable private data class StoryRoute(val hero: String)
@Serializable private data class TaleRoute(val id: String)
@Serializable private data class FeedbackRoute(val about: String? = null)

/** Null for a destination that is not counted. */
private fun NavDestination.page(tab: MainTab): CountedPage? = when {
    hasRoute<HomeRoute>() -> when (tab) {
        MainTab.HEROES -> CountedPage.HEROES
        MainTab.COUNTER -> CountedPage.COUNTER
        MainTab.ITEMS -> CountedPage.ITEMS
        MainTab.LEARN -> CountedPage.LEARN
    }
    hasRoute<DetailRoute>() -> CountedPage.HERO
    hasRoute<PatchRoute>() -> CountedPage.PATCH
    hasRoute<StoriesRoute>() -> CountedPage.STORIES
    hasRoute<StoryRoute>() -> CountedPage.STORY
    hasRoute<TaleRoute>() -> CountedPage.TALE
    hasRoute<FeedbackRoute>() -> CountedPage.FEEDBACK
    else -> null
}

@Composable
private fun Screens(app: BuddyApp) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    LifecycleStartEffect(Unit) {
        val check = scope.launch {
            launch { app.updates.check() }
            if (app.repository.patches.value.isEmpty()) app.repository.readText()
            app.updateText()
        }
        onStopOrDispose { check.cancel() }
    }
    val patches by app.repository.patches.collectAsStateWithLifecycle()
    val changes = remember(patches) { patches.byHero() }
    val starred by app.preferences.starred.collectAsStateWithLifecycle()
    val meta by app.repository.meta.collectAsStateWithLifecycle()
    val stories by produceState(Stories(), patches) { value = app.repository.stories() }
    val storiesRead by app.preferences.storiesRead.collectAsStateWithLifecycle()
    val heroes = remember(meta) { meta?.standings.orEmpty().associate { it.hero.name to it.hero } }
    val language = LocalLanguage.current
    val mayCount by app.preferences.mayCount.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(MainTab.HEROES) }
    val entry by nav.currentBackStackEntryAsState()
    val page = entry?.destination?.page(tab)
    LifecycleStartEffect(page, mayCount) {
        if (page != null) scope.launch { app.usage.seen(page, language) }
        onStopOrDispose { }
    }
    CompositionLocalProvider(LocalFeedback provides { nav.navigate(FeedbackRoute(it)) { launchSingleTop = true } }) { NavHost(
        navController = nav,
        startDestination = HomeRoute,
        enterTransition = { slideInHorizontally { it / 6 } + fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { slideOutHorizontally { it / 6 } + fadeOut() },
    ) {
        composable<HomeRoute> {
            val home = viewModel { HomeViewModel(app.repository, app.preferences) }
            val update by app.updates.available.collectAsStateWithLifecycle()
            val closed by app.preferences.closedUpdate.collectAsStateWithLifecycle()
            MainTabs(
                notice = {
                    val news = update?.takeIf { it.version != closed }
                    if (news != null) UpdateNotice(news) { app.preferences.closeUpdate(news.version) }
                    // Not over the first download: the player should see what the app is first.
                    else if (app.usage.available && mayCount == null && meta != null) UsageQuestion(app.preferences::setMayCount)
                },
                heroes = {
                    HomeScreen(
                        viewModel = home,
                        onLanguage = app.preferences::setLanguage,
                        onHeroClick = { nav.navigate(DetailRoute(it)) { launchSingleTop = true } },
                        patch = {
                            val seen by app.preferences.seenPatch.collectAsStateWithLifecycle()
                            PatchRow(
                                patches,
                                mine = meta?.standings.orEmpty().filter { it.hero.id in starred }.map { it.hero.name },
                                seen = seen == patches.firstOrNull()?.version,
                                onOpen = { nav.navigate(PatchRoute) { launchSingleTop = true } },
                            )
                        },
                    )
                },
                counter = { CounterScreen(app.repository, app.preferences) },
                items = { ItemsScreen(app.repository::armory, app.preferences::setLanguage) },
                learn = { open ->
                    LearnScreen(
                        app.repository, app.preferences, app.updates, canCount = app.usage.available,
                        stories = { StoriesBanner(stories) { nav.navigate(StoriesRoute()) { launchSingleTop = true } } },
                    ) { lesson ->
                        when (lesson.link) {
                            LessonLink.LANE -> { home.onLane(lesson.lane); open(MainTab.HEROES) }
                            LessonLink.MINE -> { home.onMine(); open(MainTab.HEROES) }
                            LessonLink.COUNTER -> open(MainTab.COUNTER)
                            LessonLink.ITEMS -> open(MainTab.ITEMS)
                            null -> Unit
                        }
                    }
                },
                onShown = { tab = it },
            )
        }
        composable<PatchRoute> {
            LaunchedEffect(patches) { patches.firstOrNull()?.let { app.preferences.seePatch(it.version) } }
            PatchScreen(patches, meta, starred, onBack = { nav.popBackStack() }) { nav.navigate(DetailRoute(it)) { launchSingleTop = true } }
        }
        composable<DetailRoute> { entry ->
            val heroId = entry.toRoute<DetailRoute>().heroId
            DetailScreen(
                viewModel = viewModel { DetailViewModel(app.repository, app.preferences, heroId) },
                starred = heroId in starred,
                changes = meta?.get(heroId)?.let { changes[it.hero.name] }.orEmpty(),
                onStar = app.preferences::toggleStar,
                onBack = { nav.popBackStack() },
                onHeroClick = { nav.navigate(DetailRoute(it)) },
                onStory = meta?.get(heroId)?.let { stories.of(it.hero.name) }?.let { { nav.navigate(StoryRoute(it.hero)) { launchSingleTop = true } } },
            )
        }
        composable<StoriesRoute> { entry ->
            StoriesScreen(
                stories, heroes::get, storiesRead,
                starred = remember(meta, starred) { meta?.standings.orEmpty().filter { it.hero.id in starred }.map { it.hero.name } },
                bondsOf = entry.toRoute<StoriesRoute>().bondsOf,
                onLanguage = app.preferences::setLanguage,
                onBack = { nav.popBackStack() },
                onStory = { nav.navigate(StoryRoute(it)) { launchSingleTop = true } },
                onTale = { nav.navigate(TaleRoute(it.id)) { launchSingleTop = true } },
            )
        }
        composable<StoryRoute> { entry ->
            stories.of(entry.toRoute<StoryRoute>().hero)?.let { story ->
                StoryScreen(
                    story, stories, heroes::get,
                    onRead = { app.preferences.readStory(story.hero) },
                    onBack = { nav.popBackStack() },
                    onHero = { nav.navigate(DetailRoute(it)) { launchSingleTop = true } },
                    onStory = { nav.navigate(StoryRoute(it)) },
                    // Reading on replaces the finished story, so that Back leads out of the book.
                    onNext = { nav.navigate(StoryRoute(it.hero)) { popUpTo<StoryRoute> { inclusive = true } } },
                    onBonds = { nav.navigate(StoriesRoute(story.hero)) },
                )
            }
        }
        composable<TaleRoute> { entry ->
            stories.tale(entry.toRoute<TaleRoute>().id)?.let { tale ->
                TaleScreen(
                    tale, stories, heroes::get,
                    onRead = { app.preferences.readStory(tale.key) },
                    onBack = { nav.popBackStack() },
                    onStory = { nav.navigate(StoryRoute(it)) },
                    onNext = { nav.navigate(TaleRoute(it.id)) { popUpTo<TaleRoute> { inclusive = true } } },
                )
            }
        }
        composable<FeedbackRoute> { entry ->
            FeedbackScreen(entry.toRoute<FeedbackRoute>().about, app.updates.installed, onBack = { nav.popBackStack() })
        }
    } }
}
