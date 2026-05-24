import { lazy, Suspense, useEffect, useState } from 'react';
import axios from 'axios';
import { Link, Navigate } from 'react-router-dom';

import { getLatestTaxProfile } from '@/api/taxProfileApi';
import { getMe } from '@/api/authApi';
import { getUserFacingApiErrorMessage } from '@/api/client';
import { LoadingSkeleton } from '@/features/dashboard/components/LoadingSkeleton';
import { sessionValidationMessage } from '@/features/workLog/authSessionMessages';
import { useAuth } from '@/providers/AuthContext';

const ReportsPage = lazy(() =>
  import('@/features/reports/pages/ReportsPage').then((m) => ({ default: m.ReportsPage })),
);

type GateState =
  | { status: 'loading' }
  | { status: 'ready' }
  | { status: 'auth_error'; message: string }
  | { status: 'needs_tax_profile' }
  | { status: 'load_error'; message: string };

export function ReportsRoute() {
  const { isLoading: authLoading } = useAuth();
  const [gate, setGate] = useState<GateState>({ status: 'loading' });

  useEffect(() => {
    if (authLoading) {
      return;
    }

    let cancelled = false;

    async function run(): Promise<void> {
      try {
        const me = await getMe();
        if (cancelled) {
          return;
        }

        if (!me.hasTaxProfile) {
          setGate({ status: 'needs_tax_profile' });
          return;
        }

        try {
          await getLatestTaxProfile();
          if (cancelled) {
            return;
          }
          setGate({ status: 'ready' });
        } catch (e: unknown) {
          if (cancelled) {
            return;
          }
          if (axios.isAxiosError(e) && e.response?.status === 404) {
            setGate({ status: 'needs_tax_profile' });
            return;
          }
          setGate({
            status: 'load_error',
            message: getUserFacingApiErrorMessage(
              e,
              'Unable to load your tax profile. Please try again.',
            ),
          });
        }
      } catch (e: unknown) {
        if (!cancelled) {
          setGate({ status: 'auth_error', message: sessionValidationMessage(e) });
        }
      }
    }

    void run();

    return () => {
      cancelled = true;
    };
  }, [authLoading]);

  if (authLoading || gate.status === 'loading') {
    return (
      <div className="p-6">
        <LoadingSkeleton />
      </div>
    );
  }

  if (gate.status === 'auth_error') {
    return (
      <div className="flex min-h-[60vh] items-center justify-center p-6">
        <div className="max-w-md rounded border border-border bg-bg-card p-8 text-center">
          <h1 className="text-xl font-semibold text-text-primary">Session not valid</h1>
          <p className="mt-3 text-sm text-text-secondary">{gate.message}</p>
          <Link
            className="link-brand mt-6 inline-block text-sm underline underline-offset-2"
            to="/login"
            replace
          >
            Sign in
          </Link>
        </div>
      </div>
    );
  }

  if (gate.status === 'load_error') {
    return (
      <div className="flex min-h-[60vh] items-center justify-center p-6">
        <div className="max-w-md rounded border border-border bg-bg-card p-8 text-center">
          <h1 className="text-xl font-semibold text-text-primary">Could not load reports</h1>
          <p className="mt-3 text-sm text-text-secondary">{gate.message}</p>
          <Link
            className="link-brand mt-6 inline-block text-sm underline underline-offset-2"
            to="/reports"
            replace
          >
            Try again
          </Link>
        </div>
      </div>
    );
  }

  if (gate.status === 'needs_tax_profile') {
    return <Navigate to="/tax-profile" replace />;
  }

  return (
    <Suspense
      fallback={
        <div className="p-6">
          <LoadingSkeleton />
        </div>
      }
    >
      <ReportsPage />
    </Suspense>
  );
}
