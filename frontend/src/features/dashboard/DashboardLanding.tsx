import { useEffect, useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { Loader2 } from 'lucide-react';

import { getMe } from '@/api/authApi';
import { PageContainer } from '@/components/PageContainer';
import { sessionValidationMessage } from '@/features/workLog/authSessionMessages';
import { useAuth } from '@/providers/AuthContext';

export function DashboardLanding() {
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
        navigate(`/dashboard/${signedInUserId}`, { replace: true });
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
      <PageContainer className="flex min-h-[60vh] items-center justify-center">
        <Loader2 className="h-8 w-8 animate-spin text-navy" aria-label="Loading" />
      </PageContainer>
    );
  }

  if (!user) {
    return <Navigate to="/login" replace />;
  }

  if (errorMessage) {
    return (
      <PageContainer className="flex min-h-[60vh] items-center justify-center">
        <div className="surface-card max-w-md p-8 text-center">
          <h1 className="text-xl font-semibold text-text-primary">Cannot open dashboard</h1>
          <p className="mt-3 text-sm text-text-secondary">{errorMessage}</p>
          <Link
            className="link-brand mt-6 inline-block text-sm underline underline-offset-2"
            to="/login"
            replace
          >
            Sign in
          </Link>
        </div>
      </PageContainer>
    );
  }

  return (
    <PageContainer className="flex min-h-[60vh] items-center justify-center">
      <div className="surface-card max-w-md p-8 text-center">
        <Loader2 className="mx-auto mb-3 h-6 w-6 animate-spin text-navy" aria-hidden />
        <h1 className="text-xl font-semibold text-text-primary">Opening dashboard…</h1>
        <p className="mt-2 text-sm text-text-secondary">Verifying your session.</p>
      </div>
    </PageContainer>
  );
}
