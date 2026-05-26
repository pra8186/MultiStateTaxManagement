import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import type { AxiosError } from 'axios';
import type { ReactNode } from 'react';

vi.mock('@/features/workLog/WorkLogTriDatePicker', () => ({
  WorkLogTriDatePicker: ({
    ariaLabelPrefix,
    value,
    onChange,
  }: {
    ariaLabelPrefix: string;
    value: string;
    onChange: (v: string) => void;
  }) => (
    <input
      aria-label={ariaLabelPrefix}
      value={value}
      onChange={(e) => onChange(e.target.value)}
    />
  ),
}));

vi.mock('@/api/reportApi', () => ({
  getTaxReport: vi.fn(),
  downloadTaxReport: vi.fn(),
}));

vi.mock('@/lib/appToast', () => ({
  showSuccessToast: vi.fn(),
  showErrorToast: vi.fn(),
}));

import { getTaxReport } from '@/api/reportApi';
import { ReportsPage } from './ReportsPage';

const mockedGetReport = vi.mocked(getTaxReport);

function renderPage(ui: ReactNode) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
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
  mockedGetReport.mockReset();
});

describe('ReportsPage', () => {
  it('rendersReportTableOnSuccess', async () => {
    mockedGetReport.mockResolvedValue({
      startDate: '2026-01-01',
      endDate: '2026-05-23',
      workDayEntries: [
        {
          entryId: 'e-1',
          income: 5000,
          startDate: '2026-03-01',
          endDate: '2026-03-31',
          daysWorked: 31,
          workingStateCode: 'VA',
          workingStateName: 'Virginia',
          homeStateCode: 'VA',
          homeStateName: 'Virginia',
          workType: 'ONSITE',
          taxYear: 2026,
        },
      ],
      totalIncome: 5000,
      totalTaxDeducted: 500,
      netIncomeAfterTax: 4500,
      yearSummaries: [],
    });

    renderPage(<ReportsPage />);
    expect(await screen.findByRole('cell', { name: '31' })).toBeInTheDocument();
    expect(screen.getAllByText('Virginia').length).toBeGreaterThan(0);
    expect(screen.getByText('Fetch report')).toBeInTheDocument();
    expect(screen.getByText('Download PDF')).toBeInTheDocument();
  });

  it('rendersEmptyStateOn404', async () => {
    mockedGetReport.mockRejectedValue(makeAxiosError(404));

    renderPage(<ReportsPage />);
    expect(await screen.findByText(/no work day entries yet/i)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /add work day entry/i })).toHaveAttribute(
      'href',
      '/work-day-entry',
    );
  });

  it('fetchButtonUpdatesQuery', async () => {
    mockedGetReport.mockResolvedValue({
      startDate: '2026-01-01',
      endDate: '2026-05-23',
      workDayEntries: [],
      totalIncome: 0,
      totalTaxDeducted: 0,
      netIncomeAfterTax: 0,
      yearSummaries: [],
    });

    const user = userEvent.setup();
    renderPage(<ReportsPage />);
    await screen.findByText('Fetch report');
    await user.click(screen.getByRole('button', { name: /fetch report/i }));
    expect(mockedGetReport).toHaveBeenCalled();
  });
});
