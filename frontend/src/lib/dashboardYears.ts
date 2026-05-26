/** Calendar year anchor for dashboard tax-year selector (current ± 1). */
export function getCalendarYearAnchor(referenceDate: Date = new Date()): number {
  return referenceDate.getFullYear();
}

export function getDefaultDashboardYearOptions(priorYearHasEntries: boolean, referenceDate?: Date): number[] {
  const current = getCalendarYearAnchor(referenceDate);
  const years = new Set<number>([current, current + 1]);
  if (priorYearHasEntries) {
    years.add(current - 1);
  }
  return Array.from(years).sort((a, b) => a - b);
}

export function mergeDashboardYearOptions(
  priorYearHasEntries: boolean,
  ...extraYears: (number | undefined)[]
): readonly number[] {
  const base = getDefaultDashboardYearOptions(priorYearHasEntries);
  const set = new Set<number>(base);
  for (const y of extraYears) {
    if (y !== undefined) {
      set.add(y);
    }
  }
  return Array.from(set).sort((a, b) => a - b);
}
