import { useEffect, useMemo, useState } from 'react';
import { Download, FileBarChart, RefreshCw, Wallet } from 'lucide-react';

import { isHttpStatus, getUserFacingApiErrorMessage } from '@/api/client';
import { PageContainer } from '@/components/PageContainer';
import { PageSection } from '@/components/PageSection';
import { WorkLogTriDatePicker } from '@/features/workLog/WorkLogTriDatePicker';
import { EmptyState } from '@/features/dashboard/components/EmptyState';
import { ErrorMessage } from '@/features/dashboard/components/ErrorMessage';
import { LoadingSkeleton } from '@/features/dashboard/components/LoadingSkeleton';
import { KpiCard } from '@/features/dashboard/components/KpiCard';
import { formatCurrency } from '@/lib/format';
import { getCalendarYearAnchor } from '@/lib/dashboardYears';
import { ReportEntriesTable } from '../components/ReportEntriesTable';
import { ReportYearSummaries } from '../components/ReportYearSummaries';
import { useDownloadTaxReport } from '../hooks/useDownloadTaxReport';
import { useTaxReport } from '../hooks/useTaxReport';
import {
  clampReportEndDate,
  clampReportStartDate,
  getDefaultReportDates,
  getReportEndMax,
  getTodayDateInput,
  REPORT_START_MIN,
} from '../lib/reportDates';

export function ReportsPage() {
  const defaults = useMemo(() => getDefaultReportDates(), []);
  const today = getTodayDateInput();
  const calendarYear = getCalendarYearAnchor();

  const [draftStartDate, setDraftStartDate] = useState(defaults.startDate);
  const [draftEndDate, setDraftEndDate] = useState(defaults.endDate);
  const [queryParams, setQueryParams] = useState(defaults);

  const endMaxForDraft = useMemo(
    () => getReportEndMax(draftStartDate, today),
    [draftStartDate, today],
  );

  useEffect(() => {
    setDraftEndDate((current) => clampReportEndDate(draftStartDate, current, today));
  }, [draftStartDate, today]);

  const { data, isLoading, isError, error, refetch, isFetching } = useTaxReport(
    queryParams,
    true,
  );
  const downloadMutation = useDownloadTaxReport();

  const handleStartChange = (next: string) => {
    const clamped = clampReportStartDate(next, today);
    setDraftStartDate(clamped);
  };

  const handleEndChange = (next: string) => {
    setDraftEndDate(clampReportEndDate(draftStartDate, next, today));
  };

  const handleFetch = () => {
    setQueryParams({
      startDate: draftStartDate,
      endDate: draftEndDate,
    });
  };

  const handleDownload = () => {
    downloadMutation.mutate({
      startDate: draftStartDate,
      endDate: draftEndDate,
    });
  };

  const header = (
    <header className="dashboard-hero flex flex-wrap items-end justify-between gap-5 px-6 py-6 sm:px-8">
      <div className="flex min-w-0 items-start gap-4">
        <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-md bg-navy text-on-dark">
          <FileBarChart className="h-6 w-6" aria-hidden />
        </span>
        <div className="min-w-0">
          <h1 className="text-2xl font-bold tracking-tight text-navy sm:text-[1.75rem]">Reports</h1>
          <p className="mt-1 text-sm text-text-secondary">
            Deduction summary for your selected date range
          </p>
        </div>
      </div>
    </header>
  );

  const filters = (
    <div className="surface-card p-5 sm:p-6">
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div>
          <p className="mb-2 text-sm font-medium text-text-primary">Start date</p>
          <WorkLogTriDatePicker
            ariaLabelPrefix="Report start date"
            value={draftStartDate}
            onChange={handleStartChange}
            minSelectable={REPORT_START_MIN}
            maxSelectable={today}
            referenceYear={calendarYear}
          />
        </div>
        <div>
          <p className="mb-2 text-sm font-medium text-text-primary">End date</p>
          <WorkLogTriDatePicker
            ariaLabelPrefix="Report end date"
            value={draftEndDate}
            onChange={handleEndChange}
            minSelectable={draftStartDate}
            maxSelectable={endMaxForDraft}
            referenceYear={calendarYear}
          />
        </div>
      </div>
      <div className="mt-6 flex flex-col gap-3 sm:flex-row sm:flex-wrap">
        <button
          type="button"
          onClick={handleFetch}
          disabled={isFetching}
          className="btn-primary inline-flex w-full items-center justify-center gap-2 sm:w-auto disabled:cursor-not-allowed disabled:opacity-50"
        >
          <RefreshCw className={`h-4 w-4 ${isFetching ? 'animate-spin' : ''}`} aria-hidden />
          {isFetching ? 'Fetching…' : 'Fetch report'}
        </button>
        <button
          type="button"
          onClick={handleDownload}
          disabled={downloadMutation.isPending}
          className="inline-flex w-full items-center justify-center gap-2 rounded-md border border-border bg-bg-card px-4 py-2.5 text-sm font-semibold text-navy transition hover:bg-bg-card-hover sm:w-auto disabled:cursor-not-allowed disabled:opacity-50"
        >
          <Download className="h-4 w-4" aria-hidden />
          {downloadMutation.isPending ? 'Requesting…' : 'Download PDF'}
        </button>
      </div>
    </div>
  );

  if (isLoading) {
    return (
      <PageContainer className="flex flex-col gap-8">
        {header}
        {filters}
        <LoadingSkeleton />
      </PageContainer>
    );
  }

  if (isError && isHttpStatus(error, 404)) {
    return (
      <PageContainer className="flex flex-col gap-8">
        {header}
        {filters}
        <EmptyState taxYear={calendarYear} />
      </PageContainer>
    );
  }

  if (isError || !data) {
    return (
      <PageContainer className="flex flex-col gap-8">
        {header}
        {filters}
        <ErrorMessage
          title="Failed to load report"
          message={getUserFacingApiErrorMessage(
            error,
            'Unable to fetch tax report. Please try again.',
          )}
          onRetry={() => {
            void refetch();
          }}
        />
      </PageContainer>
    );
  }

  return (
    <PageContainer className="flex flex-col gap-8">
      {header}
      {filters}

      <PageSection title="Summary" description="Totals for the selected date range">
        <section
          aria-label="Report summary"
          className="grid grid-cols-1 gap-4 sm:grid-cols-3"
        >
          <KpiCard
            label="Total income"
            value={formatCurrency(data.totalIncome, { precise: true })}
            icon={<Wallet className="h-4 w-4" aria-hidden />}
          />
          <KpiCard
            label="Total tax deducted"
            value={formatCurrency(data.totalTaxDeducted, { precise: true })}
            icon={<FileBarChart className="h-4 w-4" aria-hidden />}
            variant="accent"
          />
          <KpiCard
            label="Net income after tax"
            value={formatCurrency(data.netIncomeAfterTax, { precise: true })}
            icon={<Wallet className="h-4 w-4" aria-hidden />}
            variant="success"
          />
        </section>
      </PageSection>

      <PageSection title="Entries" description="Work day entries in this range">
        <ReportEntriesTable entries={data.workDayEntries} />
      </PageSection>

      {data.yearSummaries.length > 0 ? (
        <PageSection title="By year" description="Year-wise tax and deduction details">
          <ReportYearSummaries summaries={data.yearSummaries} />
        </PageSection>
      ) : null}
    </PageContainer>
  );
}
