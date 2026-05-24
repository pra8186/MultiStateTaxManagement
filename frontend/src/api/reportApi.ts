import { apiClient } from '@/api/client';

export interface TaxReportWorkDayEntry {
  entryId: string;
  income: number;
  startDate: string;
  endDate: string;
  daysWorked: number;
  workingStateCode: string;
  workingStateName: string;
  homeStateCode: string;
  homeStateName: string;
  workType: string;
  taxYear: number;
}

export interface TaxReportStateSummary {
  stateCode: string;
  stateName: string;
  stateTaxDeducted?: number | null;
  standardDeduction?: number | null;
  dependentExemption?: number | null;
  reciprocityCredit?: number | null;
}

export interface TaxReportReciprocityCredit {
  homeStateCode: string;
  workStateCode: string;
  creditType: string;
  taxPaidToWorkState: number;
  creditAmount: number;
}

export interface TaxReportYearSummary {
  taxYear: number;
  profileId: string;
  totalIncome: number;
  totalTaxDeducted: number;
  netIncomeAfterTax: number;
  federalTax?: number | null;
  states?: TaxReportStateSummary[] | null;
  reciprocityCredits?: TaxReportReciprocityCredit[] | null;
}

export interface TaxReportResult {
  startDate: string;
  endDate: string;
  workDayEntries: TaxReportWorkDayEntry[];
  totalIncome: number;
  totalTaxDeducted: number;
  netIncomeAfterTax: number;
  yearSummaries: TaxReportYearSummary[];
}

export interface TaxReportParams {
  startDate: string;
  endDate: string;
}

export async function getTaxReport(params: TaxReportParams): Promise<TaxReportResult> {
  const { data } = await apiClient.get<TaxReportResult>('/api/v1/report', {
    params: {
      start_date: params.startDate,
      end_date: params.endDate,
    },
  });
  return data;
}

export async function downloadTaxReport(params: TaxReportParams): Promise<void> {
  await apiClient.get('/api/v1/download', {
    params: {
      start_date: params.startDate,
      end_date: params.endDate,
    },
  });
}
