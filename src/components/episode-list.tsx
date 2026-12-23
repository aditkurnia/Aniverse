"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { Play, Search } from "lucide-react";
import { cleanTitle, cn } from "@/lib/utils";

export interface EpisodeListEntry {
  slug: string;
  title?: string;
  episode?: string;
  episode_info?: string;
  date?: string;
}

interface EpisodeListProps {
  episodes: EpisodeListEntry[];
  currentSlug?: string;
  variant?: "grid" | "sidebar";
}

export function EpisodeList({ episodes, currentSlug, variant = "grid" }: EpisodeListProps) {
  const [query, setQuery] = useState("");

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    if (!needle) return episodes;
    return episodes.filter((episode) => {
      const haystack = `${episode.episode ?? ""} ${episode.title ?? ""} ${episode.episode_info ?? ""}`.toLowerCase();
      return haystack.includes(needle);
    });
  }, [episodes, query]);

  if (episodes.length === 0) {
    return (
      <p className="rounded-2xl border border-dashed border-white/10 p-6 text-center text-sm text-zinc-500">
        Belum ada daftar episode.
      </p>
    );
  }

  return (
    <div>
      <div className="relative mb-3">
        <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-500" />
        <input
          type="search"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="Cari nomor / judul episode..."
          aria-label="Cari episode"
          className="h-10 w-full rounded-xl border border-white/10 bg-white/5 pl-9 pr-3 text-sm text-white placeholder:text-zinc-500 outline-none transition focus:border-rose-400/60 focus:ring-2 focus:ring-rose-500/20"
        />
      </div>

      {filtered.length === 0 ? (
        <p className="rounded-xl border border-dashed border-white/10 p-5 text-center text-sm text-zinc-500">
          Tidak ada episode yang cocok dengan &ldquo;{query}&rdquo;.
        </p>
      ) : (
        <div
          className={cn(
            variant === "sidebar"
              ? "max-h-[560px] space-y-1.5 overflow-y-auto pr-1"
              : "max-h-[520px] grid gap-2 overflow-y-auto pr-1 sm:grid-cols-2",
          )}
        >
          {filtered.map((episode) => {
            const active = currentSlug === episode.slug;
            const title = cleanTitle(episode.title || episode.episode || "Episode");
            const sub = episode.episode_info || episode.date || "";
            return (
              <Link
                key={episode.slug}
                href={`/watch/?slug=${encodeURIComponent(episode.slug)}`}
                className={cn(
                  "group flex items-start gap-2.5 rounded-xl border px-3 py-2.5 text-sm transition",
                  active
                    ? "border-rose-400/40 bg-rose-500/15 text-rose-100"
                    : "border-white/5 bg-white/[0.03] text-zinc-300 hover:border-white/15 hover:bg-white/[0.06] hover:text-white",
                )}
              >
                <span
                  className={cn(
                    "mt-0.5 grid size-7 shrink-0 place-items-center rounded-lg",
                    active ? "bg-rose-500 text-white" : "bg-white/5 text-zinc-400 group-hover:text-rose-300",
                  )}
                >
                  {active ? (
                    <Play className="size-3.5 fill-current" />
                  ) : (
                    <Play className="size-3.5" />
                  )}
                </span>
                <span className="min-w-0 flex-1">
                  <span className="block line-clamp-2 font-medium leading-snug">{title}</span>
                  {sub && <span className="mt-0.5 block truncate text-xs text-zinc-500">{sub}</span>}
                </span>
              </Link>
            );
          })}
        </div>
      )}
      <p className="mt-2 text-xs text-zinc-600">
        Menampilkan {filtered.length} dari {episodes.length} episode
      </p>
    </div>
  );
}
