import { Outlet, useLocation } from 'react-router-dom';
import { SideNav } from '@/components/SideNav';
import { ProfileMenu } from '@/components/ProfileMenu';
import { NotificationBell } from '@/components/NotificationBell';
import { AppFooter } from '@/components/AppFooter';
import { NotificationsProvider } from '@/providers/NotificationsContext';

const ROUTE_TITLES: Record<string, string> = {
  '/dashboard': 'Tax Dashboard',
  '/tax-profile': 'Tax Profile',
  '/work-day-entry': 'Work Day Entry',
  '/reports': 'Reports',
  '/notifications': 'Notifications',
};

function resolvePageTitle(pathname: string): string {
  if (pathname.startsWith('/dashboard')) return ROUTE_TITLES['/dashboard'];
  if (pathname.startsWith('/work-day-entry')) return ROUTE_TITLES['/work-day-entry'];
  const exact = ROUTE_TITLES[pathname];
  return exact ?? 'StateTrack';
}

export function AppShell() {
  const { pathname } = useLocation();
  const pageTitle = resolvePageTitle(pathname);

  return (
    <NotificationsProvider>
      <div className="flex min-h-screen bg-bg-body text-text-primary">
        <SideNav />
        <div className="flex min-h-screen flex-1 flex-col overflow-x-hidden">
          <header className="sticky top-0 z-10 flex h-[4.25rem] shrink-0 items-center justify-between gap-4 border-b border-border bg-bg-header px-6 shadow-header">
            <div className="min-w-0 pl-12 md:pl-0">
              <p className="truncate text-lg font-bold tracking-tight text-navy">{pageTitle}</p>
              <p className="truncate text-xs font-medium text-text-muted">
                State residency &amp; tax overview
              </p>
            </div>
            <div className="flex items-center gap-3">
              <NotificationBell />
              <ProfileMenu />
            </div>
          </header>
          <main className="flex flex-1 flex-col bg-bg-body">
            <Outlet />
          </main>
          <AppFooter />
        </div>
      </div>
    </NotificationsProvider>
  );
}
