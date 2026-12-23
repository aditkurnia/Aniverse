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
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import id.aniverse.app.data.AnimeApi
import id.aniverse.app.data.ExternalSources
import id.aniverse.app.data.POPULAR_GENRES
import id.aniverse.app.data.groupAnimeBySeason
import id.aniverse.app.data.seriesSlug
import id.aniverse.app.ui.theme.Bg
import id.aniverse.app.ui.theme.BorderColor
import id.aniverse.app.ui.theme.RoseBg
import id.aniverse.app.ui.theme.RoseGlow
import id.aniverse.app.ui.theme.TextDim
import id.aniverse.app.ui.theme.TextFaint
import id.aniverse.app.ui.theme.TextMuted
import id.aniverse.app.ui.theme.TextPrimary
import id.aniverse.app.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(navController: NavHostController, query: String, page: Int) {
    val trimmedQuery = query.trim()
    var input by remember(query) { mutableStateOf(trimmedQuery) }

    if (trimmedQuery.isEmpty()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Bg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(RoseBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Search, null, tint = RoseGlow, modifier = Modifier.size(28.dp))
            }
            Text(
                "Cari Anime",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text(
                "Ketik judul anime yang ingin ditonton.",
                color = TextDim,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            SearchField(
                value = input,
                onValueChange = { input = it },
                placeholder = "Cari judul anime...",
                modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
                onSearch = {
                    if (input.isNotBlank()) navController.navigate(Routes.search(input.trim(), 1))
                },
            )
            Text(
                "ATAU JELAJAHI GENRE",
                color = TextDim,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
            )
            FlowRow(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                POPULAR_GENRES.forEach { genre ->
                    Text(
                        genre.name,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(androidx.compose.ui.graphics.Color(0x0AFFFFFF))
                            .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                            .clickable { navController.navigate(Routes.genre(genre.slug)) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
        return
    }

    val handle = rememberApi(trimmedQuery, page) { AnimeApi.getSearch(trimmedQuery, page) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        SearchField(
            value = input,
            onValueChange = { input = it },
            placeholder = "Cari judul anime...",
            modifier = Modifier.fillMaxWidth(),
            onSearch = {
                if (input.isNotBlank()) navController.navigate(Routes.search(input.trim(), 1))
            },
        )

        Spacer(Modifier.height(18.dp))

        val state = handle.state
        Text(
            "Hasil untuk “$trimmedQuery”",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            when {
                state is ApiState.Loading -> "Mencari..."
                state is ApiState.Success -> {
                    val count = groupAnimeBySeason(state.data.results.orEmpty()).size
                    "$count hasil ditemukan di halaman $page"
                }
                else -> "Mencari anime..."
            },
            color = TextDim,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            "Jelajahi katalog",
            color = TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { navController.navigate(Routes.catalog()) }
                .padding(horizontal = 4.dp, vertical = 4.dp),
        )

        Spacer(Modifier.height(14.dp))

        when (state) {
            is ApiState.Loading -> SkeletonCards(12)
            is ApiState.Error -> ErrorState(state.message, handle.reload)
            is ApiState.Success -> {
                val results = state.data.results.orEmpty()
                if (results.isNotEmpty()) {
                    val grouped = groupAnimeBySeason(results)
                    GridRows(grouped, columns = rememberGridColumns()) { group ->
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
                    PaginationBar(
                        currentPage = page,
                        hasPrev = page > 1,
                        hasNext = !state.data.pagination?.nextPage.isNullOrBlank(),
                        onPage = { target -> navController.navigate(Routes.search(trimmedQuery, target)) },
                    )
                } else {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, BorderColor, RoundedCornerShape(18.dp))
                            .padding(horizontal = 18.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Default.Search, null, tint = TextFaint, modifier = Modifier.size(32.dp))
                        Text(
                            "Tidak ada hasil untuk “$trimmedQuery”",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        Text(
                            "Coba kata kunci lain atau ejaan yang lebih pendek.",
                            color = TextDim,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        ActionButton(
                            text = "Lihat katalog",
                            primary = true,
                            onClick = { navController.navigate(Routes.catalog()) },
                            modifier = Modifier.padding(top = 16.dp),
                        )
                    }
                }
            }
        }

        ExternalSearchResultsSection(
            navController = navController,
            query = trimmedQuery,
            existingTitles = (state as? ApiState.Success)?.data?.results.orEmpty().map { it.title },
        )
    }
}

@Composable
private fun ExternalSearchResultsSection(
    navController: NavHostController,
    query: String,
    existingTitles: List<String>,
) {
    val context = LocalContext.current
    val handle = rememberApi(query, existingTitles.size) {
        ExternalSources.getExternalSearchResults(query, existingTitles)
    }
    val state = handle.state
    if (state !is ApiState.Success) return
    val items = state.data
    if (items.isEmpty()) return

    Column(Modifier.fillMaxWidth().padding(top = 26.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(androidx.compose.ui.graphics.Color(0x0DFFFFFF)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Layers, null, tint = TextMuted, modifier = Modifier.size(16.dp))
            }
            Column(Modifier.padding(start = 8.dp)) {
                Text("Dari Sumber Lain", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Hasil dari Otakudesu API dan AniList. Konten dibuka di situs sumber masing-masing.",
                    color = TextDim,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        GridRows(items, columns = rememberGridColumns()) { item ->
            ExternalCardView(item) {
                val playlistIds = item.playlistIds
                if (playlistIds != null) {
                    navController.navigate(Routes.official(playlistIds.split(",").filter { it.isNotBlank() }))
                } else {
                    context.openUrl(item.url)
                }
            }
        }
    }
}
