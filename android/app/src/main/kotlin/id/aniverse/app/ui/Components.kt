package id.aniverse.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import id.aniverse.app.data.AnimeListItem
import id.aniverse.app.data.ExternalSearchItem
import id.aniverse.app.data.HomeItem
import id.aniverse.app.data.cleanTitle
import id.aniverse.app.data.episodeSlug
import id.aniverse.app.data.seriesSlug
import id.aniverse.app.data.seriesTitleFromEpisode
import id.aniverse.app.ui.theme.Amber
import id.aniverse.app.ui.theme.AmberBg
import id.aniverse.app.ui.theme.BorderColor
import id.aniverse.app.ui.theme.BorderSoft
import id.aniverse.app.ui.theme.CardBg
import id.aniverse.app.ui.theme.PosterBg
import id.aniverse.app.ui.theme.Rose
import id.aniverse.app.ui.theme.RoseBg
import id.aniverse.app.ui.theme.RoseBorder
import id.aniverse.app.ui.theme.RosePale
import id.aniverse.app.ui.theme.RoseText
import id.aniverse.app.ui.theme.SoftBg
import id.aniverse.app.ui.theme.TextDim
import id.aniverse.app.ui.theme.TextFaint
import id.aniverse.app.ui.theme.TextMuted
import id.aniverse.app.ui.theme.TextPrimary
import id.aniverse.app.ui.theme.TextSecondary
import kotlinx.coroutines.CancellationException

sealed interface ApiState<out T> {
    data object Loading : ApiState<Nothing>
    data class Success<T>(val data: T) : ApiState<T>
    data class Error(val message: String) : ApiState<Nothing>
}

class ApiHandle<T>(val state: ApiState<T>, val reload: () -> Unit)

@Composable
fun <T> rememberApi(vararg keys: Any?, load: suspend () -> T): ApiHandle<T> {
    var nonce by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<ApiState<T>>(ApiState.Loading) }
    LaunchedEffect(nonce, *keys) {
        state = ApiState.Loading
        state = try {
            ApiState.Success(load())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ApiState.Error(e.message ?: "Gagal memuat data")
        }
    }
    return ApiHandle(state) { nonce += 1 }
}

fun Context.openUrl(url: String?) {
    if (url.isNullOrBlank()) return
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        // Tidak ada aplikasi yang bisa menangani URL.
    }
}

fun Context.shareText(title: String, url: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\n$url")
    }
    try {
        startActivity(Intent.createChooser(intent, "Bagikan"))
    } catch (_: Exception) {
        // Abaikan bila tidak ada target share.
    }
}

@Composable
fun rememberGridColumns(): Int {
    val width = LocalConfiguration.current.screenWidthDp
    return when {
        width >= 1000 -> 6
        width >= 840 -> 5
        width >= 700 -> 4
        width >= 560 -> 3
        else -> 2
    }
}

