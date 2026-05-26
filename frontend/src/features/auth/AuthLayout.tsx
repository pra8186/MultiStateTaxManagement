import type { ReactNode } from 'react';

interface AuthLayoutProps {
  title: string;
  subtitle?: string;
  children: ReactNode;
}

export function AuthLayout({ title, subtitle, children }: AuthLayoutProps) {
  return (
    <div className="flex min-h-screen bg-gradient-auth">
      <div className="hidden w-[42%] flex-col justify-between bg-navy p-10 text-on-dark lg:flex">
        <div>
          <p className="text-2xl font-bold tracking-tight">StateTrack</p>
          <p className="mt-1 text-sm text-on-dark-muted">Tax &amp; residency platform</p>
        </div>
        <p className="max-w-sm text-sm leading-relaxed text-on-dark-muted">
          Manage multi-state work days, filing obligations, and tax insights in one secure workspace.
        </p>
      </div>
      <div className="flex flex-1 items-center justify-center p-6 sm:p-10">
        <div className="page-enter w-full max-w-md">
          <div className="surface-card p-8 sm:p-10">
            <div className="mb-6 border-b-4 border-accent pb-4">
              <p className="text-xs font-bold uppercase tracking-widest text-navy-light lg:hidden">
                StateTrack
              </p>
              <h1 className="mt-1 text-2xl font-bold text-navy">{title}</h1>
              {subtitle ? <p className="mt-2 text-sm text-text-secondary">{subtitle}</p> : null}
            </div>
            {children}
          </div>
        </div>
      </div>
    </div>
  );
}
