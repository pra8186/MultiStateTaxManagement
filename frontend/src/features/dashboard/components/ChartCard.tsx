import type { ReactNode } from 'react';

interface ChartCardProps {
  title: string;
  description?: string;
  icon?: ReactNode;
  children: ReactNode;
}

export function ChartCard({ title, description, icon, children }: ChartCardProps) {
  return (
    <div className="flex h-full flex-col rounded border border-border bg-bg-card p-6 shadow-sm transition-all duration-200 hover:-translate-y-0.5 hover:border-border-light hover:shadow-lg">
      <div className="mb-4 flex items-start gap-2">
        {icon ? <span className="mt-0.5 text-text-secondary">{icon}</span> : null}
        <div>
          <h3 className="text-sm font-semibold text-text-primary">{title}</h3>
          {description ? <p className="text-xs text-text-secondary">{description}</p> : null}
        </div>
      </div>
      <div className="min-h-[260px] flex-1">{children}</div>
    </div>
  );
}
