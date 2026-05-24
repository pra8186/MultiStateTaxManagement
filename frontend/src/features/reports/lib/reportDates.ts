import {
  addDaysToDateInput,
  clampDateInput,
  compareDateInputs,
  minDateInput,
  toDateInputValue,
} from '@/lib/dates';

export const REPORT_START_MIN = '2000-01-01';

export function getCalendarYearAnchor(): number {
  return new Date().getFullYear();
}

export function getTodayDateInput(): string {
  return toDateInputValue(new Date());
}

export function getDefaultReportDates(): { startDate: string; endDate: string } {
  const year = getCalendarYearAnchor();
  return {
    startDate: `${year}-01-01`,
    endDate: getTodayDateInput(),
  };
}

/** Latest selectable end date: at most today and at most 365 days after start. */
export function getReportEndMax(startDate: string, today = getTodayDateInput()): string {
  const plus365 = addDaysToDateInput(startDate, 365);
  return minDateInput(today, plus365);
}

export function clampReportEndDate(startDate: string, endDate: string, today = getTodayDateInput()): string {
  const endMax = getReportEndMax(startDate, today);
  const clamped = clampDateInput(endDate, startDate, endMax);
  if (compareDateInputs(clamped, startDate) < 0) {
    return startDate;
  }
  return clamped;
}

export function clampReportStartDate(startDate: string, today = getTodayDateInput()): string {
  return clampDateInput(startDate, REPORT_START_MIN, today);
}
