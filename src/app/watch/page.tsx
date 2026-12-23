import type { Metadata } from "next";
import { Suspense } from "react";
import { PageSkeleton } from "@/components/page-skeleton";
import { WatchView } from "./watch-view";

export const metadata: Metadata = {
  title: "Tonton Anime",
  description: "Tonton anime subtitle Indonesia dengan pemutar episode dan daftar episode lengkap.",
};

export default function WatchPage() {
  return (
    <Suspense fallback={<PageSkeleton cards={6} />}>
      <WatchView />
    </Suspense>
  );
}
