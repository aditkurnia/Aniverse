package id.aniverse.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import id.aniverse.app.data.AnimeListItem
import id.aniverse.app.data.AppStorage
import id.aniverse.app.data.HistoryItem
import id.aniverse.app.data.formatClock
import id.aniverse.app.data.formatRelativeTime
import id.aniverse.app.ui.theme.Bg
import id.aniverse.app.ui.theme.BorderColor
import id.aniverse.app.ui.theme.BorderSoft
import id.aniverse.app.ui.theme.Rose
import id.aniverse.app.ui.theme.RoseBg
import id.aniverse.app.ui.theme.RosePale
import id.aniverse.app.ui.theme.RoseText
import id.aniverse.app.ui.theme.SoftBg
import id.aniverse.app.ui.theme.TextDim
import id.aniverse.app.ui.theme.TextFaint
import id.aniverse.app.ui.theme.TextMuted
import id.aniverse.app.ui.theme.TextPrimary
import id.aniverse.app.ui.theme.TextSecondary

@Composable
fun WatchlistScreen(navController: NavHostController, storage: AppStorage) {
    val items by storage.watchlist.collectAsState()
    var confirmClear by remember { mutableStateOf(false) }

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
                "Watchlist",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(start = 10.dp).weight(1f),
            )
            if (items.isNotEmpty()) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { confirmClear = true }
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Delete, null, tint = TextDim, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus semua", color = TextDim, fontSize = 11.sp)
                }
            }
        }
        if (items.isNotEmpty()) {
            Text(
                "${items.size} anime disimpan",
                color = TextDim,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp, start = 14.dp),
            )
        }
        Spacer(Modifier.height(16.dp))

        if (items.isEmpty()) {
            EmptyState(
                title = "Watchlist masih kosong",
                message = "Buka halaman detail anime lalu tekan “Tambah Watchlist” untuk menyimpannya di sini.",
                icon = Icons.Default.Favorite,
                actionLabel = "Jelajahi katalog",
                onAction = { navController.navigate(Routes.catalog()) },
            )
        } else {
            GridRows(items, columns = rememberGridColumns()) { item ->
                Box {
                    AnimeCardView(
                        item = AnimeListItem(
                            title = item.title,
                            image = item.image,
                            type = item.type.orEmpty(),
                            status = item.status.orEmpty(),
                        ),
                        onClick = { navController.navigate(Routes.detail(item.slug, item.title)) },
                    )
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xB3000000))
                            .clickable { storage.removeWatchlist(item.slug) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Delete, "Hapus ${item.title}", tint = TextSecondary, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Hapus semua?",
            message = "Hapus semua anime dari watchlist?",
            confirmLabel = "Hapus",
            onConfirm = { storage.clearWatchlist() },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
fun HistoryScreen(navController: NavHostController, storage: AppStorage) {
    val history by storage.history.collectAsState()
    val items = remember(history) { history.sortedByDescending { it.watchedAt } }
    var confirmClear by remember { mutableStateOf(false) }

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
                "Riwayat",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(start = 10.dp).weight(1f),
            )
            if (items.isNotEmpty()) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { confirmClear = true }
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Delete, null, tint = TextDim, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus semua", color = TextDim, fontSize = 11.sp)
                }
            }
        }
        if (items.isNotEmpty()) {
            Text(
                "${items.size} episode terakhir dibuka",
                color = TextDim,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp, start = 14.dp),
            )
        }
        Spacer(Modifier.height(16.dp))

        if (items.isEmpty()) {
            EmptyState(
                title = "Belum ada riwayat tonton",
                message = "Episode yang kamu buka akan muncul di sini supaya mudah dilanjutkan.",
                icon = Icons.Default.History,
                actionLabel = "Cari anime",
                onAction = { navController.navigate(Routes.search("", 1)) },
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    HistoryRow(
                        item = item,
                        onOpen = { navController.navigate(item.href ?: Routes.watch(item.slug)) },
                        onRemove = { storage.removeHistory(item.slug) },
                    )
                }
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Hapus semua?",
            message = "Hapus semua riwayat tonton?",
            confirmLabel = "Hapus",
            onConfirm = { storage.clearHistory() },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
private fun HistoryRow(item: HistoryItem, onOpen: () -> Unit, onRemove: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SoftBg)
            .border(1.dp, BorderSoft, shape)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Poster(
                url = item.image,
                title = item.seriesTitle ?: item.title,
                modifier = Modifier.width(58.dp).height(78.dp),
                radius = 10.dp,
            )
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(
                    item.seriesTitle ?: item.title,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    item.title,
                    color = TextDim,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
                val progress = item.progressSeconds
                val timeLine = buildString {
                    if (progress != null && progress >= 15) {
                        append("Terakhir di ${formatClock(progress)} · ")
                    }
                    append(formatRelativeTime(item.watchedAt))
                }
                Text(
                    timeLine,
                    color = TextFaint,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Lanjut",
                color = RosePale,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(RoseBg)
                    .clickable(onClick = onOpen)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            )
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, BorderColor, RoundedCornerShape(10.dp))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Delete, "Hapus ${item.title}", tint = TextDim, modifier = Modifier.size(15.dp))
            }
        }
    }
}
