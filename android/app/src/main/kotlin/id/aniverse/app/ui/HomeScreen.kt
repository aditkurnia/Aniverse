package id.aniverse.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import id.aniverse.app.data.AnimeApi
import id.aniverse.app.data.AnimeListParams
import id.aniverse.app.data.AnimeListItem
import id.aniverse.app.data.AppStorage
import id.aniverse.app.data.HistoryItem
import id.aniverse.app.data.HomeData
import id.aniverse.app.data.HomeItem
import id.aniverse.app.data.POPULAR_GENRES
import id.aniverse.app.data.PersonalRecommendationResult
import id.aniverse.app.data.cleanTitle
import id.aniverse.app.data.episodeSlug
import id.aniverse.app.data.formatClock
import id.aniverse.app.data.formatRelativeTime
import id.aniverse.app.data.getPersonalRecommendations
import id.aniverse.app.data.groupAnimeBySeason
import id.aniverse.app.data.seriesSlug
import id.aniverse.app.data.seriesTitleFromEpisode
import id.aniverse.app.ui.theme.Bg
import id.aniverse.app.ui.theme.BorderColor
import id.aniverse.app.ui.theme.BorderSoft
import id.aniverse.app.ui.theme.PosterBg
import id.aniverse.app.ui.theme.Rose
import id.aniverse.app.ui.theme.RoseBg
import id.aniverse.app.ui.theme.RoseBorder
import id.aniverse.app.ui.theme.RoseGlow
import id.aniverse.app.ui.theme.RosePale
import id.aniverse.app.ui.theme.RoseText
import id.aniverse.app.ui.theme.SoftBg
import id.aniverse.app.ui.theme.TextDim
import id.aniverse.app.ui.theme.TextFaint
import id.aniverse.app.ui.theme.TextMuted
import id.aniverse.app.ui.theme.TextPrimary
import id.aniverse.app.ui.theme.TextSecondary
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class HomeBundle(
    val home: HomeData,
    val ongoing: List<AnimeListItem>,
    val completed: List<AnimeListItem>,
)

private suspend fun loadHome(): HomeBundle = coroutineScope {
    val homeDeferred = async { AnimeApi.getHome() }
    val ongoingDeferred = async {
        runCatching { AnimeApi.getAnimeList(AnimeListParams(page = 1, status = "ongoing")) }
            .getOrNull()?.results.orEmpty()
    }
    val completedDeferred = async {
        runCatching { AnimeApi.getAnimeList(AnimeListParams(page = 1, status = "completed")) }
            .getOrNull()?.results.orEmpty()
    }
    HomeBundle(homeDeferred.await(), ongoingDeferred.await(), completedDeferred.await())
}

private fun homeItemTitle(item: HomeItem): String = cleanTitle(item.titleFull.ifBlank { item.titleShort })

fun openBrowseItem(nav: NavHostController, slug: String, title: String) {
    if (slug.startsWith("anime/")) {
        nav.navigate(Routes.detail(seriesSlug(slug), title))
    } else {
        nav.navigate(Routes.watch(episodeSlug(slug)))
    }
}

