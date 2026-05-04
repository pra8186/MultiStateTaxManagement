interface EmptyStateProps {
  taxYear: number;
}

export function EmptyState({ taxYear }: EmptyStateProps) {
  return (
    <div className="flex min-h-[40vh] items-center justify-center">
      <div className="max-w-md rounded border border-border bg-bg-card p-8 text-center">
        <h2 className="text-lg font-semibold text-text-primary">No work day entries yet</h2>
        <p className="mt-2 text-sm text-text-secondary">
          We couldn&apos;t find any work day entries for tax year {taxYear}. Start by adding your
          first work day entry.
        </p>
      </div>
    </div>
  );
}
