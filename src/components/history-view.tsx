"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { History, Play, Trash2 } from "lucide-react";
import {
  HISTORY_KEY,
  readLocalList,
  writeLocalList,
  type HistoryItem,
} from "@/lib/storage";
import { formatClock, formatRelativeTime } from "@/lib/utils";

export function HistoryView() {
  const [items, setItems] = useState<HistoryItem[]>([]);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    setItems(
      readLocalList<HistoryItem>(HISTORY_KEY).sort((a, b) => b.watchedAt - a.watchedAt),
    );
    setReady(true);
  }, []);

  function remove(slug: string) {
    const next = items.filter((item) => item.slug !== slug);
    setItems(next);
    writeLocalList(HISTORY_KEY, next);
  }

  function clearAll() {
    if (!window.confirm("Hapus semua riwayat tonton?")) return;
    setItems([]);
    writeLocalList(HISTORY_KEY, []);
  }

  if (!ready) {
    return <div className="h-48 animate-pulse rounded-2xl border border-white/5 bg-white/[0.03]" />;
  }

  if (items.length === 0) {
    return (
      <div className="rounded-3xl border border-dashed border-white/10 bg-white/[0.02] px-6 py-16 text-center">
        <div className="mx-auto grid size-14 place-items-center rounded-2xl bg-amber-500/10 text-amber-300">
          <History className="size-7" />
        </div>
        <h2 className="mt-4 text-lg font-semibold text-white">Belum ada riwayat tonton</h2>
        <p className="mx-auto mt-2 max-w-sm text-sm text-zinc-500">
          Episode yang kamu buka akan muncul di sini supaya mudah dilanjutkan.
        </p>
        <Link
          href="/anime/"
          className="mt-6 inline-flex items-center gap-2 rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
        >
          Cari anime
        </Link>
      </div>
    );
  }

  return (
    <div>
      <div className="mb-6 flex items-center justify-between text-sm">
        <p className="text-zinc-400">{items.length} episode terakhir dibuka</p>
        <button
          type="button"
          onClick={clearAll}
          className="inline-flex items-center gap-1.5 text-zinc-500 transition hover:text-rose-300"
        >
          <Trash2 className="size-4" />
          Hapus semua
        </button>
      </div>

      <div className="space-y-3">
        {items.map((item) => (
          <div
            key={item.slug}
            className="group flex items-center gap-4 rounded-2xl border border-white/5 bg-white/[0.03] p-3 transition hover:border-rose-400/25 hover:bg-white/[0.05]"
          >
            <Link
              href={item.href ?? `/watch/?slug=${encodeURIComponent(item.slug)}`}
              className="relative h-20 w-15 shrink-0 overflow-hidden rounded-xl bg-zinc-900 sm:h-24 sm:w-18"
            >
              {item.image ? (
                <img
                  src={item.image}
                  alt={item.seriesTitle || item.title}
                  referrerPolicy="no-referrer"
                  className="h-full w-full object-cover"
                />
              ) : (
                <div className="grid h-full place-items-center text-zinc-700">
                  <History className="size-5" />
                </div>
              )}
              <span className="absolute inset-0 grid place-items-center bg-black/30 opacity-0 transition group-hover:opacity-100">
                <span className="grid size-8 place-items-center rounded-full bg-rose-500 text-white">
                  <Play className="size-4 fill-current" />
                </span>
              </span>
            </Link>

            <div className="min-w-0 flex-1">
              <p className="line-clamp-1 text-sm font-semibold text-zinc-100">
                {item.seriesTitle || item.title}
              </p>
              <p className="mt-1 line-clamp-1 text-xs text-zinc-500">{item.title}</p>
              <p className="mt-1.5 text-[11px] text-zinc-600">
                {typeof item.progressSeconds === "number" && item.progressSeconds >= 15
                  ? `Terakhir di ${formatClock(item.progressSeconds)} · `
                  : ""}
                {formatRelativeTime(item.watchedAt)}
              </p>
            </div>

            <div className="flex shrink-0 items-center gap-2">
              <Link
                href={item.href ?? `/watch/?slug=${encodeURIComponent(item.slug)}`}
                className="rounded-xl bg-rose-500/15 px-3 py-2 text-xs font-semibold text-rose-300 transition hover:bg-rose-500 hover:text-white"
              >
                Lanjut
              </Link>
              <button
                type="button"
                onClick={() => remove(item.slug)}
                aria-label={`Hapus ${item.title} dari riwayat`}
                className="grid size-9 place-items-center rounded-xl border border-white/10 text-zinc-500 transition hover:border-rose-400/30 hover:text-rose-300"
              >
                <Trash2 className="size-4" />
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
