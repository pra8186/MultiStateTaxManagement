import { apiClient } from '@/api/client';

// ---- Registration ----

export interface RegisterRequest {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  ssn: string;
}

export interface RegisterResponse {
  userId: string;
  email: string;
  firstName: string;
  lastName: string;
  role: 'USER' | 'ADMIN';
  createdAt: string;
}

export interface ApiErrorResponse {
  status: number;
  error: string;
  message: string;
  timestamp: string;
}

export async function registerUser(payload: RegisterRequest): Promise<RegisterResponse> {
  const { data } = await apiClient.post<RegisterResponse>('/api/v1/auth/register', payload);
  return data;
}

// ---- Login / session ----

export interface AuthUser {
  userId: string;
  email: string;
  firstName: string;
  lastName: string;
  hasTaxProfile: boolean;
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

// ---- Email verification ----

export async function verifyEmail(token: string): Promise<void> {
  await apiClient.get('/api/v1/auth/verify-email', { params: { token } });
}

export async function resendVerificationEmail(email: string): Promise<void> {
  await apiClient.post('/api/v1/auth/resend-verification', { email });
}