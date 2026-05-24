import { apiClient } from '@/api/client';

export type NotificationType = 'EDIT_WINDOW_UPDATED' | 'WORKDAY_THRESHOLD_CROSSED' | 'Report';

export interface NotificationDto {
  id: string;
  userId: string;
  type: NotificationType;
  message: string;
  read: boolean;
  createdAt: string;
}

export async function getLast10Notifications(userId: string): Promise<NotificationDto[]> {
  const { data } = await apiClient.get<NotificationDto[]>(`/api/v1/notifications/${userId}`);
  return data;
}

export async function markAllNotificationsRead(userId: string): Promise<void> {
  await apiClient.patch(`/api/v1/notifications/${userId}/read`);
}