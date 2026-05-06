import { apiClient } from '@/api/client';

export interface ForgotPasswordPayload {
  email: string;
}

export interface ResetPasswordPayload {
  token: string;
  newPassword: string;
}

export interface AuthMessageResponse {
  message: string;
}

export async function forgotPassword(payload: ForgotPasswordPayload): Promise<AuthMessageResponse> {
  const { data } = await apiClient.post<AuthMessageResponse>('/api/v1/auth/forgot-password', payload);
  return data;
}

export async function resetPassword(payload: ResetPasswordPayload): Promise<AuthMessageResponse> {
  const { data } = await apiClient.post<AuthMessageResponse>('/api/v1/auth/reset-password', payload);
  return data;
}
