import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bell } from 'lucide-react';

import { useNotifications } from '@/hooks/useNotifications';
import { formatRelativeTime } from '@/lib/dates';
import type { NotificationDto } from '@/api/notificationsApi';

const DROPDOWN_LIMIT = 5;

export function NotificationBell() {
  const { notifications, unreadCount, markAllAsRead } = useNotifications();
  const [open, setOpen] = useState(false);
  const wrapperRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    function handleClickOutside(e: MouseEvent) {
      if (wrapperRef.current && !wrapperRef.current.contains(e.target as Node)) {
        setOpen(false);
      }
    }
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const handleToggle = (): void => {
    const next = !open;
    setOpen(next);
    if (next && unreadCount > 0) {
      void markAllAsRead();
    }
  };

  const visible = notifications.slice(0, DROPDOWN_LIMIT);
  const badgeText = unreadCount > 9 ? '9+' : String(unreadCount);

  return (
    <div ref={wrapperRef} className="relative">
      <button
        type="button"
        onClick={handleToggle}
        aria-label={
          unreadCount > 0 ? `Notifications, ${unreadCount} unread` : 'Notifications'
        }
        aria-expanded={open}
        className="relative flex h-9 w-9 items-center justify-center rounded-md border border-border bg-bg-card transition-colors hover:border-border-light hover:bg-bg-card-hover focus:outline-none focus:ring-2 focus:ring-navy/20 sm:h-10 sm:w-10"
      >
        <Bell className="h-4 w-4 text-navy sm:h-5 sm:w-5" aria-hidden />
        {unreadCount > 0 ? (
          <span className="absolute -right-1 -top-1 flex h-5 min-w-[1.25rem] items-center justify-center rounded-full bg-accent px-1 text-[10px] font-bold text-on-dark">
            {badgeText}
          </span>
        ) : null}
      </button>

      {open ? (
        <div className="fixed left-3 right-3 top-[4.5rem] z-50 origin-top-right animate-fade-in overflow-hidden rounded-lg border border-border bg-bg-card shadow-card-hover sm:absolute sm:left-auto sm:right-0 sm:top-12 sm:w-80">
          <div className="flex items-center justify-between border-b border-border bg-bg-elevated px-4 py-3">
            <p className="text-sm font-semibold text-navy">Notifications</p>
            <Link
              to="/notifications"
              onClick={() => setOpen(false)}
              className="text-xs font-medium text-accent hover:underline"
            >
              View all
            </Link>
          </div>

          {visible.length === 0 ? (
            <div className="px-4 py-8 text-center">
              <p className="text-sm text-text-muted">No notifications yet</p>
            </div>
          ) : (
            <ul className="max-h-80 divide-y divide-border overflow-y-auto sm:max-h-96">
              {visible.map((n) => (
                <BellItem key={n.id} notification={n} />
              ))}
            </ul>
          )}
        </div>
      ) : null}
    </div>
  );
}

interface BellItemProps {
  notification: NotificationDto;
}

function BellItem({ notification }: BellItemProps) {
  return (
    <li
      className={`px-4 py-3 ${
        notification.read ? 'bg-bg-card' : 'bg-accent/[0.04]'
      }`}
    >
      <p className="text-sm leading-snug text-text-primary">{notification.message}</p>
      <p className="mt-1 text-xs text-text-muted">
        {formatRelativeTime(notification.createdAt)}
      </p>
    </li>
  );
}