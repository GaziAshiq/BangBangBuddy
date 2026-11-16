package com.drafteye.mlbb.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.drafteye.mlbb.core.ui.theme.CyberBackground
import com.drafteye.mlbb.core.ui.theme.CyberCyan
import com.drafteye.mlbb.core.ui.theme.CyberCyanDark
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceLow
import com.drafteye.mlbb.core.ui.theme.CyberTextMuted
import com.drafteye.mlbb.core.ui.theme.CyberTextPrimary
import com.drafteye.mlbb.feature.draft.DraftRoute
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import com.drafteye.mlbb.feature.overlay.DraftOverlayService
import com.drafteye.mlbb.feature.overlay.ScreenPerceptionService
import com.drafteye.mlbb.feature.meta.MetaRoutes
import com.drafteye.mlbb.feature.meta.metaGraph
import kotlinx.serialization.Serializable

sealed interface TopDestination {
    val label: String
    val icon: ImageVector

    @Serializable data object Draft : TopDestination {
        override val label = "Draft Engine"
        override val icon = Icons.Outlined.Layers
    }

    @Serializable data object Meta : TopDestination {
        override val label = "Meta Rank"
        override val icon = Icons.Outlined.BarChart
    }
}

private val topDestinations: List<TopDestination> = listOf(
    TopDestination.Draft,
    TopDestination.Meta,
)

@Composable
fun AppShell() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val context = LocalContext.current

    Scaffold(
        containerColor = CyberBackground,
        bottomBar = {
            NavigationBar(
                containerColor = CyberSurfaceLow,
                contentColor = CyberCyan,
            ) {
                topDestinations.forEach { dest ->
                    val routeName = dest::class.qualifiedName
                    val selected = backStackEntry?.destination?.hierarchy?.any { it.route == routeName } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest) {
                                popUpTo(TopDestination.Draft) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = {
                            Text(
                                text = dest.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    letterSpacing = 0.8.sp,
                                ),
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyberCyanDark,
                            selectedTextColor = CyberCyan,
                            indicatorColor = CyberCyan,
                            unselectedIconColor = CyberTextMuted,
                            unselectedTextColor = CyberTextMuted,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopDestination.Draft,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable<TopDestination.Draft> {
                DraftRoute(
                    onNavigateToMatchup = { ally, enemy ->
                        val target = if (enemy.isNotBlank() && enemy != "None Locked") enemy else ally
                        if (target.isNotBlank()) {
                            navController.navigate(MetaRoutes.Detail(target))
                        }
                    },
                    onLaunchOverlay = {
                        if (Settings.canDrawOverlays(context)) {
                            DraftOverlayService.toggle(context)
                        } else {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }
                    },
                    onStartPerception = { resultCode, data ->
                        ScreenPerceptionService.start(context, resultCode, data)
                    },
                    onStopPerception = {
                        ScreenPerceptionService.stop(context)
                    },
                )
            }
            metaGraph(navController, TopDestination.Meta)
        }
        @Suppress("UNUSED_EXPRESSION") currentRoute
    }
}
