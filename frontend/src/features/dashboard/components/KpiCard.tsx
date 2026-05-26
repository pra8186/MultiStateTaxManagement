import type { ReactNode } from 'react';

export type KpiCardVariant = 'default' | 'accent' | 'success';

interface KpiCardProps {
  label: string;
  value: ReactNode;
  hint?: string;
  icon?: ReactNode;
  variant?: KpiCardVariant;
}

function valueDisplayClass(value: ReactNode): string {
  const text =
    typeof value === 'string' || typeof value === 'number' ? String(value) : '';
  const len = text.length;
  if (len <= 4) return 'text-2xl sm:text-3xl';
  if (len <= 8) return 'text-xl sm:text-2xl';
  if (len <= 12) return 'text-lg sm:text-xl';
  return 'text-base sm:text-lg';
}

const VARIANT_TOP_BORDER: Record<KpiCardVariant, string> = {
  default: 'border-t-navy/25',
  accent: 'border-t-accent',
  success: 'border-t-green',
};

export function KpiCard({ label, value, hint, icon, variant = 'default' }: KpiCardProps) {
  return (
    <div
      className={`surface-card flex min-h-[7.5rem] min-w-0 flex-col gap-2 border-t-[3px] p-5 sm:p-6 ${VARIANT_TOP_BORDER[variant]}`}
    >
      <div className="flex items-start justify-between gap-2">
        <span className="text-[11px] font-bold uppercase tracking-wider text-text-muted">
          {label}
        </span>
        {icon ? (
          <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-md bg-bg-elevated text-navy">
            {icon}
          </span>
        ) : null}
      </div>
      <span
        className={`min-w-0 break-words font-bold leading-tight text-navy tabular-nums ${valueDisplayClass(value)}`}
      >
        {value}
      </span>
      {hint ? (
        <span className="truncate text-xs font-medium text-text-secondary" title={hint}>
          {hint}
        </span>
      ) : null}
    </div>
  );
}
