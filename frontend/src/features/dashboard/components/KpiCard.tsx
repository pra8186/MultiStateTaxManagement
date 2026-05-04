import type { ReactNode } from 'react';

interface KpiCardProps {
  label: string;
  value: ReactNode;
  hint?: string;
}

export function KpiCard({ label, value, hint }: KpiCardProps) {
  return (
    <div className="flex flex-col gap-1 rounded border border-border bg-bg-card p-5 shadow-sm transition-colors hover:bg-bg-card-hover">
      <span className="text-xs font-medium uppercase tracking-wider text-text-muted">{label}</span>
      <span className="text-2xl font-semibold text-text-primary">{value}</span>
      {hint ? <span className="text-xs text-text-secondary">{hint}</span> : null}
    </div>
  );
}
