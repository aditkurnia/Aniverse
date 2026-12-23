"use client";

import Link from "next/link";
import { ExternalLink, Layers } from "lucide-react";
import { getExternalSearchResults } from "@/lib/multi-source";
import { useApiData } from "@/lib/use-api-data";
import { cleanTitle } from "@/lib/utils";

interface ExternalSearchResultsProps {
  query: string;
  existingTitles: string[];
}

export function ExternalSearchResults({ query, existingTitles }: ExternalSearchResultsProps) {
  const key = `${query}|${existingTitles.length}`;
  const { data, loading } = useApiData(key, () =>
    getExternalSearchResults(query, existingTitles),
  );

  if (loading || !data || data.length === 0) return null;

  return (
    <section className="mt-12">
      <div className="mb-5 flex items-start gap-2">
        <span className="mt-0.5 grid size-7 place-items-center rounded-lg bg-white/5 text-zinc-400">
          <Layers className="size-4" />
        </span>
        <div>
          <h2 className="text-lg font-bold text-white">Dari Sumber Lain</h2>
          <p className="mt-0.5 text-xs text-zinc-500">
            Hasil dari Otakudesu API dan AniList. Konten dibuka di situs sumber masing-masing.
          </p>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5">
        {data.map((item) => {
          const title = cleanTitle(item.title);
          const card = (
            <>
              <div className="relative aspect-[3/4] overflow-hidden rounded-2xl bg-zinc-900 ring-1 ring-white/5 transition group-hover:ring-rose-400/40">
                {item.image ? (
                  <img
                    src={item.image}
                    alt={title}
                    loading="lazy"
                    referrerPolicy="no-referrer"
                    className="h-full w-full object-cover transition duration-500 group-hover:scale-105"
                  />
                ) : null}
                <span className="absolute left-2 top-2 rounded-lg bg-black/75 px-2 py-1 text-[10px] font-bold uppercase tracking-wide text-zinc-200 backdrop-blur">
                  {item.source}
                </span>
                {item.rating && (
                  <span className="absolute bottom-2 right-2 rounded-lg bg-black/75 px-2 py-0.5 text-[11px] font-semibold text-amber-300 backdrop-blur">
                    {item.rating}
                  </span>
                )}
              </div>
              <h3 className="mt-3 line-clamp-2 text-sm font-semibold leading-snug text-zinc-100 group-hover:text-rose-300">
                {title}
              </h3>
              <p className="mt-1 flex items-center gap-1 text-[11px] text-zinc-500">
                {item.status || (item.episodes ? `${item.episodes} episode` : "Buka di sumber")}
                {!item.internal && <ExternalLink className="size-3" />}
              </p>
            </>
          );

          return item.internal ? (
            <Link
              key={`${item.source}-${item.url}`}
              href={item.url}
              className="group flex flex-col"
            >
              {card}
            </Link>
          ) : (
            <a
              key={`${item.source}-${item.url}`}
              href={item.url}
              target="_blank"
              rel="noopener noreferrer"
              className="group flex flex-col"
            >
              {card}
            </a>
          );
        })}
      </div>
    </section>
  );
}