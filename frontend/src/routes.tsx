import { lazy, Suspense } from 'react';
import { createBrowserRouter, Navigate } from 'react-router-dom';

import { AppShell } from '@/layouts/AppShell';
import { UserProvider } from '@/providers/UserContext';
import { LoadingSkeleton } from '@/features/dashboard/components/LoadingSkeleton';
import { ComingSoonPage } from '@/features/comingSoon/ComingSoonPage';
import { DashboardLanding } from '@/features/dashboard/DashboardLanding';
import { SignupPage } from '@/features/auth/pages/SignupPage';

const DashboardPage = lazy(() =>
  import('@/features/dashboard/DashboardPage').then((m) => ({ default: m.DashboardPage })),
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
  // Public auth routes (no AppShell — no sidebar on these pages)
  { path: '/signup', element: <SignupPage /> },
  { path: '/login', element: <ComingSoonPage feature="Login" /> },

  {
    path: '/',
    element: <AppShell />,
    children: [
      { index: true, element: <Navigate to="/dashboard" replace /> },
      { path: 'dashboard', element: <DashboardLanding /> },
      { path: 'dashboard/:profileId', element: dashboardRouteElement },
      { path: 'work-day-entry', element: <ComingSoonPage feature="Work Day Entry" /> },
      { path: 'reports', element: <ComingSoonPage feature="Reports" /> },
      { path: 'alerts', element: <ComingSoonPage feature="Alerts & Notifications" /> },
    ],
  },
]);
