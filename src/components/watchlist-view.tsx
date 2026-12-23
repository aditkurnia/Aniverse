"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { Heart, Trash2 } from "lucide-react";
import {
  readLocalList,
  WATCHLIST_KEY,
  writeLocalList,
  type WatchlistItem,
} from "@/lib/storage";

export function WatchlistView() {
  const [items, setItems] = useState<WatchlistItem[]>([]);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    setItems(readLocalList<WatchlistItem>(WATCHLIST_KEY));
    setReady(true);
  }, []);

  function remove(slug: string) {
    const next = items.filter((item) => item.slug !== slug);
    setItems(next);
    writeLocalList(WATCHLIST_KEY, next);
  }

  function clearAll() {
    if (!window.confirm("Hapus semua anime dari watchlist?")) return;
    setItems([]);
    writeLocalList(WATCHLIST_KEY, []);
  }

  if (!ready) {
    return <div className="h-48 animate-pulse rounded-2xl border border-white/5 bg-white/[0.03]" />;
  }

  if (items.length === 0) {
    return (
      <div className="rounded-3xl border border-dashed border-white/10 bg-white/[0.02] px-6 py-16 text-center">
        <div className="mx-auto grid size-14 place-items-center rounded-2xl bg-rose-500/10 text-rose-400">
          <Heart className="size-7" />
        </div>
        <h2 className="mt-4 text-lg font-semibold text-white">Watchlist masih kosong</h2>
        <p className="mx-auto mt-2 max-w-sm text-sm text-zinc-500">
          Buka halaman detail anime lalu tekan &ldquo;Tambah Watchlist&rdquo; untuk menyimpannya di sini.
        </p>
        <Link
          href="/anime/"
          className="mt-6 inline-flex items-center gap-2 rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
        >
          Jelajahi katalog
        </Link>
      </div>
    );
  }

  return (
    <div>
      <div className="mb-6 flex items-center justify-between text-sm">
        <p className="text-zinc-400">{items.length} anime disimpan</p>
        <button
          type="button"
          onClick={clearAll}
          className="inline-flex items-center gap-1.5 text-zinc-500 transition hover:text-rose-300"
        >
          <Trash2 className="size-4" />
          Hapus semua
        </button>
      </div>

      <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 xl:grid-cols-6">
        {items.map((item) => (
          <div key={item.slug} className="group relative">
            <Link href={`/anime/detail/?slug=${encodeURIComponent(item.slug)}&title=${encodeURIComponent(item.title)}`} className="block">
              <div className="relative aspect-[3/4] overflow-hidden rounded-2xl bg-zinc-900 ring-1 ring-white/5 transition group-hover:ring-rose-400/40">
                {item.image ? (
                  <img
                    src={item.image}
                    alt={item.title}
                    referrerPolicy="no-referrer"
                    className="h-full w-full object-cover transition duration-500 group-hover:scale-105"
                  />
                ) : (
                  <div className="grid h-full place-items-center text-zinc-700">
                    <Heart className="size-8" />
                  </div>
                )}
                <div className="absolute inset-0 bg-black/20" />
                {item.type && (
                  <span className="absolute bottom-2 left-2 rounded-lg bg-white/10 px-2 py-0.5 text-[11px] text-zinc-100 backdrop-blur">
                    {item.type}
                  </span>
                )}
              </div>
              <h3 className="mt-3 line-clamp-2 text-sm font-semibold text-zinc-100 group-hover:text-rose-300">
                {item.title}
              </h3>
              {item.status && <p className="mt-1 text-xs text-zinc-500">{item.status}</p>}
            </Link>
            <button
              type="button"
              onClick={() => remove(item.slug)}
              aria-label={`Hapus ${item.title} dari watchlist`}
              className="absolute right-2 top-2 grid size-8 place-items-center rounded-lg bg-black/70 text-zinc-300 backdrop-blur transition hover:bg-rose-500 hover:text-white"
            >
              <Trash2 className="size-4" />
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}
