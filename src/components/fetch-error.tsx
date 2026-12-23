"use client";

import { AlertCircle, RotateCcw } from "lucide-react";

interface FetchErrorProps {
  message?: string | null;
  onRetry?: () => void;
}

export function FetchError({ message, onRetry }: FetchErrorProps) {
  return (
    <div className="mx-auto flex max-w-xl flex-col items-center px-4 py-20 text-center">
      <div className="grid size-14 place-items-center rounded-2xl bg-rose-500/10 text-rose-400">
        <AlertCircle className="size-7" />
      </div>
      <h2 className="mt-4 text-lg font-bold text-white">Gagal memuat data</h2>
      <p className="mt-2 text-sm leading-relaxed text-zinc-400">
        {message || "API anime sedang lambat atau tidak bisa dihubungi."}
      </p>
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="mt-6 inline-flex items-center gap-2 rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
        >
          <RotateCcw className="size-4" />
          Coba lagi
        </button>
      )}
    </div>
  );
}