import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';

import { WorkLogEntryPage } from './WorkLogEntryPage';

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

    expect(await screen.findByLabelText(/gross income/i)).toBeInTheDocument();

    const logBtn = screen.getByRole('button', { name: /log work day entry/i });
    expect(logBtn).toBeDisabled();

    await user.type(screen.getByLabelText(/gross income/i), '1000.50');
    await user.selectOptions(screen.getByLabelText(/working state/i), 'California');
    await user.selectOptions(screen.getByLabelText(/work type/i), 'REMOTE');

    await waitFor(() => expect(logBtn).not.toBeDisabled(), { timeout: 3000 });
  });
});
