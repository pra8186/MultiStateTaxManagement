import { render, screen, within } from '@testing-library/react';
import { describe, it, expect } from 'vitest';

import type { StateTax } from '@/api/computeApi';
import { StateDetailsTable } from './StateDetailsTable';

const STATES: StateTax[] = [
  {
    stateCode: 'CA',
    stateName: 'California',
    stateIncome: 156400,
    daysWorked: 358,
    bracketType: 'MARGINAL',
    standardDeduction: 5363,
    dependentExemption: 0,
    taxableIncome: 151037,
    stateTaxBeforeCredits: 21398.58,
    reciprocityCredit: 0,
    stateTaxAfterCredits: 21398.58,
    effectiveRate: 0.1368,
    belowThreshold: false,
  },
  {
    stateCode: 'NY',
    stateName: 'New York',
    stateIncome: 10000,
    daysWorked: 12,
    bracketType: 'MARGINAL',
    standardDeduction: 0,
    dependentExemption: 0,
    taxableIncome: 0,
    stateTaxBeforeCredits: 0,
    reciprocityCredit: 0,
    stateTaxAfterCredits: 0,
    effectiveRate: 0,
    belowThreshold: true,
  },
  {
    stateCode: 'TX',
    stateName: 'Texas',
    stateIncome: 5000,
    daysWorked: 5,
    bracketType: 'NONE',
    standardDeduction: 0,
    dependentExemption: 0,
    taxableIncome: 0,
    stateTaxBeforeCredits: 0,
    reciprocityCredit: 0,
    stateTaxAfterCredits: 0,
    effectiveRate: 0,
    belowThreshold: false,
  },
];

describe('StateDetailsTable', () => {
  it('renders one row per state with name and code', () => {
    render(<StateDetailsTable states={STATES} />);
    expect(screen.getByText('California')).toBeInTheDocument();
    expect(screen.getByText('New York')).toBeInTheDocument();
    expect(screen.getByText('Texas')).toBeInTheDocument();
  });

  it('renders the correct filing badge for each state', () => {
    render(<StateDetailsTable states={STATES} />);
    expect(screen.getByText('Filing Required')).toBeInTheDocument();
    expect(screen.getByText('Under Threshold')).toBeInTheDocument();
    expect(screen.getByText('No State Tax')).toBeInTheDocument();
  });

  it('renders formatted income and effective rate for the home state', () => {
    render(<StateDetailsTable states={STATES} />);
    const caRow = screen.getByText('California').closest('tr');
    expect(caRow).not.toBeNull();
    if (!caRow) return;
    const utils = within(caRow);
    expect(utils.getByText('$156,400')).toBeInTheDocument();
    expect(utils.getByText('13.68%')).toBeInTheDocument();
  });
});
