import { apiClient } from '@/api/client';

export interface TaxOverviewSummary {
  fullName: string;
  primaryState: string;
  filingStatus: string;
  workStates: string;
  taxYear: number;
  statesWorkedCount: number;
}

export interface TaxOverviewResult {
  summary: TaxOverviewSummary;
  perStateRatesAndThresholds: unknown[];
}

export async function getTaxOverview(userId: string, year: number): Promise<TaxOverviewResult> {
  const { data } = await apiClient.get<TaxOverviewResult>(`/api/v1/users/${userId}/tax-overview`, {
    params: { year },
  });
  return data;
}
