import { lazy, Suspense, useEffect, useState } from 'react';
import axios from 'axios';
import { Link, Navigate, useNavigate, useParams } from 'react-router-dom';

import { getLatestTaxProfile } from '@/api/taxProfileApi';
import { getApiErrorMessage } from '@/api/client';
import { getMe } from '@/api/authApi';
import { LoadingSkeleton } from '@/features/dashboard/components/LoadingSkeleton';
import { sessionValidationMessage } from '@/features/workLog/authSessionMessages';
import { UserProvider } from '@/providers/UserContext';
import { useAuth } from '@/providers/AuthContext';

const DashboardPage = lazy(() =>
  import('@/features/dashboard/DashboardPage').then((m) => ({ default: m.DashboardPage })),
);

function isUuid(param: string): boolean {
  return /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(param.trim());
}

function normalizeId(id: string): string {
  return id.trim().toLowerCase();
}

type GateState =
  | { status: 'loading' }
  | { status: 'ready'; profileTaxYear: number }
  | { status: 'auth_error'; message: string }
  | { status: 'wrong_access'; canonicalUserId: string }
  | { status: 'needs_tax_profile' }
  | { status: 'load_error'; message: string };

export function DashboardRoute() {
  const { userId: userIdParam } = useParams<{ userId: string }>();
  const navigate = useNavigate();
  const { user: contextUser, isLoading: authLoading } = useAuth();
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

        const raw = userIdParam?.trim() ?? '';
        if (!isUuid(raw)) {
          navigate(`/dashboard/${me.userId}`, { replace: true });
          return;
        }

        const paramNorm = normalizeId(raw);
        const fromContext =
          contextUser?.userId !== undefined ? normalizeId(contextUser.userId) : null;
        const fromJwt = normalizeId(me.userId);
        const pathMatchesSelf =
          paramNorm === fromJwt || (fromContext !== null && paramNorm === fromContext);

        if (!pathMatchesSelf) {
          setGate({ status: 'wrong_access', canonicalUserId: me.userId });
          return;
        }

        if (!me.hasTaxProfile) {
          setGate({ status: 'needs_tax_profile' });
          return;
        }

        try {
          const profile = await getLatestTaxProfile();
          if (cancelled) {
            return;
          }
          setGate({ status: 'ready', profileTaxYear: profile.taxYear });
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
            message:
              getApiErrorMessage(e) ?? 'Unable to load your tax profile. Please try again.',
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
  }, [authLoading, userIdParam, contextUser?.userId, navigate]);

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

  if (gate.status === 'wrong_access') {
    return (
      <div className="flex min-h-[60vh] items-center justify-center p-6">
        <div className="max-w-md rounded border border-border bg-bg-card p-8 text-center">
          <h1 className="text-xl font-semibold text-text-primary">
            Not allowed to access this resource
          </h1>
          <p className="mt-3 text-sm text-text-secondary">
            This dashboard URL does not match your signed-in account.
          </p>
          <Link
            className="mt-6 inline-block text-sm font-medium text-accent-light underline underline-offset-2"
            to={`/dashboard/${gate.canonicalUserId}`}
            replace
          >
            Open your dashboard
          </Link>
        </div>
      </div>
    );
  }

  if (gate.status === 'load_error') {
    return (
      <div className="flex min-h-[60vh] items-center justify-center p-6">
        <div className="max-w-md rounded border border-border bg-bg-card p-8 text-center">
          <h1 className="text-xl font-semibold text-text-primary">Could not load dashboard</h1>
          <p className="mt-3 text-sm text-text-secondary">{gate.message}</p>
          <Link
            className="mt-6 inline-block text-sm font-medium text-accent-light underline underline-offset-2"
            to="/dashboard"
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
    <UserProvider>
      <Suspense
        fallback={
          <div className="p-6">
            <LoadingSkeleton />
          </div>
        }
      >
        <DashboardPage profileTaxYear={gate.profileTaxYear} />
      </Suspense>
    </UserProvider>
  );
}
