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
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.drafteye.mlbb.ui.DraftEyeTheme
import com.drafteye.mlbb.ui.detail.DetailScreen
import com.drafteye.mlbb.ui.detail.DetailViewModel
import com.drafteye.mlbb.ui.home.HomeScreen
import com.drafteye.mlbb.ui.home.HomeViewModel
import kotlinx.serialization.Serializable

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val app = application as DraftEyeApp
        setContent { DraftEyeTheme { Screens(app) } }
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
            HomeScreen(
                viewModel = viewModel { HomeViewModel(app.repository, app.preferences) },
                onHeroClick = { nav.navigate(DetailRoute(it)) { launchSingleTop = true } },
            )
        }
        composable<DetailRoute> { entry ->
            val heroId = entry.toRoute<DetailRoute>().heroId
            val starred by app.preferences.starred.collectAsStateWithLifecycle()
            DetailScreen(
                viewModel = viewModel { DetailViewModel(app.repository, app.preferences.rank, heroId) },
                starred = heroId in starred,
                onStar = { app.preferences.toggleStar(heroId) },
                onBack = { nav.popBackStack() },
                onHeroClick = { nav.navigate(DetailRoute(it)) },
            )
        }
    }
}
