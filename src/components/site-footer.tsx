"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { Play } from "lucide-react";
import { POPULAR_GENRES } from "@/lib/genres";

export function SiteFooter() {
  const [isApp, setIsApp] = useState(false);

  useEffect(() => {
    // Footer hanya untuk versi web; di APK (host aset lokal) disembunyikan.
    setIsApp(window.location.hostname === "appassets.androidplatform.net");
  }, []);

  if (isApp) return null;

  return (
    <footer className="mt-16 border-t border-white/5 bg-black/30">
      <div className="mx-auto grid max-w-7xl gap-10 px-4 py-12 sm:px-6 md:grid-cols-[1.4fr_1fr_1fr] lg:px-8">
        <div>
          <Link href="/" className="flex items-center gap-2">
            <span className="grid size-9 place-items-center rounded-xl bg-rose-500 text-white">
              <Play className="size-5 fill-current" />
            </span>
            <span className="text-lg font-bold">
              <span className="text-white">Ani</span>
              <span className="text-rose-400">Verse</span>
            </span>
          </Link>
          <p className="mt-4 max-w-sm text-sm leading-relaxed text-zinc-500">
            Nonton anime subtitle Indonesia dengan tampilan modern. Dilengkapi katalog,
            pencarian, genre, watchlist, dan riwayat tonton.
          </p>
          <p className="mt-4 text-xs leading-relaxed text-zinc-600">
            Sumber data: Samehadaku API (Hugging Face Spaces) sebagai sumber utama, dengan
            fallback Otakudesu API dan AniList untuk pencarian/metadata. Konten milik
            pemilik hak masing-masing.
          </p>
        </div>

        <div>
          <h3 className="text-sm font-semibold text-zinc-200">Jelajahi</h3>
          <ul className="mt-4 space-y-2 text-sm text-zinc-500">
            <li><Link href="/" className="hover:text-rose-300">Beranda</Link></li>
            <li><Link href="/anime/" className="hover:text-rose-300">Katalog Anime</Link></li>
            <li><Link href="/official/" className="hover:text-rose-300">YouTube Resmi</Link></li>
            <li><Link href="/genre/" className="hover:text-rose-300">Semua Genre</Link></li>
            <li><Link href="/search/" className="hover:text-rose-300">Pencarian</Link></li>
            <li><Link href="/watchlist/" className="hover:text-rose-300">Watchlist</Link></li>
            <li><Link href="/history/" className="hover:text-rose-300">Riwayat Tonton</Link></li>
          </ul>
        </div>

        <div>
          <h3 className="text-sm font-semibold text-zinc-200">Genre Populer</h3>
          <div className="mt-4 flex flex-wrap gap-2">
            {POPULAR_GENRES.map((genre) => (
              <Link
                key={genre.slug}
                href={`/genre/?slug=${genre.slug}`}
                className="rounded-full border border-white/10 bg-white/5 px-3 py-1 text-xs text-zinc-400 transition hover:border-rose-400/40 hover:text-rose-300"
              >
                {genre.name}
              </Link>
            ))}
          </div>
        </div>
      </div>
      <div className="border-t border-white/5 py-5 text-center text-xs text-zinc-600">
        © {new Date().getFullYear()} AniVerse · Dibuat untuk belajar dan penggunaan pribadi.
      </div>
    </footer>
  );
}
