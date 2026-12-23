# AniVerse

Aplikasi nonton anime subtitle Indonesia — tersedia sebagai **website** (static export Next.js: Next.js 16, React 19, Tailwind CSS 4, lucide-react) dan **aplikasi Android native** yang ditulis sepenuhnya dengan **Kotlin + Jetpack Compose** (tanpa WebView/Capacitor). Keduanya memakai API dan data yang sama.

## Sumber data (multi-API)

Sumber utama:

```
https://apimasterkyyyy-samehadakubykyyyy.hf.space   (Samehadaku API di Hugging Face Spaces)
```

Sumber pendukung agar saling mengisi kekurangan:

- **YouTube Resmi** — playlist dari channel **Ani-One Indonesia** dan **Muse Indonesia** (diambil otomatis saat build oleh `scripts/fetch-youtube-playlist.mjs` ke `src/data/official-youtube.json`). Diputar lewat YouTube IFrame API dengan pencatatan posisi yang akurat. Channel "Tropico Indonesia" tidak ditemukan sebagai channel YouTube publik saat pencarian.
- **Otakudesu API** — `https://kallnime-api.vercel.app` dan `https://api-otakudesu-seven.vercel.app` untuk hasil pencarian tambahan (dibuka di situs sumber).
- **AniList GraphQL** — `https://graphql.anilist.co` untuk metadata (judul, skor, genre, sinopsis, jumlah episode) ketika Samehadaku API tidak punya data, dan sebagai hasil pencarian tambahan.

Semua API tidak resmi dan bisa berubah/berhenti. Ganti base URL Samehadaku lewat env `NEXT_PUBLIC_ANIME_API_BASE` (lihat `.env.example`) lalu build ulang. Detail fallback ada di `src/lib/anilist.ts`, `src/lib/otakudesu.ts`, dan `src/lib/multi-source.ts`.

## Menjalankan website

Mode development:

```bash
npm install
npm run dev
```

Buka http://localhost:3000.

Build produksi (static export ke `out/`):

```bash
npm run build
npm start          # server statis kecil di scripts/web-server.mjs, default port 3000
```

`out/` juga bisa di-upload ke hosting statis apa pun (Vercel, Netlify, Nginx) dengan aturan fallback seperti di `scripts/web-server.mjs` — server tersebut menangani trailing slash (`/anime/` → `anime/index.html`) dan file prefetch RSC Next.js.

## Build APK Android

Prasyarat: Android SDK (diset di `android/local.properties`) dan JDK 17+ (script otomatis memakai JDK bawaan Android Studio bila `JAVA_HOME` belum diset).

```bash
npm run apk
```

Script `scripts/build-apk.mjs` menyalin `src/data/official-youtube.json` ke `android/app/src/main/assets/` lalu menjalankan `gradlew assembleDebug`. Untuk update data playlist resmi dulu, jalankan `npm run youtube:update` sebelum `npm run apk`.

Langkah manualnya:

```bash
cd android
./gradlew assembleDebug      # Linux/macOS
gradlew.bat assembleDebug    # Windows (JAVA_HOME harus JDK 17+)
```

APK debug: `android/app/build/outputs/apk/debug/app-debug.apk` (salinan ada di `AniVerse.apk`). Build ini memakai debug keystore; untuk Play Store perlu signing release.

Aplikasi Android native ada di `android/app/src/main/kotlin/id/aniverse/app/`:

- `MainActivity.kt` — activity Compose tunggal, host fullscreen media player (orientasi dikunci **vertikal** saat fullscreen, kembali ke sistem saat keluar), edge-to-edge.
- `data/` — model Gson, klien Samehadaku API (OkHttp + cache), AniList, Otakudesu, playlist YouTube resmi, `AppStorage` (watchlist & riwayat di SharedPreferences), algoritma rekomendasi, utilitas judul/season.
- `ui/` — tema gelap, komponen bersama, layar Beranda, Katalog, Cari, Detail, Tonton, YouTube Resmi, Genre, Watchlist, Riwayat, serta pemutar WebView (iframe episode & embed YouTube IFrame API dengan pencatatan progres).

## Fitur

