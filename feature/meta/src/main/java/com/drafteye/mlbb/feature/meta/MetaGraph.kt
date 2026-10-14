package com.drafteye.mlbb.feature.meta

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute

/**
 * Registers the Meta feature's internal navigation graph. Caller supplies a
 * stable route object [graphRoute] (e.g. `TopDestination.Meta`) under which
 * this graph lives — keeps the feature module from depending on the app's
 * top-level destination enum.
 */
inline fun <reified G : Any> NavGraphBuilder.metaGraph(
    navController: NavController,
    @Suppress("UNUSED_PARAMETER") graphRoute: G,
) {
    navigation<G>(startDestination = MetaRoutes.Dashboard) {
        composable<MetaRoutes.Dashboard> {
            MetaDashboardScreen(
                onHeroClick = { heroName ->
                    navController.navigate(MetaRoutes.Detail(heroName))
                },
            )
        }
        composable<MetaRoutes.Detail> { entry ->
            val args: MetaRoutes.Detail = entry.toRoute()
            HeroDetailScreen(
                heroName = args.heroName,
                onBack = { navController.popBackStack() },
                onCounterClick = { name ->
                    navController.navigate(MetaRoutes.Detail(name))
                },
            )
        }
    }
}
