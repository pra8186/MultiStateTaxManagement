import type { ReactNode } from 'react';

interface AuthFormFieldProps {
  id: string;
  label: ReactNode;
  error?: string;
  hint?: string;
  children: ReactNode;
  className?: string;
}

export function AuthFormField({ id, label, error, hint, children, className = '' }: AuthFormFieldProps) {
  return (
    <div className={`auth-field w-full ${className}`}>
      <label htmlFor={id} className="auth-label">
        {label}
      </label>
      {children}
      {hint ? <p className="auth-hint">{hint}</p> : null}
      {error ? (
        <p className="auth-error" role="alert">
          {error}
        </p>
      ) : null}
    </div>
  );
}

interface AuthFormSectionProps {
  title: string;
  description?: string;
  children: ReactNode;
  variant?: 'default' | 'highlight';
}

export function AuthFormSection({
  title,
  description,
  children,
  variant = 'default',
}: AuthFormSectionProps) {
  return (
    <section
      className={
        variant === 'highlight'
          ? 'auth-section auth-section-highlight w-full'
          : 'auth-section w-full'
      }
    >
      <h2 className="auth-section-title">{title}</h2>
      {description ? <p className="auth-prose">{description}</p> : null}
      <div className="auth-section-fields">{children}</div>
    </section>
  );
}

interface AuthFormBodyProps {
  children: ReactNode;
}

export function AuthFormBody({ children }: AuthFormBodyProps) {
  return <div className="auth-form w-full">{children}</div>;
}
