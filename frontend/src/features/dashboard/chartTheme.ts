// Recharts consumes raw color strings (fill/stroke), not Tailwind classes.
// Mirror the semantic tokens defined in tailwind.config.ts so chart colors stay
// in sync with the rest of the dark theme. Update both files together.
export const CHART_COLORS = {
  accent: '#6366f1',
  accentLight: '#818cf8',
  green: '#22c55e',
  yellow: '#eab308',
  red: '#ef4444',
  blue: '#3b82f6',
  purple: '#a855f7',
  textPrimary: '#e8eaf0',
  textSecondary: '#9498a8',
  textMuted: '#6b6f82',
  border: '#2a2d3a',
  borderLight: '#333649',
  bgCard: '#1a1d28',
  bgInput: '#141620',
} as const;

export const CHART_PALETTE: readonly string[] = [
  CHART_COLORS.accentLight,
  CHART_COLORS.green,
  CHART_COLORS.yellow,
  CHART_COLORS.blue,
  CHART_COLORS.purple,
  CHART_COLORS.red,
];

// Shared tooltip styling. Recharts splits tooltip styling across three props:
//   contentStyle — the outer box (background, border, padding)
//   labelStyle   — the header line (e.g. category name)
//   itemStyle    — each data row (e.g. "Federal: $61,157")
// All three are needed; otherwise text falls back to defaults that are
// nearly invisible on the dark bgCard.
export const CHART_TOOLTIP_CONTENT_STYLE = {
  backgroundColor: CHART_COLORS.bgInput,
  border: `1px solid ${CHART_COLORS.borderLight}`,
  borderRadius: 8,
  boxShadow: '0 8px 24px rgba(0, 0, 0, 0.4)',
  padding: '8px 12px',
  fontSize: 12,
  color: CHART_COLORS.textPrimary,
} as const;

export const CHART_TOOLTIP_LABEL_STYLE = {
  color: CHART_COLORS.textPrimary,
  fontWeight: 600,
  marginBottom: 4,
} as const;

export const CHART_TOOLTIP_ITEM_STYLE = {
  color: CHART_COLORS.textPrimary,
} as const;

export const CHART_TOOLTIP_CURSOR_STYLE = {
  fill: CHART_COLORS.borderLight,
  fillOpacity: 0.25,
} as const;