@Composable
fun <T> GridRows(
    items: List<T>,
    columns: Int = 2,
    spacing: Dp = 12.dp,
    content: @Composable (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        items.chunked(columns).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                rowItems.forEach { item ->
                    Box(Modifier.weight(1f)) { content(item) }
                }
                repeat(columns - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** Baris horizontal ala Netflix untuk kartu poster. */
@Composable
fun <T> HorizontalRow(
    items: List<T>,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 128.dp,
    spacing: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    content: @Composable (T) -> Unit,
) {
    LazyRow(
        modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
        items(items.size) { index ->
            Box(Modifier.width(cardWidth)) { content(items[index]) }
        }
    }
}

@Composable
fun Poster(
    url: String?,
    title: String,
    modifier: Modifier = Modifier,
    radius: Dp = 16.dp,
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier.clip(shape).background(PosterBg),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                Icons.Default.BrokenImage,
                contentDescription = null,
                tint = TextFaint,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
fun Badge(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = Color(0xB3000000),
    color: Color = Color.White,
    fontSize: Int = 10,
) {
    Text(
        text = text,
        color = color,
        fontSize = fontSize.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(background, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

@Composable
fun AnimeCardView(
    item: AnimeListItem,
    modifier: Modifier = Modifier,
    displayTitle: String? = null,
    seasonCount: Int? = null,
    reason: String? = null,
    onClick: () -> Unit,
) {
    val title = displayTitle ?: cleanTitle(item.title)
    Column(modifier = modifier.clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(16.dp))
                .background(PosterBg),
        ) {
            Poster(item.image, title, Modifier.fillMaxSize(), radius = 16.dp)
            if (item.episode.isNotBlank()) {
                Badge(item.episode, Modifier.align(Alignment.TopStart).padding(6.dp))
            }
            if (item.type.isNotBlank()) {
                Badge(
                    item.type,
                    Modifier.align(Alignment.BottomEnd).padding(6.dp),
                    background = Color(0x26FFFFFF),
                )
            }
            if (seasonCount != null && seasonCount > 1) {
                Badge(
                    "$seasonCount season",
                    Modifier.align(Alignment.BottomStart).padding(6.dp),
                    background = Color(0x40F43F5E),
                    color = RoseText,
                )
            }
        }
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 17.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (item.status.isNotBlank()) {
            Text(
                text = if (item.status == "Sub") "Sub Indo" else item.status,
                color = TextDim,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (!reason.isNullOrBlank()) {
            Text(
                text = reason,
                color = RosePale,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
fun EpisodeCardView(item: HomeItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val rawTitle = cleanTitle(item.title)
    val isAnimeSlug = item.slug.startsWith("anime/")
    val displayTitle = if (isAnimeSlug) rawTitle else (seriesTitleFromEpisode(rawTitle).ifEmpty { rawTitle })
    val episodeLabel = item.episode.takeIf { it.isNotBlank() && it != "Completed" }

    Column(modifier = modifier.clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(16.dp))
                .background(PosterBg),
        ) {
            Poster(item.image, rawTitle, Modifier.fillMaxSize(), radius = 16.dp)
            if (episodeLabel != null) {
                Badge(
                    episodeLabel,
                    Modifier.align(Alignment.TopStart).padding(6.dp),
                    background = Color(0xE6F43F5E),
                    fontSize = 11,
                )
            }
            if (item.type.isNotBlank()) {
                Badge(
                    item.type,
                    Modifier.align(Alignment.BottomEnd).padding(6.dp),
                    background = Color(0x40000000),
                )
            }
        }
        Text(
            displayTitle,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            lineHeight = 17.sp,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            rawTitle,
            color = TextDim,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
fun ExternalCardView(item: ExternalSearchItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val title = cleanTitle(item.title)
    Column(modifier = modifier.clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(16.dp))
                .background(PosterBg),
        ) {
            Poster(item.image, title, Modifier.fillMaxSize(), radius = 16.dp)
            Badge(
                item.source.uppercase(),
                Modifier.align(Alignment.TopStart).padding(6.dp),
                background = Color(0xC0000000),
                color = TextSecondary,
            )
            if (!item.rating.isNullOrBlank()) {
                Badge(
                    item.rating,
                    Modifier.align(Alignment.BottomEnd).padding(6.dp),
                    background = Color(0xC0000000),
                    color = Amber,
                )
            }
        }
        Text(
            title,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            lineHeight = 17.sp,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = item.status ?: item.episodes?.let { "$it episode" } ?: "Buka di sumber",
                color = TextDim,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (item.playlistIds == null) {
                Icon(Icons.Default.OpenInNew, null, tint = TextFaint, modifier = Modifier.padding(start = 3.dp).size(11.dp))
            }
        }
    }
}

@Composable
fun SectionHeading(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 3.dp)
                .width(4.dp)
                .height(22.dp)
                .background(Rose, RoundedCornerShape(2.dp)),
        )
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(title, color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = TextDim, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
            }
        }
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                color = RosePale,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
) {
    val shape = RoundedCornerShape(12.dp)
    val base = if (primary) {
        Modifier.clip(shape).background(Rose)
    } else {
        Modifier.clip(shape).background(SoftBg).border(1.dp, BorderColor, shape)
    }
    Row(
        modifier = modifier
            .then(base)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (primary) Color.White else TextSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            color = if (primary) Color.White else TextSecondary,
            fontSize = 13.sp,
            fontWeight = if (primary) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
        cursorBrush = SolidColor(Rose),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            keyboard?.hide()
            onSearch()
        }),
        modifier = modifier,
        decorationBox = { innerTextField ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(shape)
                    .background(SoftBg)
                    .border(1.dp, BorderColor, shape)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Search, null, tint = TextDim, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = TextDim, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    innerTextField()
                }
            }
        },
    )
}

@Composable
fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Hal.",
) {
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }) },
        singleLine = true,
        textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(Rose),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = modifier,
        decorationBox = { innerTextField ->
            Box(
                Modifier
                    .width(64.dp)
                    .height(40.dp)
                    .clip(shape)
                    .background(SoftBg)
                    .border(1.dp, BorderColor, shape),
                contentAlignment = Alignment.Center,
            ) {
                if (value.isEmpty()) Text(placeholder, color = TextFaint, fontSize = 13.sp)
                innerTextField()
            }
        },
    )
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val modifier = if (selected) {
        Modifier.clip(shape).background(RoseBg).border(1.dp, RoseBorder, shape)
    } else {
        Modifier.clip(shape).background(SoftBg).border(1.dp, BorderColor, shape)
    }
    Text(
        text = text,
        color = if (selected) RoseText else TextMuted,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 1,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
fun TagChip(text: String, highlighted: Boolean = false, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(8.dp)
    Text(
        text = text,
        color = if (highlighted) RoseText else TextSecondary,
        fontSize = 11.sp,
        modifier = Modifier
            .clip(shape)
            .background(if (highlighted) RoseBg else SoftBg)
            .border(1.dp, if (highlighted) RoseBorder else BorderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = Rose, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
        Text("Memuat...", color = TextDim, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
fun SkeletonCards(count: Int = 6, modifier: Modifier = Modifier) {
    val columns = rememberGridColumns()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat((count + columns - 1) / columns) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(columns) {
                    Column(Modifier.weight(1f)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.75f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(SoftBg),
                        )
                        Box(
                            Modifier
                                .padding(top = 8.dp)
                                .fillMaxWidth(0.8f)
                                .height(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(SoftBg),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorState(message: String?, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Default.ErrorOutline, null, tint = TextDim, modifier = Modifier.size(36.dp))
        Text(
            message ?: "Gagal memuat data",
            color = TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
        ActionButton(
            text = "Coba Lagi",
            onClick = onRetry,
            icon = Icons.Default.Refresh,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    icon: ImageVector = Icons.Default.History,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = TextFaint, modifier = Modifier.size(38.dp))
        Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        Text(
            message,
            color = TextDim,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (actionLabel != null && onAction != null) {
            ActionButton(
                text = actionLabel,
                onClick = onAction,
                primary = true,
                modifier = Modifier.padding(top = 18.dp),
            )
        }
    }
}

@Composable
fun PaginationBar(
    currentPage: Int,
    hasPrev: Boolean,
    hasNext: Boolean,
    onPage: (Int) -> Unit,
) {
    var jump by remember { mutableStateOf("") }
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ActionButton(
            text = "Sebelumnya",
            onClick = { if (hasPrev) onPage(currentPage - 1) },
            icon = Icons.Default.ChevronLeft,
            modifier = if (hasPrev) Modifier else Modifier,
        )
        Text(
            "Hal. $currentPage",
            color = TextMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 11.dp),
        )
        ActionButton(
            text = "Berikutnya",
            onClick = { if (hasNext) onPage(currentPage + 1) },
            icon = Icons.Default.ChevronRight,
            modifier = Modifier,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumberField(value = jump, onValueChange = { jump = it })
            ActionButton(
                text = "Lompat",
                onClick = {
                    val target = jump.toIntOrNull()
                    if (target != null && target > 0) {
                        jump = ""
                        onPage(target)
                    }
                },
            )
        }
    }
}

data class EpisodeListEntry(
    val slug: String,
    val title: String = "",
    val episode: String = "",
    val episodeInfo: String = "",
    val date: String = "",
)

@Composable
fun EpisodeListSection(
    episodes: List<EpisodeListEntry>,
    currentSlug: String? = null,
    onEpisodeClick: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }

    if (episodes.isEmpty()) {
        Text(
            "Belum ada daftar episode.",
            color = TextDim,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                .padding(24.dp),
        )
        return
    }

    val filtered = remember(episodes, query) {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) episodes
        else episodes.filter { entry ->
            "${entry.episode} ${entry.title} ${entry.episodeInfo} ${entry.date}".lowercase().contains(needle)
        }
    }

    Column {
        SearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Cari nomor / judul episode...",
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Text(
                "Tidak ada episode yang cocok dengan “$query”.",
                color = TextDim,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                    .padding(18.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { it.slug }) { entry ->
                    val active = currentSlug == entry.slug
                    val shape = RoundedCornerShape(12.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (active) RoseBg else SoftBg)
                            .border(1.dp, if (active) RoseBorder else BorderSoft, shape)
                            .clickable { onEpisodeClick(entry.slug) }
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
                                cleanTitle(entry.title.ifBlank { entry.episode.ifBlank { "Episode" } }),
                                color = if (active) RoseText else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 17.sp,
                            )
                            val sub = entry.episodeInfo.ifBlank { entry.date }
                            if (sub.isNotBlank()) {
                                Text(
                                    sub,
                                    color = TextDim,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            "Menampilkan ${filtered.size} dari ${episodes.size} episode",
            color = TextFaint,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = androidx.compose.ui.graphics.Color(0xFF15151D),
        titleContentColor = TextPrimary,
        textContentColor = TextMuted,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message, fontSize = 14.sp) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(confirmLabel, color = Rose, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = TextMuted) }
        },
    )
}

@Composable
fun IconTextButton(icon: ImageVector, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SoftBg)
            .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = TextSecondary, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun ShareAction(title: String, url: String) {
    val context = LocalContext.current
    IconTextButton(Icons.Default.Share, "Bagikan") { context.shareText(title, url) }
}

@Composable
fun RatingChip(rating: Double?) {
    if (rating == null) return
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(AmberBg)
            .border(1.dp, Color(0x33FBBF24), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Star, null, tint = Amber, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(3.dp))
        Text(String.format(java.util.Locale.US, "%.2f", rating), color = Amber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}