import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect } from 'vitest';

import type { TaxReportWorkDayEntry } from '@/api/reportApi';
import { ReportEntriesTable } from './ReportEntriesTable';

function makeEntry(id: string): TaxReportWorkDayEntry {
  return {
    entryId: id,
    income: 1000,
    startDate: '2026-01-01',
    endDate: '2026-01-31',
    daysWorked: 31,
    workingStateCode: 'VA',
    workingStateName: 'Virginia',
    homeStateCode: 'VA',
    homeStateName: 'Virginia',
    workType: 'ONSITE',
    taxYear: 2026,
  };
}

describe('ReportEntriesTable', () => {
  it('showsTenRecordsPerPageWithNavigation', async () => {
    const entries = Array.from({ length: 12 }, (_, index) =>
      makeEntry(`entry-${index + 1}`),
    );

    render(<ReportEntriesTable entries={entries} />);

    expect(screen.getByText('Showing 1–10 of 12 entries')).toBeInTheDocument();
    expect(screen.getByText('Page 1 of 2')).toBeInTheDocument();
    expect(screen.getByLabelText('Next page')).toBeEnabled();
    expect(screen.getByLabelText('Previous page')).toBeDisabled();

    const user = userEvent.setup();
    await user.click(screen.getByLabelText('Next page'));

    expect(screen.getByText('Showing 11–12 of 12 entries')).toBeInTheDocument();
    expect(screen.getByText('Page 2 of 2')).toBeInTheDocument();
    expect(screen.getByLabelText('Previous page')).toBeEnabled();
    expect(screen.getByLabelText('Next page')).toBeDisabled();
  });
});
