import {
  createContext,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from 'react';

import {
  getLast10Notifications,
  markAllNotificationsRead,
  type NotificationDto,
} from '@/api/notificationsApi';
import { useAuth } from '@/providers/AuthContext';

const POLL_INTERVAL_MS = 30_000;

export interface NotificationsContextValue {
  notifications: NotificationDto[];
  unreadCount: number;
  isLoading: boolean;
  markAllAsRead: () => Promise<void>;
  refresh: () => Promise<void>;
}

export const NotificationsContext = createContext<NotificationsContextValue | undefined>(undefined);

interface NotificationsProviderProps {
  children: ReactNode;
}

export function NotificationsProvider({ children }: NotificationsProviderProps) {
  const { user, isAuthenticated } = useAuth();
  const userId = user?.userId;

  const [notifications, setNotifications] = useState<NotificationDto[]>([]);
  const [isLoading, setIsLoading] = useState(false);
  const intervalRef = useRef<number | null>(null);

  const fetchNow = useCallback(async (): Promise<void> => {
    if (!userId) return;
    try {
      const data = await getLast10Notifications(userId);
      setNotifications(data);
    } catch {
      // silent — polling will retry on the next tick
    }
  }, [userId]);

  const startPolling = useCallback(() => {
    if (intervalRef.current !== null) return;
    intervalRef.current = window.setInterval(() => {
      void fetchNow();
    }, POLL_INTERVAL_MS);
  }, [fetchNow]);

  const stopPolling = useCallback(() => {
    if (intervalRef.current !== null) {
      window.clearInterval(intervalRef.current);
      intervalRef.current = null;
    }
  }, []);

  useEffect(() => {
    if (!isAuthenticated || !userId) {
      setNotifications([]);
      stopPolling();
      return;
    }

    setIsLoading(true);
    void fetchNow().finally(() => setIsLoading(false));
    startPolling();

    const onVisibilityChange = (): void => {
      if (document.hidden) {
        stopPolling();
      } else {
        void fetchNow();
        startPolling();
      }
    };

    document.addEventListener('visibilitychange', onVisibilityChange);
    return () => {
      document.removeEventListener('visibilitychange', onVisibilityChange);
      stopPolling();
    };
  }, [isAuthenticated, userId, fetchNow, startPolling, stopPolling]);

  const markAllAsRead = useCallback(async (): Promise<void> => {
    if (!userId) return;
    const hasUnread = notifications.some((n) => !n.read);
    if (!hasUnread) return;
    setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
    try {
      await markAllNotificationsRead(userId);
      await fetchNow();
    } catch {
      void fetchNow();
    }
  }, [userId, notifications, fetchNow]);

  const value = useMemo<NotificationsContextValue>(
    () => ({
      notifications,
      unreadCount: notifications.reduce((acc, n) => (n.read ? acc : acc + 1), 0),
      isLoading,
      markAllAsRead,
      refresh: fetchNow,
    }),
    [notifications, isLoading, markAllAsRead, fetchNow],
  );

  return <NotificationsContext.Provider value={value}>{children}</NotificationsContext.Provider>;
}