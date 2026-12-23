import Link from "next/link";
import { ImageOff, Play } from "lucide-react";
import type { HomeItem } from "@/lib/types";
import { cleanTitle, episodeSlug, seriesSlug, seriesTitleFromEpisode } from "@/lib/utils";

interface EpisodeCardProps {
  item: HomeItem;
  priority?: boolean;
}

export function EpisodeCard({ item, priority = false }: EpisodeCardProps) {
  const title = cleanTitle(item.title_full || item.title_short);
  const isAnimeSlug = item.slug.startsWith("anime/");
  const href = isAnimeSlug
    ? `/anime/detail/?slug=${encodeURIComponent(seriesSlug(item.slug))}&title=${encodeURIComponent(title)}`
    : `/watch/?slug=${encodeURIComponent(episodeSlug(item.slug))}`;
  const displayTitle = isAnimeSlug ? title : seriesTitleFromEpisode(title) || title;
  const episodeLabel = item.episode && item.episode !== "Completed" ? item.episode : null;

  return (
    <Link href={href} className="group flex flex-col">
      <div className="relative aspect-[3/4] overflow-hidden rounded-2xl bg-zinc-900 ring-1 ring-white/5 transition duration-300 group-hover:ring-rose-400/40">
        {item.image ? (
          <img
            src={item.image}
            alt={title}
            loading={priority ? "eager" : "lazy"}
            referrerPolicy="no-referrer"
            className="h-full w-full object-cover transition duration-500 group-hover:scale-105"
          />
        ) : (
          <div className="grid h-full place-items-center text-zinc-700">
            <ImageOff className="size-8" />
          </div>
        )}
        <div className="absolute inset-0 bg-black/25" />
        <div className="absolute inset-0 grid place-items-center opacity-0 transition duration-300 group-hover:opacity-100">
          <span className="grid size-11 place-items-center rounded-full bg-rose-500 text-white shadow-lg shadow-rose-500/30">
            <Play className="size-5 fill-current" />
          </span>
        </div>
        {episodeLabel && (
          <span className="absolute left-2 top-2 rounded-lg bg-rose-500/90 px-2 py-1 text-[11px] font-bold text-white shadow backdrop-blur">
            {episodeLabel}
          </span>
        )}
        {item.type && (
          <span className="absolute bottom-2 right-2 rounded-lg bg-white/10 px-2 py-0.5 text-[11px] font-medium text-zinc-100 backdrop-blur">
            {item.type}
          </span>
        )}
      </div>
      <h3 className="mt-3 line-clamp-2 text-sm font-semibold leading-snug text-zinc-100 transition group-hover:text-rose-300">
        {displayTitle}
      </h3>
      <p className="mt-1 line-clamp-1 text-xs text-zinc-500">{title}</p>
    </Link>
  );
}
