import { useCallback, useEffect, useMemo, useState } from 'react';

import {
  clampDateInput,
  compareDateInputs,
  daysInMonth,
  isValidDateInput,
} from '@/lib/dates';

const MONTH_NAMES = [
  'Jan',
  'Feb',
  'Mar',
  'Apr',
  'May',
  'Jun',
  'Jul',
  'Aug',
  'Sep',
  'Oct',
  'Nov',
  'Dec',
] as const;

const selectBaseClass =
  'min-w-0 flex-1 rounded-md border border-border bg-bg-input px-2 py-2.5 text-sm text-text-primary transition-colors focus:border-navy-light focus:outline-none focus:ring-2 focus:ring-navy/15';

export interface WorkLogTriDatePickerProps {
  ariaLabelPrefix: string;
  value: string;
  onChange: (nextValue: string) => void;
  onBlur?: () => void;
  disabled?: boolean;
  /** Minimum selectable calendar date (YYYY-MM-DD), inclusive */
  minSelectable: string;
  /** Maximum selectable calendar date (YYYY-MM-DD), inclusive */
  maxSelectable: string;
  /**
   * Fallback when bounds are invalid, and coarse anchor for initializing local state when the
   * value is blank. Year dropdown rows are derived from `minSelectable` / `maxSelectable` when valid.
   */
  referenceYear: number;
}

interface Ymd {
  year: number;
  month: number;
  day: number;
}

function parseYmd(s: string): Ymd | null {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s);
  if (!m) return null;
  const year = Number(m[1]);
  const month = Number(m[2]);
  const day = Number(m[3]);
  if (!isValidDateInput(s)) return null;
  return { year, month, day };
}

function toYmdString(p: Ymd): string {
  const mo = String(p.month).padStart(2, '0');
  const d = String(p.day).padStart(2, '0');
  return `${p.year}-${mo}-${d}`;
}

function boundsValid(minSelectable: string, maxSelectable: string): boolean {
  const min = parseYmd(minSelectable);
  const max = parseYmd(maxSelectable);
  return Boolean(min && max && compareDateInputs(minSelectable, maxSelectable) <= 0);
}

