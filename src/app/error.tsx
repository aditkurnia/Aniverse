"use client";

import { useEffect } from "react";
import Link from "next/link";
import { AlertCircle, RotateCcw } from "lucide-react";

export default function Error({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  useEffect(() => {
    console.error(error);
  }, [error]);

  return (
    <div className="mx-auto flex max-w-2xl flex-col items-center px-4 py-24 text-center">
      <div className="grid size-16 place-items-center rounded-2xl bg-rose-500/10 text-rose-400">
        <AlertCircle className="size-8" />
      </div>
      <h1 className="mt-5 text-2xl font-bold text-white">Gagal memuat data anime</h1>
      <p className="mt-2 max-w-md text-sm leading-relaxed text-zinc-400">
        API anime sedang lambat atau tidak bisa dihubungi. Coba beberapa saat lagi, atau
        kembali ke beranda.
      </p>
      <div className="mt-6 flex flex-wrap items-center justify-center gap-3">
        <button
          type="button"
          onClick={reset}
          className="inline-flex items-center gap-2 rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
        >
          <RotateCcw className="size-4" />
          Coba lagi
        </button>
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
