import type { Metadata } from "next";
import { HistoryView } from "@/components/history-view";

export const metadata: Metadata = {
  title: "Riwayat Tonton",
  description: "Lanjutkan menonton anime dari episode terakhir yang kamu buka.",
};

export default function HistoryPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex items-center gap-2">
        <span className="h-7 w-1 rounded-full bg-rose-500" />
        <h1 className="text-2xl font-black tracking-tight text-white sm:text-3xl">
          Riwayat Tonton
        </h1>
      </div>
      <p className="mt-2 pl-3 text-sm text-zinc-500">
        Episode terakhir yang kamu buka, tersimpan di perangkat ini.
      </p>
      <div className="mt-8">
        <HistoryView />
      </div>
    </div>
  );
}
