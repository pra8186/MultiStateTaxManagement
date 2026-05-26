import { useMemo, useState } from 'react';
import {
  Building2,
  Calendar,
  FileCheck2,
  LayoutDashboard,
  Map,
  Percent,
  Wallet,
} from 'lucide-react';

import type { ComputeResult } from '@/api/computeApi';
import { isHttpStatus, getUserFacingApiErrorMessage } from '@/api/client';
import { PageContainer } from '@/components/PageContainer';
import { PageSection } from '@/components/PageSection';
import { useAuth } from '@/providers/AuthContext';
import { useComputeData } from '@/hooks/useComputeData';
import { useTaxOverviewData } from '@/hooks/useTaxOverviewData';
import { usePriorYearHasWorkEntries } from '@/hooks/usePriorYearHasWorkEntries';
import { useLatestTaxProfile } from '@/features/taxProfile/hooks/useLatestTaxProfile';
import {
  getCalendarYearAnchor,
  mergeDashboardYearOptions,
} from '@/lib/dashboardYears';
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
import { DashboardChatbot } from '@/features/chatbot/DashboardChatbot';

interface DashboardPageHeaderProps {
  data: ComputeResult | null | undefined;
  selectedYear: number;
  loadingProfile?: boolean;
  yearOptionsLoading?: boolean;
  yearOptions: readonly number[];
  onYearChange: (year: number) => void;
}

function DashboardPageHeader({
  data,
  selectedYear,
  loadingProfile,
  yearOptionsLoading,
  yearOptions,
  onYearChange,
}: DashboardPageHeaderProps) {
  return (
    <header className="dashboard-hero flex flex-wrap items-end justify-between gap-5 px-6 py-6 sm:px-8">
      <div className="flex min-w-0 items-start gap-4">
        <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-md bg-navy text-on-dark">
          <LayoutDashboard className="h-6 w-6" aria-hidden />
        </span>
        <div className="min-w-0">
          <h1 className="text-2xl font-bold tracking-tight text-navy sm:text-[1.75rem]">
            Tax dashboard
          </h1>
          <p className="mt-1 text-sm text-text-secondary">
            {loadingProfile
              ? 'Loading your tax profile…'
              : (
                  <>
                    Tax year {data?.taxYear ?? selectedYear}
                    {data ? ` · ${data.filingStatus.replace('_', ' ')}` : ''}
                  </>
                )}
          </p>
        </div>
      </div>
      {!loadingProfile ? (
        <YearSelect
          value={selectedYear}
          onChange={onYearChange}
          options={yearOptions}
          loading={yearOptionsLoading}
        />
      ) : null}
    </header>
  );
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

  const calendarYear = getCalendarYearAnchor();

  const defaultTaxYearForSelector = latestTaxYearFromSystem ?? calendarYear;

  const [yearOverride, setYearOverride] = useState<number | undefined>(undefined);
  const selectedYear = yearOverride ?? defaultTaxYearForSelector;

  const { data: priorYearHasEntries = false, isLoading: isPriorYearProbeLoading } =
    usePriorYearHasWorkEntries(user?.userId);

  const yearOptions = useMemo(
    () =>
      mergeDashboardYearOptions(priorYearHasEntries, latestTaxYearFromSystem, yearOverride),
    [priorYearHasEntries, latestTaxYearFromSystem, yearOverride],
  );

  const awaitingLatestProfileYear =
    !!user && profileTaxYear === undefined && isLatestProfileLoading;

  const { data, isLoading, isError, error, refetch } = useComputeData(user?.userId, selectedYear);
  const { data: taxOverview } = useTaxOverviewData(user?.userId, selectedYear);

  const statesWorkedCount = useMemo(() => {
    if (taxOverview?.summary.statesWorkedCount !== undefined) {
      return taxOverview.summary.statesWorkedCount;
    }
    if (!data) return 0;
    return data.states.filter((state) => state.daysWorked > 0).length;
  }, [taxOverview, data]);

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
      <PageContainer>
        <ErrorMessage
          title="Not logged in"
          message="Please log in to view your tax dashboard."
        />
      </PageContainer>
    );
  }

  const headerProps = {
    data,
    selectedYear,
    yearOptions,
    yearOptionsLoading: isPriorYearProbeLoading,
    onYearChange: setYearOverride,
  };

  if (awaitingLatestProfileYear) {
    return (
      <PageContainer className="flex flex-col gap-8">
        <DashboardPageHeader {...headerProps} loadingProfile />
        <LoadingSkeleton />
      </PageContainer>
    );
  }

  const header = <DashboardPageHeader {...headerProps} />;

  if (isLoading) {
    return (
      <>
        <PageContainer className="flex flex-col gap-8">
          {header}
          <LoadingSkeleton />
        </PageContainer>
        <DashboardChatbot userId={user?.userId} taxYear={selectedYear} />
      </>
    );
  }

  // 404 (no profile / no entries for year) → empty state, not error.
  if (isError && isHttpStatus(error, 404)) {
    return (
      <>
        <PageContainer className="flex flex-col gap-8">
          {header}
          <EmptyState taxYear={selectedYear} />
        </PageContainer>
        <DashboardChatbot userId={user?.userId} taxYear={selectedYear} />
      </>
    );
  }

  if (isError || !data || !kpis) {
    return (
      <>
        <PageContainer className="flex flex-col gap-8">
          {header}
          <ErrorMessage
            message={getUserFacingApiErrorMessage(
              error,
              'Unable to fetch tax computation. Please try again.',
            )}
            onRetry={() => {
              void refetch();
            }}
          />
        </PageContainer>
        <DashboardChatbot userId={user?.userId} taxYear={selectedYear} />
      </>
    );
  }

  // Empty data: no states means no work day entries to summarize.
  if (data.states.length === 0) {
    return (
      <>
        <PageContainer className="flex flex-col gap-8">
          {header}
          <EmptyState taxYear={data.taxYear} />
        </PageContainer>
        <DashboardChatbot userId={user?.userId} taxYear={selectedYear} />
      </>
    );
  }

  return (
    <>
    <PageContainer className="flex flex-col gap-8">
      {header}

      <PageSection
        title="Overview"
        description="Key metrics for your selected tax year"

      >
      <section
        aria-label="Summary"
        className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3"
      >
        <KpiCard
          label="Primary residence"
          value={data.homeStateCode}
          hint={stateNameFromCode(data.homeStateCode)}
          icon={<Building2 className="h-4 w-4" aria-hidden />}
        />
        <KpiCard
          label="States worked"
          value={formatNumber(statesWorkedCount)}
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
          variant="accent"
        />
        <KpiCard
          label="Effective rate"
          value={formatPercent(data.overallEffectiveRate)}
          icon={<Percent className="h-4 w-4" aria-hidden />}
          variant="success"
        />
      </section>
      </PageSection>

      <PageSection title="Analytics" description="Income, tax split, and days by state">
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
          <IncomeChart states={data.states} />
          <TaxBreakdownChart
            federalTax={data.federal.totalFederalTax}
            totalStateTax={data.totalStateTaxAfterCredits}
          />
          <DaysWorkedChart states={data.states} />
        </div>
      </PageSection>

      <PageSection title="State breakdown" description="Detailed filing status per jurisdiction">
        <StateDetailsTable states={data.states} />
      </PageSection>
    </PageContainer>
    <DashboardChatbot userId={user?.userId} taxYear={selectedYear} />
    </>
  );
}
