import { useMemo, useState } from 'react';

import { isHttpStatus } from '@/api/client';
import { useUserContext } from '@/hooks/useUserContext';
import { useComputeData } from '@/hooks/useComputeData';
import { formatCurrency, formatPercent, formatNumber } from '@/lib/format';
import { stateNameFromCode } from '@/lib/stateNames';

import { KpiCard } from './components/KpiCard';
import { StateDetailsTable } from './components/StateDetailsTable';
import { IncomeChart } from './components/IncomeChart';
import { TaxBreakdownChart } from './components/TaxBreakdownChart';
import { DaysWorkedChart } from './components/DaysWorkedChart';
import { LoadingSkeleton } from './components/LoadingSkeleton';
import { ErrorMessage } from './components/ErrorMessage';
import { YearSelect } from './components/YearSelect';
import { EmptyState } from './components/EmptyState';

const CURRENT_YEAR = new Date().getFullYear();
const EARLIEST_YEAR = 2023;
const YEAR_OPTIONS: readonly number[] = Array.from(
  { length: CURRENT_YEAR - EARLIEST_YEAR + 1 },
  (_, i) => CURRENT_YEAR - i,
);

export function DashboardPage() {
  const { profileId } = useUserContext();
  const [selectedYear, setSelectedYear] = useState<number>(CURRENT_YEAR);
  const { data, isLoading, isError, error, refetch } = useComputeData(profileId, selectedYear);

  const kpis = useMemo(() => {
    if (!data) return null;
    const totalDays = data.states.reduce((sum, s) => sum + s.daysWorked, 0);
    const filingRequired = data.states.filter(
      (s) => !s.belowThreshold && s.bracketType !== 'NONE',
    ).length;
    return { totalDays, filingRequired };
  }, [data]);

  if (!profileId) {
    return (
      <div className="p-6">
        <ErrorMessage
          title="No profile selected"
          message="A profile id is required to load dashboard data."
        />
      </div>
    );
  }

  const header = (
    <header className="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 className="text-xl font-semibold text-text-primary">Tax dashboard</h1>
        <p className="text-sm text-text-secondary">
          Tax year {data?.taxYear ?? selectedYear}
          {data ? ` · ${data.filingStatus.replace('_', ' ')}` : ''}
        </p>
      </div>
      <YearSelect value={selectedYear} onChange={setSelectedYear} options={YEAR_OPTIONS} />
    </header>
  );

  if (isLoading) {
    return (
      <div className="flex flex-col gap-6 p-6">
        {header}
        <LoadingSkeleton />
      </div>
    );
  }

  // 404 (no profile / no entries for year) → empty state, not error.
  if (isError && isHttpStatus(error, 404)) {
    return (
      <div className="flex flex-col gap-6 p-6">
        {header}
        <EmptyState taxYear={selectedYear} />
      </div>
    );
  }

  if (isError || !data || !kpis) {
    return (
      <div className="flex flex-col gap-6 p-6">
        {header}
        <ErrorMessage
          message={error?.message ?? 'Unable to fetch tax computation. Please try again.'}
          onRetry={() => {
            void refetch();
          }}
        />
      </div>
    );
  }

  // Empty data: no states means no work day entries to summarize.
  if (data.states.length === 0) {
    return (
      <div className="flex flex-col gap-6 p-6">
        {header}
        <EmptyState taxYear={data.taxYear} />
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-6 p-6">
      {header}

      <section
        aria-label="Summary"
        className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6"
      >
        <KpiCard
          label="Primary residence"
          value={data.homeStateCode}
          hint={stateNameFromCode(data.homeStateCode)}
        />
        <KpiCard label="States worked" value={formatNumber(data.states.length)} />
        <KpiCard label="Days worked" value={formatNumber(kpis.totalDays)} />
        <KpiCard label="States requiring filing" value={formatNumber(kpis.filingRequired)} />
        <KpiCard
          label="Total tax liability"
          value={formatCurrency(data.totalTax, { precise: true })}
        />
        <KpiCard label="Effective rate" value={formatPercent(data.overallEffectiveRate)} />
      </section>

      <section className="grid grid-cols-1 gap-4 lg:grid-cols-3">
        <IncomeChart states={data.states} />
        <TaxBreakdownChart
          federalTax={data.federal.totalFederalTax}
          totalStateTax={data.totalStateTaxAfterCredits}
        />
        <DaysWorkedChart states={data.states} />
      </section>

      <section>
        <StateDetailsTable states={data.states} />
      </section>
    </div>
  );
}
