import { Link } from 'react-router-dom';
import { CalendarPlus } from 'lucide-react';

interface EmptyStateProps {
  taxYear: number;
}

export function EmptyState({ taxYear }: EmptyStateProps) {
  return (
    <div className="flex min-h-[40vh] items-center justify-center">
      <div className="surface-card max-w-md p-10 text-center">
        <span className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-md bg-bg-elevated text-navy">
          <CalendarPlus className="h-6 w-6" aria-hidden />
        </span>
        <h2 className="text-lg font-bold text-navy">No work day entries yet</h2>
        <p className="mt-2 text-sm leading-relaxed text-text-secondary">
          We couldn&apos;t find any work day entries for tax year {taxYear}. Start by adding your
          first work day entry.
        </p>
        <Link to="/work-day-entry" className="btn-primary mt-6">
          Add work day entry
        </Link>
      </div>
    </div>
  );
}
