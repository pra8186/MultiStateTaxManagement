import { Outlet } from 'react-router-dom';
import { GlobalLoadingOverlay } from '@/components/GlobalLoadingOverlay';
import { AuthProvider } from '@/providers/AuthContext';

export function RootLayout() {
  return (
    <AuthProvider>
      <GlobalLoadingOverlay />
      <Outlet />
    </AuthProvider>
  );
}
