package com.drafteye.mlbb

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
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.drafteye.mlbb.data.LessonLink
import com.drafteye.mlbb.ui.DraftEyeTheme
import com.drafteye.mlbb.ui.LocalLanguage
import com.drafteye.mlbb.ui.MainTab
import com.drafteye.mlbb.ui.MainTabs
import com.drafteye.mlbb.ui.counter.CounterScreen
import com.drafteye.mlbb.ui.detail.DetailScreen
import com.drafteye.mlbb.ui.detail.DetailViewModel
import com.drafteye.mlbb.ui.home.HomeScreen
import com.drafteye.mlbb.ui.home.HomeViewModel
import com.drafteye.mlbb.ui.items.ItemsScreen
import com.drafteye.mlbb.ui.learn.LearnScreen
import kotlinx.serialization.Serializable

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val app = application as DraftEyeApp
        setContent {
            val language by app.preferences.language.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalLanguage provides language) { DraftEyeTheme { Screens(app) } }
        }
    }
}

@Serializable private data object HomeRoute
@Serializable private data class DetailRoute(val heroId: Int)

@Composable
private fun Screens(app: DraftEyeApp) {
    val nav = rememberNavController()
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
            MainTabs(
                heroes = {
                    HomeScreen(
                        viewModel = home,
                        onLanguage = app.preferences::setLanguage,
                        onHeroClick = { nav.navigate(DetailRoute(it)) { launchSingleTop = true } },
                    )
                },
                counter = { CounterScreen(app.repository, app.preferences) },
                items = { ItemsScreen(app.repository::armory, app.preferences::setLanguage) },
                learn = { open ->
                    LearnScreen(app.repository, app.preferences) { lesson ->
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
        composable<DetailRoute> { entry ->
            val heroId = entry.toRoute<DetailRoute>().heroId
            val starred by app.preferences.starred.collectAsStateWithLifecycle()
            DetailScreen(
                viewModel = viewModel { DetailViewModel(app.repository, app.preferences, heroId) },
                starred = heroId in starred,
                onStar = app.preferences::toggleStar,
                onBack = { nav.popBackStack() },
                onHeroClick = { nav.navigate(DetailRoute(it)) },
            )
        }
    }
}
