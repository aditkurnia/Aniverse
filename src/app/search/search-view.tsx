"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Search as SearchIcon } from "lucide-react";
import { AnimeCard } from "@/components/anime-card";
import { ExternalSearchResults } from "@/components/external-search-results";
import { FetchError } from "@/components/fetch-error";
import { PageSkeleton } from "@/components/page-skeleton";
import { Pagination } from "@/components/pagination";
import { SearchForm } from "@/components/search-form";
import { getSearch } from "@/lib/api";
import { POPULAR_GENRES } from "@/lib/genres";
import type { SearchData } from "@/lib/types";
import { useApiData } from "@/lib/use-api-data";
import { buildHref, groupAnimeBySeason, pageNumber } from "@/lib/utils";

export function SearchView() {
  const searchParams = useSearchParams();
  const query = (searchParams.get("q") ?? "").trim();
  const page = pageNumber(searchParams.get("page"));

  if (!query) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-16 sm:px-6 lg:px-8">
        <div className="text-center">
          <div className="mx-auto grid size-14 place-items-center rounded-2xl bg-rose-500/10 text-rose-400">
            <SearchIcon className="size-7" />
          </div>
          <h1 className="mt-4 text-2xl font-black tracking-tight text-white sm:text-3xl">
            Cari Anime
          </h1>
          <p className="mt-2 text-sm text-zinc-500">
            Ketik judul anime yang ingin ditonton.
          </p>
        </div>
        <SearchForm size="lg" autoFocus className="mt-8" />
        <div className="mt-10">
          <p className="text-xs font-semibold uppercase tracking-wider text-zinc-500">
            Atau jelajahi genre
          </p>
          <div className="mt-3 flex flex-wrap justify-center gap-2">
            {POPULAR_GENRES.map((genre) => (
              <Link
                key={genre.slug}
                href={`/genre/?slug=${genre.slug}`}
                className="rounded-xl border border-white/10 bg-white/[0.04] px-4 py-2 text-sm text-zinc-300 transition hover:border-rose-400/40 hover:text-rose-200"
              >
                {genre.name}
              </Link>
            ))}
          </div>
        </div>
      </div>
    );
  }

  return <SearchResults query={query} page={page} />;
}

function SearchResults({ query, page }: { query: string; page: number }) {
  const key = `${query}|${page}`;
  const { data, loading, error, reload } = useApiData(key, () => getSearch(query, page));

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-2xl">
        <SearchForm size="lg" defaultValue={query} />
      </div>

      <div className="mt-8 flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold tracking-tight text-white sm:text-2xl">
            Hasil untuk &ldquo;{query}&rdquo;
          </h1>
          <p className="mt-1 text-sm text-zinc-500">
            {loading
              ? "Mencari..."
              : data
                ? `${groupAnimeBySeason(data.results).length} hasil ditemukan di halaman ${page}`
                : "Mencari anime..."}
          </p>
        </div>
        <Link href="/anime/" className="text-sm text-zinc-400 transition hover:text-rose-300">
          Jelajahi katalog
        </Link>
      </div>

      <div className="mt-6">
        {loading ? (
          <PageSkeleton cards={12} />
        ) : error ? (
          <FetchError message={error} onRetry={reload} />
        ) : data && data.results.length > 0 ? (
          <SearchGrid data={data} query={query} page={page} />
        ) : (
          <div className="rounded-3xl border border-dashed border-white/10 bg-white/[0.02] px-6 py-16 text-center">
            <SearchIcon className="mx-auto size-8 text-zinc-600" />
            <h2 className="mt-3 text-base font-semibold text-white">
              Tidak ada hasil untuk &ldquo;{query}&rdquo;
            </h2>
            <p className="mt-2 text-sm text-zinc-500">
              Coba kata kunci lain atau ejaan yang lebih pendek.
            </p>
            <Link
              href="/anime/"
              className="mt-5 inline-flex rounded-xl bg-rose-500 px-4 py-2 text-sm font-semibold text-white transition hover:bg-rose-400"
            >
              Lihat katalog
            </Link>
          </div>
        )}
      </div>

      <ExternalSearchResults
        query={query}
        existingTitles={(data?.results ?? []).map((item) => item.title)}
      />
    </div>
  );
}

function SearchGrid({ data, query, page }: { data: SearchData; query: string; page: number }) {
  const grouped = groupAnimeBySeason(data.results);
  const prevHref =
    page > 1 ? buildHref("/search/", { q: query, page: page - 1 }) : null;
  const nextHref = data.pagination?.next_page
    ? buildHref("/search/", { q: query, page: page + 1 })
    : null;

  return (
    <>
      <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
        {grouped.map((item) => (
          <AnimeCard
            key={`${item.slug}-${item.displayTitle}`}
            item={item}
            displayTitle={item.displayTitle}
            seasonSlugs={item.seasonSlugs}
            seasonCount={item.seasonCount}
          />
        ))}
      </div>
      <Pagination
        currentPage={page}
        prevHref={prevHref}
        nextHref={nextHref}
        hrefFor={(targetPage) => buildHref("/search/", { q: query, page: targetPage })}
      />
    </>
  );
}
