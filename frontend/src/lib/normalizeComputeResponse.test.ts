import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';

import type { ComputeResult, StateTax } from '@/api/computeApi';
import { normalizeComputeResponse } from './normalizeComputeResponse';

function makeState(overrides: Partial<StateTax> & Pick<StateTax, 'stateCode' | 'stateName' | 'stateIncome'>): StateTax {
  return {
    daysWorked: 0,
    bracketType: 'MARGINAL',
    standardDeduction: 0,
    dependentExemption: 0,
    taxableIncome: 0,
    stateTaxBeforeCredits: 0,
    reciprocityCredit: 0,
    stateTaxAfterCredits: 0,
    effectiveRate: 0,
    belowThreshold: false,
    ...overrides,
  };
}

function makeResponse(overrides: Partial<ComputeResult> = {}): ComputeResult {
  return {
    profileId: 'p1',
    taxYear: 2026,
    filingStatus: 'SINGLE',
    homeStateCode: 'CA',
    dependentCount: 0,
    totalGrossIncome: 0,
    federal: { grossIncome: 0, totalFederalTax: 0, effectiveRate: 0 },
    states: [],
    reciprocityCredits: [],
    totalStateTaxBeforeCredits: 0,
    totalReciprocityCredits: 0,
    totalStateTaxAfterCredits: 0,
    totalTax: 0,
    overallEffectiveRate: 0,
    ...overrides,
  };
}

describe('normalizeComputeResponse', () => {
  let warnSpy: ReturnType<typeof vi.spyOn>;

  beforeEach(() => {
    warnSpy = vi.spyOn(console, 'warn').mockImplementation(() => {});
  });

  afterEach(() => {
    warnSpy.mockRestore();
  });

  it('corrects home state stateIncome to totalGross minus sum of non-home states', () => {
    const input = makeResponse({
      homeStateCode: 'CA',
      totalGrossIncome: 130000,
      states: [
        makeState({ stateCode: 'CA', stateName: 'California', stateIncome: 130000 }),
        makeState({ stateCode: 'NY', stateName: 'New York', stateIncome: 10000 }),
        makeState({ stateCode: 'TX', stateName: 'Texas', stateIncome: 5000 }),
      ],
    });

    const result = normalizeComputeResponse(input);

    const ca = result.states.find((s) => s.stateCode === 'CA')!;
    expect(ca.stateIncome).toBe(115000);
    expect(ca.stateIncomeRaw).toBe(130000);
    expect(result.states.find((s) => s.stateCode === 'NY')!.stateIncome).toBe(10000);
    expect(result.states.find((s) => s.stateCode === 'TX')!.stateIncome).toBe(5000);
    expect(result.totalGrossIncome).toBe(130000);
  });

  it('does not mutate the input object', () => {
    const input = makeResponse({
      homeStateCode: 'CA',
      totalGrossIncome: 130000,
      states: [
        makeState({ stateCode: 'CA', stateName: 'California', stateIncome: 130000 }),
        makeState({ stateCode: 'NY', stateName: 'New York', stateIncome: 10000 }),
      ],
    });
    const snapshot = JSON.parse(JSON.stringify(input));

    normalizeComputeResponse(input);

    expect(input).toEqual(snapshot);
  });

  it('returns response unchanged when there is only one state and it is the home state', () => {
    const input = makeResponse({
      homeStateCode: 'CA',
      totalGrossIncome: 50000,
      states: [makeState({ stateCode: 'CA', stateName: 'California', stateIncome: 50000 })],
    });

    const result = normalizeComputeResponse(input);

    expect(result.states[0].stateIncome).toBe(50000);
    expect(result.states[0].stateIncomeRaw).toBeUndefined();
  });

  it('warns and returns response unchanged when homeStateCode is not in the states array', () => {
    const input = makeResponse({
      homeStateCode: 'CA',
      totalGrossIncome: 30000,
      states: [
        makeState({ stateCode: 'NY', stateName: 'New York', stateIncome: 20000 }),
        makeState({ stateCode: 'TX', stateName: 'Texas', stateIncome: 10000 }),
      ],
    });

    const result = normalizeComputeResponse(input);

    expect(result).toBe(input);
    expect(warnSpy).toHaveBeenCalledTimes(1);
  });

  it('clamps to 0 and warns when non-home sum exceeds totalGrossIncome', () => {
    const input = makeResponse({
      homeStateCode: 'CA',
      totalGrossIncome: 10000,
      states: [
        makeState({ stateCode: 'CA', stateName: 'California', stateIncome: 10000 }),
        makeState({ stateCode: 'NY', stateName: 'New York', stateIncome: 20000 }),
      ],
    });

    const result = normalizeComputeResponse(input);

    const ca = result.states.find((s) => s.stateCode === 'CA')!;
    expect(ca.stateIncome).toBe(0);
    expect(ca.stateIncomeRaw).toBe(10000);
    expect(warnSpy).toHaveBeenCalledTimes(1);
  });

  it('returns response unchanged when states array is empty', () => {
    const input = makeResponse({
      homeStateCode: 'CA',
      totalGrossIncome: 0,
      states: [],
    });

    const result = normalizeComputeResponse(input);

    expect(result).toBe(input);
  });
});