- **YouTube Resmi**: halaman `/official/` berisi playlist resmi Ani-One Indonesia & Muse Indonesia; player YouTube dengan lanjut nonton akurat, daftar episode, season digabung jadi satu judul.
- **Penggabungan season**: katalog, pencarian, genre, beranda, rekomendasi, dan playlist official menggabungkan season dari seri yang sama menjadi satu kartu (contoh: Overlord I–IV, Re:Zero 3rd/4th Season, One Punch Man + S3). Detail anime menampilkan tab Season untuk berpindah season.
- Beranda: hero rilis terbaru, **semua rilis terbaru** + update lainnya, ongoing, completed, genre populer, lanjut nonton.
- **Katalog lengkap**: pagination semua halaman (~49 halaman / ~2.450 judul), filter status (ongoing/completed/upcoming), tipe, **77 genre**, urutan (update, terbaru, populer, rating, A-Z, Z-A), dan lompat ke halaman tertentu.
- Pencarian anime dengan bagian **"Dari Sumber Lain"** (hasil tambahan dari Otakudesu API & AniList).
- Detail anime: sinopsis, info, genre, karakter & voice actor, daftar episode (dengan pencarian), rekomendasi. Jika Samehadaku API membalas 404, halaman menampilkan metadata dari AniList + tautan sumber.
- Pemutar episode: iframe, daftar episode, episode sebelumnya/berikutnya, fullscreen.
- **Lanjut nonton**: untuk episode YouTube resmi posisi diambil langsung dari player (akurat); untuk iframe Samehadaku progres diperkirakan dari lama halaman terlihat (heartbeat 5 detik) dan dikirim sebagai parameter `start`.
- Watchlist dan riwayat tonton tersimpan di `localStorage` (website) atau SharedPreferences (aplikasi Android).
- **Rekomendasi personal** di beranda berdasarkan riwayat tonton.
- Daftar genre (77 genre) dan halaman per genre (50 judul/halaman + pagination).
- Responsif (desktop + bottom nav mobile), tema gelap tanpa gradient dan emoji. Di aplikasi Android, navigasi bawah selalu tampil dan footer disembunyikan.

## Algoritma rekomendasi

Implementasi di `src/lib/recommend.ts`:

1. Riwayat tonton (`localStorage`) menyimpan genre (slug), tipe anime, dan waktu tonton.
2. Setiap tontonan diberi bobot recency `1 / (1 + umur_hari / 14)`; bobot dijumlahkan per genre dan per tipe.
3. Ambil maksimal 3 genre dengan bobot tertinggi, lalu ambil kandidat dari filter genre tersebut (50 kandidat per genre) secara paralel.
4. Skor kandidat = total bobot genre yang cocok + bonus kecil (`0.35`) jika tipe sama dengan tipe yang biasa ditonton.
5. Judul yang sudah ada di riwayat dibuang; urutkan skor dan ambil 12 teratas.
6. UI (`PersonalRecommendations`) menampilkan alasan kecocokan, misalnya "Cocok dengan Action, Supernatural".

Jika belum ada riwayat, bagian rekomendasi menampilkan ajakan menonton dulu.

## Batasan sumber

- Katalog dan streaming utama berasal dari Samehadaku API. API pendukung (Otakudesu/AniList) membantu pencarian dan metadata; endpoint detail/streaming Otakudesu dari deployment publiknya sering kena 403, dan AniList tidak menyediakan video. Judul yang tidak ada di Samehadaku bisa diputar bila playlist resminya ada di Ani-One Indonesia/Muse Indonesia lewat halaman **YouTube Resmi**.
- Feed YouTube hanya mengembalikan maksimal 15 episode terbaru per playlist; playlist dengan episode lebih banyak akan terpotong (perlu YouTube Data API untuk daftar lengkap).
- Fullscreen media player di aplikasi Android ditangani `WebChromeClient` kustom: video dipindah ke container overlay penuh, orientasi dikunci ke portrait selama fullscreen, lalu dikembalikan ke orientasi sistem saat keluar.
- Katalog memuat semua judul yang ada di Samehadaku (±2.450 judul) dan data diambil langsung dari API saat aplikasi dibuka (cache memori 2–5 menit), jadi update rilis baru muncul otomatis.
- Daftar episode mengikuti halaman sumber. Untuk seri yang sangat panjang, sumber kadang hanya mencantumkan episode terbaru (contoh: One Piece hanya 104 episode terakhir); halaman detail menampilkan peringatan bila ini terdeteksi.
- Anime yang baru diumumkan tetapi belum punya episode akan tampil dengan keterangan "Episode belum tersedia" dan tautan ke sumber.
- Progres lanjut nonton memakai iframe pihak ketiga yang beda origin; aplikasi tidak bisa membaca/mengatur waktu video secara langsung. Perkiraan posisi dikirim lewat parameter `start` ke player — jika player mengabaikannya, episode tetap terbuka dari awal. Tombol "Mulai dari awal" mereset progres episode.

## Struktur

- `src/lib/api.ts` — klien API Samehadaku dengan cache in-memory.
- `src/lib/anilist.ts`, `src/lib/otakudesu.ts`, `src/lib/multi-source.ts` — provider pendukung & fallback.
- `src/lib/official-youtube.ts` + `src/data/official-youtube.json` — playlist resmi Ani-One Indonesia & Muse Indonesia.
- `scripts/fetch-youtube-playlist.mjs` — update data playlist resmi (jalan otomatis sebelum build / `npm run youtube:update`).
- `src/lib/recommend.ts` — algoritma rekomendasi personal.
- `src/lib/genres.ts` — 77 genre, status, tipe, opsi urutan.
- `src/components/episode-player.tsx` — pemutar + pencatat progres lanjut nonton.
- `scripts/web-server.mjs` — server statis untuk website.
- `android` — project Android native Kotlin + Jetpack Compose (`app/src/main/kotlin/id/aniverse/app`).

## Catatan

Konten anime adalah milik pemilik hak masing-masing. Aplikasi ini hanya menampilkan data dari API pihak ketiga.
