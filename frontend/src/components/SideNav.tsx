import { useState } from 'react';
import { NavLink } from 'react-router-dom';

interface NavItem {
  to: string;
  label: string;
  // Match active state for nested paths (e.g. /dashboard/:profileId).
  matchPrefix?: boolean;
}

const NAV_ITEMS: readonly NavItem[] = [
  { to: '/dashboard', label: 'Dashboard', matchPrefix: true },
  { to: '/work-day-entry', label: 'Work Day Entry' },
  { to: '/reports', label: 'Reports' },
  { to: '/alerts', label: 'Alerts & Notifications' },
];

function linkClass(isActive: boolean): string {
  const base = 'block rounded px-3 py-2 text-sm font-medium transition-colors';
  return isActive
    ? `${base} bg-accent/15 text-accent-light`
    : `${base} text-text-secondary hover:bg-bg-card-hover hover:text-text-primary`;
}

export function SideNav() {
  const [mobileOpen, setMobileOpen] = useState(false);

  return (
    <>
      <button
        type="button"
        onClick={() => setMobileOpen((o) => !o)}
        aria-label={mobileOpen ? 'Close navigation' : 'Open navigation'}
        aria-expanded={mobileOpen}
        className="fixed left-3 top-3 z-30 inline-flex h-10 w-10 items-center justify-center rounded border border-border bg-bg-card text-text-primary md:hidden"
      >
        <span aria-hidden="true">{mobileOpen ? '✕' : '☰'}</span>
      </button>

      {mobileOpen ? (
        <div
          className="fixed inset-0 z-10 bg-black/50 md:hidden"
          onClick={() => setMobileOpen(false)}
          aria-hidden="true"
        />
      ) : null}

      <aside
        className={`fixed inset-y-0 left-0 z-20 w-64 transform border-r border-border bg-bg-sidebar transition-transform md:static md:translate-x-0 ${
          mobileOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
        aria-label="Primary navigation"
      >
        <div className="flex h-16 items-center px-5 border-b border-border">
          <span className="text-base font-semibold text-text-primary">StateTrack</span>
        </div>
        <nav className="flex flex-col gap-1 p-3">
          {NAV_ITEMS.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={!item.matchPrefix}
              onClick={() => setMobileOpen(false)}
              className={({ isActive }) => linkClass(isActive)}
            >
              {item.label}
            </NavLink>
          ))}
        </nav>
      </aside>
    </>
  );
}
