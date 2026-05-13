import { apiClient } from '@/api/client';
import { normalizeComputeResponse } from '@/lib/normalizeComputeResponse';

export type BracketType = 'MARGINAL' | 'FLAT' | 'NONE';
export type FilingStatus = 'SINGLE' | 'MFJ' | 'MFS' | 'HOH';

export interface FederalTax {
  grossIncome: number;
  totalFederalTax: number;
  effectiveRate: number;
}

export interface StateTax {
  stateCode: string;
  stateName: string;
  stateIncome: number;
  stateIncomeRaw?: number;
  daysWorked: number;
  bracketType: BracketType;
  standardDeduction: number;
  dependentExemption: number;
  taxableIncome: number;
  stateTaxBeforeCredits: number;
  reciprocityCredit: number;
  stateTaxAfterCredits: number;
  effectiveRate: number;
  belowThreshold: boolean;
}

export interface ReciprocityCredit {
  fromStateCode: string;
  toStateCode: string;
  amount: number;
}

export interface ComputeResult {
  profileId: string;
  taxYear: number;
  filingStatus: FilingStatus;
  homeStateCode: string;
  dependentCount: number;
  totalGrossIncome: number;
  federal: FederalTax;
  states: StateTax[];
  reciprocityCredits: ReciprocityCredit[];
  totalStateTaxBeforeCredits: number;
  totalReciprocityCredits: number;
  totalStateTaxAfterCredits: number;
  totalTax: number;
  overallEffectiveRate: number;
}

export async function getCompute(userId: string, year: number): Promise<ComputeResult> {
  const { data } = await apiClient.get<ComputeResult>('/api/v1/compute', {
    params: { userId, year },
  });
  return normalizeComputeResponse(data);
}
