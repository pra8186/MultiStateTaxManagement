// Single source of truth for per-state colors across every dashboard visual
// (income donut, days-worked bars, state-details table dot). Keeps the look
// consistent: a given state code always renders in the same hue.
import { CHART_COLORS } from './chartTheme';

export const STATE_COLOR_MAP: Readonly<Record<string, string>> = {
  CA: CHART_COLORS.accentLight,
  NY: CHART_COLORS.green,
  TX: CHART_COLORS.yellow,
  NJ: CHART_COLORS.blue,
  PA: CHART_COLORS.purple,
  FL: '#f43f5e',
  MA: '#06b6d4',
  CT: '#14b8a6',
};

const FALLBACK_PALETTE: readonly string[] = [
  '#f43f5e',
  '#06b6d4',
  '#14b8a6',
  '#f97316',
  '#a3e635',
  '#e879f9',
];

export function colorForState(stateCode: string, fallbackIndex = 0): string {
  return (
    STATE_COLOR_MAP[stateCode] ??
    FALLBACK_PALETTE[((fallbackIndex % FALLBACK_PALETTE.length) + FALLBACK_PALETTE.length) % FALLBACK_PALETTE.length]
  );
}
