import Link from "next/link";
import { Compass, Ghost } from "lucide-react";

export default function NotFound() {
  return (
    <div className="mx-auto flex max-w-2xl flex-col items-center px-4 py-24 text-center">
      <div className="grid size-16 place-items-center rounded-2xl bg-amber-500/10 text-amber-300">
        <Ghost className="size-8" />
      </div>
      <p className="mt-6 text-sm font-semibold uppercase tracking-[0.2em] text-rose-400">404</p>
      <h1 className="mt-2 text-2xl font-bold text-white sm:text-3xl">Halaman tidak ditemukan</h1>
      <p className="mt-3 max-w-md text-sm leading-relaxed text-zinc-400">
        Anime atau episode yang kamu cari tidak ada, sudah dihapus, atau URL-nya salah.
      </p>
      <div className="mt-7 flex flex-wrap items-center justify-center gap-3">
        <Link
          href="/anime"
          className="inline-flex items-center gap-2 rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
        >
          <Compass className="size-4" />
          Jelajahi katalog
        </Link>
        <Link
          href="/"
          className="rounded-xl border border-white/10 bg-white/5 px-5 py-2.5 text-sm font-medium text-zinc-200 transition hover:bg-white/10"
        >
          Ke beranda
        </Link>
      </div>
    </div>
  );
}
