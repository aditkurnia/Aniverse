package id.aniverse.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import id.aniverse.app.data.AniListApi
import id.aniverse.app.data.AniListMedia
import id.aniverse.app.data.AnimeApi
import id.aniverse.app.data.AnimeDetailData
import id.aniverse.app.data.AnimeDetailInfo
import id.aniverse.app.data.AppStorage
import id.aniverse.app.data.CharacterPair
import id.aniverse.app.data.OfficialData
import id.aniverse.app.data.OfficialPlaylist
import id.aniverse.app.data.WatchlistItem
import id.aniverse.app.data.baseSeriesTitle
import id.aniverse.app.data.cleanTitle
import id.aniverse.app.data.episodeNumber
import id.aniverse.app.data.genreName
import id.aniverse.app.data.genreSlug
import id.aniverse.app.data.groupAnimeBySeason
import id.aniverse.app.data.parseRating
import id.aniverse.app.data.seasonInfo
import id.aniverse.app.data.seriesSlug
import id.aniverse.app.data.slugToTitle
import id.aniverse.app.ui.theme.Amber
import id.aniverse.app.ui.theme.AmberBg
import id.aniverse.app.ui.theme.AmberBorder
import id.aniverse.app.ui.theme.AmberText
import id.aniverse.app.ui.theme.Bg
import id.aniverse.app.ui.theme.BorderColor
import id.aniverse.app.ui.theme.BorderSoft
import id.aniverse.app.ui.theme.Rose
import id.aniverse.app.ui.theme.RoseBg
import id.aniverse.app.ui.theme.RoseBorder
import id.aniverse.app.ui.theme.RoseText
import id.aniverse.app.ui.theme.SoftBg
import id.aniverse.app.ui.theme.TextDim
import id.aniverse.app.ui.theme.TextFaint
import id.aniverse.app.ui.theme.TextMuted
import id.aniverse.app.ui.theme.TextPrimary
import id.aniverse.app.ui.theme.TextSecondary
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

