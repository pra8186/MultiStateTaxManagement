import { useEffect, useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';

import { getMe } from '@/api/authApi';
import { sessionValidationMessage } from '@/features/workLog/authSessionMessages';
import { useAuth } from '@/providers/AuthContext';

export function WorkLogLanding() {
  const { user, isLoading: authLoading } = useAuth();
  const navigate = useNavigate();
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    if (authLoading || !user) {
      return;
    }

    const signedInUserId = user.userId;
    let cancelled = false;

    async function run(): Promise<void> {
      try {
        await getMe();
        if (cancelled) {
          return;
        }
        navigate(`/work-day-entry/${signedInUserId}`, { replace: true });
      } catch (e: unknown) {
        if (!cancelled) {
          setErrorMessage(sessionValidationMessage(e));
        }
      }
    }

    void run();

    return () => {
      cancelled = true;
    };
  }, [authLoading, user, navigate]);

  if (authLoading) {
    return (
      <div className="flex min-h-[60vh] items-center justify-center p-6">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-accent-light border-t-transparent" />
      </div>
    );
  }

  if (!user) {
    return <Navigate to="/login" replace />;
  }

  if (errorMessage) {
    return (
      <div className="flex min-h-[60vh] items-center justify-center p-6">
        <div className="max-w-md rounded border border-border bg-bg-card p-8 text-center">
          <h1 className="text-xl font-semibold text-text-primary">Cannot open work log</h1>
          <p className="mt-3 text-sm text-text-secondary">{errorMessage}</p>
          <Link
            className="mt-6 inline-block text-sm font-medium text-accent-light underline underline-offset-2"
            to="/login"
            replace
          >
            Sign in
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="flex min-h-[60vh] items-center justify-center p-6">
      <div className="max-w-md rounded border border-border bg-bg-card p-8 text-center">
        <h1 className="text-xl font-semibold text-text-primary">Opening work log…</h1>
        <p className="mt-2 text-sm text-text-secondary">Verifying your session.</p>
      </div>
    </div>
  );
}
