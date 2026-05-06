import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';

import type { ComputeResult } from '@/api/computeApi';
import { UserProvider } from '@/providers/UserContext';
import { DashboardPage } from './DashboardPage';

vi.mock('@/features/taxProfile/hooks/useLatestTaxProfile', () => ({
  useLatestTaxProfile: vi.fn(() => ({
    data: null,
    isLoading: false,
    isSuccess: true,
    isError: false,
    error: null,
    refetch: vi.fn(),
  })),
}));

vi.mock('@/providers/AuthContext', () => ({
  useAuth: () => ({
    user: {
      userId: '22222222-2222-2222-2222-222222222222',
      email: 'user@example.com',
      firstName: 'Test',
      lastName: 'User',
      hasTaxProfile: true,
    },
    isAuthenticated: true,
    isLoading: false,
    login: vi.fn(),
    googleLogin: vi.fn(),
    logout: vi.fn(),
    refresh: vi.fn(),
  }),
}));

vi.mock('@/hooks/useComputeData', () => ({
  useComputeData: vi.fn(),
}));

import { useComputeData } from '@/hooks/useComputeData';

const SAMPLE: ComputeResult = {
  profileId: '22222222-2222-2222-2222-222222222222',
  taxYear: 2026,
  filingStatus: 'SINGLE',
  homeStateCode: 'CA',
  dependentCount: 0,
  totalGrossIncome: 156400,
  federal: { grossIncome: 156400, totalFederalTax: 61157, effectiveRate: 0.391 },
  states: [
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
  ],
  reciprocityCredits: [],
  totalStateTaxBeforeCredits: 21398.58,
  totalReciprocityCredits: 0,
  totalStateTaxAfterCredits: 21398.58,
  totalTax: 82555.58,
  overallEffectiveRate: 0.5279,
};

function renderAtRoute(userId: string = '22222222-2222-2222-2222-222222222222') {
  return render(
    <MemoryRouter initialEntries={[`/dashboard/${userId}`]}>
      <Routes>
        <Route
          path="/dashboard/:userId"
          element={
            <UserProvider>
              <DashboardPage />
            </UserProvider>
          }
        />
      </Routes>
    </MemoryRouter>,
  );
}

const mockedUseComputeData = vi.mocked(useComputeData);

beforeEach(() => {
  mockedUseComputeData.mockReset();
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('DashboardPage', () => {
  it('renders the loading skeleton while data is loading', () => {
    mockedUseComputeData.mockReturnValue({
      data: undefined,
      isLoading: true,
      isError: false,
      error: null,
      refetch: vi.fn(),
    } as unknown as ReturnType<typeof useComputeData>);

    renderAtRoute();
    expect(screen.getByRole('status', { name: /loading dashboard/i })).toBeInTheDocument();
  });

  it('renders the error message and a retry button on error', async () => {
    const refetch = vi.fn();
    mockedUseComputeData.mockReturnValue({
      data: undefined,
      isLoading: false,
      isError: true,
      error: new Error('Boom'),
      refetch,
    } as unknown as ReturnType<typeof useComputeData>);

    renderAtRoute();
    expect(screen.getByRole('alert')).toHaveTextContent('Boom');

    await userEvent.click(screen.getByRole('button', { name: /retry/i }));
    expect(refetch).toHaveBeenCalledTimes(1);
  });

  it('renders KPI summary values when data is available', () => {
    mockedUseComputeData.mockReturnValue({
      data: SAMPLE,
      isLoading: false,
      isError: false,
      error: null,
      refetch: vi.fn(),
    } as unknown as ReturnType<typeof useComputeData>);

    renderAtRoute();
    const summary = screen.getByRole('region', { name: /summary/i });
    expect(within(summary).getByText('Primary residence')).toBeInTheDocument();
    expect(within(summary).getByText('CA')).toBeInTheDocument();
    expect(within(summary).getByText('California')).toBeInTheDocument();
    expect(within(summary).getByText('Total tax liability')).toBeInTheDocument();
  });

  it('renders the empty state when the response has no states', () => {
    mockedUseComputeData.mockReturnValue({
      data: { ...SAMPLE, states: [] },
      isLoading: false,
      isError: false,
      error: null,
      refetch: vi.fn(),
    } as unknown as ReturnType<typeof useComputeData>);

    renderAtRoute();
    expect(screen.getByText(/no work day entries yet/i)).toBeInTheDocument();
    expect(screen.getByText(/start by adding your first work day entry/i)).toBeInTheDocument();
  });

  it('shows the year dropdown with 2026 as the default and only 2026/2027/2028 as options', () => {
    mockedUseComputeData.mockReturnValue({
      data: SAMPLE,
      isLoading: false,
      isError: false,
      error: null,
      refetch: vi.fn(),
    } as unknown as ReturnType<typeof useComputeData>);

    renderAtRoute();
    const select = screen.getByLabelText(/tax year/i) as HTMLSelectElement;
    expect(select.value).toBe('2026');
    const optionValues = Array.from(select.options).map((o) => o.value);
    expect(optionValues).toEqual(['2026', '2027', '2028']);
  });

  it('refetches with the new year when the user changes the year dropdown', async () => {
    mockedUseComputeData.mockReturnValue({
      data: SAMPLE,
      isLoading: false,
      isError: false,
      error: null,
      refetch: vi.fn(),
    } as unknown as ReturnType<typeof useComputeData>);

    renderAtRoute();
    await userEvent.selectOptions(screen.getByLabelText(/tax year/i), '2027');

    const lastCall = mockedUseComputeData.mock.calls.at(-1);
    expect(lastCall?.[1]).toBe(2027);
  });
});
