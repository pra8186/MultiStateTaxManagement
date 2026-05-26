import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';

import { simulateTax } from '@/api/taxSimulationApi';
import { WorkLogEntryPage } from './WorkLogEntryPage';

const mockSimulateTax = vi.mocked(simulateTax);

vi.mock('@/api/statesApi', () => ({
  fetchStates: vi.fn().mockResolvedValue([{ stateCode: 'CA', stateName: 'California' }]),
}));

vi.mock('@/api/workDayEntryApi', () => ({
  validateWorkDayEntryRange: vi.fn().mockResolvedValue({
    valid: true,
    message: 'Validation successful. Work day entry is ready to be created.',
  }),
  createWorkDayEntry: vi.fn().mockResolvedValue({ message: 'ok' }),
}));

vi.mock('@/api/taxSimulationApi', () => ({
  simulateTax: vi.fn().mockResolvedValue({
    netIncomeAfterDeductionsAndRelaxations: 85000,
    workingStateTaxDeducted: 5000,
    centralTaxDeducted: 10000,
  }),
}));

function renderWithRoute(userId: string) {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[`/work-day-entry/${userId}`]}>
        <Routes>
          <Route path="/work-day-entry/:userId" element={<WorkLogEntryPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe('WorkLogEntryPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders heading and disables log until form and date validation pass', async () => {
    const user = userEvent.setup();
    renderWithRoute('22222222-2222-2222-2222-222222222222');

    expect(await screen.findByRole('heading', { name: /work day entry/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: /tax simulator/i })).toBeInTheDocument();
    expect(document.getElementById('grossIncome')).toBeInTheDocument();

    const logBtn = screen.getByRole('button', { name: /log work day entry/i });
    expect(logBtn).toBeDisabled();

    await user.type(document.getElementById('grossIncome') as HTMLInputElement, '1000.50');
    await user.selectOptions(document.getElementById('workingState') as HTMLSelectElement, 'California');
    await user.selectOptions(document.getElementById('workType') as HTMLSelectElement, 'REMOTE');

    await waitFor(() => expect(logBtn).not.toBeDisabled(), { timeout: 3000 });
  });

  it('disables show until simulator form is valid and within year limit', async () => {
    const user = userEvent.setup();
    renderWithRoute('22222222-2222-2222-2222-222222222222');

    const showBtn = await screen.findByRole('button', { name: /^show$/i });
    expect(showBtn).toBeDisabled();

    await user.type(document.getElementById('simIncome') as HTMLInputElement, '50000');
    await user.type(document.getElementById('simWorkDays') as HTMLInputElement, '10');
    await user.selectOptions(document.getElementById('simWorkingState') as HTMLSelectElement, 'California');
    await user.selectOptions(document.getElementById('simWorkType') as HTMLSelectElement, 'REMOTE');

    await waitFor(() => expect(showBtn).not.toBeDisabled());
  });

  it('shows year limit message when work days exceed the current calendar year', async () => {
    const user = userEvent.setup();
    renderWithRoute('22222222-2222-2222-2222-222222222222');

  await user.type(document.getElementById('simWorkDays') as HTMLInputElement, '999');

    expect(
      await screen.findByText(/number of days should not exceed the current year limit/i),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /^show$/i })).toBeDisabled();
  });

  it('calls simulation api and displays results', async () => {
    const user = userEvent.setup();
    renderWithRoute('22222222-2222-2222-2222-222222222222');

    await user.type(document.getElementById('simIncome') as HTMLInputElement, '50000');
    await user.type(document.getElementById('simWorkDays') as HTMLInputElement, '10');
    await user.selectOptions(document.getElementById('simWorkingState') as HTMLSelectElement, 'California');
    await user.selectOptions(document.getElementById('simWorkType') as HTMLSelectElement, 'REMOTE');

    const showBtn = screen.getByRole('button', { name: /^show$/i });
    await waitFor(() => expect(showBtn).not.toBeDisabled());
    await user.click(showBtn);

    await waitFor(() => expect(mockSimulateTax).toHaveBeenCalledWith({
      userId: '22222222-2222-2222-2222-222222222222',
      state: 'California',
      income: 50000,
      workType: 'REMOTE',
      workDays: 10,
    }));

    expect(await screen.findByText(/simulation results/i)).toBeInTheDocument();
    expect(screen.getByText(/\$85,000\.00/)).toBeInTheDocument();
  });
});
