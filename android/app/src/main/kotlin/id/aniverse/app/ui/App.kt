package id.aniverse.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.aniverse.app.FullscreenHost
import id.aniverse.app.data.AppStorage
import id.aniverse.app.ui.theme.Bg
import id.aniverse.app.ui.theme.BorderSoft
import id.aniverse.app.ui.theme.Rose
import id.aniverse.app.ui.theme.RoseGlow
import id.aniverse.app.ui.theme.SoftBg
import id.aniverse.app.ui.theme.TextDim
import id.aniverse.app.ui.theme.TextMuted
import id.aniverse.app.ui.theme.TextPrimary

private data class BottomItem(val route: String, val label: String, val icon: ImageVector)

private val BOTTOM_ITEMS = listOf(
    BottomItem(Routes.HOME, "Beranda", Icons.Default.Home),
    BottomItem("catalog", "Anime", Icons.Default.Explore),
    BottomItem("search", "Cari", Icons.Default.Search),
    BottomItem(Routes.WATCHLIST, "Watchlist", Icons.Default.Favorite),
    BottomItem(Routes.HISTORY, "Riwayat", Icons.Default.History),
)

@Composable
fun AniVerseApp(
    fullscreenHost: FullscreenHost,
    fullscreenActive: State<Boolean>,
) {
    val context = LocalContext.current
    val storage = remember { AppStorage(context.applicationContext) }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    BackHandler(enabled = fullscreenActive.value) { fullscreenHost.hide() }

    Scaffold(
        containerColor = Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AniVerseTopBar(
                onHome = { navController.navigateTab(Routes.HOME) },
                onOfficial = { navController.navigate(Routes.official()) },
                onGenre = { navController.navigate(Routes.genre()) },
            )
        },
        bottomBar = {
            AniVerseBottomBar(
                currentRoute = currentRoute,
                onSelect = { route -> navController.navigateTab(route) },
            )
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            composable(Routes.HOME) {
                HomeScreen(navController = navController, storage = storage)
            }
            composable(
                route = "catalog?status={status}&type={type}&genre={genre}&order={order}&page={page}",
                arguments = listOf(
                    navArgument("status") { defaultValue = "" },
                    navArgument("type") { defaultValue = "" },
                    navArgument("genre") { defaultValue = "" },
                    navArgument("order") { defaultValue = "" },
                    navArgument("page") { type = NavType.IntType; defaultValue = 1 },
                ),
            ) { entry ->
                CatalogScreen(
                    navController = navController,
                    initialStatus = entry.arguments?.getString("status").orEmpty(),
                    initialType = entry.arguments?.getString("type").orEmpty(),
                    initialGenre = entry.arguments?.getString("genre").orEmpty(),
                    initialOrder = entry.arguments?.getString("order").orEmpty(),
                    initialPage = entry.arguments?.getInt("page") ?: 1,
                )
            }
            composable(
                route = "search?q={q}&page={page}",
                arguments = listOf(
                    navArgument("q") { defaultValue = "" },
                    navArgument("page") { type = NavType.IntType; defaultValue = 1 },
                ),
            ) { entry ->
                SearchScreen(
                    navController = navController,
                    query = entry.arguments?.getString("q").orEmpty(),
                    page = entry.arguments?.getInt("page") ?: 1,
                )
            }
            composable(
                route = "detail?slug={slug}&title={title}&seasons={seasons}",
                arguments = listOf(
                    navArgument("slug") { defaultValue = "" },
                    navArgument("title") { defaultValue = "" },
                    navArgument("seasons") { defaultValue = "" },
                ),
            ) { entry ->
                DetailScreen(
                    navController = navController,
                    storage = storage,
                    slugArg = entry.arguments?.getString("slug").orEmpty(),
                    titleHint = entry.arguments?.getString("title").orEmpty().ifBlank { null },
                    seasonsArg = entry.arguments?.getString("seasons").orEmpty(),
                )
            }
            composable(
                route = "watch?slug={slug}",
                arguments = listOf(navArgument("slug") { defaultValue = "" }),
            ) { entry ->
                WatchScreen(
                    navController = navController,
                    storage = storage,
                    fullscreenHost = fullscreenHost,
                    slug = entry.arguments?.getString("slug").orEmpty(),
                )
            }
            composable(
                route = "official?playlists={playlists}&video={video}",
                arguments = listOf(
                    navArgument("playlists") { defaultValue = "" },
                    navArgument("video") { defaultValue = "" },
                ),
            ) { entry ->
                OfficialScreen(
                    navController = navController,
                    storage = storage,
                    fullscreenHost = fullscreenHost,
                    playlistsArg = entry.arguments?.getString("playlists").orEmpty(),
                    videoArg = entry.arguments?.getString("video").orEmpty().ifBlank { null },
                )
            }
            composable(
                route = "genre?slug={slug}&page={page}",
                arguments = listOf(
                    navArgument("slug") { defaultValue = "" },
                    navArgument("page") { type = NavType.IntType; defaultValue = 1 },
                ),
            ) { entry ->
                GenreScreen(
                    navController = navController,
                    slug = entry.arguments?.getString("slug").orEmpty(),
                    page = entry.arguments?.getInt("page") ?: 1,
                )
            }
            composable(Routes.WATCHLIST) {
                WatchlistScreen(navController = navController, storage = storage)
            }
            composable(Routes.HISTORY) {
                HistoryScreen(navController = navController, storage = storage)
            }
        }
    }
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun AniVerseTopBar(
    onHome: () -> Unit,
    onOfficial: () -> Unit,
    onGenre: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onHome).padding(end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(Rose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(8.dp))
            Row {
                Text("Ani", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Verse", color = RoseGlow, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.weight(1f))

        TopBarAction(icon = Icons.Default.VideoLibrary, label = "Official", onClick = onOfficial)
        Spacer(Modifier.width(8.dp))
        TopBarAction(icon = Icons.Default.Label, label = "Genre", onClick = onGenre)
    }
}

@Composable
private fun TopBarAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SoftBg)
            .border(1.dp, BorderSoft, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = TextMuted, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AniVerseBottomBar(currentRoute: String, onSelect: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Bg)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(BorderSoft))
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BOTTOM_ITEMS.forEach { item ->
                val active = if (item.route == Routes.HOME) {
                    currentRoute == Routes.HOME
                } else {
                    currentRoute.startsWith(item.route)
                }
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(item.route) }
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = if (active) RoseGlow else TextDim,
                        modifier = Modifier.size(21.dp),
                    )
                    Text(
                        item.label,
                        color = if (active) RoseGlow else TextDim,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
            }
        }
    }
}
