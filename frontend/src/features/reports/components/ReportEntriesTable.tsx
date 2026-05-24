import { useEffect, useMemo, useState } from 'react';
import { ArrowDown, ArrowUp, ArrowUpDown, ChevronLeft, ChevronRight } from 'lucide-react';

import type { TaxReportWorkDayEntry } from '@/api/reportApi';
import { formatCurrency, formatNumber } from '@/lib/format';

type SortField = 'income' | 'daysWorked';
type SortDirection = 'asc' | 'desc';

const PAGE_SIZE = 10;

interface ReportEntriesTableProps {
  entries: TaxReportWorkDayEntry[];
}

function SortIcon({ active, direction }: { active: boolean; direction: SortDirection }) {
  if (!active) {
    return <ArrowUpDown className="h-3.5 w-3.5 opacity-50" aria-hidden />;
  }
  return direction === 'asc' ? (
    <ArrowUp className="h-3.5 w-3.5" aria-hidden />
  ) : (
    <ArrowDown className="h-3.5 w-3.5" aria-hidden />
  );
}

function formatWorkType(workType: string): string {
  return workType.charAt(0) + workType.slice(1).toLowerCase();
}

export function ReportEntriesTable({ entries }: ReportEntriesTableProps) {
  const [sortField, setSortField] = useState<SortField | null>(null);
  const [sortDirection, setSortDirection] = useState<SortDirection>('desc');
  const [currentPage, setCurrentPage] = useState(1);

  const sortedEntries = useMemo(() => {
    if (!sortField) {
      return entries;
    }
    const copy = [...entries];
    copy.sort((a, b) => {
      const delta = a[sortField] - b[sortField];
      return sortDirection === 'asc' ? delta : -delta;
    });
    return copy;
  }, [entries, sortField, sortDirection]);

  const totalPages = Math.max(1, Math.ceil(sortedEntries.length / PAGE_SIZE));
  const safePage = Math.min(currentPage, totalPages);

  useEffect(() => {
    setCurrentPage(1);
  }, [entries, sortField, sortDirection]);

  useEffect(() => {
    if (currentPage > totalPages) {
      setCurrentPage(totalPages);
    }
  }, [currentPage, totalPages]);

  const paginatedEntries = useMemo(() => {
    const start = (safePage - 1) * PAGE_SIZE;
    return sortedEntries.slice(start, start + PAGE_SIZE);
  }, [sortedEntries, safePage]);

  const rangeStart = sortedEntries.length === 0 ? 0 : (safePage - 1) * PAGE_SIZE + 1;
  const rangeEnd = Math.min(safePage * PAGE_SIZE, sortedEntries.length);

  const toggleSort = (field: SortField) => {
    if (sortField === field) {
      setSortDirection((prev) => (prev === 'asc' ? 'desc' : 'asc'));
      return;
    }
    setSortField(field);
    setSortDirection('desc');
  };

  const sortButtonClass =
    'inline-flex items-center gap-1 font-medium uppercase tracking-wider text-navy transition hover:text-navy-light focus:outline-none focus:ring-2 focus:ring-navy/20';

  return (
    <div className="surface-card overflow-hidden">
      <div className="border-b border-border px-5 py-4 sm:px-6">
        <h3 className="text-base font-bold text-navy">Work day entries</h3>
        <p className="mt-0.5 text-xs text-text-secondary">
          Entries overlapping your selected date range.
        </p>
      </div>
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="bg-bg-elevated text-xs font-semibold uppercase tracking-wider text-navy">
            <tr>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                Start
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                End
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                <button
                  type="button"
                  className={sortButtonClass}
                  onClick={() => toggleSort('daysWorked')}
                >
                  Days
                  <SortIcon active={sortField === 'daysWorked'} direction={sortDirection} />
                </button>
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                <button
                  type="button"
                  className={sortButtonClass}
                  onClick={() => toggleSort('income')}
                >
                  Income
                  <SortIcon active={sortField === 'income'} direction={sortDirection} />
                </button>
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                Working state
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                Home state
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                Work type
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                Tax year
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {paginatedEntries.map((entry, index) => (
              <tr
                key={entry.entryId}
                className={`transition-colors duration-200 hover:bg-bg-card-hover ${
                  index % 2 === 1 ? 'bg-bg-card-hover/30' : ''
                }`}
              >
                <td className="px-5 py-3.5 tabular-nums text-text-secondary sm:px-6">
                  {entry.startDate}
                </td>
                <td className="px-5 py-3.5 tabular-nums text-text-secondary sm:px-6">
                  {entry.endDate}
                </td>
                <td className="px-5 py-3.5 tabular-nums text-text-secondary sm:px-6">
                  {formatNumber(entry.daysWorked)}
                </td>
                <td className="px-5 py-3.5 tabular-nums font-medium text-text-primary sm:px-6">
                  {formatCurrency(entry.income, { precise: true })}
                </td>
                <td className="px-5 py-3.5 sm:px-6">
                  <div className="font-medium text-text-primary">{entry.workingStateName}</div>
                  <div className="text-xs text-text-muted">{entry.workingStateCode}</div>
                </td>
                <td className="px-5 py-3.5 sm:px-6">
                  <div className="font-medium text-text-primary">{entry.homeStateName}</div>
                  <div className="text-xs text-text-muted">{entry.homeStateCode}</div>
                </td>
                <td className="px-5 py-3.5 text-text-secondary sm:px-6">
                  {formatWorkType(entry.workType)}
                </td>
                <td className="px-5 py-3.5 tabular-nums text-text-secondary sm:px-6">
                  {entry.taxYear}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {sortedEntries.length > 0 ? (
        <div className="flex flex-col items-center justify-between gap-3 border-t border-border px-5 py-4 sm:flex-row sm:px-6">
          <p className="text-xs text-text-secondary">
            Showing {rangeStart}–{rangeEnd} of {sortedEntries.length} entries
          </p>
          <nav
            className="flex items-center gap-3"
            aria-label="Work day entries pagination"
          >
            <button
              type="button"
              onClick={() => setCurrentPage((page) => Math.max(1, page - 1))}
              disabled={safePage <= 1}
              aria-label="Previous page"
              className="inline-flex h-9 w-9 items-center justify-center rounded-md border border-border bg-bg-card text-navy transition hover:bg-bg-card-hover disabled:cursor-not-allowed disabled:opacity-40"
            >
              <ChevronLeft className="h-4 w-4" aria-hidden />
            </button>
            <span className="min-w-[5.5rem] text-center text-sm font-medium text-text-primary">
              Page {safePage} of {totalPages}
            </span>
            <button
              type="button"
              onClick={() => setCurrentPage((page) => Math.min(totalPages, page + 1))}
              disabled={safePage >= totalPages}
              aria-label="Next page"
              className="inline-flex h-9 w-9 items-center justify-center rounded-md border border-border bg-bg-card text-navy transition hover:bg-bg-card-hover disabled:cursor-not-allowed disabled:opacity-40"
            >
              <ChevronRight className="h-4 w-4" aria-hidden />
            </button>
          </nav>
        </div>
      ) : null}
    </div>
  );
}