export function WorkLogTriDatePicker({
  ariaLabelPrefix,
  value,
  onChange,
  onBlur,
  disabled,
  minSelectable,
  maxSelectable,
  referenceYear,
}: WorkLogTriDatePickerProps) {
  const minP = parseYmd(minSelectable);
  const maxP = parseYmd(maxSelectable);
  const validBounds = boundsValid(minSelectable, maxSelectable);

  const [year, setYear] = useState<number>(() => {
    const mi = parseYmd(minSelectable);
    const v = parseYmd(value);
    if (!mi || !validBounds) return referenceYear;
    if (!v) return mi.year;
    const c = parseYmd(clampDateInput(value, minSelectable, maxSelectable));
    return c?.year ?? mi.year;
  });
  const [month, setMonth] = useState<number>(() => {
    const mi = parseYmd(minSelectable);
    const v = parseYmd(value);
    if (!mi || !validBounds) return 1;
    if (!v) return mi.month;
    const c = parseYmd(clampDateInput(value, minSelectable, maxSelectable));
    return c?.month ?? mi.month;
  });
  const [day, setDay] = useState<number>(() => {
    const mi = parseYmd(minSelectable);
    const v = parseYmd(value);
    if (!mi || !validBounds) return 1;
    if (!v) return mi.day;
    const c = parseYmd(clampDateInput(value, minSelectable, maxSelectable));
    return c?.day ?? mi.day;
  });

  const yearOptions = useMemo(() => {
    const lo = parseYmd(minSelectable);
    const hi = parseYmd(maxSelectable);
    if (!lo || !hi) return [referenceYear - 1, referenceYear, referenceYear + 1];
    const a = Math.min(lo.year, hi.year);
    const b = Math.max(lo.year, hi.year);
    const out: number[] = [];
    for (let y = a - 1; y <= b + 1; y++) out.push(y);
    return out;
  }, [minSelectable, maxSelectable, referenceYear]);

  const yearFallback = parseYmd(minSelectable)?.year ?? referenceYear;

  const allowedYears = useMemo(() => {
    const lo = parseYmd(minSelectable);
    const hi = parseYmd(maxSelectable);
    const ys = new Set<number>();
    if (!lo || !hi) return ys;
    for (let y = lo.year; y <= hi.year; y++) ys.add(y);
    return ys;
  }, [minSelectable, maxSelectable]);

  const emitComposite = useCallback(
    (y: number, m: number, d: number): void => {
      if (!boundsValid(minSelectable, maxSelectable)) return;
      const tentative = toYmdString({ year: y, month: m, day: d });
      if (!isValidDateInput(tentative)) return;
      const clamped = clampDateInput(tentative, minSelectable, maxSelectable);
      const parsed = parseYmd(clamped);
      if (!parsed) return;
      setYear(parsed.year);
      setMonth(parsed.month);
      setDay(parsed.day);
      if (clamped !== value) onChange(clamped);
    },
    [minSelectable, maxSelectable, value, onChange],
  );

  useEffect(() => {
    if (!boundsValid(minSelectable, maxSelectable) || !value) return;
    if (!isValidDateInput(value)) return;
    const clamped = clampDateInput(value, minSelectable, maxSelectable);
    const p = parseYmd(clamped);
    if (!p) return;
    setYear(p.year);
    setMonth(p.month);
    setDay(p.day);
    if (clamped !== value) onChange(clamped);
  }, [value, minSelectable, maxSelectable, onChange]);

  const monthOptionsDisabled = useCallback(
    (m: number, ySel: number): boolean => {
      if (!validBounds || disabled) return true;
      if (!allowedYears.has(ySel)) return true;
      const dim = daysInMonth(ySel, m);
      for (let d = 1; d <= dim; d++) {
        const cand = toYmdString({ year: ySel, month: m, day: d });
        if (
          isValidDateInput(cand) &&
          compareDateInputs(cand, minSelectable) >= 0 &&
          compareDateInputs(cand, maxSelectable) <= 0
        ) {
          return false;
        }
      }
      return true;
    },
    [validBounds, disabled, allowedYears, minSelectable, maxSelectable],
  );

  const dayOptionsDisabled = useCallback(
    (d: number, ySel: number, mSel: number): boolean => {
      if (!validBounds || disabled) return true;
      const cand = toYmdString({ year: ySel, month: mSel, day: d });
      if (!isValidDateInput(cand)) return true;
      return compareDateInputs(cand, minSelectable) < 0 || compareDateInputs(cand, maxSelectable) > 0;
    },
    [validBounds, minSelectable, maxSelectable, disabled],
  );

  const dimCurrent = daysInMonth(year, month);

  if (!validBounds || !minP || !maxP) {
    return (
      <div className="rounded border border-border bg-bg-card px-3 py-2 text-sm text-text-secondary">
        Invalid date range
      </div>
    );
  }

  const onYearPick = (raw: string): void => {
    const y = Number(raw);
    if (Number.isNaN(y)) return;
    const dim = daysInMonth(y, month);
    const nextDay = Math.min(day, dim);
    emitComposite(y, month, nextDay);
  };

  const onMonthPick = (raw: string): void => {
    const m = Number(raw);
    if (!m || Number.isNaN(m)) return;
    const dim = daysInMonth(year, m);
    const nextDay = Math.min(day, dim);
    emitComposite(year, m, nextDay);
  };

  const onDayPick = (raw: string): void => {
    const d = Number(raw);
    if (!d || Number.isNaN(d)) return;
    emitComposite(year, month, d);
  };

  return (
    <div className="flex flex-wrap gap-2" role="group" aria-label={ariaLabelPrefix}>
      <div className="flex min-w-[5.5rem] flex-col gap-1">
        <span className="text-xs font-medium text-text-secondary">Year</span>
        <select
          value={allowedYears.has(year) ? year : yearFallback}
          disabled={disabled}
          aria-label={`${ariaLabelPrefix}, year`}
          onBlur={onBlur}
          className={`${selectBaseClass} disabled:cursor-not-allowed disabled:opacity-50`}
          onChange={(e) => onYearPick(e.target.value)}
        >
          {yearOptions.map((y) => (
            <option key={y} value={y} disabled={disabled || !allowedYears.has(y)}>
              {y}
            </option>
          ))}
        </select>
      </div>
      <div className="flex min-w-[6rem] flex-1 flex-col gap-1">
        <span className="text-xs font-medium text-text-secondary">Month</span>
        <select
          value={month}
          disabled={disabled}
          aria-label={`${ariaLabelPrefix}, month`}
          onBlur={onBlur}
          className={`${selectBaseClass} disabled:cursor-not-allowed disabled:opacity-50`}
          onChange={(e) => onMonthPick(e.target.value)}
        >
          {MONTH_NAMES.map((name, idx) => {
            const m = idx + 1;
            const dis = disabled || monthOptionsDisabled(m, year);
            return (
              <option key={m} value={m} disabled={dis}>
                {name}
              </option>
            );
          })}
        </select>
      </div>
      <div className="flex min-w-[4.75rem] flex-1 flex-col gap-1">
        <span className="text-xs font-medium text-text-secondary">Day</span>
        <select
          value={Math.min(day, dimCurrent)}
          disabled={disabled}
          aria-label={`${ariaLabelPrefix}, day`}
          onBlur={onBlur}
          className={`${selectBaseClass} disabled:cursor-not-allowed disabled:opacity-50`}
          onChange={(e) => onDayPick(e.target.value)}
        >
          {Array.from({ length: dimCurrent }, (_, i) => i + 1).map((d) => {
            const dis = disabled || dayOptionsDisabled(d, year, month);
            return (
              <option key={d} value={d} disabled={dis}>
                {d}
              </option>
            );
          })}
        </select>
      </div>
    </div>
  );
}