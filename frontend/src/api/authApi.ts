import { apiClient } from './client';

export interface AuthUser {
  userId: string;
  email: string;
  firstName: string;
  lastName: string;
}

interface LoginPayload {
  email: string;
  password: string;
}

interface GoogleLoginPayload {
  idToken: string;
}

export async function login(payload: LoginPayload): Promise<AuthUser> {
  const { data } = await apiClient.post<AuthUser>('/api/v1/auth/login', payload);
  return data;
}

export async function googleLogin(payload: GoogleLoginPayload): Promise<AuthUser> {
  const { data } = await apiClient.post<AuthUser>('/api/v1/auth/google', payload);
  return data;
}

export async function logout(): Promise<void> {
  await apiClient.post('/api/v1/auth/logout');
}

export async function getMe(): Promise<AuthUser> {
  const { data } = await apiClient.get<AuthUser>('/api/v1/auth/me');
  return data;
}
