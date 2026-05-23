import { useState, useRef, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { showErrorToast } from '@/lib/appToast';
import { useAuth } from '@/providers/AuthContext';

export function ProfileMenu() {
  const { user, logout } = useAuth();
  const [open, setOpen] = useState(false);
  const menuRef = useRef<HTMLDivElement>(null);
  const navigate = useNavigate();

  useEffect(() => {
    function handleClickOutside(e: MouseEvent) {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        setOpen(false);
      }
    }
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  if (!user) return null;

  const initials = `${user.firstName.charAt(0)}${user.lastName.charAt(0)}`.toUpperCase();

  const handleLogout = async () => {
    try {
      await logout();
      navigate('/login', { replace: true });
    } catch {
      showErrorToast('Logout failed');
    }
  };

  return (
    <div ref={menuRef} className="relative flex items-center gap-3">
      <div className="hidden text-right sm:block">
        <p className="text-sm font-semibold text-navy">
          {user.firstName} {user.lastName}
        </p>
        <p className="max-w-[180px] truncate text-xs text-text-muted">{user.email}</p>
      </div>
      <button
        type="button"
        onClick={() => setOpen((o) => !o)}
        aria-label="Profile menu"
        aria-expanded={open}
        className="flex items-center gap-2 rounded-md border border-border bg-bg-card p-1 transition-colors hover:border-border-light hover:bg-bg-card-hover focus:outline-none focus:ring-2 focus:ring-navy/20"
      >
        <div className="flex h-9 w-9 items-center justify-center rounded-md bg-navy text-sm font-bold text-on-dark">
          {initials}
        </div>
      </button>

      {open && (
        <div className="absolute right-0 top-12 z-50 w-64 origin-top-right animate-fade-in overflow-hidden rounded-lg border border-border bg-bg-card shadow-card-hover">
          <div className="border-b border-border bg-bg-elevated px-4 py-3 sm:hidden">
            <p className="truncate text-sm font-semibold text-navy">
              {user.firstName} {user.lastName}
            </p>
            <p className="truncate text-xs text-text-muted">{user.email}</p>
          </div>
          <div className="p-1">
            <Link
              to="/tax-profile"
              onClick={() => setOpen(false)}
              className="flex w-full items-center gap-2 rounded-md px-3 py-2 text-sm font-medium text-text-primary transition-colors hover:bg-bg-card-hover"
            >
              <svg
                xmlns="http://www.w3.org/2000/svg"
                className="h-4 w-4 text-navy"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              >
                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
                <polyline points="14 2 14 8 20 8" />
              </svg>
              My Tax Profile
            </Link>
            <button
              type="button"
              onClick={handleLogout}
              className="flex w-full items-center gap-2 rounded-md px-3 py-2 text-sm font-medium text-accent transition-colors hover:bg-red/[0.06]"
            >
              <svg
                xmlns="http://www.w3.org/2000/svg"
                className="h-4 w-4"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              >
                <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
                <polyline points="16 17 21 12 16 7" />
                <line x1="21" y1="12" x2="9" y2="12" />
              </svg>
              Sign out
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
