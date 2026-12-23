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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import id.aniverse.app.data.AnimeApi
import id.aniverse.app.data.AnimeListParams
import id.aniverse.app.data.GENRES
import id.aniverse.app.data.LabeledOption
import id.aniverse.app.data.ORDER_OPTIONS
import id.aniverse.app.data.STATUS_TABS
import id.aniverse.app.data.TYPE_OPTIONS
import id.aniverse.app.data.groupAnimeBySeason
import id.aniverse.app.data.seriesSlug
import id.aniverse.app.ui.theme.Bg
import id.aniverse.app.ui.theme.BorderColor
import id.aniverse.app.ui.theme.Rose
import id.aniverse.app.ui.theme.SoftBg
import id.aniverse.app.ui.theme.SurfaceElevated
import id.aniverse.app.ui.theme.TextDim
import id.aniverse.app.ui.theme.TextMuted
import id.aniverse.app.ui.theme.TextPrimary
import id.aniverse.app.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogScreen(
    navController: NavHostController,
    initialStatus: String,
    initialType: String,
    initialGenre: String,
    initialOrder: String,
    initialPage: Int,
) {
    var status by remember { mutableStateOf(initialStatus.takeIf { s -> STATUS_TABS.any { it.value == s } }.orEmpty()) }
    var type by remember { mutableStateOf(initialType.takeIf { t -> TYPE_OPTIONS.any { it.value == t } }.orEmpty()) }
    var genre by remember { mutableStateOf(initialGenre.takeIf { g -> GENRES.any { it.slug == g } }.orEmpty()) }
    var order by remember { mutableStateOf(initialOrder.takeIf { o -> ORDER_OPTIONS.any { it.value == o } }.orEmpty()) }
    var page by remember { mutableStateOf(if (initialPage > 0) initialPage else 1) }

    var draftType by remember { mutableStateOf(type) }
    var draftGenre by remember { mutableStateOf(genre) }
    var draftOrder by remember { mutableStateOf(order) }

    val handle = rememberApi(status, type, genre, order, page) {
        AnimeApi.getAnimeList(
            AnimeListParams(
                page = page,
                status = status,
                type = type,
                genre = genre,
                order = order,
            ),
        )
    }

    val scroll = rememberScrollState()

    Column(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).height(24.dp).background(Rose, RoundedCornerShape(2.dp)))
            Text(
                "Katalog Anime",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
        val groupedCount = (handle.state as? ApiState.Success)?.data?.results?.let { groupAnimeBySeason(it).size }
        Text(
            if (groupedCount != null) "$groupedCount judul ditampilkan di halaman ini"
            else "Semua anime dari sumber — filter status, tipe, genre, dan urutkan",
            color = TextDim,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp, start = 14.dp),
        )
        Text(
            "Lihat semua genre (${GENRES.size})",
            color = TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { navController.navigate(Routes.genre()) }
                .padding(horizontal = 4.dp, vertical = 4.dp),
        )

        Spacer(Modifier.height(14.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            STATUS_TABS.forEach { tab ->
                Chip(tab.label, selected = status == tab.value) {
                    status = tab.value
                    page = 1
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x08FFFFFF))
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FilterList, null, tint = TextDim, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("FILTER", color = TextDim, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterDropdown(
                    label = "Tipe",
                    value = draftType,
                    options = listOf(LabeledOption("", "Semua tipe")) + TYPE_OPTIONS,
                    onSelect = { draftType = it },
                )
                FilterDropdown(
                    label = "Genre",
                    value = draftGenre,
                    options = listOf(LabeledOption("", "Semua genre")) + GENRES.map { LabeledOption(it.slug, it.name) },
                    onSelect = { draftGenre = it },
                )
                FilterDropdown(
                    label = "Urutkan",
                    value = draftOrder,
                    options = ORDER_OPTIONS,
                    onSelect = { draftOrder = it },
                )
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionButton(
                    text = "Terapkan",
                    icon = Icons.Default.FilterList,
                    primary = true,
                    onClick = {
                        type = draftType
                        genre = draftGenre
                        order = draftOrder
                        page = 1
                    },
                )
                if (status.isNotBlank() || type.isNotBlank() || genre.isNotBlank() || order.isNotBlank()) {
                    ActionButton(
                        text = "Reset",
                        icon = Icons.Default.Refresh,
                        onClick = {
                            status = ""
                            type = ""
                            genre = ""
                            order = ""
                            draftType = ""
                            draftGenre = ""
                            draftOrder = ""
                            page = 1
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        when (val state = handle.state) {
            is ApiState.Loading -> SkeletonCards(12)
            is ApiState.Error -> ErrorState(state.message, handle.reload)
            is ApiState.Success -> {
                val data = state.data
                val results = data.results.orEmpty()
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
                        hasNext = !data.pagination?.nextPage.isNullOrBlank(),
                        onPage = { target ->
                            page = target
                        },
                    )
                } else {
                    EmptyState(
                        title = "Tidak ada anime yang cocok",
                        message = "Tidak ada anime yang cocok dengan filter ini.",
                        actionLabel = "Reset filter",
                        onAction = {
                            status = ""
                            type = ""
                            genre = ""
                            order = ""
                            draftType = ""
                            draftGenre = ""
                            draftOrder = ""
                            page = 1
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterDropdown(
    label: String,
    value: String,
    options: List<LabeledOption>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.value == value }?.label ?: options.first().label
    val shape = RoundedCornerShape(12.dp)

    Column {
        Text(label, color = TextDim, fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp, start = 2.dp))
        Box {
            Row(
                Modifier
                    .clip(shape)
                    .background(SoftBg)
                    .border(1.dp, BorderColor, shape)
                    .clickable { expanded = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(selectedLabel, color = TextSecondary, fontSize = 13.sp, maxLines = 1)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Default.ArrowDropDown, null, tint = TextDim, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(SurfaceElevated),
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                option.label,
                                color = if (option.value == value) Rose else TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (option.value == value) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(option.value)
                        },
                    )
                }
            }
        }
    }
}
