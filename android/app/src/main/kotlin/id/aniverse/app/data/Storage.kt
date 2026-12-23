package id.aniverse.app.data

import android.content.Context
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WatchlistItem(
    val slug: String = "",
    val title: String = "",
    val image: String? = null,
    val type: String? = null,
    val status: String? = null,
    val addedAt: Long = 0,
)

data class HistoryItem(
    val slug: String = "",
    val title: String = "",
    val seriesTitle: String? = null,
    val image: String? = null,
    val watchedAt: Long = 0,
    /** Genre (slug) & tipe anime saat episode ditonton, untuk algoritma rekomendasi. */
    val genres: List<String>? = null,
    val type: String? = null,
    /** Perkiraan posisi menonton (detik) untuk fitur lanjut nonton. */
    val progressSeconds: Double? = null,
    /** Tujuan lanjut nonton khusus (mis. episode YouTube resmi). */
    val href: String? = null,
)

/** Penyimpanan watchlist & riwayat tonton di SharedPreferences. */
class AppStorage(context: Context) {
    private val prefs = context.getSharedPreferences("aniverse", Context.MODE_PRIVATE)
    private val gson = AnimeApi.gson

    private val watchlistType = object : TypeToken<List<WatchlistItem>>() {}.type
    private val historyType = object : TypeToken<List<HistoryItem>>() {}.type

    private val _watchlist = MutableStateFlow(readWatchlist())
    val watchlist: StateFlow<List<WatchlistItem>> = _watchlist.asStateFlow()

    private val _history = MutableStateFlow(readHistory())
    val history: StateFlow<List<HistoryItem>> = _history.asStateFlow()

    private fun readWatchlist(): List<WatchlistItem> = try {
        val raw = prefs.getString("watchlist", null)
        if (raw.isNullOrBlank()) emptyList()
        else gson.fromJson<List<WatchlistItem>>(raw, watchlistType) ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    private fun readHistory(): List<HistoryItem> = try {
        val raw = prefs.getString("history", null)
        if (raw.isNullOrBlank()) emptyList()
        else gson.fromJson<List<HistoryItem>>(raw, historyType) ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    private fun writeWatchlist(items: List<WatchlistItem>) {
        try {
            prefs.edit().putString("watchlist", gson.toJson(items)).apply()
        } catch (_: Exception) {
            // Abaikan bila storage penuh/diblokir.
        }
    }

    private fun writeHistory(items: List<HistoryItem>) {
        try {
            prefs.edit().putString("history", gson.toJson(items)).apply()
        } catch (_: Exception) {
            // Abaikan bila storage penuh/diblokir.
        }
    }

    // ---- Watchlist ----

    fun isInWatchlist(slug: String): Boolean = _watchlist.value.any { it.slug == slug }

    fun toggleWatchlist(item: WatchlistItem) {
        val current = _watchlist.value
        val exists = current.any { it.slug == item.slug }
        val next = if (exists) {
            current.filter { it.slug != item.slug }
        } else {
            val addedAt = if (item.addedAt == 0L) System.currentTimeMillis() else item.addedAt
            listOf(item.copy(addedAt = addedAt)) + current
        }
        _watchlist.value = next
        writeWatchlist(next)
    }

    fun removeWatchlist(slug: String) {
        val next = _watchlist.value.filter { it.slug != slug }
        _watchlist.value = next
        writeWatchlist(next)
    }

    fun clearWatchlist() {
        _watchlist.value = emptyList()
        writeWatchlist(emptyList())
    }

    // ---- History ----

    fun getHistoryEntry(slug: String): HistoryItem? = _history.value.firstOrNull { it.slug == slug }

    /** Tambah/buka kembali entri di posisi teratas (seperti unshift di web). */
    fun openHistory(item: HistoryItem) {
        val next = (listOf(item) + _history.value.filter { it.slug != item.slug }).take(60)
        _history.value = next
        writeHistory(next)
    }

    fun upsertHistory(item: HistoryItem) {
        val current = _history.value
        val index = current.indexOfFirst { it.slug == item.slug }
        val next = if (index >= 0) {
            current.toMutableList().also { it[index] = item.copy(watchedAt = System.currentTimeMillis()) }
        } else {
            listOf(item) + current
        }
        val trimmed = next.take(60)
        _history.value = trimmed
        writeHistory(trimmed)
    }

    /** Perbarui progres tanpa mengubah urutan entri (seperti persist di web). */
    fun updateHistoryProgress(slug: String, progressSeconds: Double, watchedAt: Long = System.currentTimeMillis()) {
        val current = _history.value
        val index = current.indexOfFirst { it.slug == slug }
        if (index < 0) return
        val next = current.toMutableList()
        next[index] = next[index].copy(progressSeconds = progressSeconds, watchedAt = watchedAt)
        _history.value = next
        writeHistory(next)
    }

    fun removeHistory(slug: String) {
        val next = _history.value.filter { it.slug != slug }
        _history.value = next
        writeHistory(next)
    }

    fun clearHistory() {
        _history.value = emptyList()
        writeHistory(emptyList())
    }
}
