import Link from "next/link";
import { Play, Search } from "lucide-react";
import { SearchForm } from "./search-form";

const NAV_LINKS = [
  { href: "/", label: "Beranda" },
  { href: "/anime/", label: "Anime" },
  { href: "/official/", label: "Official" },
  { href: "/genre/", label: "Genre" },
  { href: "/watchlist/", label: "Watchlist" },
  { href: "/history/", label: "Riwayat" },
];

export function SiteHeader() {
  return (
    <header className="sticky top-0 z-40 border-b border-white/5 bg-[#07070b]/80 backdrop-blur-xl">
      <div className="mx-auto flex h-16 max-w-7xl items-center gap-3 px-4 sm:px-6 lg:px-8">
        <Link href="/" className="flex shrink-0 items-center gap-2" aria-label="AniVerse Home">
          <span className="grid size-9 place-items-center rounded-xl bg-rose-500 text-white">
            <Play className="size-5 fill-current" />
          </span>
          <span className="text-lg font-bold tracking-tight">
            <span className="text-white">Ani</span>
            <span className="text-rose-400">Verse</span>
          </span>
        </Link>

        <nav className="ml-4 hidden items-center gap-1 text-sm md:flex" aria-label="Navigasi utama">
          {NAV_LINKS.map((link) => (
            <Link
              key={link.href}
              href={link.href}
              className="rounded-lg px-3 py-2 text-zinc-400 transition hover:bg-white/5 hover:text-white"
            >
              {link.label}
            </Link>
          ))}
        </nav>

        <div className="ml-auto flex items-center gap-2">
          <SearchForm className="hidden w-56 lg:block xl:w-64" />
          <Link
            href="/search/"
            className="grid size-10 place-items-center rounded-xl border border-white/10 bg-white/5 text-zinc-300 transition hover:border-white/20 hover:text-white lg:hidden"
            aria-label="Cari anime"
          >
            <Search className="size-5" />
          </Link>
        </div>
      </div>
    </header>
  );
}
