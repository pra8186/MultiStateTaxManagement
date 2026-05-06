import { lazy, Suspense } from 'react';
import { createBrowserRouter, Navigate } from 'react-router-dom';

import { RootLayout } from '@/layouts/RootLayout';
import { AppShell } from '@/layouts/AppShell';
import { UserProvider } from '@/providers/UserContext';
import { ProtectedRoute } from '@/components/ProtectedRoute';
import { LoadingSkeleton } from '@/features/dashboard/components/LoadingSkeleton';
import { ComingSoonPage } from '@/features/comingSoon/ComingSoonPage';
import { DashboardLanding } from '@/features/dashboard/DashboardLanding';
import { LoginPage } from '@/pages/LoginPage';
import { SignupPage } from '@/features/auth/pages/SignupPage';
import { TaxProfilePage } from '@/features/taxProfile/pages/TaxProfilePage';
import { ForgotPasswordPage } from '@/features/auth/pages/ForgotPasswordPage';
import { ResetPasswordPage } from '@/features/auth/pages/ResetPasswordPage';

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

export const router = createBrowserRouter([
  {
    element: <RootLayout />,
    children: [
      { path: '/signup', element: <SignupPage /> },
      { path: '/login', element: <LoginPage /> },
      { path: '/forgot-password', element: <ForgotPasswordPage /> },
      { path: '/reset-password', element: <ResetPasswordPage /> },
      {
        path: '/',
        element: (
          <ProtectedRoute>
            <AppShell />
          </ProtectedRoute>
        ),
        children: [
          { index: true, element: <Navigate to="/dashboard" replace /> },
          { path: 'dashboard', element: <DashboardLanding /> },
          { path: 'dashboard/:profileId', element: dashboardRouteElement },
          { path: 'tax-profile', element: <TaxProfilePage /> },
          { path: 'work-day-entry', element: <ComingSoonPage feature="Work Day Entry" /> },
          { path: 'reports', element: <ComingSoonPage feature="Reports" /> },
          { path: 'alerts', element: <ComingSoonPage feature="Alerts & Notifications" /> },
        ],
      },
    ],
  },
]);