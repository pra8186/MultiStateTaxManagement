import type { ReactNode } from 'react';

interface ChartCardProps {
  title: string;
  description?: string;
  icon?: ReactNode;
  children: ReactNode;
}

export function ChartCard({ title, description, icon, children }: ChartCardProps) {
  return (
    <div className="surface-card-interactive flex h-full flex-col p-5 sm:p-6">
      <div className="mb-4 flex items-start gap-3">
        {icon ? (
          <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-bg-elevated text-text-secondary">
            {icon}
          </span>
        ) : null}
        <div>
          <h3 className="text-sm font-semibold text-text-primary">{title}</h3>
          {description ? <p className="mt-0.5 text-xs text-text-secondary">{description}</p> : null}
        </div>
      </div>
      <div className="min-h-[260px] flex-1">{children}</div>
    </div>
  );
}
