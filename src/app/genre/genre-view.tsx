"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { ArrowLeft, Tag } from "lucide-react";
import { AnimeCard } from "@/components/anime-card";
import { FetchError } from "@/components/fetch-error";
import { PageSkeleton } from "@/components/page-skeleton";
import { Pagination } from "@/components/pagination";
import { getGenre } from "@/lib/api";
import { GENRES, genreName } from "@/lib/genres";
import { useApiData } from "@/lib/use-api-data";
import { buildHref, groupAnimeBySeason, pageNumber } from "@/lib/utils";

export function GenreView() {
  const searchParams = useSearchParams();
  const slug = (searchParams.get("slug") ?? "").trim().toLowerCase();
  const page = pageNumber(searchParams.get("page"));

  if (!slug) return <GenreIndex />;

  const name = genreName(slug);
  if (!name) return <UnknownGenre />;

  return <GenreContent slug={slug} name={name} page={page} />;
}

function GenreIndex() {
  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex items-center gap-2">
        <span className="h-7 w-1 rounded-full bg-rose-500" />
        <h1 className="text-2xl font-black tracking-tight text-white sm:text-3xl">
          Semua Genre
        </h1>
      </div>
      <p className="mt-2 pl-3 text-sm text-zinc-500">
        Pilih genre untuk melihat daftar anime yang sesuai.
      </p>

      <div className="mt-8 grid grid-cols-2 gap-3 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5">
        {GENRES.map((genre) => (
          <Link
            key={genre.slug}
            href={`/genre/?slug=${genre.slug}`}
            className="group flex items-center gap-3 rounded-2xl border border-white/10 bg-white/[0.03] px-4 py-4 transition hover:border-rose-400/40 hover:bg-rose-500/10"
          >
            <span className="grid size-9 shrink-0 place-items-center rounded-xl bg-rose-500/10 text-rose-400 transition group-hover:bg-rose-500 group-hover:text-white">
              <Tag className="size-4" />
            </span>
            <span className="text-sm font-semibold text-zinc-200 group-hover:text-rose-200">
              {genre.name}
            </span>
          </Link>
        ))}
      </div>
    </div>
  );
}

function UnknownGenre() {
  return (
    <div className="mx-auto max-w-2xl px-4 py-24 text-center">
      <Tag className="mx-auto size-9 text-zinc-600" />
      <h1 className="mt-4 text-xl font-bold text-white">Genre tidak dikenal</h1>
      <p className="mt-2 text-sm text-zinc-500">
        Genre yang kamu cari tidak ada dalam daftar.
      </p>
      <Link
        href="/genre/"
        className="mt-6 inline-flex rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
      >
        Lihat semua genre
      </Link>
    </div>
  );
}

function GenreContent({ slug, name, page }: { slug: string; name: string; page: number }) {
  const key = `${slug}|${page}`;
  const { data, loading, error, reload } = useApiData(key, () => getGenre(slug, page));
  const grouped = data ? groupAnimeBySeason(data.results) : [];

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <Link
        href="/genre/"
        className="inline-flex items-center gap-1.5 text-sm text-zinc-400 transition hover:text-rose-300"
      >
        <ArrowLeft className="size-4" />
        Semua genre
      </Link>

      <div className="mt-4 flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="flex items-center gap-2 text-2xl font-black tracking-tight text-white sm:text-3xl">
            <Tag className="size-6 text-rose-400" />
            Genre {name}
          </h1>
          <p className="mt-2 text-sm text-zinc-500">
            {loading
              ? "Memuat anime..."
              : data
                ? `${grouped.length} judul di halaman ${page}`
                : "Memuat anime..."}
          </p>
        </div>
        <Link href="/anime/" className="text-sm text-zinc-400 transition hover:text-rose-300">
          Katalog lengkap
        </Link>
      </div>

      <div className="mt-6">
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
              prevHref={page > 1 ? buildHref("/genre/", { slug, page: page - 1 }) : null}
              nextHref={
                data.pagination?.next_page
                  ? buildHref("/genre/", { slug, page: page + 1 })
                  : null
              }
              hrefFor={(targetPage) => buildHref("/genre/", { slug, page: targetPage })}
            />
          </>
        ) : (
          <div className="rounded-3xl border border-dashed border-white/10 bg-white/[0.02] px-6 py-16 text-center">
            <p className="text-sm text-zinc-500">Belum ada anime untuk genre ini.</p>
          </div>
        )}
      </div>
    </div>
  );
}
