import { lazy, Suspense } from 'react';
import { createBrowserRouter, Navigate } from 'react-router-dom';

import { AppShell } from '@/layouts/AppShell';
import { UserProvider } from '@/providers/UserContext';
import { LoadingSkeleton } from '@/features/dashboard/components/LoadingSkeleton';
import { ComingSoonPage } from '@/features/comingSoon/ComingSoonPage';
import { DashboardLanding } from '@/features/dashboard/DashboardLanding';
import { WorkLogLanding } from '@/features/workLog/WorkLogLanding';

const DashboardPage = lazy(() =>
  import('@/features/dashboard/DashboardPage').then((m) => ({ default: m.DashboardPage })),
);

const WorkLogEntryPage = lazy(() =>
  import('@/features/workLog/WorkLogEntryPage').then((m) => ({ default: m.WorkLogEntryPage })),
);

const workLogEntryRouteElement = (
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

const dashboardRouteElement = (
  <UserProvider>
    <Suspense
      fallback={
        <div className="p-6">
          <LoadingSkeleton />
        </div>
      }
    >
      <DashboardPage />
    </Suspense>
  </UserProvider>
);

/**
 * Central route definitions.
 *
 * The shell layout (side navigation + main content area) wraps every page so
 * teammates only need to add their feature route under `children` — the nav
 * is provided automatically.
 */
export const router = createBrowserRouter([
  {
    path: '/',
    element: <AppShell />,
    children: [
      { index: true, element: <Navigate to="/dashboard" replace /> },
      { path: 'dashboard', element: <DashboardLanding /> },
      { path: 'dashboard/:userId', element: dashboardRouteElement },
      { path: 'work-day-entry', element: <WorkLogLanding /> },
      { path: 'work-day-entry/:userId', element: workLogEntryRouteElement },
      { path: 'reports', element: <ComingSoonPage feature="Reports" /> },
      { path: 'alerts', element: <ComingSoonPage feature="Alerts & Notifications" /> },
    ],
  },
]);
