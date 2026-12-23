import Link from "next/link";
import { ChevronRight } from "lucide-react";

interface SectionHeadingProps {
  title: string;
  subtitle?: string;
  href?: string;
  linkLabel?: string;
}

export function SectionHeading({
  title,
  subtitle,
  href,
  linkLabel = "Lihat semua",
}: SectionHeadingProps) {
  return (
    <div className="mb-6 flex items-end justify-between gap-4">
      <div>
        <div className="flex items-center gap-2">
          <span className="h-5 w-1 rounded-full bg-rose-500" />
          <h2 className="text-xl font-bold tracking-tight text-white sm:text-2xl">{title}</h2>
        </div>
        {subtitle && <p className="mt-1.5 pl-3 text-sm text-zinc-500">{subtitle}</p>}
      </div>
      {href && (
        <Link
          href={href}
          className="flex shrink-0 items-center gap-1 text-sm font-medium text-zinc-400 transition hover:text-rose-300"
        >
          {linkLabel}
          <ChevronRight className="size-4" />
        </Link>
      )}
    </div>
  );
}
