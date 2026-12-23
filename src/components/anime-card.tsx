import Link from "next/link";
import { ImageOff } from "lucide-react";
import type { AnimeListItem } from "@/lib/types";
import { cleanTitle, seriesSlug } from "@/lib/utils";

interface AnimeCardProps {
  item: AnimeListItem;
  priority?: boolean;
  reason?: string;
  displayTitle?: string;
  seasonSlugs?: string[];
  seasonCount?: number;
}

export function AnimeCard({
  item,
  priority = false,
  reason,
  displayTitle,
  seasonSlugs,
  seasonCount,
}: AnimeCardProps) {
  const title = displayTitle ?? cleanTitle(item.title);
  const slugParam = encodeURIComponent(seriesSlug(item.slug));
  const seasonsParam =
    seasonSlugs && seasonSlugs.length > 1
      ? `&seasons=${encodeURIComponent(seasonSlugs.map(seriesSlug).join(","))}`
      : "";
  const href = `/anime/detail/?slug=${slugParam}${seasonsParam}&title=${encodeURIComponent(title)}`;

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
        <div className="absolute inset-0 bg-black/10 transition group-hover:bg-black/20" />
        {item.episode && (
          <span className="absolute left-2 top-2 rounded-lg bg-black/70 px-2 py-1 text-[11px] font-semibold text-white backdrop-blur">
            {item.episode}
          </span>
        )}
        {item.type && (
          <span className="absolute bottom-2 right-2 rounded-lg bg-white/10 px-2 py-0.5 text-[11px] font-medium text-zinc-100 backdrop-blur">
            {item.type}
          </span>
        )}
        {seasonCount && seasonCount > 1 && (
          <span className="absolute bottom-2 left-2 rounded-lg bg-rose-500/25 px-2 py-0.5 text-[11px] font-semibold text-rose-100 backdrop-blur">
            {seasonCount} season
          </span>
        )}
      </div>
      <h3 className="mt-3 line-clamp-2 text-sm font-semibold leading-snug text-zinc-100 transition group-hover:text-rose-300">
        {title}
      </h3>
      {item.status && (
        <p className="mt-1 text-xs text-zinc-500">
          {item.status === "Sub" ? "Sub Indo" : item.status}
        </p>
      )}
      {reason && <p className="mt-1 line-clamp-1 text-[11px] text-rose-300/80">{reason}</p>}
    </Link>
  );
}
