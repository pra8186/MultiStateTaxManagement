import { useEffect, useRef } from 'react';
import { Bell } from 'lucide-react';

import { PageContainer } from '@/components/PageContainer';
import { PageSection } from '@/components/PageSection';
import { useNotifications } from '@/hooks/useNotifications';
import { formatRelativeTime } from '@/lib/dates';
import type { NotificationDto, NotificationType } from '@/api/notificationsApi';

const TYPE_LABEL: Record<NotificationType, string> = {
  EDIT_WINDOW_UPDATED: 'Edit Window',
  WORKDAY_THRESHOLD_CROSSED: 'Threshold',
  Report: 'Report',
};

export function NotificationsPage() {
  const { notifications, isLoading, markAllAsRead } = useNotifications();
  const hasMarkedRef = useRef(false);

  useEffect(() => {
    if (hasMarkedRef.current) return;
    hasMarkedRef.current = true;
    void markAllAsRead();
  }, [markAllAsRead]);

  return (
    <PageContainer>
      <PageSection
        title="Notifications"
        description="Your latest activity and alerts."
      >
        {isLoading && notifications.length === 0 ? (
          <div className="rounded-lg border border-border bg-bg-card p-8 text-center">
            <p className="text-sm text-text-muted">Loading notifications...</p>
          </div>
        ) : notifications.length === 0 ? (
          <div className="rounded-lg border border-border bg-bg-card p-10 text-center">
            <Bell
              className="mx-auto h-10 w-10 text-text-muted"
              aria-hidden
            />
            <p className="mt-3 text-base font-medium text-text-primary">
              You&apos;re all caught up
            </p>
            <p className="mt-1 text-sm text-text-muted">
              New notifications will show up here.
            </p>
          </div>
        ) : (
          <ul className="divide-y divide-border overflow-hidden rounded-lg border border-border bg-bg-card">
            {notifications.map((n) => (
              <NotificationRow key={n.id} notification={n} />
            ))}
          </ul>
        )}
      </PageSection>
    </PageContainer>
  );
}

interface NotificationRowProps {
  notification: NotificationDto;
}

function NotificationRow({ notification }: NotificationRowProps) {
  return (
    <li
      className={`flex flex-col gap-2 px-4 py-4 sm:flex-row sm:items-start sm:gap-4 sm:px-6 ${
        notification.read ? 'bg-bg-card' : 'bg-accent/[0.04]'
      }`}
    >
      <span className="inline-flex w-fit items-center rounded-full bg-bg-elevated px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-navy">
        {TYPE_LABEL[notification.type]}
      </span>
      <div className="min-w-0 flex-1">
        <p className="text-sm leading-snug text-text-primary">{notification.message}</p>
        <p className="mt-1 text-xs text-text-muted">
          {formatRelativeTime(notification.createdAt)}
        </p>
      </div>
    </li>
  );
}