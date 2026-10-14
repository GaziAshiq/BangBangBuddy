package com.drafteye.mlbb.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.drafteye.mlbb.feature.draft.DraftRoute
import com.drafteye.mlbb.feature.meta.metaGraph
import com.drafteye.mlbb.feature.settings.SettingsRoute
import kotlinx.serialization.Serializable

sealed interface TopDestination {
    val label: String
    val icon: ImageVector

    @Serializable data object Meta : TopDestination {
        override val label = "Meta"
        override val icon = Icons.Outlined.Home
    }

    @Serializable data object Draft : TopDestination {
        override val label = "Draft"
        override val icon = Icons.Outlined.Layers
    }

    @Serializable data object Settings : TopDestination {
        override val label = "Settings"
        override val icon = Icons.Outlined.Settings
    }
}

private val topDestinations: List<TopDestination> = listOf(
    TopDestination.Meta,
    TopDestination.Draft,
    TopDestination.Settings,
)

@Composable
fun AppShell() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                topDestinations.forEach { dest ->
                    val routeName = dest::class.qualifiedName
                    val selected = backStackEntry?.destination?.hierarchy?.any { it.route == routeName } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest) {
                                popUpTo(TopDestination.Meta) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopDestination.Meta,
            modifier = Modifier.padding(innerPadding),
        ) {
            metaGraph(navController, TopDestination.Meta)
            composable<TopDestination.Draft> { DraftRoute() }
            composable<TopDestination.Settings> { SettingsRoute() }
        }
        @Suppress("UNUSED_EXPRESSION") currentRoute
    }
}
