function SkeletonBlock({ className = '' }: { className?: string }) {
  return <div className={`skeleton-shimmer rounded ${className}`} />;
}

export function LoadingSkeleton() {
  return (
    <div
      role="status"
      aria-label="Loading dashboard"
      aria-busy="true"
      className="flex flex-col gap-6"
    >
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
        {Array.from({ length: 6 }).map((_, i) => (
          <div key={i} className="surface-card min-h-[7.5rem] p-5 sm:p-6">
            <SkeletonBlock className="mb-3 h-3 w-24" />
            <SkeletonBlock className="h-8 w-36 max-w-full" />
          </div>
        ))}
      </div>
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
        <SkeletonBlock className="h-72 rounded-lg border border-border" />
        <SkeletonBlock className="h-72 rounded-lg border border-border" />
        <SkeletonBlock className="h-72 rounded-lg border border-border" />
      </div>
      <SkeletonBlock className="h-64 rounded-lg border border-border" />
    </div>
  );
}
