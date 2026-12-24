package com.mamadtaha.moviespy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mamadtaha.moviespy.data.SelectedStore
import com.mamadtaha.moviespy.data.Title
import com.mamadtaha.moviespy.ui.*
import java.net.URLEncoder

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "خانه", Icons.Filled.Home),
    Tab("search", "جستجو", Icons.Filled.Search),
    Tab("genres", "ژانرها", Icons.Filled.TheaterComedy),
    Tab("countries", "کشورها", Icons.Filled.Public)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MoviesPyTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MoviesPyApp()
                }
            }
        }
    }
}

@Composable
private fun MoviesPyApp() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = tabs.any { it.route == currentRoute }

    fun openTitle(title: Title) {
        SelectedStore.title = title
        navController.navigate("detail")
    }

    fun openList(kind: String, id: Int, heading: String) {
        val encoded = URLEncoder.encode(heading, "UTF-8").replace("+", "%20")
        navController.navigate("list/$kind/$id/$encoded")
    }

    GlassBackground {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            bottomBar = {
                if (showBottomBar) {
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        NavigationBar(
                            containerColor = NavGlassFill,
                            tonalElevation = 0.dp,
                            modifier = Modifier.clip(RoundedCornerShape(26.dp))
                                .background(NavGlassFill, RoundedCornerShape(26.dp))
                                .border(1.dp, NavGlassBorder, RoundedCornerShape(26.dp))
                        ) {
                            tabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentRoute == tab.route,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(tab.icon, tab.label, modifier = Modifier.size(21.dp)) },
                                    label = { Text(tab.label, fontFamily = Vazir) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = androidx.compose.ui.graphics.Color.White,
                                        selectedTextColor = TextMain,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                        indicatorColor = Accent
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { padding ->
            // Top padding only; content scrolls under the floating bottom bar
            Box(Modifier.padding(top = padding.calculateTopPadding())) {
                NavHost(navController = navController, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            onTitle = ::openTitle,
                            onSeeAll = { kind, heading -> openList(kind, 0, heading) }
                        )
                    }
                    composable("search") { SearchScreen(onTitle = ::openTitle) }
                    composable("genres") {
                        GenresScreen(onGenre = { genre, isSeries ->
                            openList(
                                if (isSeries) "genre_series" else "genre_movie",
                                genre.id, genre.title
                            )
                        })
                    }
                    composable("countries") {
                        CountriesScreen(onCountry = { country ->
                            openList("country", country.id, country.title)
                        })
                    }
                    composable(
                        route = "list/{kind}/{id}/{heading}",
                        arguments = listOf(
                            navArgument("kind") { type = NavType.StringType },
                            navArgument("id") { type = NavType.IntType },
                            navArgument("heading") { type = NavType.StringType }
                        )
                    ) { entry ->
                        ListScreen(
                            kind = entry.arguments?.getString("kind") ?: "new_movie",
                            id = entry.arguments?.getInt("id") ?: 0,
                            heading = entry.arguments?.getString("heading") ?: "",
                            onBack = { navController.popBackStack() },
                            onTitle = ::openTitle
                        )
                    }
                    composable("detail") {
                        val title = SelectedStore.title
                        if (title == null) {
                            EmptyBox("عنوانی انتخاب نشده است.")
                        } else {
                            DetailScreen(
                                title = title,
                                onBack = { navController.popBackStack() },
                                onPlay = { source, label, key ->
                                    SelectedStore.playerUrl = source.url
                                    SelectedStore.playerKey = key
                                    SelectedStore.playerTitle = label
                                    SelectedStore.playerQuality =
                                        source.quality + if (source.type.isNotBlank()) "  •  ${source.type}" else ""
                                    navController.navigate("player")
                                }
                            )
                        }
                    }
                    composable("player") {
                        PlayerScreen(
                            url = SelectedStore.playerUrl,
                            title = SelectedStore.playerTitle,
                            quality = SelectedStore.playerQuality,
                            watchKey = SelectedStore.playerKey,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
