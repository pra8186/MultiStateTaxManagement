import { describe, it, expect } from 'vitest';
import {
  clampReportEndDate,
  clampReportStartDate,
  getDefaultReportDates,
  getReportEndMax,
} from './reportDates';

describe('reportDates', () => {
  const today = '2026-05-23';

  it('getDefaultReportDates_usesYearStartAndToday', () => {
    const { startDate, endDate } = getDefaultReportDates();
    expect(startDate.endsWith('-01-01')).toBe(true);
    expect(endDate).toBeTruthy();
  });

  it('getReportEndMax_capsAtTodayAnd365DaysFromStart', () => {
    expect(getReportEndMax('2026-01-01', today)).toBe(today);
    expect(getReportEndMax('2025-01-01', today)).toBe('2026-01-01');
  });

  it('clampReportStartDate_doesNotAllowFutureDates', () => {
    expect(clampReportStartDate('2027-01-01', today)).toBe(today);
  });

  it('clampReportEndDate_respectsStartAndMaxWindow', () => {
    expect(clampReportEndDate('2026-01-01', '2026-06-01', today)).toBe(today);
    expect(clampReportEndDate('2026-01-01', '2025-12-01', today)).toBe('2026-01-01');
  });
});
