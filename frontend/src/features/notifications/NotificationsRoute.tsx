import { Navigate } from 'react-router-dom';

import { useAuth } from '@/providers/AuthContext';
import { LoadingSkeleton } from '@/features/dashboard/components/LoadingSkeleton';
import { NotificationsPage } from '@/features/notifications/pages/NotificationsPage';

export function NotificationsRoute() {
  const { user, isAuthenticated, isLoading } = useAuth();

  if (isLoading) {
    return (
      <div className="p-6">
        <LoadingSkeleton />
      </div>
    );
  }

  if (!isAuthenticated || !user) {
    return <Navigate to="/login" replace />;
  }

  if (!user.hasTaxProfile) {
    return <Navigate to="/tax-profile" replace />;
  }

  return <NotificationsPage />;
}