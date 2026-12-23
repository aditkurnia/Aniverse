import type { Metadata } from "next";
import { Suspense } from "react";
import { PageSkeleton } from "@/components/page-skeleton";
import { OfficialView } from "./official-view";

export const metadata: Metadata = {
  title: "YouTube Resmi",
  description:
    "Tonton anime subtitle Indonesia dari playlist resmi Ani-One Indonesia dan Muse Indonesia di YouTube.",
};

export default function OfficialPage() {
  return (
    <Suspense fallback={<PageSkeleton cards={6} />}>
      <OfficialView />
    </Suspense>
  );
}
