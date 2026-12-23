package id.aniverse.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Label
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import id.aniverse.app.data.AnimeApi
import id.aniverse.app.data.AnimeListParams
import id.aniverse.app.data.GENRES
import id.aniverse.app.data.genreName
import id.aniverse.app.data.groupAnimeBySeason
import id.aniverse.app.data.seriesSlug
import id.aniverse.app.ui.theme.Bg
import id.aniverse.app.ui.theme.Rose
import id.aniverse.app.ui.theme.RoseBg
import id.aniverse.app.ui.theme.SoftBg
import id.aniverse.app.ui.theme.TextDim
import id.aniverse.app.ui.theme.TextFaint
import id.aniverse.app.ui.theme.TextMuted
import id.aniverse.app.ui.theme.TextPrimary
import id.aniverse.app.ui.theme.TextSecondary
import id.aniverse.app.ui.theme.BorderColor

@Composable
fun GenreScreen(navController: NavHostController, slug: String, page: Int) {
    val cleanSlug = slug.trim().lowercase()
    if (cleanSlug.isEmpty()) {
        GenreIndex(navController)
        return
    }
    val name = genreName(cleanSlug)
    if (name == null) {
        UnknownGenre(navController)
        return
    }
    GenreContent(navController, cleanSlug, name, page)
}

@Composable
private fun GenreIndex(navController: NavHostController) {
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
                "Semua Genre",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
        Text(
            "Pilih genre untuk melihat daftar anime yang sesuai.",
            color = TextDim,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp, start = 14.dp),
        )
        Spacer(Modifier.height(16.dp))
        GridRows(GENRES, columns = rememberGridColumns()) { genre ->
            val shape = RoundedCornerShape(16.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(SoftBg)
                    .border(1.dp, BorderColor, shape)
                    .clickable { navController.navigate(Routes.genre(genre.slug)) }
                    .padding(horizontal = 9.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(RoseBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Label, null, tint = Rose, modifier = Modifier.size(14.dp))
                }
                Text(
                    genre.name,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun UnknownGenre(navController: NavHostController) {
    Column(
        Modifier.fillMaxSize().background(Bg).padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Default.Label, null, tint = TextFaint, modifier = Modifier.size(38.dp))
        Text(
            "Genre tidak dikenal",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "Genre yang kamu cari tidak ada dalam daftar.",
            color = TextDim,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        ActionButton(
            text = "Lihat semua genre",
            primary = true,
            onClick = { navController.navigate(Routes.genre()) },
            modifier = Modifier.padding(top = 18.dp),
        )
    }
}

@Composable
private fun GenreContent(navController: NavHostController, slug: String, name: String, page: Int) {
    val handle = rememberApi(slug, page) {
        AnimeApi.getAnimeList(AnimeListParams(page = page, genre = slug))
    }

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
                .clickable { navController.navigate(Routes.genre()) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.ArrowBack, null, tint = TextMuted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("Semua genre", color = TextMuted, fontSize = 12.sp)
        }

        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Label, null, tint = Rose, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                "Genre $name",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
            )
        }
        val state = handle.state
        val grouped = (state as? ApiState.Success)?.data?.results?.let { groupAnimeBySeason(it) }
        Text(
            when {
                grouped != null -> "${grouped.size} judul di halaman $page"
                else -> "Memuat anime..."
            },
            color = TextDim,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp, start = 28.dp),
        )
        Text(
            "Katalog lengkap",
            color = TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .padding(top = 6.dp, start = 24.dp)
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
                    GridRows(grouped.orEmpty(), columns = rememberGridColumns()) { group ->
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
                        onPage = { target -> navController.navigate(Routes.genre(slug, target)) },
                    )
                } else {
                    EmptyState(
                        title = "Belum ada anime",
                        message = "Belum ada anime untuk genre ini.",
                    )
                }
            }
        }
    }
}
