import { lazy, Suspense, useEffect, useState } from 'react';
import { Link, Navigate, useParams } from 'react-router-dom';

import { getMe } from '@/api/authApi';
import { LoadingSkeleton } from '@/features/dashboard/components/LoadingSkeleton';
import { sessionValidationMessage } from '@/features/workLog/authSessionMessages';
import { useAuth } from '@/providers/AuthContext';

const WorkLogEntryPage = lazy(() =>
  import('@/features/workLog/WorkLogEntryPage').then((m) => ({ default: m.WorkLogEntryPage })),
);

function isUuid(param: string): boolean {
  return /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(param.trim());
}

function normalizeId(id: string): string {
  return id.trim().toLowerCase();
}

type GateState =
  | { status: 'loading' }
  | { status: 'ready' }
  | { status: 'auth_error'; message: string }
  | { status: 'wrong_user' }
  | { status: 'needs_tax_profile' };

export function WorkLogEntryRoute() {
  const { userId: userIdParam } = useParams<{ userId: string }>();
  const { user: contextUser, isLoading: authLoading } = useAuth();
  const [gate, setGate] = useState<GateState>({ status: 'loading' });

  useEffect(() => {
    if (authLoading) {
      return;
    }

    const raw = userIdParam?.trim() ?? '';
    if (!isUuid(raw)) {
      setGate({ status: 'wrong_user' });
      return;
    }

    let cancelled = false;

    async function run(): Promise<void> {
      try {
        const me = await getMe();
        if (cancelled) {
          return;
        }

        const paramNorm = normalizeId(raw);
        const fromContext =
          contextUser?.userId !== undefined ? normalizeId(contextUser.userId) : null;
        const fromJwt = normalizeId(me.userId);

        if (paramNorm === fromJwt || (fromContext !== null && paramNorm === fromContext)) {
          if (!me.hasTaxProfile) {
            setGate({ status: 'needs_tax_profile' });
            return;
          }
          setGate({ status: 'ready' });
          return;
        }

        setGate({ status: 'wrong_user' });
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
  }, [authLoading, userIdParam, contextUser?.userId]);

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

  if (gate.status === 'wrong_user') {
    return (
      <div className="flex min-h-[60vh] items-center justify-center p-6">
        <div className="max-w-md rounded border border-border bg-bg-card p-8 text-center">
          <h1 className="text-xl font-semibold text-text-primary">Wrong work log link</h1>
          <p className="mt-3 text-sm text-text-secondary">
            This URL does not match your signed-in account. Open work day entry from the menu or use
            your own link.
          </p>
          <Link
            className="mt-6 inline-block text-sm font-medium text-accent-light underline underline-offset-2"
            to="/work-day-entry"
            replace
          >
            Go to work day entry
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
      <WorkLogEntryPage />
    </Suspense>
  );
}
