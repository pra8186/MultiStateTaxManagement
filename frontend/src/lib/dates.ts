/** Local calendar date as YYYY-MM-DD for `<input type="date" />`. */
export function toDateInputValue(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export function compareDateInputs(a: string, b: string): number {
  if (!a || !b) return 0;
  if (a === b) return 0;
  return a < b ? -1 : 1;
}

const DATE_INPUT_RE = /^(\d{4})-(\d{2})-(\d{2})$/;

export function isValidDateInput(value: string): boolean {
  const m = DATE_INPUT_RE.exec(value);
  if (!m) return false;
  const y = Number(m[1]);
  const month = Number(m[2]);
  const day = Number(m[3]);
  if (month < 1 || month > 12 || day < 1 || day > 31) return false;
  const d = new Date(y, month - 1, day);
  return d.getFullYear() === y && d.getMonth() === month - 1 && d.getDate() === day;
}

export function clampDateInput(value: string, min: string, max: string): string {
  if (!isValidDateInput(min) || !isValidDateInput(max)) return value;
  if (!isValidDateInput(value)) return min;
  if (compareDateInputs(value, min) < 0) return min;
  if (compareDateInputs(value, max) > 0) return max;
  return value;
}

/** Inclusive bounds: earliest of a and b. */
export function minDateInput(a: string, b: string): string {
  return compareDateInputs(a, b) <= 0 ? a : b;
}

/** Inclusive bounds: latest of a and b. */
export function maxDateInput(a: string, b: string): string {
  return compareDateInputs(a, b) >= 0 ? a : b;
}

/** Returns YYYY-MM-DD that is `deltaDays` after `dateStr` (local calendar). */
export function addDaysToDateInput(dateStr: string, deltaDays: number): string {
  if (!isValidDateInput(dateStr)) return dateStr;
  const m = DATE_INPUT_RE.exec(dateStr);
  if (!m) return dateStr;
  const y = Number(m[1]);
  const month = Number(m[2]);
  const day = Number(m[3]);
  const d = new Date(y, month - 1, day);
  d.setDate(d.getDate() + deltaDays);
  return toDateInputValue(d);
}

export function yearBoundsForCalendarYear(year: number): { min: string; max: string } {
  const y = String(year);
  return { min: `${y}-01-01`, max: `${y}-12-31` };
}

/** December 31 of the calendar year immediately following `dateStr`'s year (YYYY-MM-DD). */
export function throughFollowingCalendarYearDec31(dateStr: string): string {
  if (!isValidDateInput(dateStr)) return dateStr;
  const y = Number(DATE_INPUT_RE.exec(dateStr)?.[1]);
  if (!Number.isFinite(y)) return dateStr;
  return yearBoundsForCalendarYear(y + 1).max;
}

export function daysInMonth(year: number, month1to12: number): number {
  return new Date(year, month1to12, 0).getDate();
}

/** Returns "Just now", "5m ago", "2h ago", "3d ago" for a recent timestamp. */
export function formatRelativeTime(isoString: string): string {
  const then = new Date(isoString).getTime();
  if (Number.isNaN(then)) return '';
  const diffMs = Date.now() - then;
  const diffSec = Math.floor(diffMs / 1000);
  if (diffSec < 30) return 'Just now';
  if (diffSec < 60) return `${diffSec}s ago`;
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `${diffMin}m ago`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `${diffHr}h ago`;
  const diffDay = Math.floor(diffHr / 24);
  if (diffDay < 7) return `${diffDay}d ago`;
  return new Date(isoString).toLocaleDateString();
}