@Composable
fun DetailScreen(
    navController: NavHostController,
    storage: AppStorage,
    slugArg: String,
    titleHint: String?,
    seasonsArg: String,
) {
    val slug = seriesSlug(slugArg)
    val seasonSlugs = seasonsArg.split(",").map { seriesSlug(it.trim()) }.filter { it.isNotEmpty() }
    val allSeasons = (listOf(slug) + seasonSlugs).filter { it.isNotEmpty() }.distinct()

    if (slug.isEmpty()) {
        Column(
            Modifier.fillMaxSize().background(Bg).padding(horizontal = 20.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmptyState(
                title = "Pilih anime dulu",
                message = "Tidak ada anime yang dipilih. Buka katalog untuk memilih judul.",
                actionLabel = "Ke katalog",
                onAction = { navController.navigate(Routes.catalog()) },
            )
        }
        return
    }

    if (allSeasons.size > 1) {
        SeasonGroupDetail(navController, storage, allSeasons, slug, titleHint)
    } else {
        DetailContent(navController, storage, slug, titleHint)
    }
}

@Composable
private fun SeasonGroupDetail(
    navController: NavHostController,
    storage: AppStorage,
    slugs: List<String>,
    currentSlug: String,
    titleHint: String?,
) {
    val handle = rememberApi(slugs.joinToString("|")) {
        coroutineScope {
            slugs.map { slug -> async { runCatching { AnimeApi.getAnimeDetail(slug) }.getOrNull() } }.awaitAll()
        }.filterNotNull().filter { !it.detail?.title.isNullOrBlank() }
    }
    var activeSlug by remember(slugs) { mutableStateOf(currentSlug) }

    when (val state = handle.state) {
        is ApiState.Loading -> LoadingState()
        is ApiState.Error -> ErrorState(state.message, handle.reload)
        is ApiState.Success -> {
            val data = state.data
            if (data.isEmpty()) {
                ExternalDetailFallback(navController, currentSlug, titleHint)
                return
            }
            val ordered = data.sortedBy { seasonInfo(it.detail?.title.orEmpty()).season ?: 1 }
            val active = ordered.firstOrNull { seriesSlug(it.slug) == seriesSlug(activeSlug) } ?: ordered.last()
            val displayTitle = baseSeriesTitle(active.detail?.title.orEmpty()).ifEmpty { active.detail?.title.orEmpty() }

            AnimeDetailContent(
                data = active,
                navController = navController,
                storage = storage,
                slugFallback = currentSlug,
                displayTitle = displayTitle,
                seasonTabs = {
                    Column(Modifier.padding(bottom = 14.dp)) {
                        Text(
                            "SEASON",
                            color = TextDim,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ordered.forEachIndexed { index, item ->
                                val itemSlug = seriesSlug(item.slug)
                                val info = seasonInfo(item.detail?.title.orEmpty())
                                val number = info.season ?: 1
                                val label = when {
                                    number == 99 -> "Final Season"
                                    number > 1 || ordered.size > 1 -> "Season ${if (number > 1) number else index + 1}"
                                    else -> "Season 1"
                                }
                                Chip(label, selected = itemSlug == seriesSlug(active.slug)) {
                                    activeSlug = itemSlug
                                }
                            }
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun DetailContent(
    navController: NavHostController,
    storage: AppStorage,
    slug: String,
    titleHint: String?,
) {
    val handle = rememberApi(slug) { AnimeApi.getAnimeDetail(slug) }
    when (val state = handle.state) {
        is ApiState.Loading -> LoadingState()
        is ApiState.Error -> {
            if (state.message.contains("404")) {
                ExternalDetailFallback(navController, slug, titleHint)
            } else {
                ErrorState(state.message, handle.reload)
            }
        }
        is ApiState.Success -> {
            val data = state.data
            if (data.detail?.title.isNullOrBlank()) {
                ExternalDetailFallback(navController, slug, titleHint)
            } else {
                AnimeDetailContent(data, navController, storage, slugFallback = slug)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimeDetailContent(
    data: AnimeDetailData,
    navController: NavHostController,
    storage: AppStorage,
    slugFallback: String,
    seasonTabs: (@Composable () -> Unit)? = null,
    displayTitle: String? = null,
) {
    val info = data.detail ?: return
    val context = LocalContext.current
    val title = displayTitle ?: cleanTitle(info.title)
    val seriesKey = seriesSlug(data.slug.ifBlank { slugFallback })
    val episodes = data.episodes.orEmpty()
    val sortedEpisodes = remember(episodes) { episodes.sortedBy { episodeNumber(it.episode) } }
    val firstEpisode = sortedEpisodes.firstOrNull()
    val latestEpisode = sortedEpisodes.lastOrNull()
    val rating = parseRating(info.rating)
    val synopsis = info.synopsis?.takeIf { it.isNotBlank() } ?: info.description.orEmpty()
    val official = remember(seriesKey, title) { OfficialData.findOfficialPlaylistForAnime(seriesKey, title) }
    val watchlist by storage.watchlist.collectAsState()
    val added = watchlist.any { it.slug == seriesKey }

    val infoItems = listOf(
        "Studio" to info.studio?.joinToString(", ") { it.name },
        "Season" to info.season?.joinToString(", ") { it.name },
        "Director" to info.director?.joinToString(", ") { it.name },
        "Producers" to info.producers?.joinToString(", ") { it.name },
        "Durasi" to info.duration,
        "Dirilis" to info.released,
        "Tipe" to info.type,
        "Status" to info.status,
    ).filter { !it.second.isNullOrBlank() }

    val characters = info.charactersVoiceActors.orEmpty()
    val episodeNumbers = episodes.map { episodeNumber(it.episode) }.filter { it != Int.MAX_VALUE }
    val highestEpisode = episodeNumbers.maxOrNull() ?: 0
    val hasMissingOlderEpisodes = highestEpisode > episodes.size + 5
    val recommended = remember(data.recommendedSeries) { groupAnimeBySeason(data.recommendedSeries.orEmpty()) }
    val columns = rememberGridColumns()

    Column(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .padding(bottom = 20.dp),
    ) {
        seasonTabs?.invoke()

        Row(Modifier.fillMaxWidth()) {
            Poster(
                url = info.thumbnail,
                title = title,
                modifier = Modifier.width(120.dp).aspectRatio(0.75f),
                radius = 16.dp,
            )
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!info.status.isNullOrBlank()) TagChip(info.status)
                    if (!info.type.isNullOrBlank()) TagChip(info.type)
                    RatingChip(rating)
                    if (episodes.isNotEmpty()) TagChip("${episodes.size} episode")
                }
                Text(
                    title,
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 25.sp,
                    modifier = Modifier.padding(top = 10.dp),
                )
                if (!info.alterTitle.isNullOrBlank()) {
                    Text(
                        info.alterTitle,
                        color = TextDim,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        if (!info.genres.isNullOrEmpty()) {
            FlowRow(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                info.genres.forEach { genre ->
                    val slug = genreSlug(genre.slug)
                    TagChip(genre.name.ifBlank { genreName(slug) ?: slug }) {
                        navController.navigate(Routes.genre(slug))
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        ActionButton(
            text = if (added) "Di Watchlist" else "Tambah Watchlist",
            icon = if (added) Icons.Default.Check else Icons.Default.FavoriteBorder,
            primary = !added,
            onClick = {
                storage.toggleWatchlist(
                    WatchlistItem(
                        slug = seriesKey,
                        title = title,
                        image = info.thumbnail,
                        type = info.type,
                        status = info.status,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ShareAction(title, "https://samehadaku.li/anime/$seriesKey/")
            if (!info.trailer.isNullOrBlank()) {
                IconTextButton(Icons.Default.PlayArrow, "Trailer") { context.openUrl(info.trailer) }
            }
        }

        if (official != null) {
            Column(
                Modifier
                    .padding(top = 14.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RoseBg)
                    .border(1.dp, RoseBorder, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Text(
                    "Tersedia juga di YouTube resmi ${official.channel}",
                    color = RoseText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${official.episodeList.size} episode subtitle Indonesia",
                    color = TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
                ActionButton(
                    text = "Tonton di YouTube",
                    icon = Icons.Default.ArrowForward,
                    primary = true,
                    onClick = { navController.navigate(Routes.official(listOf(official.playlistId))) },
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }

        if (firstEpisode != null || latestEpisode != null) {
            FlowRow(
                Modifier.padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (firstEpisode != null) {
                    ActionButton(
                        text = "Mulai Episode Awal",
                        icon = Icons.Default.PlayArrow,
                        primary = true,
                        onClick = { navController.navigate(Routes.watch(firstEpisode.slug)) },
                    )
                }
                if (latestEpisode != null && latestEpisode.slug != firstEpisode?.slug) {
                    ActionButton(
                        text = "Episode Terbaru",
                        icon = Icons.Default.ArrowForward,
                        onClick = { navController.navigate(Routes.watch(latestEpisode.slug)) },
                    )
                }
            }
        }

        if (synopsis.isNotBlank()) {
            Text(
                "SINOPSIS",
                color = TextDim,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 22.dp),
            )
            Text(
                synopsis,
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        Column(
            Modifier
                .padding(top = 20.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SoftBg)
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            infoItems.forEach { (label, value) ->
                Row(Modifier.fillMaxWidth()) {
                    Text(label, color = TextDim, fontSize = 12.sp)
                    Text(
                        value.orEmpty(),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                    )
                }
            }
            Row(Modifier.fillMaxWidth()) {
                Text("Total Episode", color = TextDim, fontSize = 12.sp)
                Text(
                    if (episodes.isNotEmpty()) episodes.size.toString() else "-",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                )
            }
        }

        if (episodes.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            SectionHeading(
                title = "Daftar Episode",
                subtitle = "${episodes.size} episode tersedia dengan subtitle Indonesia",
            )
            Spacer(Modifier.height(12.dp))
            if (hasMissingOlderEpisodes) {
                Text(
                    "Sumber hanya mencantumkan ${episodes.size} episode terbaru (sampai Episode $highestEpisode). Episode lama tidak tersedia di API sumber.",
                    color = AmberText,
                    fontSize = 11.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberBg)
                        .border(1.dp, AmberBorder, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                )
            }
            EpisodeListSection(
                episodes = episodes.map {
                    EpisodeListEntry(
                        slug = it.slug,
                        title = it.title,
                        episode = it.episode,
                        episodeInfo = it.sub,
                        date = it.date,
                    )
                },
            ) { episodeSlugValue ->
                navController.navigate(Routes.watch(episodeSlugValue))
            }
        }

        if (characters.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            SectionHeading(title = "Karakter & Pengisi Suara")
            Spacer(Modifier.height(12.dp))
            GridRows(characters.take(12), columns = if (columns >= 3) 3 else 2) { pair ->
                CharacterCard(pair)
            }
        }

        if (recommended.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            SectionHeading(title = "Rekomendasi Seri", subtitle = "Judul lain yang mungkin kamu suka")
            Spacer(Modifier.height(12.dp))
            HorizontalRow(
                recommended.take(14),
                cardWidth = 124.dp,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            ) { group ->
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
}

@Composable
private fun CharacterCard(pair: CharacterPair) {
    val character = pair.character
    val voiceActor = pair.voiceActor
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SoftBg)
            .border(1.dp, BorderSoft, RoundedCornerShape(16.dp))
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF27272A))) {
                Poster(character?.image, character?.name.orEmpty(), Modifier.fillMaxSize(), radius = 20.dp)
            }
            Column(Modifier.weight(1f).padding(start = 9.dp)) {
                Text(
                    character?.name?.takeIf { it.isNotBlank() } ?: "-",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    character?.role?.takeIf { it.isNotBlank() } ?: "Character",
                    color = TextDim,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!voiceActor?.name.isNullOrBlank()) {
            Box(Modifier.padding(vertical = 8.dp).fillMaxWidth().height(1.dp).background(BorderSoft))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0xFF27272A))) {
                    Poster(voiceActor?.image, voiceActor?.name.orEmpty(), Modifier.fillMaxSize(), radius = 16.dp)
                }
                Column(Modifier.weight(1f).padding(start = 9.dp)) {
                    Text(
                        voiceActor?.name.orEmpty(),
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text("Voice Actor", color = TextFaint, fontSize = 10.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExternalDetailFallback(
    navController: NavHostController,
    slug: String,
    titleHint: String?,
) {
    val context = LocalContext.current
    val query = titleHint?.trim()?.takeIf { it.isNotEmpty() } ?: slugToTitle(slug)
    val official = remember(slug, titleHint) { OfficialData.findOfficialPlaylistForAnime(slug, titleHint) }
    val handle = rememberApi("anilist|$slug|$query") {
        runCatching { AniListApi.getByTitle(query) }.getOrNull()
    }

    when (val state = handle.state) {
        is ApiState.Loading -> LoadingState()
        is ApiState.Error -> {
            if (official != null) OfficialOnly(navController, official) else UnavailableState(navController, slug)
        }
        is ApiState.Success -> {
            val data = state.data
            if (data == null) {
                if (official != null) OfficialOnly(navController, official) else UnavailableState(navController, slug)
            } else {
                ExternalMediaContent(navController, slug, data, official)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExternalMediaContent(
    navController: NavHostController,
    slug: String,
    data: AniListMedia,
    official: OfficialPlaylist?,
) {
    val context = LocalContext.current
    val title = data.title.romaji ?: data.title.english ?: data.title.native ?: slugToTitle(slug)
    val cover = data.coverImage?.extraLarge ?: data.coverImage?.large
    val score = data.averageScore?.let { String.format(java.util.Locale.US, "%.2f", it / 10.0) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .padding(bottom = 20.dp),
    ) {
        Poster(
            url = cover,
            title = title,
            modifier = Modifier.width(150.dp).aspectRatio(0.75f),
            radius = 16.dp,
        )
        Text(
            "METADATA DARI ANILIST",
            color = AmberText,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(
            title,
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            lineHeight = 29.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        val english = data.title.english
        if (!english.isNullOrBlank() && english != title) {
            Text(english, color = TextDim, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        }

        FlowRow(
            Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TagChip(AniListApi.statusLabel(data.status))
            if (!data.format.isNullOrBlank()) TagChip(data.format)
            data.episodes?.let { TagChip("$it episode") }
            data.seasonYear?.let { TagChip(it.toString()) }
            if (score != null) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AmberBg)
                        .border(1.dp, AmberBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Star, null, tint = Amber, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(score, color = Amber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Text(
            "Anime ini belum punya episode yang bisa diputar di Samehadaku API. Detail di atas diambil dari AniList sebagai sumber kedua.",
            color = AmberText,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            modifier = Modifier
                .padding(top = 14.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(AmberBg)
                .border(1.dp, AmberBorder, RoundedCornerShape(14.dp))
                .padding(12.dp),
        )

        if (official != null) {
            Column(
                Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RoseBg)
                    .border(1.dp, RoseBorder, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Text(
                    "Tersedia di YouTube resmi ${official.channel}",
                    color = RoseText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${official.episodeList.size} episode subtitle Indonesia — ${OfficialData.cleanOfficialTitle(official.title)}",
                    color = TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 3.dp),
                )
                ActionButton(
                    text = "Tonton sekarang",
                    icon = Icons.Default.OpenInNew,
                    primary = true,
                    onClick = { navController.navigate(Routes.official(listOf(official.playlistId))) },
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }

        if (!data.genres.isNullOrEmpty()) {
            FlowRow(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                data.genres.forEach { TagChip(it) }
            }
        }

        if (!data.description.isNullOrBlank()) {
            Text(
                "SINOPSIS",
                color = TextDim,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 20.dp),
            )
            Text(
                data.description,
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        FlowRow(
            Modifier.padding(top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ActionButton(
                text = "Buka di AniList",
                icon = Icons.Default.OpenInNew,
                primary = true,
                onClick = { context.openUrl(data.siteUrl) },
            )
            ActionButton(
                text = "Halaman sumber",
                icon = Icons.Default.OpenInNew,
                onClick = { context.openUrl("https://samehadaku.li/anime/$slug/") },
            )
            ActionButton(
                text = "Kembali ke katalog",
                onClick = { navController.navigate(Routes.catalog()) },
            )
        }
    }
}

@Composable
private fun OfficialOnly(navController: NavHostController, official: OfficialPlaylist) {
    Column(
        Modifier.fillMaxSize().background(Bg).padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "YOUTUBE RESMI · ${official.channel}",
            color = RoseText,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
        )
        Text(
            OfficialData.cleanOfficialTitle(official.title),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            lineHeight = 29.sp,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            "${official.episodeList.size} episode subtitle Indonesia tersedia di playlist resmi.",
            color = TextMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        ActionButton(
            text = "Tonton sekarang",
            icon = Icons.Default.OpenInNew,
            primary = true,
            onClick = { navController.navigate(Routes.official(listOf(official.playlistId))) },
            modifier = Modifier.padding(top = 20.dp),
        )
    }
}

@Composable
private fun UnavailableState(navController: NavHostController, slug: String) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().background(Bg).padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Default.Search, null, tint = TextFaint, modifier = Modifier.size(40.dp))
        Text(
            "Episode belum tersedia",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "Anime ini terdaftar di sumber, tetapi API belum mengembalikan detail atau episode yang bisa diputar. Biasanya karena episode pertamanya belum rilis.",
            color = TextDim,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        FlowRow(
            Modifier.padding(top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ActionButton(
                text = "Lihat di sumber",
                primary = true,
                onClick = { context.openUrl("https://samehadaku.li/anime/$slug/") },
            )
            ActionButton(
                text = "Kembali ke katalog",
                onClick = { navController.navigate(Routes.catalog()) },
            )
        }
    }
}
