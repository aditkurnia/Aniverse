import { Search } from "lucide-react";
import { cn } from "@/lib/utils";

interface SearchFormProps {
  className?: string;
  defaultValue?: string;
  size?: "sm" | "lg";
  autoFocus?: boolean;
}

export function SearchForm({
  className,
  defaultValue,
  size = "sm",
  autoFocus,
}: SearchFormProps) {
  return (
    <form action="/search/" className={cn("relative", className)} role="search">
      <Search
        className={cn(
          "pointer-events-none absolute top-1/2 -translate-y-1/2 text-zinc-500",
          size === "lg" ? "left-4 size-5" : "left-3 size-4",
        )}
      />
      <input
        type="search"
        name="q"
        defaultValue={defaultValue}
        autoFocus={autoFocus}
        required
        aria-label="Cari anime"
        placeholder="Cari anime..."
        className={cn(
          "w-full rounded-xl border border-white/10 bg-white/5 text-white placeholder:text-zinc-500 outline-none transition focus:border-rose-400/60 focus:bg-white/[0.07] focus:ring-2 focus:ring-rose-500/20",
          size === "lg" ? "h-12 pl-12 pr-4 text-base" : "h-10 pl-9 pr-3 text-sm",
        )}
      />
    </form>
  );
}
