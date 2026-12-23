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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import id.aniverse.app.FullscreenHost
import id.aniverse.app.data.AnimeApi
import id.aniverse.app.data.AppStorage
import id.aniverse.app.data.HistoryItem
import id.aniverse.app.data.WatchData
import id.aniverse.app.data.WatchDetail
import id.aniverse.app.data.cleanTitle
import id.aniverse.app.data.episodeSlug
import id.aniverse.app.data.formatClock
import id.aniverse.app.data.genreName
import id.aniverse.app.data.genreSlug
import id.aniverse.app.data.parseRating
import id.aniverse.app.data.seriesTitleFromEpisode
import id.aniverse.app.data.withStartParam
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
import id.aniverse.app.ui.theme.TextMuted
import id.aniverse.app.ui.theme.TextPrimary
import id.aniverse.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.floor
import kotlin.math.max

@Composable
fun WatchScreen(
    navController: NavHostController,
    storage: AppStorage,
    fullscreenHost: FullscreenHost,
    slug: String,
) {
    val cleanSlug = episodeSlug(slug)
    if (cleanSlug.isBlank()) {
        Column(
            Modifier.fillMaxSize().background(Bg).padding(horizontal = 20.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmptyState(
                title = "Pilih episode dulu",
                message = "Buka katalog atau halaman detail anime untuk memilih episode.",
                icon = Icons.Default.PlayArrow,
                actionLabel = "Ke katalog",
                onAction = { navController.navigate(Routes.catalog()) },
            )
        }
        return
    }
    WatchContent(navController, storage, fullscreenHost, cleanSlug)
}

@Composable
private fun WatchContent(
    navController: NavHostController,
    storage: AppStorage,
    fullscreenHost: FullscreenHost,
    slug: String,
) {
    val handle = rememberApi(slug) { AnimeApi.getWatch(slug) }
    when (val state = handle.state) {
        is ApiState.Loading -> LoadingState()
        is ApiState.Error -> ErrorState(state.message, handle.reload)
        is ApiState.Success -> {
            val data = state.data
            if (data.title.isBlank() && data.iframe.isNullOrBlank() && data.episodes.orEmpty().isEmpty()) {
                Column(
                    Modifier.fillMaxSize().background(Bg).padding(horizontal = 20.dp, vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EmptyState(
                        title = "Episode tidak ditemukan",
                        message = "Episode yang kamu cari tidak tersedia di sumber.",
                        icon = Icons.Default.PlayArrow,
                        actionLabel = "Kembali ke katalog",
                        onAction = { navController.navigate(Routes.catalog()) },
                    )
                }
            } else {
                WatchBody(navController, storage, fullscreenHost, slug, data)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatchBody(
    navController: NavHostController,
    storage: AppStorage,
    fullscreenHost: FullscreenHost,
    slug: String,
    data: WatchData,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val title = cleanTitle(data.title).ifEmpty { data.slug }
    val episodes = data.episodes.orEmpty()
    val detail = data.detail ?: WatchDetail()
    val seriesTitle = detail.seriesTitle?.takeIf { it.isNotBlank() }
        ?: seriesTitleFromEpisode(title).ifEmpty {
            title.replace(Regex("\\s+Episode\\s+\\d+.*$", RegexOption.IGNORE_CASE), "").trim()
        }
    val rating = parseRating(detail.rating)
    val currentIndex = episodes.indexOfFirst { it.slug == slug }
    val olderEpisode = if (currentIndex in 0 until episodes.size - 1) episodes[currentIndex + 1] else null
    val newerEpisode = if (currentIndex > 0) episodes[currentIndex - 1] else null
    val genreSlugs = detail.genres.orEmpty().map { genreSlug(it.slug) }.filter { it.isNotBlank() }

    val initialProgress = remember(slug) {
        storage.getHistoryEntry(slug)?.progressSeconds?.let { max(0.0, it) } ?: 0.0
    }
    var resumeSeconds by remember(slug) { mutableStateOf(initialProgress) }
    var baseSeconds by remember(slug) { mutableStateOf(initialProgress) }
    var elapsed by remember(slug) { mutableStateOf(0.0) }
    var reloadKey by remember(slug) { mutableIntStateOf(0) }
    var active by remember(slug) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var lastTick by remember(slug) { mutableStateOf(System.currentTimeMillis()) }

    fun persist() {
        val total = floor(max(0.0, baseSeconds + elapsed))
        storage.updateHistoryProgress(slug, total)
    }

    LaunchedEffect(slug) {
        val existing = storage.getHistoryEntry(slug)
        val base = max(0.0, existing?.progressSeconds ?: 0.0)
        baseSeconds = base
        elapsed = 0.0
        resumeSeconds = base
        storage.openHistory(
            HistoryItem(
                slug = slug,
                title = title,
                seriesTitle = seriesTitle,
                image = detail.thumbnail,
                watchedAt = System.currentTimeMillis(),
                genres = genreSlugs.takeIf { it.isNotEmpty() },
                type = detail.animeType,
                progressSeconds = base,
            ),
        )
    }

    DisposableEffect(lifecycleOwner, slug) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    lastTick = System.currentTimeMillis()
                    active = true
                }
                Lifecycle.Event.ON_PAUSE -> {
                    val now = System.currentTimeMillis()
                    if (active) {
                        elapsed += (now - lastTick) / 1000.0
                        lastTick = now
                    }
                    active = false
                    persist()
                }
                Lifecycle.Event.ON_STOP -> persist()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            val now = System.currentTimeMillis()
            if (active) {
                elapsed += (now - lastTick) / 1000.0
                lastTick = now
            }
            active = false
            lifecycleOwner.lifecycle.removeObserver(observer)
            persist()
        }
    }

    LaunchedEffect(active, slug) {
        while (active) {
            delay(5000)
            val now = System.currentTimeMillis()
            elapsed += (now - lastTick) / 1000.0
            lastTick = now
            persist()
        }
    }

    val iframeSrc = remember(data.iframe, resumeSeconds) {
        val raw = data.iframe
        if (raw.isNullOrBlank()) null
        else if (resumeSeconds >= 30.0) withStartParam(raw, floor(resumeSeconds).toLong())
        else raw
    }

    fun restart() {
        baseSeconds = 0.0
        elapsed = 0.0
        resumeSeconds = 0.0
        storage.updateHistoryProgress(slug, 0.0)
        reloadKey += 1
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .padding(bottom = 24.dp),
    ) {
        if (iframeSrc != null) {
            IframePlayer(
                url = iframeSrc,
                reloadKey = reloadKey,
                fullscreenHost = fullscreenHost,
            )
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
                    .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Default.PlayArrow, null, tint = TextDim, modifier = Modifier.size(34.dp))
                Text(
                    "Sumber video belum tersedia untuk episode ini.",
                    color = TextMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
                ActionButton(
                    text = "Buka halaman sumber",
                    icon = Icons.Default.OpenInNew,
                    onClick = { context.openUrl(data.source) },
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }

        if (resumeSeconds >= 30.0) {
            Row(
                Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberBg)
                    .border(1.dp, AmberBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Melanjutkan dari sekitar ${formatClock(resumeSeconds)}",
                        color = AmberText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "(dilompati otomatis bila didukung player)",
                        color = AmberText.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, AmberBorder, RoundedCornerShape(8.dp))
                        .clickable { restart() }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.RotateLeft, null, tint = AmberText, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mulai dari awal", color = AmberText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!detail.seriesTitle.isNullOrBlank()) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(RoseBg)
                        .border(1.dp, RoseBorder, RoundedCornerShape(8.dp))
                        .clickable { navController.navigate(Routes.search(seriesTitle, 1)) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        detail.seriesTitle.orEmpty(),
                        color = RoseText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            RatingChip(rating)
            detail.genres.orEmpty().take(4).forEach { genre ->
                val gSlug = genreSlug(genre.slug)
                TagChip(genre.name.ifBlank { genreName(gSlug) ?: gSlug }) {
                    navController.navigate(Routes.genre(gSlug))
                }
            }
        }

        Text(
            title,
            color = TextPrimary,
            fontSize = 21.sp,
            fontWeight = FontWeight.Black,
            lineHeight = 26.sp,
            modifier = Modifier.padding(top = 10.dp),
        )

        FlowRow(
            Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (olderEpisode != null) {
                IconTextButton(Icons.Default.ChevronLeft, "Episode Sebelumnya") {
                    navController.navigate(Routes.watch(olderEpisode.slug))
                }
            }
            if (newerEpisode != null) {
                IconTextButton(Icons.Default.ChevronRight, "Episode Berikutnya") {
                    navController.navigate(Routes.watch(newerEpisode.slug))
                }
            }
            IconTextButton(Icons.Default.Search, "Cari seri") {
                navController.navigate(Routes.search(seriesTitle, 1))
            }
            ShareAction(title, data.source.ifBlank { "https://samehadaku.li/" })
            if (!data.iframe.isNullOrBlank()) {
                IconTextButton(Icons.Default.OpenInNew, "Tab baru") { context.openUrl(data.iframe) }
            }
        }

        if (!detail.description.isNullOrBlank()) {
            Column(
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SoftBg)
                    .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Text("Deskripsi", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    detail.description.orEmpty(),
                    color = TextMuted,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        val recommended = data.recommended.orEmpty()
        if (recommended.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            SectionHeading(title = "Rekomendasi", subtitle = "Episode dan seri lain dari sumber")
            Spacer(Modifier.height(12.dp))
            HorizontalRow(
                recommended.take(12),
                cardWidth = 124.dp,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            ) { item ->
                EpisodeCardView(item) {
                    openBrowseItem(navController, item.slug, cleanTitle(item.titleFull.ifBlank { item.titleShort }))
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SoftBg)
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Daftar Episode",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text("${episodes.size} episode", color = TextDim, fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))
            EpisodeListSection(
                episodes = episodes.map {
                    EpisodeListEntry(
                        slug = it.slug,
                        title = it.title,
                        episodeInfo = it.episodeInfo,
                    )
                },
                currentSlug = slug,
            ) { targetSlug ->
                navController.navigate(Routes.watch(targetSlug))
            }
        }
    }
}
