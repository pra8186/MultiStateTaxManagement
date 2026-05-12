import type { ComputeResult, StateTax } from '@/api/computeApi';

// Backend returns the full multi-state gross under the HOME state's stateIncome.
// We correct it client-side: home stateIncome = totalGrossIncome - sum(non-home stateIncome).
// The pre-correction value is preserved on stateIncomeRaw so nothing is lost.
export function normalizeComputeResponse(raw: ComputeResult): ComputeResult {
  if (!raw || !raw.homeStateCode || raw.totalGrossIncome === undefined || raw.totalGrossIncome === null) {
    return raw;
  }
  if (!Array.isArray(raw.states) || raw.states.length === 0) {
    return raw;
  }

  const homeIndex = raw.states.findIndex((s) => s.stateCode === raw.homeStateCode);
  if (homeIndex === -1) {
    console.warn(
      `normalizeComputeResponse: homeStateCode "${raw.homeStateCode}" not present in states array; returning response unchanged`,
    );
    return raw;
  }

  if (raw.states.length === 1) {
    return raw;
  }

  const nonHomeSum = raw.states.reduce(
    (acc, s, i) => (i === homeIndex ? acc : acc + (s.stateIncome ?? 0)),
    0,
  );

  let corrected = raw.totalGrossIncome - nonHomeSum;
  if (corrected < 0) {
    console.warn(
      `normalizeComputeResponse: non-home stateIncome sum (${nonHomeSum}) exceeds totalGrossIncome (${raw.totalGrossIncome}); clamping home stateIncome to 0`,
    );
    corrected = 0;
  }

  const homeOriginal = raw.states[homeIndex];
  const homeCorrected: StateTax = {
    ...homeOriginal,
    stateIncome: corrected,
    stateIncomeRaw: homeOriginal.stateIncome,
  };

  const states = raw.states.map((s, i) => (i === homeIndex ? homeCorrected : s));
  return { ...raw, states };
}
