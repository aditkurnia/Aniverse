"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Filter, RotateCcw, SlidersHorizontal } from "lucide-react";
import { AnimeCard } from "@/components/anime-card";
import { FetchError } from "@/components/fetch-error";
import { PageSkeleton } from "@/components/page-skeleton";
import { Pagination } from "@/components/pagination";
import { getAnimeList } from "@/lib/api";
import { GENRES, ORDER_OPTIONS, STATUS_TABS, TYPE_OPTIONS } from "@/lib/genres";
import { useApiData } from "@/lib/use-api-data";
import { buildHref, cn, groupAnimeBySeason, pageNumber } from "@/lib/utils";

export function CatalogView() {
  const searchParams = useSearchParams();
  const router = useRouter();

  const rawStatus = searchParams.get("status") ?? "";
  const status = STATUS_TABS.some((tab) => tab.value === rawStatus) ? rawStatus : "";
  const rawType = searchParams.get("type") ?? "";
  const type = TYPE_OPTIONS.some((option) => option.value === rawType) ? rawType : "";
  const rawGenre = searchParams.get("genre") ?? "";
  const genre = GENRES.some((item) => item.slug === rawGenre) ? rawGenre : "";
  const rawOrder = searchParams.get("order") ?? "";
  const order = ORDER_OPTIONS.some((option) => option.value === rawOrder) ? rawOrder : "";
  const page = pageNumber(searchParams.get("page"));

  const [draftType, setDraftType] = useState(type);
  const [draftGenre, setDraftGenre] = useState(genre);
  const [draftOrder, setDraftOrder] = useState(order);

  useEffect(() => {
    setDraftType(type);
    setDraftGenre(genre);
    setDraftOrder(order);
  }, [type, genre, order]);

  const key = `${status}|${type}|${genre}|${order}|${page}`;
  const { data, loading, error, reload } = useApiData(key, () =>
    getAnimeList({ page, status, type, genre, order }),
  );

  function applyFilter(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    router.push(
      buildHref("/anime/", {
        status,
        type: draftType,
        genre: draftGenre,
        order: draftOrder,
      }),
    );
  }

  const baseParams = { status, type, genre, order };
  const grouped = data ? groupAnimeBySeason(data.results) : [];
  const hrefFor = (targetPage: number) => buildHref("/anime/", { ...baseParams, page: targetPage });
  const prevHref = page > 1 ? hrefFor(page - 1) : null;
  const nextHref = data?.pagination?.next_page ? hrefFor(page + 1) : null;

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <span className="h-7 w-1 rounded-full bg-rose-500" />
            <h1 className="text-2xl font-black tracking-tight text-white sm:text-3xl">
              Katalog Anime
            </h1>
          </div>
          <p className="mt-2 pl-3 text-sm text-zinc-500">
            {data && !loading
              ? `${grouped.length} judul ditampilkan di halaman ini`
              : "Semua anime dari sumber — filter status, tipe, genre, dan urutkan"}
          </p>
        </div>
        <Link
          href="/genre/"
          className="text-sm font-medium text-zinc-400 transition hover:text-rose-300"
        >
          Lihat semua genre ({GENRES.length})
        </Link>
      </div>

      <div className="mt-6 flex flex-wrap gap-2">
        {STATUS_TABS.map((tab) => {
          const active = status === tab.value;
          return (
            <Link
              key={tab.value || "all"}
              href={buildHref("/anime/", { status: tab.value, type, genre, order })}
              className={cn(
                "rounded-xl border px-4 py-2 text-sm font-medium transition",
                active
                  ? "border-rose-400/50 bg-rose-500/15 text-rose-200"
                  : "border-white/10 bg-white/[0.04] text-zinc-400 hover:border-white/20 hover:text-white",
              )}
            >
              {tab.label}
            </Link>
          );
        })}
      </div>

      <form
        onSubmit={applyFilter}
        className="mt-4 flex flex-wrap items-end gap-3 rounded-2xl border border-white/10 bg-white/[0.03] p-4"
      >
        <div className="flex items-center gap-2 self-center text-zinc-500">
          <SlidersHorizontal className="size-4" />
          <span className="text-xs font-semibold uppercase tracking-wider">Filter</span>
        </div>

        <label className="flex min-w-36 flex-1 flex-col gap-1.5 sm:flex-none">
          <span className="text-xs text-zinc-500">Tipe</span>
          <select
            value={draftType}
            onChange={(event) => setDraftType(event.target.value)}
            className="h-10 rounded-xl border border-white/10 bg-zinc-900 px-3 text-sm text-zinc-100 outline-none focus:border-rose-400/60"
          >
            <option value="">Semua tipe</option>
            {TYPE_OPTIONS.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        </label>

        <label className="flex min-w-44 flex-1 flex-col gap-1.5 sm:flex-none">
          <span className="text-xs text-zinc-500">Genre</span>
          <select
            value={draftGenre}
            onChange={(event) => setDraftGenre(event.target.value)}
            className="h-10 rounded-xl border border-white/10 bg-zinc-900 px-3 text-sm text-zinc-100 outline-none focus:border-rose-400/60"
          >
            <option value="">Semua genre</option>
            {GENRES.map((option) => (
              <option key={option.slug} value={option.slug}>
                {option.name}
              </option>
            ))}
          </select>
        </label>

        <label className="flex min-w-44 flex-1 flex-col gap-1.5 sm:flex-none">
          <span className="text-xs text-zinc-500">Urutkan</span>
          <select
            value={draftOrder}
            onChange={(event) => setDraftOrder(event.target.value)}
            className="h-10 rounded-xl border border-white/10 bg-zinc-900 px-3 text-sm text-zinc-100 outline-none focus:border-rose-400/60"
          >
            {ORDER_OPTIONS.map((option) => (
              <option key={option.value || "default"} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        </label>

        <button
          type="submit"
          className="inline-flex h-10 items-center gap-2 rounded-xl bg-rose-500 px-4 text-sm font-semibold text-white transition hover:bg-rose-400"
        >
          <Filter className="size-4" />
          Terapkan
        </button>

        {(status || type || genre || order) && (
          <Link
            href="/anime/"
            className="inline-flex h-10 items-center gap-2 rounded-xl border border-white/10 px-4 text-sm text-zinc-400 transition hover:border-white/20 hover:text-white"
          >
            <RotateCcw className="size-4" />
            Reset
          </Link>
        )}
      </form>

      <div className="mt-8">
        {loading ? (
          <PageSkeleton cards={12} />
        ) : error ? (
          <FetchError message={error} onRetry={reload} />
        ) : data && data.results.length > 0 ? (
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
              hrefFor={hrefFor}
            />
          </>
        ) : (
          <div className="rounded-3xl border border-dashed border-white/10 bg-white/[0.02] px-6 py-16 text-center">
            <p className="text-sm text-zinc-500">
              Tidak ada anime yang cocok dengan filter ini.
            </p>
            <Link
              href="/anime/"
              className="mt-4 inline-flex rounded-xl bg-rose-500 px-4 py-2 text-sm font-semibold text-white transition hover:bg-rose-400"
            >
              Reset filter
            </Link>
          </div>
        )}
      </div>
    </div>
  );
}
