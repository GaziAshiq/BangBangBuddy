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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.gaziashiq.buddy.data.LessonLink
import io.github.gaziashiq.buddy.data.byHero
import io.github.gaziashiq.buddy.ui.BuddyTheme
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.MainTab
import io.github.gaziashiq.buddy.ui.MainTabs
import io.github.gaziashiq.buddy.ui.PatchRow
import io.github.gaziashiq.buddy.ui.PatchScreen
import io.github.gaziashiq.buddy.ui.UpdateNotice
import io.github.gaziashiq.buddy.ui.counter.CounterScreen
import io.github.gaziashiq.buddy.ui.detail.DetailScreen
import io.github.gaziashiq.buddy.ui.detail.DetailViewModel
import io.github.gaziashiq.buddy.ui.home.HomeScreen
import io.github.gaziashiq.buddy.ui.home.HomeViewModel
import io.github.gaziashiq.buddy.ui.items.ItemsScreen
import io.github.gaziashiq.buddy.ui.learn.LearnScreen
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
    NavHost(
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
                    update?.takeIf { it.version != closed }?.let { UpdateNotice(it) { app.preferences.closeUpdate(it.version) } }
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
                    LearnScreen(app.repository, app.preferences, app.updates) { lesson ->
                        when (lesson.link) {
                            LessonLink.LANE -> { home.onLane(lesson.lane); open(MainTab.HEROES) }
                            LessonLink.MINE -> { home.onMine(); open(MainTab.HEROES) }
                            LessonLink.COUNTER -> open(MainTab.COUNTER)
                            LessonLink.ITEMS -> open(MainTab.ITEMS)
                            null -> Unit
                        }
                    }
                },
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
            )
        }
    }
}
