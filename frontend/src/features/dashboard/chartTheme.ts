// Recharts consumes raw color strings (fill/stroke), not Tailwind classes.
// Mirror the semantic tokens defined in tailwind.config.ts. Update both together.
export const CHART_COLORS = {
  accent: '#d0271d',
  accentLight: '#e63946',
  green: '#0d7a52',
  yellow: '#b45309',
  red: '#c41e3a',
  blue: '#2563eb',
  purple: '#5b4b9a',
  navy: '#00205b',
  textPrimary: '#1a2b4a',
  textSecondary: '#475569',
  textMuted: '#64748b',
  border: '#d7dee8',
  borderLight: '#e2e8f0',
  bgCard: '#ffffff',
  bgInput: '#f8fafc',
} as const;

export const CHART_PALETTE: readonly string[] = [
  CHART_COLORS.navy,
  CHART_COLORS.accent,
  CHART_COLORS.blue,
  CHART_COLORS.green,
  CHART_COLORS.purple,
  CHART_COLORS.yellow,
];

export const CHART_TOOLTIP_CONTENT_STYLE = {
  backgroundColor: CHART_COLORS.bgCard,
  border: `1px solid ${CHART_COLORS.border}`,
  borderRadius: 6,
  boxShadow: '0 4px 16px rgba(26, 43, 74, 0.12)',
  padding: '8px 12px',
  fontSize: 12,
  color: CHART_COLORS.textPrimary,
} as const;

export const CHART_TOOLTIP_LABEL_STYLE = {
  color: CHART_COLORS.navy,
  fontWeight: 600,
  marginBottom: 4,
} as const;

export const CHART_TOOLTIP_ITEM_STYLE = {
  color: CHART_COLORS.textPrimary,
} as const;

export const CHART_TOOLTIP_CURSOR_STYLE = {
  fill: CHART_COLORS.borderLight,
  fillOpacity: 0.6,
} as const;
