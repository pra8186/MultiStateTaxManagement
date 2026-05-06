import axios from 'axios';

export function isHttpStatus(error: unknown, status: number): boolean {
  return axios.isAxiosError(error) && error.response?.status === status;
}

/**
 * Reads a user-facing message from a Spring error JSON body (ErrorResponse,
 * ApiErrorResponse) when present; otherwise returns undefined so callers can
 * fall back to axios.message.
 */
export function getApiErrorMessage(error: unknown): string | undefined {
  if (!axios.isAxiosError(error) || error.response?.data == null) {
    return undefined;
  }
  const data = error.response.data;
  if (typeof data !== 'object') {
    return undefined;
  }
  const record = data as Record<string, unknown>;

  // ApiErrorResponse: { status, error, message } — prefer `message` for validation-style errors.
  if (typeof record.message === 'string' && record.message.trim() !== '') {
    return record.message.trim();
  }

  const err = typeof record.error === 'string' ? record.error.trim() : '';
  const detail = typeof record.detail === 'string' ? record.detail.trim() : '';

  if (detail) {
    return err ? `${err}: ${detail}` : detail;
  }
  if (err) {
    return err;
  }
  return undefined;
}

/** Same base URL passed to axios — use for diagnostics or links. */
function resolveApiBaseUrl(): string {
  const raw = import.meta.env.VITE_API_BASE_URL;
  if (typeof raw === 'string' && raw.trim() !== '') {
    return raw.trim();
  }
  // Matches backend default `server.port=${APP_PORT:7070}` when repo-root .env is missing.
  return 'http://localhost:7070';
}

export const apiBaseUrl = resolveApiBaseUrl();

/**
 * Shared axios instance for all backend API calls.
 *
 * Usage: import { apiClient } from '@/api/client';
 *
 * NOTE: Request/response interceptors (e.g. 401 redirect to /login) will be
 * added by the story-2 owner when the auth context exists. Do not add
 * interceptors that depend on auth state before then.
 */
export const apiClient = axios.create({
  baseURL: apiBaseUrl,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (
      axios.isAxiosError(error) &&
      error.response?.status === 401 &&
      !error.config?.url?.includes('/api/v1/auth/')
    ) {
      window.location.href = '/login';
    }
    return Promise.reject(error);
  },
);
