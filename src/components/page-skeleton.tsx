export function PageSkeleton({ cards = 12 }: { cards?: number }) {
  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="h-52 animate-pulse rounded-3xl border border-white/5 bg-white/[0.04]" />
      <div className="mt-10 h-7 w-44 animate-pulse rounded-lg bg-white/[0.06]" />
      <div className="mt-6 grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
        {Array.from({ length: cards }).map((_, index) => (
          <div key={index}>
            <div className="aspect-[3/4] animate-pulse rounded-2xl bg-white/[0.05]" />
            <div className="mt-3 h-4 w-4/5 animate-pulse rounded bg-white/[0.05]" />
            <div className="mt-2 h-3 w-2/5 animate-pulse rounded bg-white/[0.04]" />
          </div>
        ))}
      </div>
    </div>
  );
}