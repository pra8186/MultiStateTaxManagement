import { apiClient } from '@/api/client';

export interface TaxSimulationResult {
  netIncomeAfterDeductionsAndRelaxations: number;
  workingStateTaxDeducted: number;
  centralTaxDeducted: number;
}

export async function simulateTax(params: {
  userId: string;
  state: string;
  income: number;
  workType: string;
  workDays: number;
}): Promise<TaxSimulationResult> {
  const { data } = await apiClient.get<TaxSimulationResult>('/api/v1/simulation', {
    params: {
      userId: params.userId,
      state: params.state,
      income: params.income,
      workType: params.workType,
      workDays: params.workDays,
    },
  });
  return data;
}
