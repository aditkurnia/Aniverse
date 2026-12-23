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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import id.aniverse.app.FullscreenHost
import id.aniverse.app.data.AppStorage
import id.aniverse.app.data.OfficialData
import id.aniverse.app.data.OfficialPlaylist
import id.aniverse.app.data.OfficialPlaylistGroup
import id.aniverse.app.data.baseSeriesTitle
import id.aniverse.app.data.cleanTitle
import id.aniverse.app.data.seasonInfo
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

@Composable
fun OfficialScreen(
    navController: NavHostController,
    storage: AppStorage,
    fullscreenHost: FullscreenHost,
    playlistsArg: String,
    videoArg: String?,
) {
    val ids = playlistsArg.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (ids.isEmpty()) {
        OfficialLibrary(navController)
        return
    }
    val playlists = ids.mapNotNull { id -> OfficialData.playlists.firstOrNull { it.playlistId == id } }
    if (playlists.isEmpty()) {
        OfficialNotFound(navController)
        return
    }
    key(playlists.joinToString(",") { it.playlistId }) {
        OfficialPlaylistView(navController, storage, fullscreenHost, playlists, videoArg)
    }
}

@Composable
private fun OfficialLibrary(navController: NavHostController) {
    val groups = remember { OfficialData.groupOfficialPlaylists() }
    val channels = remember {
        listOf("Semua") + OfficialData.playlists.map { it.channel }.distinct()
    }
    val totalEpisodes = remember { OfficialData.playlists.sumOf { it.episodeList.size } }
    var query by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf("Semua") }

    val filtered = remember(groups, query, channel) {
        val needle = OfficialData.normalizeOfficialKey(query)
        groups.filter { group ->
            if (channel != "Semua" && channel !in group.channels) return@filter false
            if (needle.isEmpty()) return@filter true
            val haystack = OfficialData.normalizeOfficialKey(
                "${group.baseTitle} ${group.playlists.joinToString(" ") { it.title }}",
            )
            haystack.contains(needle)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .padding(bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).height(24.dp).background(Rose, RoundedCornerShape(2.dp)))
            Text(
                "YouTube Resmi",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
        Text(
            "Playlist resmi subtitle Indonesia dari Ani-One Indonesia & Muse Indonesia. Season dari seri yang sama sudah digabung jadi satu judul.",
            color = TextDim,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(top = 6.dp, start = 14.dp),
        )
        Text(
            "${groups.size} judul · $totalEpisodes episode",
            color = TextMuted,
            fontSize = 11.sp,
            modifier = Modifier
                .padding(top = 10.dp, start = 14.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SoftBg)
                .border(1.dp, BorderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 5.dp),
        )

        Spacer(Modifier.height(14.dp))

        SearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Cari judul playlist resmi...",
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            channels.forEach { item ->
                Chip(item, selected = channel == item) { channel = item }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (filtered.isEmpty()) {
            EmptyState(
                title = "Tidak ada playlist yang cocok",
                message = "Tidak ada playlist resmi yang cocok dengan pencarian.",
            )
        } else {
            GridRows(filtered, columns = rememberGridColumns()) { group ->
                OfficialGroupCard(group) {
                    navController.navigate(Routes.official(group.playlists.map { it.playlistId }))
                }
            }
        }
    }
}

@Composable
private fun OfficialGroupCard(group: OfficialPlaylistGroup, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF18181B)),
        ) {
            Poster(group.cover, group.baseTitle, Modifier.fillMaxSize(), radius = 16.dp)
            Badge(
                group.channels.joinToString(" · "),
                Modifier.align(Alignment.TopStart).padding(6.dp),
                background = Color(0xBF000000),
                color = TextSecondary,
            )
            Badge(
                "${group.episodeCount} episode",
                Modifier.align(Alignment.BottomEnd).padding(6.dp),
                background = Color(0xE6F43F5E),
                fontSize = 10,
            )
            if (group.playlists.size > 1) {
                Badge(
                    "${group.playlists.size} season",
                    Modifier.align(Alignment.BottomStart).padding(6.dp),
                    background = Color(0xBF000000),
                    color = RoseText,
                )
            }
        }
        Text(
            group.baseTitle,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 17.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private fun seasonLabel(playlist: OfficialPlaylist, index: Int, total: Int): String {
    val info = seasonInfo(OfficialData.cleanOfficialTitle(playlist.title))
    return when {
        info.season == 99 -> "Final Season"
        info.season != null && info.season > 1 -> "Season ${info.season}"
        total > 1 -> "Season ${info.season ?: (index + 1)}"
        else -> "Playlist"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfficialPlaylistView(
    navController: NavHostController,
    storage: AppStorage,
    fullscreenHost: FullscreenHost,
    playlists: List<OfficialPlaylist>,
    videoParam: String?,
) {
    val context = LocalContext.current
    val ordered = remember(playlists) {
        playlists.sortedBy { seasonInfo(OfficialData.cleanOfficialTitle(it.title)).season ?: 1 }
    }
    val initialPlaylist = remember(ordered, videoParam) {
        (if (!videoParam.isNullOrBlank()) {
            ordered.firstOrNull { playlist -> playlist.episodeList.any { it.videoId == videoParam } }
        } else null) ?: ordered.last()
    }
    val initialEpisode = remember(initialPlaylist, videoParam) {
        initialPlaylist.episodeList.firstOrNull { it.videoId == videoParam }
            ?: initialPlaylist.episodeList.firstOrNull()
    }

    var activePlaylistId by remember { mutableStateOf(initialPlaylist.playlistId) }
    var activeVideoId by remember { mutableStateOf(initialEpisode?.videoId.orEmpty()) }

    val activePlaylist = ordered.firstOrNull { it.playlistId == activePlaylistId } ?: initialPlaylist
    val activeEpisode = activePlaylist.episodeList.firstOrNull { it.videoId == activeVideoId }
        ?: activePlaylist.episodeList.firstOrNull()

    if (activeEpisode == null) {
        OfficialNotFound(navController)
        return
    }

    val episodeIndex = activePlaylist.episodeList.indexOfFirst { it.videoId == activeEpisode.videoId }
    val prevEpisode = if (episodeIndex > 0) activePlaylist.episodeList[episodeIndex - 1] else null
    val nextEpisode = if (episodeIndex in 0 until activePlaylist.episodeList.size - 1) {
        activePlaylist.episodeList[episodeIndex + 1]
    } else null

    val seriesTitle = if (ordered.size > 1) {
        baseSeriesTitle(OfficialData.cleanOfficialTitle(activePlaylist.title))
    } else {
        OfficialData.cleanOfficialTitle(activePlaylist.title)
    }
    val episodeTitle = OfficialData.cleanOfficialTitle(activeEpisode.title)
    val episodeLabel = activeEpisode.episode?.let { "Episode $it" } ?: "Episode ${episodeIndex + 1}"

    Column(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .padding(bottom = 24.dp),
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { navController.navigate(Routes.official()) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.ArrowBack, null, tint = TextMuted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("Semua playlist official", color = TextMuted, fontSize = 12.sp)
        }

        Spacer(Modifier.height(10.dp))

        key(activeEpisode.videoId) {
            YouTubeEmbed(
                videoId = activeEpisode.videoId,
                title = episodeTitle,
                playlistId = activePlaylist.playlistId,
                playlistTitle = seriesTitle,
                image = activeEpisode.thumbnail,
                storage = storage,
                fullscreenHost = fullscreenHost,
            )
        }

        if (ordered.size > 1) {
            Spacer(Modifier.height(14.dp))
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
                ordered.forEachIndexed { index, playlist ->
                    Chip(
                        text = seasonLabel(playlist, index, ordered.size),
                        selected = playlist.playlistId == activePlaylist.playlistId,
                    ) {
                        activePlaylistId = playlist.playlistId
                        activeVideoId = playlist.episodeList.firstOrNull()?.videoId.orEmpty()
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(RoseBg)
                    .border(1.dp, RoseBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    "YouTube Resmi · ${activePlaylist.channel}",
                    color = RoseText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            TagChip(episodeLabel)
        }

        Text(
            episodeTitle,
            color = TextPrimary,
            fontSize = 21.sp,
            fontWeight = FontWeight.Black,
            lineHeight = 26.sp,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            seriesTitle,
            color = TextMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp),
        )

        FlowRow(
            Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (prevEpisode != null) {
                IconTextButton(Icons.Default.ChevronLeft, "Episode Sebelumnya") {
                    activeVideoId = prevEpisode.videoId
                }
            }
            if (nextEpisode != null) {
                IconTextButton(Icons.Default.ChevronRight, "Episode Berikutnya") {
                    activeVideoId = nextEpisode.videoId
                }
            }
            IconTextButton(Icons.Default.OpenInNew, "Buka di YouTube") {
                context.openUrl(activeEpisode.url.ifBlank { "https://www.youtube.com/watch?v=${activeEpisode.videoId}" })
            }
            IconTextButton(Icons.Default.OpenInNew, "Playlist ${activePlaylist.channel}") {
                context.openUrl(activePlaylist.playlistUrl)
            }
        }

        Text(
            "Episode diputar langsung dari embed YouTube resmi ${activePlaylist.channel}. Posisi menonton dicatat otomatis dan tersambung ke menu Lanjut Nonton.",
            color = TextDim,
            fontSize = 11.sp,
            lineHeight = 17.sp,
            modifier = Modifier
                .padding(top = 14.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SoftBg)
                .border(1.dp, BorderColor, RoundedCornerShape(14.dp))
                .padding(11.dp),
        )

        Spacer(Modifier.height(18.dp))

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
                Text("${activePlaylist.episodeList.size} episode", color = TextDim, fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(activePlaylist.episodeList, key = { it.videoId }) { episode ->
                    val active = episode.videoId == activeEpisode.videoId
                    val shape = RoundedCornerShape(12.dp)
                    val index = activePlaylist.episodeList.indexOfFirst { it.videoId == episode.videoId }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (active) RoseBg else SoftBg)
                            .border(1.dp, if (active) RoseBorder else BorderSoft, shape)
                            .clickable { activeVideoId = episode.videoId }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            Modifier
                                .padding(top = 1.dp)
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) Rose else Color(0x14FFFFFF)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                null,
                                tint = if (active) Color.White else TextMuted,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Column(Modifier.weight(1f).padding(start = 9.dp)) {
                            Text(
                                "Episode ${episode.episode ?: (index + 1)}",
                                color = TextDim,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                OfficialData.cleanOfficialTitle(episode.title),
                                color = if (active) RoseText else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficialNotFound(navController: NavHostController) {
    Column(
        Modifier.fillMaxSize().background(Bg).padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Default.PlayArrow, null, tint = TextFaint, modifier = Modifier.size(40.dp))
        Text(
            "Playlist tidak ditemukan",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "Playlist official yang kamu buka tidak ada di daftar sumber YouTube resmi.",
            color = TextDim,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
        ActionButton(
            text = "Lihat semua playlist",
            primary = true,
            onClick = { navController.navigate(Routes.official()) },
            modifier = Modifier.padding(top = 18.dp),
        )
    }
}
