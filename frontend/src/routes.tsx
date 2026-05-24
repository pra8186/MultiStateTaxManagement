import { lazy, Suspense } from 'react';
import { createBrowserRouter, Navigate } from 'react-router-dom';

import { RootLayout } from '@/layouts/RootLayout';
import { AppShell } from '@/layouts/AppShell';
import { ProtectedRoute } from '@/components/ProtectedRoute';
import { DebouncedButterflyFallback } from '@/components/DebouncedButterflyFallback';
import { ComingSoonPage } from '@/features/comingSoon/ComingSoonPage';
import { DashboardLanding } from '@/features/dashboard/DashboardLanding';
import { LoginPage } from '@/pages/LoginPage';
import { SignupPage } from '@/features/auth/pages/SignupPage';
import { TaxProfilePage } from '@/features/taxProfile/pages/TaxProfilePage';
import { UpdateTaxProfilePage } from '@/features/taxProfile/pages/UpdateTaxProfilePage';
import { ForgotPasswordPage } from '@/features/auth/pages/ForgotPasswordPage';
import { ResetPasswordPage } from '@/features/auth/pages/ResetPasswordPage';
import { CheckYourEmailPage } from '@/features/auth/pages/CheckYourEmailPage';
import { VerifyEmailPage } from '@/features/auth/pages/VerifyEmailPage';
import { WorkLogLanding } from '@/features/workLog/WorkLogLanding';

const DashboardRoute = lazy(() =>
  import('@/features/dashboard/DashboardRoute').then((m) => ({ default: m.DashboardRoute })),
);

const WorkLogEntryRoute = lazy(() =>
  import('@/features/workLog/WorkLogEntryRoute').then((m) => ({ default: m.WorkLogEntryRoute })),
);

const NotificationsRoute = lazy(() =>
  import('@/features/notifications/NotificationsRoute').then((m) => ({
    default: m.NotificationsRoute,
  })),
);

const workLogEntryRouteElement = (
  <Suspense fallback={<DebouncedButterflyFallback seed={2} />}>
    <WorkLogEntryRoute />
  </Suspense>
);

const notificationsRouteElement = (
  <Suspense fallback={<DebouncedButterflyFallback seed={3} />}>
    <NotificationsRoute />
  </Suspense>
);

const dashboardRouteElement = (
  <Suspense fallback={<DebouncedButterflyFallback seed={1} />}>
    <DashboardRoute />
  </Suspense>
);

export const router = createBrowserRouter([
  {
    element: <RootLayout />,
    children: [
      { path: '/signup', element: <SignupPage /> },
      { path: '/login', element: <LoginPage /> },
      { path: '/forgot-password', element: <ForgotPasswordPage /> },
      { path: '/reset-password', element: <ResetPasswordPage /> },
      { path: '/check-your-email', element: <CheckYourEmailPage /> },
      { path: '/verify-email', element: <VerifyEmailPage /> },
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
          { path: 'dashboard/:userId', element: dashboardRouteElement },
          { path: 'tax-profile', element: <TaxProfilePage /> },
          { path: 'tax-profile/update', element: <UpdateTaxProfilePage /> },
          { path: 'work-day-entry', element: <WorkLogLanding /> },
          { path: 'work-day-entry/:userId', element: workLogEntryRouteElement },
          { path: 'reports', element: <ComingSoonPage feature="Reports" /> },
          { path: 'notifications', element: notificationsRouteElement },
        ],
      },
    ],
  },
]);