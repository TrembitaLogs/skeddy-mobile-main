package com.skeddy.main.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.skeddy.main.R

data class TopLevelRoute<T : Any>(
    @StringRes val labelResId: Int,
    val route: T,
    val icon: ImageVector,
    val testTag: String,
)

val topLevelRoutes = listOf(
    TopLevelRoute(R.string.nav_dashboard, Dashboard, Icons.Filled.Home, "nav_tab_dashboard"),
    TopLevelRoute(R.string.nav_events, Events, Icons.AutoMirrored.Filled.List, "nav_tab_events"),
    TopLevelRoute(R.string.nav_filters, Filters, Icons.Filled.FilterList, "nav_tab_filters"),
    TopLevelRoute(R.string.nav_settings, Settings, Icons.Filled.Settings, "nav_tab_settings"),
)

@Composable
fun BottomNavigationBar(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar(modifier = modifier) {
        topLevelRoutes.forEach { topLevelRoute ->
            NavigationBarItem(
                modifier = Modifier.testTag(topLevelRoute.testTag),
                icon = {
                    Icon(
                        imageVector = topLevelRoute.icon,
                        contentDescription = null,
                    )
                },
                label = { Text(text = stringResource(topLevelRoute.labelResId)) },
                selected = currentDestination?.hierarchy?.any {
                    it.hasRoute(topLevelRoute.route::class)
                } == true,
                onClick = {
                    navController.navigate(topLevelRoute.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        }
    }
}
