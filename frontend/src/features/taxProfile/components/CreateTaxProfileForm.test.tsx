import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import type { ReactNode } from 'react';

vi.mock('@/api/taxProfileApi', () => ({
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

import { getStates, createMyTaxProfile } from '@/api/taxProfileApi';
import { CreateTaxProfileForm } from './CreateTaxProfileForm';

const mockedGetStates = vi.mocked(getStates);
const mockedCreate = vi.mocked(createMyTaxProfile);

function renderWithProviders(ui: ReactNode) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter>{ui}</MemoryRouter>
    </QueryClientProvider>,
  );
}

beforeEach(() => {
  mockedGetStates.mockReset();
  mockedCreate.mockReset();
  mockedGetStates.mockResolvedValue([
    { stateCode: 'CA', stateName: 'California' },
    { stateCode: 'NY', stateName: 'New York' },
  ]);
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('CreateTaxProfileForm', () => {
  it('rendersStatesInDropdown', async () => {
    renderWithProviders(<CreateTaxProfileForm />);
    expect(await screen.findByRole('option', { name: 'California' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'New York' })).toBeInTheDocument();
  });

  it('rendersFilingStatusOptions', () => {
    renderWithProviders(<CreateTaxProfileForm />);
    expect(screen.getByRole('option', { name: 'Single' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Married Filing Jointly' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Married Filing Separately' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Head of Household' })).toBeInTheDocument();
  });

  it('submitWithoutSelectingState_showsValidationError', async () => {
    const user = userEvent.setup();
    renderWithProviders(<CreateTaxProfileForm />);
    await screen.findByRole('option', { name: 'California' });
    await user.click(screen.getByRole('button', { name: /create tax profile/i }));
    expect(await screen.findByText(/please select a state/i)).toBeInTheDocument();
    expect(mockedCreate).not.toHaveBeenCalled();
  });

  it('submitValidValues_callsMutation', async () => {
    mockedCreate.mockResolvedValue({
      message: '',
      userId: 'u-1',
      firstName: 'A',
      lastName: 'B',
      email: 'a@b.com',
      profileId: 'p-1',
      homeStateCode: 'CA',
      homeStateName: 'California',
      taxYear: 2026,
      filingStatus: 'SINGLE',
      dependentCount: 0,
    });

    const user = userEvent.setup();
    renderWithProviders(<CreateTaxProfileForm />);
    await screen.findByRole('option', { name: 'California' });

    await user.selectOptions(screen.getByLabelText(/home state/i), 'CA');
    await user.selectOptions(screen.getByLabelText(/filing status/i), 'SINGLE');
    await user.click(screen.getByRole('button', { name: /create tax profile/i }));

    await vi.waitFor(() => {
      expect(mockedCreate).toHaveBeenCalledWith({
        homeStateCode: 'CA',
        filingStatus: 'SINGLE',
        dependentCount: 0,
      });
    });
  });

  it('disablesSubmitButton_whilePending', async () => {
    let resolveFn!: (v: Awaited<ReturnType<typeof createMyTaxProfile>>) => void;
    mockedCreate.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolveFn = resolve;
        }),
    );

    const user = userEvent.setup();
    renderWithProviders(<CreateTaxProfileForm />);
    await screen.findByRole('option', { name: 'California' });
    await user.selectOptions(screen.getByLabelText(/home state/i), 'CA');
    await user.selectOptions(screen.getByLabelText(/filing status/i), 'SINGLE');
    await user.click(screen.getByRole('button', { name: /create tax profile/i }));

    const pending = await screen.findByRole('button', { name: /creating/i });
    expect(pending).toBeDisabled();

    resolveFn({
      message: '',
      userId: 'u-1',
      firstName: 'A',
      lastName: 'B',
      email: 'a@b.com',
      profileId: 'p-1',
      homeStateCode: 'CA',
      homeStateName: 'California',
      taxYear: 2026,
      filingStatus: 'SINGLE',
      dependentCount: 0,
    });
  });
});