"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { History, Play } from "lucide-react";
import {
  HISTORY_KEY,
  readLocalList,
  type HistoryItem,
} from "@/lib/storage";
import { formatClock, formatRelativeTime } from "@/lib/utils";

export function ContinueWatching() {
  const [items, setItems] = useState<HistoryItem[]>([]);

  useEffect(() => {
    setItems(readLocalList<HistoryItem>(HISTORY_KEY).slice(0, 6));
  }, []);

  if (items.length === 0) return null;

  return (
    <section className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="mb-5 flex items-end justify-between">
        <div>
          <div className="flex items-center gap-2">
            <span className="h-5 w-1 rounded-full bg-rose-500" />
            <h2 className="text-xl font-bold tracking-tight text-white sm:text-2xl">
              Lanjut Nonton
            </h2>
          </div>
          <p className="mt-1.5 pl-3 text-sm text-zinc-500">Episode terakhir yang kamu buka</p>
        </div>
        <Link href="/history/" className="text-sm text-zinc-400 transition hover:text-rose-300">
          Kelola riwayat
        </Link>
      </div>

      <div className="-mx-1 flex gap-4 overflow-x-auto px-1 pb-2">
        {items.map((item) => (
          <Link
            key={item.slug}
            href={item.href ?? `/watch/?slug=${encodeURIComponent(item.slug)}`}
            className="group flex w-72 shrink-0 gap-3 rounded-2xl border border-white/5 bg-white/[0.03] p-3 transition hover:border-rose-400/30 hover:bg-white/[0.05]"
          >
            <div className="relative h-24 w-18 shrink-0 overflow-hidden rounded-xl bg-zinc-900">
              {item.image ? (
                <img
                  src={item.image}
                  alt={item.seriesTitle || item.title}
                  referrerPolicy="no-referrer"
                  className="h-full w-full object-cover transition group-hover:scale-105"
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
            </div>
            <div className="min-w-0 flex-1">
              <p className="line-clamp-2 text-sm font-semibold leading-snug text-zinc-100 group-hover:text-rose-300">
                {item.seriesTitle || item.title}
              </p>
              <p className="mt-1 line-clamp-1 text-xs text-zinc-500">{item.title}</p>
              {typeof item.progressSeconds === "number" && item.progressSeconds >= 15 && (
                <p className="mt-1.5 text-[11px] font-semibold text-rose-300">
                  Lanjutkan dari {formatClock(item.progressSeconds)}
                </p>
              )}
              <p className="mt-1.5 text-[11px] text-zinc-600">{formatRelativeTime(item.watchedAt)}</p>
            </div>
          </Link>
        ))}
      </div>
    </section>
  );
}
