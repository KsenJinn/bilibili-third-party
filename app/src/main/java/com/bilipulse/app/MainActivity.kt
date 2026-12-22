package com.bilipulse.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bilipulse.app.ui.screens.CollectionsScreen
import com.bilipulse.app.ui.screens.DynamicDetailScreen
import com.bilipulse.app.ui.screens.DynamicsScreen
import com.bilipulse.app.ui.screens.HomeScreen
import com.bilipulse.app.ui.screens.ProfileScreen
import com.bilipulse.app.ui.screens.QrLoginDialog
import com.bilipulse.app.ui.screens.SearchScreen
import com.bilipulse.app.ui.screens.UserSpaceScreen
import com.bilipulse.app.ui.screens.VideoDetailScreen
import com.bilipulse.app.ui.theme.BiliPink
import com.bilipulse.app.ui.theme.BiliPulseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = (application as BiliPulseApp).repository

        setContent {
            val isDark by repo.isDarkTheme.collectAsState()
            BiliPulseTheme(darkTheme = isDark) {
                BiliPulseNavRoot(repo = repo)
            }
        }
    }
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomTabs = listOf(
    BottomTab("home", "首頁", Icons.Filled.Home, Icons.Outlined.Home),
    BottomTab("dynamics", "動態", Icons.Filled.DynamicFeed, Icons.Outlined.DynamicFeed),
    BottomTab("collections", "收藏", Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks),
    BottomTab("profile", "我的", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
private fun BiliPulseNavRoot(repo: com.bilipulse.app.data.repository.BiliRepository) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomTabs.any { it.route == currentRoute }
    var showQrLogin by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        repo.refreshAuthUser()
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BiliPink,
                                selectedTextColor = BiliPink,
                                indicatorColor = BiliPink.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(
                bottom = if (showBottomBar) padding.calculateBottomPadding() else 0.dp,
                top = padding.calculateTopPadding()
            )
        ) {
            composable("home") {
                HomeScreen(
                    repo = repo,
                    onVideoClick = { bvid -> navController.navigate("video/$bvid") },
                    onSearchClick = { navController.navigate("search") },
                    onProfileClick = { navController.navigate("profile") }
                )
            }
            composable("dynamics") {
                DynamicsScreen(
                    repo = repo,
                    onDynamicClick = { id -> navController.navigate("dynamic/$id") },
                    onVideoClick = { bvid -> navController.navigate("video/$bvid") },
                    onUserClick = { mid -> navController.navigate("space/$mid") },
                    onLoginClick = { showQrLogin = true }
                )
            }
            composable("collections") {
                CollectionsScreen(
                    repo = repo,
                    onVideoClick = { bvid -> navController.navigate("video/$bvid") },
                    onUserClick = { mid -> navController.navigate("space/$mid") }
                )
            }
            composable("profile") {
                ProfileScreen(
                    repo = repo,
                    onLoginClick = { showQrLogin = true },
                    onUserSpaceClick = { mid -> navController.navigate("space/$mid") }
                )
            }
            composable("search") {
                SearchScreen(
                    repo = repo,
                    onBack = { navController.popBackStack() },
                    onVideoClick = { bvid -> navController.navigate("video/$bvid") },
                    onUserClick = { mid -> navController.navigate("space/$mid") }
                )
            }
            composable(
                route = "video/{bvid}",
                arguments = listOf(navArgument("bvid") { type = NavType.StringType })
            ) { entry ->
                val bvid = entry.arguments?.getString("bvid").orEmpty()
                VideoDetailScreen(
                    bvid = bvid,
                    repo = repo,
                    onBack = { navController.popBackStack() },
                    onUserClick = { mid -> navController.navigate("space/$mid") }
                )
            }
            composable(
                route = "dynamic/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                DynamicDetailScreen(
                    dynamicId = id,
                    repo = repo,
                    onBack = { navController.popBackStack() },
                    onVideoClick = { bvid -> navController.navigate("video/$bvid") },
                    onUserClick = { mid -> navController.navigate("space/$mid") }
                )
            }
            composable(
                route = "space/{mid}",
                arguments = listOf(navArgument("mid") { type = NavType.LongType })
            ) { entry ->
                val mid = entry.arguments?.getLong("mid") ?: 0L
                UserSpaceScreen(
                    mid = mid,
                    repo = repo,
                    onBack = { navController.popBackStack() },
                    onVideoClick = { bvid -> navController.navigate("video/$bvid") },
                    onDynamicClick = { id -> navController.navigate("dynamic/$id") }
                )
            }
        }
    }

    if (showQrLogin) {
        QrLoginDialog(
            repo = repo,
            onDismiss = { showQrLogin = false },
            onLoginSuccess = { showQrLogin = false }
        )
    }
}
