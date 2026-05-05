import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import type { AxiosError } from 'axios';

vi.mock('@/api/taxProfileApi', () => ({
  getLatestTaxProfile: vi.fn(),
  getStates: vi.fn(),
  createMyTaxProfile: vi.fn(),
}));

vi.mock('@/providers/AuthContext', () => ({
  useAuth: () => ({
    user: null,
    isAuthenticated: false,
    isLoading: false,
    login: vi.fn(),
    googleLogin: vi.fn(),
    logout: vi.fn(),
    refresh: vi.fn(),
  }),
}));

import { getLatestTaxProfile, getStates } from '@/api/taxProfileApi';
import { TaxProfilePage } from './TaxProfilePage';

const mockedGetLatest = vi.mocked(getLatestTaxProfile);
const mockedGetStates = vi.mocked(getStates);

function renderPage(ui: ReactNode) {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: { retry: false, retryDelay: 0 },
      mutations: { retry: false },
    },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter>{ui}</MemoryRouter>
    </QueryClientProvider>,
  );
}

function makeAxiosError(status: number): AxiosError {
  const err = new Error('axios error') as AxiosError;
  err.isAxiosError = true;
  err.name = 'AxiosError';
  // @ts-expect-error partial AxiosResponse is fine for test
  err.response = { status, data: {} };
  return err;
}

beforeEach(() => {
  mockedGetLatest.mockReset();
  mockedGetStates.mockReset();
  mockedGetStates.mockResolvedValue([{ stateCode: 'CA', stateName: 'California' }]);
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('TaxProfilePage', () => {
  it('rendersSpinner_whilePending', () => {
    mockedGetLatest.mockImplementation(() => new Promise(() => {}));
    renderPage(<TaxProfilePage />);
    expect(screen.getByRole('status', { name: /loading/i })).toBeInTheDocument();
  });

  it('rendersDetails_whenProfileExists', async () => {
    mockedGetLatest.mockResolvedValue({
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
    });

    renderPage(<TaxProfilePage />);
    expect(await screen.findByText('Alice Smith')).toBeInTheDocument();
    expect(screen.getByText('California')).toBeInTheDocument();
  });

  it('rendersForm_whenProfileIs404', async () => {
    mockedGetLatest.mockRejectedValue(makeAxiosError(404));

    renderPage(<TaxProfilePage />);
    expect(await screen.findByText(/create your tax profile/i)).toBeInTheDocument();
  });

  it('rendersError_whenQueryFails_andRetryRefetches', async () => {
    mockedGetLatest.mockRejectedValueOnce(makeAxiosError(500));

    renderPage(<TaxProfilePage />);
    expect(await screen.findByText(/couldn't load your profile/i)).toBeInTheDocument();

    mockedGetLatest.mockResolvedValueOnce({
      message: '',
      userId: 'u-1',
      firstName: 'Bob',
      lastName: 'Jones',
      email: 'bob@example.com',
      profileId: 'p-1',
      homeStateCode: 'NY',
      homeStateName: 'New York',
      taxYear: 2026,
      filingStatus: 'MFJ',
      dependentCount: 1,
    });

    const user = userEvent.setup();
    await user.click(screen.getByRole('button', { name: /retry/i }));

    expect(await screen.findByText('Bob Jones')).toBeInTheDocument();
  });
});