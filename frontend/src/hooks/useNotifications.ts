import { useContext } from 'react';

import {
  NotificationsContext,
  type NotificationsContextValue,
} from '@/providers/NotificationsContext';

export function useNotifications(): NotificationsContextValue {
  const ctx = useContext(NotificationsContext);
  if (ctx === undefined) {
    throw new Error('useNotifications must be used within a NotificationsProvider');
  }
  return ctx;
}