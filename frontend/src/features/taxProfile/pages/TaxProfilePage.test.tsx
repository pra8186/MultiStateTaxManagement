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
  checkEditProfileAllowed: vi.fn(),
}));

vi.mock('@/lib/appToast', () => ({
  showErrorToast: vi.fn(),
  showSuccessToast: vi.fn(),
  showInfoToast: vi.fn(),
}));

const navigateMock = vi.fn();
vi.mock('react-router-dom', async (importOriginal) => {
  const actual = await importOriginal<typeof import('react-router-dom')>();
  return {
    ...actual,
    useNavigate: () => navigateMock,
  };
});

vi.mock('@/providers/AuthContext', () => ({
  useAuth: () => ({
    user: { userId: 'u-1', email: 'alice@example.com', firstName: 'Alice', lastName: 'Smith', role: 'USER' },
    isAuthenticated: true,
    isLoading: false,
    login: vi.fn(),
    googleLogin: vi.fn(),
    logout: vi.fn(),
    refresh: vi.fn(),
  }),
}));

import { getLatestTaxProfile, getStates, checkEditProfileAllowed } from '@/api/taxProfileApi';
import { showErrorToast } from '@/lib/appToast';
import { TaxProfilePage } from './TaxProfilePage';

const mockedGetLatest = vi.mocked(getLatestTaxProfile);
const mockedGetStates = vi.mocked(getStates);
const mockedCheckEdit = vi.mocked(checkEditProfileAllowed);
const mockedShowErrorToast = vi.mocked(showErrorToast);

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
  navigateMock.mockReset();
  mockedGetLatest.mockReset();
  mockedGetStates.mockReset();
  mockedCheckEdit.mockReset();
  mockedShowErrorToast.mockReset();
  mockedGetStates.mockResolvedValue([{ stateCode: 'CA', stateName: 'California' }]);
  mockedCheckEdit.mockResolvedValue(undefined);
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
    expect(screen.getByRole('button', { name: /edit profile/i })).toBeInTheDocument();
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

  it('editProfile_whenWindowIsLive_navigatesToUpdatePage', async () => {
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
    const user = userEvent.setup();
    await user.click(await screen.findByRole('button', { name: /edit profile/i }));

    await vi.waitFor(() => {
      expect(mockedCheckEdit).toHaveBeenCalledWith('u-1');
      expect(navigateMock).toHaveBeenCalledWith('/tax-profile/update');
    });
  });

  it('editProfile_whenWindowNotLive_showsErrorToast', async () => {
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
    const err = makeAxiosError(400);
    // @ts-expect-error partial AxiosResponse is fine for test
    err.response = { status: 400, data: { message: 'Update duration is not live yet.' } };
    mockedCheckEdit.mockRejectedValue(err);

    renderPage(<TaxProfilePage />);
    const user = userEvent.setup();
    await user.click(await screen.findByRole('button', { name: /edit profile/i }));

    await vi.waitFor(() => {
      expect(mockedShowErrorToast).toHaveBeenCalledWith('Update duration is not live yet.');
    });
    expect(navigateMock).not.toHaveBeenCalled();
  });
});