import { useMemo, useState } from 'react';
import {
  Building2,
  Calendar,
  FileCheck2,
  Map,
  Percent,
  Wallet,
} from 'lucide-react';

import { isHttpStatus } from '@/api/client';
import { CHART_COLORS } from './chartTheme';
import { useAuth } from '@/providers/AuthContext';
import { useComputeData } from '@/hooks/useComputeData';
import { useLatestTaxProfile } from '@/features/taxProfile/hooks/useLatestTaxProfile';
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

const BASE_YEAR_OPTIONS: readonly number[] = [2026, 2027, 2028];

/** Only if `/profiles/me/latest` has no profile and `profileTaxYear` is not passed from the route. */
const SELECTOR_YEAR_WHEN_NO_PROFILE = 2026;

function mergeYearOptions(...extraYears: (number | undefined)[]): readonly number[] {
  const set = new Set<number>(BASE_YEAR_OPTIONS);
  for (const y of extraYears) {
    if (y !== undefined) {
      set.add(y);
    }
  }
  return Array.from(set).sort((a, b) => a - b);
}

export interface DashboardPageProps {
  /** Tax year from the latest saved profile (server); aligns the year selector when provided. */
  profileTaxYear?: number;
}

export function DashboardPage(props: DashboardPageProps = {}) {
  const { profileTaxYear } = props;
  const { user } = useAuth();

  const { data: latestProfile, isLoading: isLatestProfileLoading } = useLatestTaxProfile({
    enabled: !!user,
  });

  const latestTaxYearFromSystem =
    profileTaxYear ?? latestProfile?.taxYear ?? undefined;

  const defaultTaxYearForSelector =
    latestTaxYearFromSystem ?? SELECTOR_YEAR_WHEN_NO_PROFILE;

  const [yearOverride, setYearOverride] = useState<number | undefined>(undefined);
  const selectedYear = yearOverride ?? defaultTaxYearForSelector;

  const yearOptions = useMemo(
    () => mergeYearOptions(latestTaxYearFromSystem, yearOverride),
    [latestTaxYearFromSystem, yearOverride],
  );

  const awaitingLatestProfileYear =
    !!user && profileTaxYear === undefined && isLatestProfileLoading;

  const { data, isLoading, isError, error, refetch } = useComputeData(user?.userId, selectedYear);

  const kpis = useMemo(() => {
    if (!data) return null;
    const totalDays = data.states.reduce((sum, s) => sum + s.daysWorked, 0);
    const filingRequired = data.states.filter(
      (s) => !s.belowThreshold && s.bracketType !== 'NONE',
    ).length;
    return { totalDays, filingRequired };
  }, [data]);

  if (!user) {
    return (
      <div className="p-6">
        <ErrorMessage
          title="Not logged in"
          message="Please log in to view your tax dashboard."
        />
      </div>
    );
  }

  if (awaitingLatestProfileYear) {
    return (
      <div className="flex flex-col gap-6 p-6">
        <header className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-xl font-semibold text-text-primary">Tax dashboard</h1>
            <p className="text-sm text-text-secondary">Loading your tax profile…</p>
          </div>
        </header>
        <LoadingSkeleton />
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
      <YearSelect value={selectedYear} onChange={setYearOverride} options={yearOptions} />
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
          icon={<Building2 className="h-4 w-4" aria-hidden />}
        />
        <KpiCard
          label="States worked"
          value={formatNumber(data.states.length)}
          icon={<Map className="h-4 w-4" aria-hidden />}
        />
        <KpiCard
          label="Days worked"
          value={formatNumber(kpis.totalDays)}
          icon={<Calendar className="h-4 w-4" aria-hidden />}
        />
        <KpiCard
          label="States requiring filing"
          value={formatNumber(kpis.filingRequired)}
          icon={<FileCheck2 className="h-4 w-4" aria-hidden />}
        />
        <KpiCard
          label="Total tax liability"
          value={formatCurrency(data.totalTax, { precise: true })}
          icon={<Wallet className="h-4 w-4" aria-hidden />}
          accent={CHART_COLORS.accentLight}
        />
        <KpiCard
          label="Effective rate"
          value={formatPercent(data.overallEffectiveRate)}
          icon={<Percent className="h-4 w-4" aria-hidden />}
          accent={CHART_COLORS.green}
        />
      </section>

      <section className="mt-2 grid grid-cols-1 gap-4 lg:grid-cols-3">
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