@Composable
fun HomeScreen(navController: NavHostController, storage: AppStorage) {
    val handle = rememberApi("home") { loadHome() }

    when (val state = handle.state) {
        is ApiState.Loading -> LoadingState()
        is ApiState.Error -> ErrorState(state.message, handle.reload)
        is ApiState.Success -> {
            val data = state.data
            val latest = data.home.latestRelease.orEmpty()
            val updates = data.home.recommendation.orEmpty()
            val ongoingGrouped = groupAnimeBySeason(data.ongoing)
            val completedGrouped = groupAnimeBySeason(data.completed)

            Column(
                Modifier
                    .fillMaxSize()
                    .background(Bg)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 28.dp),
            ) {
                HeroSection(navController, data.home)

                ContinueWatchingSection(navController, storage)

                if (latest.isNotEmpty()) {
                    RowSection(
                        title = "Rilis Terbaru",
                        actionLabel = "Lihat katalog",
                        onAction = { navController.navigate(Routes.catalog()) },
                    ) {
                        HorizontalRow(latest.take(16), cardWidth = 124.dp) { item ->
                            EpisodeCardView(item) {
                                openBrowseItem(navController, item.slug, homeItemTitle(item))
                            }
                        }
                    }
                }

                if (updates.isNotEmpty()) {
                    RowSection(title = "Update Lainnya") {
                        HorizontalRow(updates.take(16), cardWidth = 124.dp) { item ->
                            EpisodeCardView(item) {
                                openBrowseItem(navController, item.slug, homeItemTitle(item))
                            }
                        }
                    }
                }

                PersonalRecommendationsSection(navController, storage)

                if (ongoingGrouped.isNotEmpty()) {
                    RowSection(
                        title = "Sedang Tayang",
                        actionLabel = "Lihat semua",
                        onAction = { navController.navigate(Routes.catalog(status = "ongoing", order = "update")) },
                    ) {
                        HorizontalRow(ongoingGrouped.take(20), cardWidth = 124.dp) { group ->
                            AnimeCardView(
                                item = group.item,
                                displayTitle = group.displayTitle,
                                seasonCount = group.seasonCount,
                                onClick = {
                                    navController.navigate(
                                        Routes.detail(
                                            slug = seriesSlug(group.item.slug),
                                            title = group.displayTitle,
                                            seasons = group.seasonSlugs,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }

                if (completedGrouped.isNotEmpty()) {
                    RowSection(
                        title = "Anime Tamat",
                        actionLabel = "Lihat semua",
                        onAction = { navController.navigate(Routes.catalog(status = "completed", order = "update")) },
                    ) {
                        HorizontalRow(completedGrouped.take(20), cardWidth = 124.dp) { group ->
                            AnimeCardView(
                                item = group.item,
                                displayTitle = group.displayTitle,
                                seasonCount = group.seasonCount,
                                onClick = {
                                    navController.navigate(
                                        Routes.detail(
                                            slug = seriesSlug(group.item.slug),
                                            title = group.displayTitle,
                                            seasons = group.seasonSlugs,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }

                GenreExploreSection(navController)

                if (latest.isEmpty() && data.ongoing.isEmpty() && data.completed.isEmpty()) {
                    EmptyState(
                        title = "Belum ada data anime",
                        message = "Belum ada data anime dari API. Coba muat ulang beberapa saat lagi.",
                    )
                }
            }
        }
    }
}

@Composable
private fun RowSection(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
            )
            if (actionLabel != null && onAction != null) {
                Text(
                    actionLabel,
                    color = RosePale,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onAction)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun HeroSection(navController: NavHostController, home: HomeData) {
    val latest = home.latestRelease.orEmpty()
    val hero = latest.firstOrNull()
    val heroRawTitle = hero?.let { homeItemTitle(it) } ?: "Nonton Anime Sub Indo"
    val heroTitle = if (hero != null) {
        seriesTitleFromEpisode(heroRawTitle).ifEmpty { heroRawTitle }
    } else {
        heroRawTitle
    }
    val heroRoute = hero?.let {
        if (it.slug.startsWith("anime/")) {
            Routes.detail(seriesSlug(it.slug), heroRawTitle)
        } else {
            Routes.watch(episodeSlug(it.slug))
        }
    } ?: Routes.catalog()

    Box(Modifier.fillMaxWidth().height(470.dp).background(Bg)) {
        if (!hero?.image.isNullOrBlank()) {
            AsyncImage(
                model = hero?.image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to Color(0xCC07070B),
                        0.32f to Color(0x3307070B),
                        0.72f to Color(0xE607070B),
                        1f to Bg,
                    ),
                ),
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(RoseBg)
                    .border(1.dp, RoseBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Whatshot, null, tint = RoseText, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                Text("Rilis Terbaru", color = RoseText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }

            Text(
                heroTitle,
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 36.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 10.dp),
            )

            if (hero != null) {
                val meta = listOfNotNull(
                    hero.type.takeIf { it.isNotBlank() },
                    hero.episode.takeIf { it.isNotBlank() },
                    hero.status.takeIf { it.isNotBlank() },
                ).joinToString("   •   ")
                if (meta.isNotBlank()) {
                    Text(
                        meta,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }

            Text(
                if (hero != null) heroRawTitle else "Jelajahi katalog anime subtitle Indonesia dengan pengalaman menonton yang bersih dan cepat.",
                color = TextMuted,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )

            Row(
                Modifier.padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .clickable { navController.navigate(heroRoute) }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tonton", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x66000000))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(6.dp))
                        .clickable { navController.navigate(Routes.catalog()) }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Info, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Info", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingSection(navController: NavHostController, storage: AppStorage) {
    val history by storage.history.collectAsState()
    val continueItems = history.take(10)
    if (continueItems.isEmpty()) return

    RowSection(
        title = "Lanjut Nonton",
        actionLabel = "Kelola riwayat",
        onAction = { navController.navigate(Routes.HISTORY) },
    ) {
        LazyRow(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(continueItems.size) { index ->
                val item = continueItems[index]
                ContinueCard(item) {
                    navController.navigate(item.href ?: Routes.watch(item.slug))
                }
            }
        }
    }
}

@Composable
private fun ContinueCard(item: HistoryItem, onClick: () -> Unit) {
    val progress = item.progressSeconds ?: 0.0
    val fraction = if (progress > 0) (progress / 1440.0).toFloat().coerceIn(0.04f, 1f) else 0f

    Column(Modifier.width(250.dp).clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(PosterBg),
        ) {
            Poster(item.image, item.seriesTitle ?: item.title, Modifier.fillMaxSize(), radius = 8.dp)
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to Color(0x22000000),
                        1f to Color(0xD9000000),
                    ),
                ),
            )
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding( horizontal = 9.dp, vertical = 8.dp),
            ) {
                Text(
                    item.seriesTitle ?: item.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (progress >= 15) {
                    Spacer(Modifier.height(5.dp))
                    Box(
                        Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x59FFFFFF)),
                    ) {
                        Box(Modifier.fillMaxWidth(fraction).height(3.dp).background(Rose))
                    }
                }
            }
        }
        Text(
            item.title,
            color = TextSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 7.dp),
        )
        Text(
            buildString {
                if (progress >= 15) append("Lanjutkan dari ${formatClock(progress)} · ")
                append(formatRelativeTime(item.watchedAt))
            },
            color = TextFaint,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun PersonalRecommendationsSection(navController: NavHostController, storage: AppStorage) {
    val history by storage.history.collectAsState()
    val hasGenreHistory = remember(history) { history.any { !it.genres.isNullOrEmpty() } }
    var result by remember { mutableStateOf<PersonalRecommendationResult?>(null) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(history, hasGenreHistory) {
        if (!hasGenreHistory) {
            result = null
            return@LaunchedEffect
        }
        loading = true
        failed = false
        try {
            result = getPersonalRecommendations(history)
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }

    RowSection(title = "Rekomendasi Untukmu") {
        when {
            !hasGenreHistory -> Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, BorderColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Default.AutoAwesome, null, tint = TextFaint, modifier = Modifier.size(26.dp))
                Text(
                    "Belum ada cukup data untuk rekomendasi personal.",
                    color = TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    "Tonton beberapa episode dulu, nanti rekomendasi muncul sesuai genre favoritmu.",
                    color = TextFaint,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 3.dp),
                )
                ActionButton(
                    text = "Mulai jelajahi anime",
                    primary = true,
                    onClick = { navController.navigate(Routes.catalog()) },
                    modifier = Modifier.padding(top = 14.dp),
                )
            }

            loading -> Box(Modifier.padding(horizontal = 16.dp)) { SkeletonCards(6) }

            failed -> Text(
                "Gagal menghitung rekomendasi. Coba muat ulang halaman.",
                color = TextDim,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )

            result.isNullOrEmpty2() -> Text(
                "Belum ada judul baru yang cocok dari genre favoritmu. Coba tonton judul lain dulu.",
                color = TextDim,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )

            else -> HorizontalRow(result?.items.orEmpty(), cardWidth = 124.dp) { rec ->
                AnimeCardView(
                    item = rec.item,
                    displayTitle = cleanTitle(rec.item.title),
                    reason = rec.reason,
                    onClick = {
                        navController.navigate(Routes.detail(seriesSlug(rec.item.slug), cleanTitle(rec.item.title)))
                    },
                )
            }
        }
    }
}

private fun PersonalRecommendationResult?.isNullOrEmpty2(): Boolean = this == null || items.isEmpty()

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenreExploreSection(navController: NavHostController) {
    RowSection(
        title = "Jelajahi Genre",
        actionLabel = "Semua genre",
        onAction = { navController.navigate(Routes.genre()) },
    ) {
        LazyRow(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(POPULAR_GENRES.size) { index ->
                val genre = POPULAR_GENRES[index]
                Text(
                    genre.name,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SoftBg)
                        .border(1.dp, BorderColor, RoundedCornerShape(10.dp))
                        .clickable { navController.navigate(Routes.genre(genre.slug)) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}