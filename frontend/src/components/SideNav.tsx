import { useState, type ReactNode } from 'react';
import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard,
  CalendarDays,
  FileBarChart,
  Bell,
  Menu,
  X,
} from 'lucide-react';

import { useAuth } from '@/providers/AuthContext';
import { useNotifications } from '@/hooks/useNotifications';

interface NavItem {
  to: string;
  label: string;
  icon: ReactNode;
  matchPrefix?: boolean;
  requiresTaxProfile?: boolean;
}

const NAV_ITEMS: readonly NavItem[] = [
  {
    to: '/dashboard',
    label: 'Dashboard',
    icon: <LayoutDashboard className="h-4 w-4" aria-hidden />,
    matchPrefix: true,
    requiresTaxProfile: true,
  },
  {
    to: '/work-day-entry',
    label: 'Work Day Entry',
    icon: <CalendarDays className="h-4 w-4" aria-hidden />,
    requiresTaxProfile: true,
  },
  {
    to: '/reports',
    label: 'Reports',
    icon: <FileBarChart className="h-4 w-4" aria-hidden />,
    requiresTaxProfile: true,
  },
  {
    to: '/notifications',
    label: 'Notifications',
    icon: <Bell className="h-4 w-4" aria-hidden />,
    requiresTaxProfile: true,
  },
];

function linkClass(isActive: boolean): string {
  const base =
    'group flex items-center gap-3 rounded-md px-3 py-2.5 text-sm font-medium transition-colors duration-200';
  return isActive
    ? `${base} border-l-4 border-l-accent bg-white/12 pl-2.5 text-on-dark`
    : `${base} text-on-dark-muted hover:bg-white/8 hover:text-on-dark`;
}

function disabledLinkClass(): string {
  return 'group flex cursor-not-allowed items-center gap-3 rounded-md px-3 py-2.5 text-sm font-medium text-on-dark-muted/50';
}

export function SideNav() {
  const [mobileOpen, setMobileOpen] = useState(false);
  const { user } = useAuth();
  const { unreadCount } = useNotifications();
  const hasTaxProfile = user?.hasTaxProfile ?? false;

  return (
    <>
      <button
        type="button"
        onClick={() => setMobileOpen((o) => !o)}
        aria-label={mobileOpen ? 'Close navigation' : 'Open navigation'}
        aria-expanded={mobileOpen}
        className="fixed left-3 top-3 z-30 inline-flex h-10 w-10 items-center justify-center rounded-md border border-border bg-bg-card text-navy shadow-card md:hidden"
      >
        {mobileOpen ? <X className="h-5 w-5" aria-hidden /> : <Menu className="h-5 w-5" aria-hidden />}
      </button>

      {mobileOpen ? (
        <div
          className="fixed inset-0 z-10 bg-navy/40 md:hidden"
          onClick={() => setMobileOpen(false)}
          aria-hidden="true"
        />
      ) : null}

      <aside
        className={`fixed inset-y-0 left-0 z-20 flex w-[15.5rem] flex-col bg-gradient-navy shadow-nav transition-transform duration-300 ease-smooth md:static md:translate-x-0 ${
          mobileOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
        aria-label="Primary navigation"
      >
        <div className="border-b border-white/10 px-5 py-5">
          <span className="block text-xl font-bold tracking-tight text-on-dark">StateTrack</span>
          <span className="mt-0.5 block text-[11px] font-semibold uppercase tracking-[0.14em] text-on-dark-muted">
            Tax &amp; residency
          </span>
        </div>
        <nav className="flex flex-1 flex-col gap-0.5 px-3 py-4">
          {NAV_ITEMS.map((item) => {
            const isDisabled = item.requiresTaxProfile === true && !hasTaxProfile;
            const showUnreadDot = item.to === '/notifications' && unreadCount > 0;

            if (isDisabled) {
              return (
                <div
                  key={item.to}
                  className={disabledLinkClass()}
                  aria-disabled="true"
                  title="Complete your tax profile to access this"
                >
                  <span className="text-on-dark-muted/50">{item.icon}</span>
                  {item.label}
                </div>
              );
            }

            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={!item.matchPrefix}
                onClick={() => setMobileOpen(false)}
                className={({ isActive }) => linkClass(isActive)}
              >
                {({ isActive }) => (
                  <>
                    <span
                      className={
                        isActive
                          ? 'text-on-dark'
                          : 'text-on-dark-muted transition-colors group-hover:text-on-dark'
                      }
                    >
                      {item.icon}
                    </span>
                    <span className="flex-1">{item.label}</span>
                    {showUnreadDot ? (
                      <span
                        className="h-2 w-2 rounded-full bg-accent"
                        aria-label={`${unreadCount} unread`}
                      />
                    ) : null}
                  </>
                )}
              </NavLink>
            );
          })}
        </nav>
        <div className="border-t border-white/10 px-5 py-4">
          <p className="text-[11px] leading-relaxed text-on-dark-muted">
            Enterprise-grade multi-state tax tracking for modern teams.
          </p>
        </div>
      </aside>
    </>
  );
}
