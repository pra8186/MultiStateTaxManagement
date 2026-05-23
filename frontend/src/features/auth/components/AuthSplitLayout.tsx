import type { ReactNode } from 'react';

import { AUTH_VARIANT_META } from '../authLayoutMeta';
import { AuthPageScenery, type AuthSceneryVariant } from './AuthPageScenery';

interface AuthSplitLayoutProps {
  variant: AuthSceneryVariant;
  title: string;
  subtitle?: string;
  children: ReactNode;
  footer?: ReactNode;
  wideForm?: boolean;
}

export function AuthSplitLayout({
  variant,
  title,
  subtitle,
  children,
  footer,
  wideForm = false,
}: AuthSplitLayoutProps) {
  const meta = AUTH_VARIANT_META[variant];

  return (
    <div className="auth-page-shell min-h-screen">
      <aside className="auth-page-marketing" aria-label="Page introduction">
        <AuthPageScenery variant={variant} />
      </aside>

      <main className="auth-page-form-column">
        <div
          className={`auth-form-inner page-enter ${wideForm ? 'auth-form-inner-wide' : ''}`}
        >
          <div className="surface-card flex w-full flex-col border-t-4 border-t-accent p-7 shadow-card-hover sm:p-9">
            <header className="mb-7 w-full border-b border-border pb-5 text-center">
              <p className="w-full text-xs font-bold uppercase tracking-widest text-navy-light">
                {meta.formLabel}
              </p>
              <h1 className="mt-1 w-full text-2xl font-bold text-navy sm:text-[1.65rem]">{title}</h1>
              {subtitle ? (
                <p className="auth-prose auth-prose-centered mt-2 text-sm">{subtitle}</p>
              ) : null}
            </header>

            <div className="w-full">{children}</div>

            {footer ? (
              <div className="mt-7 w-full border-t border-border pt-6 text-center">{footer}</div>
            ) : null}
          </div>
        </div>
      </main>
    </div>
  );
}
