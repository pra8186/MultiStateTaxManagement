import type { CSSProperties, ReactNode } from 'react';

interface KpiCardProps {
  label: string;
  value: ReactNode;
  hint?: string;
  icon?: ReactNode;
  /** Optional hex color for a thin top accent strip — used to draw the eye to key cards. */
  accent?: string;
}

export function KpiCard({ label, value, hint, icon, accent }: KpiCardProps) {
  const accentStyle: CSSProperties | undefined = accent
    ? { borderTop: `2px solid ${accent}` }
    : undefined;

  return (
    <div
      style={accentStyle}
      className="flex flex-col gap-1.5 rounded border border-border bg-bg-card p-6 shadow-sm transition-all duration-200 hover:-translate-y-0.5 hover:border-border-light hover:bg-bg-card-hover hover:shadow-lg"
    >
      <div className="flex items-center gap-2">
        {icon ? <span className="text-text-muted">{icon}</span> : null}
        <span className="text-xs font-medium uppercase tracking-wider text-text-muted">
          {label}
        </span>
      </div>
      <span className="text-2xl font-semibold leading-tight text-text-primary">{value}</span>
      {hint ? <span className="text-xs text-text-secondary">{hint}</span> : null}
    </div>
  );
}
