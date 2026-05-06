import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import type { TaxProfileDetails as TaxProfileDetailsData } from '@/api/taxProfileApi';
import { TaxProfileDetails } from './TaxProfileDetails';

function makeProfile(overrides: Partial<TaxProfileDetailsData> = {}): TaxProfileDetailsData {
  return {
    message: '',
    userId: 'u-1',
    firstName: 'Alice',
    lastName: 'Smith',
    email: 'alice@example.com',
    profileId: 'p-1',
    homeStateCode: 'CA',
    homeStateName: 'California',
    taxYear: 2026,
    filingStatus: 'SINGLE',
    dependentCount: 0,
    ...overrides,
  };
}

describe('TaxProfileDetails', () => {
  it('rendersUserNameAndEmail', () => {
    render(<TaxProfileDetails profile={makeProfile()} />);
    expect(screen.getByText('Alice Smith')).toBeInTheDocument();
    expect(screen.getByText('alice@example.com')).toBeInTheDocument();
  });

  it('rendersHomeStateName', () => {
    render(<TaxProfileDetails profile={makeProfile({ homeStateName: 'New York' })} />);
    expect(screen.getByText('New York')).toBeInTheDocument();
  });

  it('rendersFilingStatusFriendlyLabel', () => {
    render(<TaxProfileDetails profile={makeProfile({ filingStatus: 'MFJ' })} />);
    expect(screen.getByText('Married Filing Jointly')).toBeInTheDocument();
  });

  it('rendersDependentCount', () => {
    render(<TaxProfileDetails profile={makeProfile({ dependentCount: 3 })} />);
    expect(screen.getByText('3')).toBeInTheDocument();
  });

  it('doesNotRenderTaxYear', () => {
    render(<TaxProfileDetails profile={makeProfile({ taxYear: 2026 })} />);
    expect(screen.queryByText('2026')).not.toBeInTheDocument();
  });
});