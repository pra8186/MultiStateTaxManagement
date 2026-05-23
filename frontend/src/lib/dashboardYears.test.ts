import { describe, it, expect } from 'vitest';

import {
  getCalendarYearAnchor,
  getDefaultDashboardYearOptions,
  mergeDashboardYearOptions,
} from './dashboardYears';

describe('dashboardYears', () => {
  const ref = new Date('2026-06-15T12:00:00Z');

  it('getCalendarYearAnchor returns the calendar year of the reference date', () => {
    expect(getCalendarYearAnchor(ref)).toBe(2026);
  });

  it('getDefaultDashboardYearOptions includes current and next year always', () => {
    expect(getDefaultDashboardYearOptions(false, ref)).toEqual([2026, 2027]);
  });

  it('getDefaultDashboardYearOptions includes prior year when entries exist', () => {
    expect(getDefaultDashboardYearOptions(true, ref)).toEqual([2025, 2026, 2027]);
  });

  it('mergeDashboardYearOptions adds profile or selected years outside the window', () => {
    const merged = mergeDashboardYearOptions(false, 2024, undefined);
    expect(merged).toEqual(
      Array.from(new Set([...getDefaultDashboardYearOptions(false, ref), 2024])).sort(
        (a, b) => a - b,
      ),
    );
  });
});
