import { apiClient } from '@/api/client';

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

// Tax year is sent as a query parameter. The backend story to accept `year` is
// in flight; the parameter shape may end up differently (e.g. `taxYear` instead
// of `year`). Centralize the parameter name here so adapting later is one edit.
const YEAR_QUERY_PARAM = 'year';

export async function getCompute(profileId: string, year?: number): Promise<ComputeResult> {
  const params = year !== undefined ? { [YEAR_QUERY_PARAM]: year } : undefined;
  const { data } = await apiClient.get<ComputeResult>(
    `/api/v1/profiles/${profileId}/compute`,
    { params },
  );
  return data;
}

